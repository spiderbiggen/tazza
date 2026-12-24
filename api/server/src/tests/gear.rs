//! Own grinders and brewers, and what refers to them.

use super::brews::{add_bean, add_grinder, brew, ids, list, setup, with};
use super::*;

pub(super) const BAMBINO_PLUS: &str = "019b4300-0000-7000-8000-000000000201";
pub(super) const V60: &str = "019b4300-0000-7000-8000-000000000203";

async fn add_brewer(app: &Router, token: &str) -> Uuid {
    let id = Uuid::now_v7();
    let brewer = json!({"id": id, "brewer_id": BAMBINO_PLUS});
    let (status, _) = put(app, "me/brewers", Some(token), brewer).await;
    assert_eq!(status, StatusCode::CREATED);
    id
}

pub(super) async fn delete(app: &Router, token: Option<&str>, path: &str, id: Uuid) -> StatusCode {
    call(app, "DELETE", &format!("/api/v1/{path}/{id}"), token, None)
        .await
        .0
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn built_in_brewers_are_public(pool: Pool) {
    let app = router(state(pool));
    let (status, brewers) = call(&app, "GET", "/api/v1/brewers", None, None).await;
    assert_eq!(status, StatusCode::OK);
    let brewers = brewers.as_array().unwrap();
    let brands: Vec<&str> = brewers
        .iter()
        .map(|brewer| brewer["brand"].as_str().unwrap())
        .collect();
    assert_eq!(brands, ["AeroPress", "Bodum", "Gaggia", "Hario", "Sage"]);
    assert_eq!(
        brewers[4],
        json!({
            "id": BAMBINO_PLUS,
            "brand": "Sage",
            "name": "the Bambino Plus",
            "aliases": ["Breville the Bambino Plus"],
            "category": "espresso",
            "temp_control": "none",
            "notes": "54 mm basket",
        })
    );
    assert_eq!(
        brewers[3],
        json!({
            "id": V60,
            "brand": "Hario",
            "name": "V60 02",
            "category": "filter",
            "temp_control": "adjustable",
        })
    );
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_brewer_is_added_and_replaced(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let id = Uuid::now_v7();
    let minimal = json!({"id": id, "brewer_id": BAMBINO_PLUS});
    let named = with(
        minimal.clone(),
        json!({"nickname": "Kitchen", "notes": "bottomless"}),
    );
    let (status, created) = put(&app, "me/brewers", Some(&a), named).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(created["brewer_id"], BAMBINO_PLUS);
    assert_eq!(created["nickname"], "Kitchen");
    assert_eq!(created["notes"], "bottomless");
    assert_eq!(list(&app, "/api/v1/me/brewers", &a).await, [created]);

    let (status, replaced) = put(&app, "me/brewers", Some(&a), minimal.clone()).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(replaced["nickname"], Value::Null);
    assert_eq!(replaced["notes"], Value::Null);

    for model in [json!(V60), json!(Uuid::now_v7())] {
        let changed = with(minimal.clone(), json!({"brewer_id": model}));
        let (status, _) = put(&app, "me/brewers", Some(&a), changed).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    }
    let unknown = json!({"id": Uuid::now_v7(), "brewer_id": Uuid::now_v7()});
    let (status, _) = put(&app, "me/brewers", Some(&a), unknown).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    assert_eq!(list(&app, "/api/v1/me/brewers", &a).await, [replaced]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn gear_is_personal(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let grinder = add_grinder(&app, &a).await;
    let brewer = add_brewer(&app, &a).await;
    let taken = json!({"id": brewer, "brewer_id": BAMBINO_PLUS, "nickname": "mine now"});

    let (status, _) = call(&app, "GET", "/api/v1/me/brewers", None, None).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = put(&app, "me/brewers", None, taken.clone()).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    for (path, id) in [("me/grinders", grinder), ("me/brewers", brewer)] {
        assert_eq!(delete(&app, None, path, id).await, StatusCode::UNAUTHORIZED);
        for other in [&b, &boss] {
            assert_eq!(
                delete(&app, Some(other), path, id).await,
                StatusCode::NOT_FOUND
            );
            assert_eq!(list(&app, &format!("/api/v1/{path}"), other).await.len(), 0);
        }
    }
    for other in [&b, &boss] {
        let (status, _) = put(&app, "me/brewers", Some(other), taken.clone()).await;
        assert_eq!(status, StatusCode::NOT_FOUND);
    }
    let brewers = list(&app, "/api/v1/me/brewers", &a).await;
    assert_eq!(ids(&brewers), [brewer.to_string()]);
    assert_eq!(brewers[0]["nickname"], Value::Null);
    let grinders = list(&app, "/api/v1/me/grinders", &a).await;
    assert_eq!(ids(&grinders), [grinder.to_string()]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn deleted_gear_is_gone_but_its_brews_stay(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let grinder = add_grinder(&app, &a).await;
    let brewer = add_brewer(&app, &a).await;
    let made = with(brew(bean, grinder), json!({"user_brewer_id": brewer}));
    let (status, brewed) = put(&app, "brews", Some(&a), made.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    let grinder_model = list(&app, "/api/v1/me/grinders", &a).await[0]["grinder_id"].clone();

    for (path, id, model) in [
        ("me/brewers", brewer, json!({"brewer_id": BAMBINO_PLUS})),
        ("me/grinders", grinder, json!({"grinder_id": grinder_model})),
    ] {
        assert_eq!(
            delete(&app, Some(&a), path, id).await,
            StatusCode::NO_CONTENT
        );
        assert_eq!(
            delete(&app, Some(&a), path, id).await,
            StatusCode::NOT_FOUND
        );
        assert_eq!(list(&app, &format!("/api/v1/{path}"), &a).await.len(), 0);
        let revived = with(json!({"id": id}), model);
        let (status, _) = put(&app, path, Some(&a), revived).await;
        assert_eq!(status, StatusCode::NOT_FOUND);
        let another = with(made.clone(), json!({"id": Uuid::now_v7()}));
        let (status, _) = put(&app, "brews", Some(&a), another).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    }
    assert_eq!(list(&app, "/api/v1/brews", &a).await, [brewed]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_brew_takes_only_an_own_brewer(pool: Pool) {
    let (app, [a, b, _]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let grinder = add_grinder(&app, &a).await;
    let brewer = add_brewer(&app, &a).await;
    let made = with(brew(bean, grinder), json!({"user_brewer_id": brewer}));
    let (status, created) = put(&app, "brews", Some(&a), made.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(created["user_brewer_id"], brewer.to_string());

    for wrong in [add_brewer(&app, &b).await, Uuid::now_v7()] {
        let brew = with(made.clone(), json!({"user_brewer_id": wrong}));
        let (status, _) = put(&app, "brews", Some(&a), brew).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    }
    assert_eq!(list(&app, "/api/v1/brews", &a).await, [created]);

    let without = with(made, json!({"user_brewer_id": null}));
    let (status, replaced) = put(&app, "brews", Some(&a), without).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(replaced["user_brewer_id"], Value::Null);
}
