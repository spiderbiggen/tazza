//! Bags, and what refers to them.

use super::brews::{add_bean, add_grinder, brew, ids, list, setup, with};
use super::*;

async fn add_bag(app: &Router, token: &str, bean: Uuid) -> Uuid {
    let id = Uuid::now_v7();
    let (status, _) = put(app, "bags", Some(token), json!({"id": id, "bean_id": bean})).await;
    assert_eq!(status, StatusCode::CREATED);
    id
}

async fn delete(app: &Router, token: Option<&str>, id: Uuid) -> StatusCode {
    call(app, "DELETE", &format!("/api/v1/bags/{id}"), token, None)
        .await
        .0
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_bag_is_added_and_replaced(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let id = Uuid::now_v7();
    let details = json!({
        "roasted_on": "2026-12-03",
        "purchased_on": "2026-12-05",
        "weight_g": 250.0,
        "price_cents": 1450,
        "opened_on": "2026-12-10",
        "finished_on": "2026-12-10",
        "notes": "gift",
    });
    let minimal = json!({"id": id, "bean_id": bean});

    let (status, created) = put(&app, "bags", Some(&a), with(minimal.clone(), details)).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(created["roasted_on"], "2026-12-03");
    assert_eq!(created["purchased_on"], "2026-12-05");
    assert_eq!(created["weight_g"], 250.0);
    assert_eq!(created["price_cents"], 1450);
    assert_eq!(created["opened_on"], "2026-12-10");
    assert_eq!(created["finished_on"], "2026-12-10");
    assert_eq!(created["notes"], "gift");
    assert_eq!(list(&app, "/api/v1/bags", &a).await, [created]);

    let (status, replaced) = put(&app, "bags", Some(&a), minimal).await;
    assert_eq!(status, StatusCode::OK);
    let mut fields: Vec<&str> = replaced
        .as_object()
        .unwrap()
        .keys()
        .map(String::as_str)
        .collect();
    fields.sort_unstable();
    assert_eq!(fields, ["bean_id", "created_at", "id", "updated_at"]);
    assert_eq!(list(&app, "/api/v1/bags", &a).await, [replaced]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn invalid_bags_are_rejected(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let new = || json!({"id": Uuid::now_v7(), "bean_id": bean});
    for changes in [
        json!({"bean_id": Uuid::now_v7()}),
        json!({"weight_g": 0.0}),
        json!({"weight_g": -1.0}),
        json!({"price_cents": -1}),
        json!({"opened_on": "2026-12-10", "finished_on": "2026-12-09"}),
        json!({"roasted_on": "2026-02-30"}),
    ] {
        let (status, _) = put(&app, "bags", Some(&a), with(new(), changes.clone())).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY, "{changes}");
    }
    assert_eq!(ids(&list(&app, "/api/v1/bags", &a).await), [""; 0]);

    let id = add_bag(&app, &a, bean).await;
    let moved = json!({"id": id, "bean_id": add_bean(&app, &a).await});
    let (status, _) = put(&app, "bags", Some(&a), moved).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    let bags = list(&app, "/api/v1/bags", &a).await;
    assert_eq!(bags[0]["bean_id"], bean.to_string());
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn bags_are_listed_by_roast_date_and_bean(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let (bean, other_bean) = (add_bean(&app, &a).await, add_bean(&app, &a).await);
    let unknown = add_bag(&app, &a, bean).await.to_string();
    let mut dated = Vec::new();
    for (bean, date) in [
        (bean, "2026-11-01"),
        (other_bean, "2026-12-01"),
        (bean, "2026-10-01"),
    ] {
        let bag = json!({"id": Uuid::now_v7(), "bean_id": bean, "roasted_on": date});
        let (status, created) = put(&app, "bags", Some(&a), bag).await;
        assert_eq!(status, StatusCode::CREATED);
        dated.push(created["id"].as_str().unwrap().to_owned());
    }
    let [november, december, october] = &dated[..] else {
        panic!("three bags");
    };

    let all = list(&app, "/api/v1/bags", &a).await;
    assert_eq!(ids(&all), [december, november, october, &unknown]);
    let of_bean = list(&app, &format!("/api/v1/bags?bean_id={bean}"), &a).await;
    assert_eq!(ids(&of_bean), [november, october, &unknown]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn bags_are_personal(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let id = add_bag(&app, &a, bean).await;
    let bag = json!({"id": id, "bean_id": bean, "notes": "mine now"});

    let (status, _) = call(&app, "GET", "/api/v1/bags", None, None).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = put(&app, "bags", None, bag.clone()).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    assert_eq!(delete(&app, None, id).await, StatusCode::UNAUTHORIZED);
    for other in [&b, &boss] {
        assert_eq!(ids(&list(&app, "/api/v1/bags", other).await), [""; 0]);
        let (status, _) = put(&app, "bags", Some(other), bag.clone()).await;
        assert_eq!(status, StatusCode::NOT_FOUND);
        assert_eq!(delete(&app, Some(other), id).await, StatusCode::NOT_FOUND);
    }
    let bags = list(&app, "/api/v1/bags", &a).await;
    assert_eq!(ids(&bags), [id.to_string()]);
    assert_eq!(bags[0]["notes"], Value::Null);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_deleted_bag_is_gone_but_its_brews_stay(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let grinder = add_grinder(&app, &a).await;
    let bag = add_bag(&app, &a, bean).await;
    let from_bag = with(brew(bean, grinder), json!({"bag_id": bag}));
    let (status, brewed) = put(&app, "brews", Some(&a), from_bag.clone()).await;
    assert_eq!(status, StatusCode::CREATED);

    assert_eq!(delete(&app, Some(&a), bag).await, StatusCode::NO_CONTENT);
    assert_eq!(delete(&app, Some(&a), bag).await, StatusCode::NOT_FOUND);
    assert_eq!(ids(&list(&app, "/api/v1/bags", &a).await), [""; 0]);
    assert_eq!(list(&app, "/api/v1/brews", &a).await, [brewed]);

    let revived = json!({"id": bag, "bean_id": bean});
    let (status, _) = put(&app, "bags", Some(&a), revived).await;
    assert_eq!(status, StatusCode::NOT_FOUND);
    let another = with(from_bag, json!({"id": Uuid::now_v7()}));
    let (status, _) = put(&app, "brews", Some(&a), another).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_brew_takes_only_an_own_bag_of_its_bean(pool: Pool) {
    let (app, [a, b, _]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let other_bean = add_bean(&app, &a).await;
    let grinder = add_grinder(&app, &a).await;
    let bag = add_bag(&app, &a, bean).await;
    let logged = with(brew(bean, grinder), json!({"bag_id": bag}));

    let (status, created) = put(&app, "brews", Some(&a), logged.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(created["bag_id"], bag.to_string());

    for wrong in [
        add_bag(&app, &a, other_bean).await,
        add_bag(&app, &b, bean).await,
        Uuid::now_v7(),
    ] {
        let brew = with(logged.clone(), json!({"bag_id": wrong}));
        let (status, _) = put(&app, "brews", Some(&a), brew).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    }
    assert_eq!(list(&app, "/api/v1/brews", &a).await, [created]);

    let without = with(logged, json!({"bag_id": null}));
    let (status, replaced) = put(&app, "brews", Some(&a), without).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(replaced["bag_id"], Value::Null);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_bean_others_use_is_only_edited_by_an_admin(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let edit = async |token: &str, bean: Uuid| {
        let edited = json!({"id": bean, "name": "Edited"});
        put(&app, "beans", Some(token), edited).await.0
    };

    let bean = add_bean(&app, &a).await;
    add_bag(&app, &a, bean).await;
    put(
        &app,
        "brews",
        Some(&a),
        brew(bean, add_grinder(&app, &a).await),
    )
    .await;
    assert_eq!(edit(&a, bean).await, StatusCode::OK);

    let bag = add_bag(&app, &b, bean).await;
    let (_, before) = call(&app, "GET", &format!("/api/v1/beans/{bean}"), None, None).await;
    assert_eq!(edit(&a, bean).await, StatusCode::FORBIDDEN);
    let (_, after) = call(&app, "GET", &format!("/api/v1/beans/{bean}"), None, None).await;
    assert_eq!(after, before);
    assert_eq!(edit(&boss, bean).await, StatusCode::OK);
    delete(&app, Some(&b), bag).await;
    assert_eq!(edit(&a, bean).await, StatusCode::OK);

    let brewed = add_bean(&app, &a).await;
    let (status, _) = put(
        &app,
        "brews",
        Some(&b),
        brew(brewed, add_grinder(&app, &b).await),
    )
    .await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(edit(&a, brewed).await, StatusCode::FORBIDDEN);
}
