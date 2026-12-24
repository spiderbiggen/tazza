//! Editing, deleting and searching the shared catalog.

use super::brews::{
    ESPRESSO, SMART_GRINDER_PRO, add_bean, add_grinder, brew, ids, list, setup, with,
};
use super::gear::{BAMBINO_PLUS, delete};
use super::*;

fn grinder_model() -> Value {
    json!({
        "id": Uuid::now_v7(), "brand": "Comandante", "name": "C40", "aliases": ["MK4"],
        "burr_tag": "conical", "setting_type": "clicks", "finer_is": "lower",
        "main": {"min": 0.0, "max": 40.0, "step": 1.0},
    })
}

fn brewer_model() -> Value {
    json!({
        "id": Uuid::now_v7(), "brand": "Kalita", "name": "Wave 185",
        "category": "filter", "temp_control": "adjustable", "notes": "flat bed",
    })
}

fn named(name: &str) -> Value {
    json!({"id": Uuid::now_v7(), "name": name})
}

fn id(row: &Value) -> Uuid {
    row["id"].as_str().unwrap().parse().unwrap()
}

/// A row of each kind.
fn rows() -> [(&'static str, Value); 4] {
    [
        ("roasters", named("Kiln")),
        ("beans", named("Sidamo")),
        ("grinders", grinder_model()),
        ("brewers", brewer_model()),
    ]
}

/// What refers to the row of each of [`rows`].
fn uses(kind: &str, id: Uuid, grinder: Uuid) -> Vec<(&'static str, Value)> {
    let recipe = json!({
        "id": Uuid::now_v7(), "method_id": ESPRESSO, "name": "R", "dose_g": 18.0, "target_g": 36.0,
        "time_s": 28.0,
    });
    match kind {
        "roasters" => vec![("beans", with(named("Guji"), json!({"roaster_id": id})))],
        "beans" => vec![
            ("bags", json!({"id": Uuid::now_v7(), "bean_id": id})),
            ("me/recipes", with(recipe, json!({"bean_id": id}))),
            ("brews", brew(id, grinder)),
        ],
        "grinders" => vec![(
            "me/grinders",
            json!({"id": Uuid::now_v7(), "grinder_id": id}),
        )],
        _ => vec![
            ("me/brewers", json!({"id": Uuid::now_v7(), "brewer_id": id})),
            ("me/recipes", with(recipe, json!({"brewer_id": id}))),
        ],
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn models_are_added_and_edited(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    for (kind, model) in [("grinders", grinder_model()), ("brewers", brewer_model())] {
        let (status, _) = put(&app, kind, None, model.clone()).await;
        assert_eq!(status, StatusCode::UNAUTHORIZED, "{kind}");
        let (status, added) = put(&app, kind, Some(&a), model.clone()).await;
        assert_eq!(status, StatusCode::CREATED, "{kind}");
        let (_, me) = call(&app, "GET", "/api/v1/me", Some(&a), None).await;
        assert_eq!(added, with(model.clone(), json!({"created_by": me["id"]})));
        let uri = format!("/api/v1/{kind}/{}", id(&model));
        assert_eq!(
            call(&app, "GET", &uri, None, None).await,
            (StatusCode::OK, added)
        );

        let edited = with(model.clone(), json!({"name": "Edited", "aliases": []}));
        let (status, _) = put(&app, kind, Some(&b), edited.clone()).await;
        assert_eq!(status, StatusCode::FORBIDDEN, "{kind}");
        for token in [&a, &boss] {
            let (status, row) = put(&app, kind, Some(token), edited.clone()).await;
            assert_eq!(status, StatusCode::OK, "{kind}");
            assert_eq!(row["name"], "Edited");
            assert_eq!(row.get("aliases"), None);
        }
        for field in ["brand", "name"] {
            let (status, _) = put(
                &app,
                kind,
                Some(&a),
                with(model.clone(), json!({field: " "})),
            )
            .await;
            assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY, "{kind} {field}");
        }
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn only_admins_change_built_in_models(pool: Pool) {
    let (app, [a, _, boss]) = setup(&pool).await;
    for (kind, built_in, model) in [
        ("grinders", SMART_GRINDER_PRO, grinder_model()),
        ("brewers", BAMBINO_PLUS, brewer_model()),
    ] {
        let edited = with(model, json!({"id": built_in}));
        let built_in = built_in.parse().unwrap();
        let (status, _) = put(&app, kind, Some(&a), edited.clone()).await;
        assert_eq!(status, StatusCode::FORBIDDEN, "{kind}");
        assert_eq!(
            delete(&app, Some(&a), kind, built_in).await,
            StatusCode::FORBIDDEN
        );
        // The built-in recipes refer to it.
        assert_eq!(
            delete(&app, Some(&boss), kind, built_in).await,
            StatusCode::CONFLICT
        );
        let (status, row) = put(&app, kind, Some(&boss), edited).await;
        assert_eq!(status, StatusCode::OK, "{kind}");
        assert_eq!(row.get("created_by"), None, "it stays built in");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn dials_have_to_make_sense(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let dial = |min: f64, max: f64, step: f64| json!({"min": min, "max": max, "step": step});
    let good = dial(0.0, 10.0, 0.5);
    for (changes, expected) in [
        (json!({"main": dial(5.0, 5.0, 1.0)}), 422),
        (json!({"main": dial(0.0, 5.0, 0.0)}), 422),
        (json!({"fine": good}), 422),
        (json!({"setting_type": "coarse_fine"}), 422),
        (
            json!({"setting_type": "coarse_fine", "fine": dial(3.0, 1.0, 1.0)}),
            422,
        ),
        (
            json!({"setting_type": "coarse_fine", "fine": dial(1.0, 3.0, -1.0)}),
            422,
        ),
        (json!({"setting_type": "coarse_fine", "fine": good}), 201),
    ] {
        let model = with(grinder_model(), changes.clone());
        let (status, body) = put(&app, "grinders", Some(&a), model).await;
        assert_eq!(status.as_u16(), expected, "{changes} {body}");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn an_unused_row_is_deleted_by_its_creator_or_an_admin(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    for token in [&a, &boss] {
        for (kind, row) in rows() {
            put(&app, kind, Some(&a), row.clone()).await;
            let id = id(&row);
            assert_eq!(delete(&app, None, kind, id).await, StatusCode::UNAUTHORIZED);
            assert_eq!(
                delete(&app, Some(&b), kind, id).await,
                StatusCode::FORBIDDEN
            );
            assert_eq!(
                delete(&app, Some(token), kind, id).await,
                StatusCode::NO_CONTENT,
                "{kind}"
            );

            let uri = format!("/api/v1/{kind}/{id}");
            assert_eq!(
                call(&app, "GET", &uri, None, None).await.0,
                StatusCode::NOT_FOUND
            );
            let listed = list(&app, &format!("/api/v1/{kind}"), &a).await;
            assert!(!ids(&listed).contains(&row["id"].as_str().unwrap()));
            assert_eq!(
                delete(&app, Some(token), kind, id).await,
                StatusCode::NOT_FOUND
            );
            assert_eq!(
                put(&app, kind, Some(token), row).await.0,
                StatusCode::NOT_FOUND
            );
        }
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_row_in_use_stays_and_a_deleted_row_is_not_used(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let (own, others) = (add_grinder(&app, &a).await, add_grinder(&app, &b).await);
    for (kind, row) in rows() {
        for number in 0..uses(kind, id(&row), own).len() {
            // A new row for each way to use it, so only that one counts.
            let row = with(row.clone(), json!({"id": Uuid::now_v7()}));
            let id = id(&row);
            let case = format!("{kind} {number}");
            put(&app, kind, Some(&a), row.clone()).await;

            let (path, by_self) = uses(kind, id, own).swap_remove(number);
            let (status, body) = put(&app, path, Some(&a), by_self).await;
            assert_eq!(status, StatusCode::CREATED, "{case} {body}");
            assert_eq!(
                delete(&app, Some(&a), kind, id).await,
                StatusCode::CONFLICT,
                "{case}"
            );
            assert_eq!(
                put(&app, kind, Some(&a), row.clone()).await.0,
                StatusCode::OK,
                "{case}"
            );

            let (path, by_other) = uses(kind, id, others).swap_remove(number);
            put(&app, path, Some(&b), by_other).await;
            assert_eq!(
                put(&app, kind, Some(&a), row).await.0,
                StatusCode::FORBIDDEN,
                "{case}"
            );
            assert_eq!(
                delete(&app, Some(&a), kind, id).await,
                StatusCode::FORBIDDEN,
                "{case}"
            );
            assert_eq!(
                delete(&app, Some(&boss), kind, id).await,
                StatusCode::CONFLICT,
                "{case}"
            );
        }

        put(&app, kind, Some(&a), row.clone()).await;
        delete(&app, Some(&a), kind, id(&row)).await;
        for (path, using) in uses(kind, id(&row), own) {
            let (status, _) = put(&app, path, Some(&a), using).await;
            assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY, "{kind} {path}");
        }
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_bean_is_free_again_once_its_bag_is_deleted(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let bag = json!({"id": Uuid::now_v7(), "bean_id": bean});
    put(&app, "bags", Some(&a), bag.clone()).await;

    delete(&app, Some(&a), "bags", id(&bag)).await;

    assert_eq!(
        delete(&app, Some(&a), "beans", bean).await,
        StatusCode::NO_CONTENT
    );
    // Also a bag that is deleted stays not found, whatever its bean is.
    assert_eq!(
        put(&app, "bags", Some(&a), bag).await.0,
        StatusCode::NOT_FOUND
    );
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_bag_cannot_slip_in_while_its_bean_is_deleted(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    for _ in 0..30 {
        let bean = add_bean(&app, &a).await;
        let bag = json!({"id": Uuid::now_v7(), "bean_id": bean});
        let (deleted, (added, _)) = tokio::join!(
            delete(&app, Some(&a), "beans", bean),
            put(&app, "bags", Some(&a), bag)
        );
        assert!(
            matches!((deleted.as_u16(), added.as_u16()), (204, 422) | (409, 201)),
            "{deleted} {added}"
        );
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn beans_are_searched_by_words_and_roaster(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let kiln = named("Kiln & Co");
    put(&app, "roasters", Some(&a), kiln.clone()).await;
    for bean in [
        json!({"name": "Sidamo", "roaster_id": kiln["id"], "process": "Washed", "origin_country": "Ethiopia"}),
        json!({"name": "Huila", "roaster_id": kiln["id"], "process": "Natural", "variety": "Pink Bourbon"}),
        json!({"name": "100% Washed_", "flavor_notes": ["Red apple", "honey"]}),
    ] {
        put(
            &app,
            "beans",
            Some(&a),
            with(bean, json!({"id": Uuid::now_v7()})),
        )
        .await;
    }
    let roaster = format!("roaster_id={}", kiln["id"].as_str().unwrap());
    for (query, expected) in [
        ("q=KILN%20washed", vec!["Sidamo"]),
        ("q=washed", vec!["100% Washed_", "Sidamo"]),
        ("q=ethio", vec!["Sidamo"]),
        ("q=bourbon", vec!["Huila"]),
        ("q=apple+honey", vec!["100% Washed_"]),
        ("q=0%25", vec!["100% Washed_"]),
        ("q=d_", vec!["100% Washed_"]),
        ("q=%20", vec!["100% Washed_", "Huila", "Sidamo"]),
        ("q=nothing", vec![]),
        (&roaster, vec!["Huila", "Sidamo"]),
        (&format!("{roaster}&q=natural"), vec!["Huila"]),
    ] {
        let found = list(&app, &format!("/api/v1/beans?{query}"), &a).await;
        let names: Vec<&str> = found
            .iter()
            .map(|bean| bean["name"].as_str().unwrap())
            .collect();
        assert_eq!(names, expected, "{query}");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_user_knows_who_they_are(pool: Pool) {
    let (app, [a, _, boss]) = setup(&pool).await;
    for (token, name, is_admin) in [(&a, "a", false), (&boss, "boss", true)] {
        let (status, me) = call(&app, "GET", "/api/v1/me", Some(token), None).await;
        assert_eq!(status, StatusCode::OK);
        assert_eq!(me["username"], name);
        assert_eq!(me["is_admin"], is_admin);
        let bean = add_bean(&app, token).await;
        let (_, bean) = call(&app, "GET", &format!("/api/v1/beans/{bean}"), None, None).await;
        assert_eq!(bean["created_by"], me["id"]);
    }
    let (status, _) = call(&app, "GET", "/api/v1/me", None, None).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_grind_offset_counts_as_a_use_of_the_bean(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let grinder = add_grinder(&app, &a).await;
    let uri = format!("/api/v1/me/grinders/{grinder}/references");
    let set = async |references: Value| call(&app, "PUT", &uri, Some(&a), Some(references)).await.0;
    let offset = json!([{
        "method_id": ESPRESSO, "grind": {"main": 14.0}, "set_at": "2026-12-22T08:00:00Z",
        "bean_offsets": [{"bean_id": bean, "amount": 1.0}],
    }]);

    assert_eq!(set(offset.clone()).await, StatusCode::OK);
    assert_eq!(
        delete(&app, Some(&a), "beans", bean).await,
        StatusCode::CONFLICT
    );

    assert_eq!(set(json!([])).await, StatusCode::OK);
    assert_eq!(
        delete(&app, Some(&a), "beans", bean).await,
        StatusCode::NO_CONTENT
    );
    assert_eq!(set(offset).await, StatusCode::UNPROCESSABLE_ENTITY);
}
