//! Methods, grinders and the brew log.

use super::*;

pub(super) const SMART_GRINDER_PRO: &str = "019b4300-0000-7000-8000-000000000101";
pub(super) const ESPRESSO: &str = "019b4300-0000-7000-8000-000000000001";
pub(super) const POUR_OVER: &str = "019b4300-0000-7000-8000-000000000002";

/// An app with the users `a` and `b` and the admin `boss`, and their tokens in that order.
pub(super) async fn setup(pool: &Pool) -> (Router, [String; 3]) {
    for (name, is_admin) in [("a", false), ("b", false), ("boss", true)] {
        create_user(pool, &passwords(), name, "pw", is_admin)
            .await
            .unwrap();
    }
    let app = router(state(pool.clone()));
    let (_, a) = login(&app, "a", "pw").await;
    let (_, b) = login(&app, "b", "pw").await;
    let (_, boss) = login(&app, "boss", "pw").await;
    (app, [a, b, boss])
}

pub(super) async fn add_grinder(app: &Router, token: &str) -> Uuid {
    let id = Uuid::now_v7();
    let grinder = json!({"id": id, "grinder_id": SMART_GRINDER_PRO});
    let (status, _) = put(app, "me/grinders", Some(token), grinder).await;
    assert_eq!(status, StatusCode::CREATED);
    id
}

pub(super) async fn add_bean(app: &Router, token: &str) -> Uuid {
    let id = Uuid::now_v7();
    let (status, _) = put(app, "beans", Some(token), json!({"id": id, "name": "A"})).await;
    assert_eq!(status, StatusCode::CREATED);
    id
}

/// A brew with only the required fields.
pub(super) fn brew(bean: Uuid, grinder: Uuid) -> Value {
    json!({
        "id": Uuid::now_v7(),
        "brewed_at": "2026-12-22T08:00:00Z",
        "bean_id": bean,
        "user_grinder_id": grinder,
        "method_id": ESPRESSO,
        "grind": {"main": 14.0},
        "dose_g": 18.0,
    })
}

/// `value` with the fields of `changes` set.
pub(super) fn with(mut value: Value, changes: Value) -> Value {
    let Value::Object(changes) = changes else {
        panic!("changes must be an object");
    };
    value.as_object_mut().unwrap().extend(changes);
    value
}

pub(super) async fn list(app: &Router, uri: &str, token: &str) -> Vec<Value> {
    let (status, body) = call(app, "GET", uri, Some(token), None).await;
    assert_eq!(status, StatusCode::OK, "{uri}");
    body.as_array().unwrap().clone()
}

pub(super) fn ids(rows: &[Value]) -> Vec<&str> {
    rows.iter().map(|row| row["id"].as_str().unwrap()).collect()
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn built_in_methods_and_grinders_are_public(pool: Pool) {
    let app = router(state(pool));
    let (status, methods) = call(&app, "GET", "/api/v1/methods", None, None).await;
    assert_eq!(status, StatusCode::OK);
    let methods: Vec<(&str, &str)> = methods
        .as_array()
        .unwrap()
        .iter()
        .map(|method| {
            (
                method["name"].as_str().unwrap(),
                method["category"].as_str().unwrap(),
            )
        })
        .collect();
    assert_eq!(
        methods,
        [
            ("AeroPress", "immersion"),
            ("Espresso", "espresso"),
            ("French press", "immersion"),
            ("Pour-over", "filter"),
        ]
    );

    let (status, grinders) = call(&app, "GET", "/api/v1/grinders", None, None).await;
    assert_eq!(status, StatusCode::OK);
    let grinders = grinders.as_array().unwrap();
    let brands: Vec<&str> = grinders
        .iter()
        .map(|grinder| grinder["brand"].as_str().unwrap())
        .collect();
    assert_eq!(brands, ["1Zpresso", "Comandante", "Eureka", "Sage"]);
    assert_eq!(
        grinders[3],
        json!({
            "id": SMART_GRINDER_PRO,
            "brand": "Sage",
            "name": "the Smart Grinder Pro",
            "aliases": ["Breville the Smart Grinder Pro"],
            "burr_tag": "conical",
            "setting_type": "single",
            "finer_is": "lower",
            "main": {"min": 1.0, "max": 60.0, "step": 1.0},
        })
    );
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn own_grinders_are_added_and_edited(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let id = Uuid::now_v7();
    let grinder = json!({"id": id, "grinder_id": SMART_GRINDER_PRO, "nickname": "Kitchen"});

    let (status, _) = put(&app, "me/grinders", None, grinder.clone()).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = call(&app, "GET", "/api/v1/me/grinders", None, None).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let unknown = with(grinder.clone(), json!({"grinder_id": Uuid::now_v7()}));
    let (status, _) = put(&app, "me/grinders", Some(&a), unknown.clone()).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);

    let (status, created) = put(&app, "me/grinders", Some(&a), grinder.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(created["nickname"], "Kitchen");
    assert_eq!(list(&app, "/api/v1/me/grinders", &a).await, [created]);
    assert_eq!(ids(&list(&app, "/api/v1/me/grinders", &b).await), [""; 0]);
    assert_eq!(
        ids(&list(&app, "/api/v1/me/grinders", &boss).await),
        [""; 0]
    );

    let calibrated = with(
        grinder.clone(),
        json!({"calibrated_at": "2026-12-01T10:00:00Z", "notes": "upper burr at 5"}),
    );
    for _ in 0..2 {
        let (status, edited) = put(&app, "me/grinders", Some(&a), calibrated.clone()).await;
        assert_eq!(status, StatusCode::OK);
        assert_eq!(edited["calibrated_at"], "2026-12-01T10:00:00Z");
        assert_eq!(edited["notes"], "upper burr at 5");
    }
    for token in [&b, &boss] {
        let (status, _) = put(&app, "me/grinders", Some(token), grinder.clone()).await;
        assert_eq!(status, StatusCode::NOT_FOUND);
    }
    let (status, _) = put(&app, "me/grinders", Some(&a), unknown).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    let stored = list(&app, "/api/v1/me/grinders", &a).await;
    assert_eq!(stored.len(), 1);
    assert_eq!(stored[0]["notes"], "upper burr at 5");
    assert_eq!(stored[0]["grinder_id"], SMART_GRINDER_PRO);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_brew_is_logged_and_replaced(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let (bean, grinder) = (add_bean(&app, &a).await, add_grinder(&app, &a).await);

    let minimal = brew(bean, grinder);
    let (status, created) = put(&app, "brews", Some(&a), minimal.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    let mut echoed = created.clone();
    for key in ["created_at", "updated_at"] {
        echoed.as_object_mut().unwrap().remove(key).unwrap();
    }
    assert_eq!(echoed, minimal);

    let results = json!({
        "yield_g": 36.5,
        "water_g": 40.0,
        "water_temp_c": 93.0,
        "time_s": 28.0,
        "rating": "sour",
        "score": 3,
        "taste_tags": ["lemon"],
        "notes": "fast",
    });
    let full = with(minimal.clone(), results.clone());
    let (status, replaced) = put(&app, "brews", Some(&a), full).await;
    assert_eq!(status, StatusCode::OK);
    for (key, value) in results.as_object().unwrap() {
        assert_eq!(&replaced[key], value, "{key}");
    }
    let another_yield = with(minimal, json!({"yield_g": 40.0}));
    let (status, _) = put(&app, "brews", Some(&a), another_yield.clone()).await;
    assert_eq!(status, StatusCode::OK);

    let stored = list(&app, "/api/v1/brews", &a).await;
    assert_eq!(stored.len(), 1);
    assert_eq!(stored[0]["yield_g"], 40.0);
    assert_eq!(stored[0].get("rating"), None, "a field left out is cleared");

    for token in [&b, &boss] {
        let own_grinder = json!({"user_grinder_id": add_grinder(&app, token).await});
        let stolen = with(another_yield.clone(), own_grinder);
        let (status, _) = put(&app, "brews", Some(token), stolen).await;
        assert_eq!(status, StatusCode::NOT_FOUND);
    }
    assert_eq!(list(&app, "/api/v1/brews", &a).await, stored);

    sqlx::query("update brew set deleted_at = now()")
        .execute(&pool)
        .await
        .unwrap();
    let (status, _) = put(&app, "brews", Some(&a), another_yield).await;
    assert_eq!(
        status,
        StatusCode::NOT_FOUND,
        "a deleted brew stays deleted"
    );
    assert_eq!(ids(&list(&app, "/api/v1/brews", &a).await), [""; 0]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn invalid_brews_are_rejected(pool: Pool) {
    let (app, [a, b, _]) = setup(&pool).await;
    let (bean, grinder) = (add_bean(&app, &a).await, add_grinder(&app, &a).await);
    let valid = brew(bean, grinder);

    let (status, _) = put(&app, "brews", None, valid.clone()).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = call(&app, "GET", "/api/v1/brews", None, None).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);

    for changes in [
        json!({"dose_g": null}),
        json!({"dose_g": 0.0}),
        json!({"dose_g": -18.0}),
        json!({"yield_g": 0.0}),
        json!({"water_g": 0.0}),
        json!({"time_s": -1.0}),
        json!({"water_temp_c": 101.0}),
        json!({"rating": "salty"}),
        json!({"score": 0}),
        json!({"score": 6}),
        json!({"bean_id": Uuid::now_v7()}),
        json!({"method_id": Uuid::now_v7()}),
        json!({"grind": {"main": 61.0}}),
        json!({"grind": {"main": 14.0, "fine": 1.0}}),
    ] {
        let (status, _) = put(
            &app,
            "brews",
            Some(&a),
            with(valid.clone(), changes.clone()),
        )
        .await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY, "{changes}");
    }

    let someone_elses = json!({"user_grinder_id": add_grinder(&app, &b).await});
    let (status, foreign) = put(&app, "brews", Some(&a), with(valid.clone(), someone_elses)).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    let missing = json!({"user_grinder_id": Uuid::now_v7()});
    let (status, unknown) = put(&app, "brews", Some(&a), with(valid, missing)).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    assert_eq!(foreign, unknown, "ids of other users cannot be probed");

    assert_eq!(ids(&list(&app, "/api/v1/brews", &a).await), [""; 0]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_two_dial_grinder_needs_both_settings(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let model = Uuid::now_v7();
    sqlx::query(
        "insert into grinder (id, brand, name, setting_type, finer_is, min_main, max_main, \
         step_main, min_fine, max_fine, step_fine) \
         values ($1, 'Two', 'Dials', 'coarse_fine', 'lower', 1, 10, 1, 0, 9, 1)",
    )
    .bind(model)
    .execute(&pool)
    .await
    .unwrap();
    let grinder = Uuid::now_v7();
    let unit = json!({"id": grinder, "grinder_id": model});
    put(&app, "me/grinders", Some(&a), unit).await;
    let brew = brew(add_bean(&app, &a).await, grinder);

    let only_main = with(brew.clone(), json!({"grind": {"main": 4.0}}));
    let (status, _) = put(&app, "brews", Some(&a), only_main).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    let both = json!({"main": 4.0, "fine": 7.0});
    let (status, created) = put(&app, "brews", Some(&a), with(brew, json!({"grind": both}))).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(created["grind"], both);

    let (_, grinders) = call(&app, "GET", "/api/v1/grinders", None, None).await;
    let two = grinders.as_array().unwrap().last().unwrap();
    assert_eq!(two["fine"], json!({"min": 0.0, "max": 9.0, "step": 1.0}));
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn brews_are_filtered_newest_first_and_personal(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let (bean, other_bean) = (add_bean(&app, &a).await, add_bean(&app, &a).await);
    let (grinder, other_grinder) = (add_grinder(&app, &a).await, add_grinder(&app, &a).await);
    let mut logged = Vec::new();
    // Logged out of order, to tell the order of brewing from the order of saving.
    for (day, bean, grinder, method) in [
        (2, bean, grinder, ESPRESSO),
        (4, bean, other_grinder, ESPRESSO),
        (1, other_bean, grinder, ESPRESSO),
        (3, bean, grinder, POUR_OVER),
    ] {
        let time = format!("2026-12-0{day}T08:00:00Z");
        let brew = with(
            brew(bean, grinder),
            json!({"brewed_at": time, "method_id": method}),
        );
        logged.push((day, brew["id"].as_str().unwrap().to_owned()));
        let (status, _) = put(&app, "brews", Some(&a), brew).await;
        assert_eq!(status, StatusCode::CREATED);
    }
    let of_days = |days: &[i32]| -> Vec<&str> {
        days.iter()
            .map(|day| {
                let found = logged.iter().find(|(logged_day, _)| logged_day == day);
                found.unwrap().1.as_str()
            })
            .collect()
    };

    for (query, days) in [
        (String::new(), &[4, 3, 2, 1][..]),
        (format!("bean_id={bean}"), &[4, 3, 2]),
        (format!("user_grinder_id={grinder}"), &[3, 2, 1]),
        (format!("method_id={ESPRESSO}"), &[4, 2, 1]),
        (
            format!("bean_id={bean}&user_grinder_id={grinder}&method_id={ESPRESSO}"),
            &[2],
        ),
        ("from=2026-12-02T08:00:00Z".to_owned(), &[4, 3, 2]),
        ("to=2026-12-03T08:00:00Z".to_owned(), &[2, 1]),
        (
            "from=2026-12-02T08:00:00Z&to=2026-12-04T08:00:00Z".to_owned(),
            &[3, 2],
        ),
        (format!("bean_id={}", Uuid::now_v7()), &[]),
    ] {
        let found = list(&app, &format!("/api/v1/brews?{query}"), &a).await;
        assert_eq!(ids(&found), of_days(days), "{query}");
    }

    let own = brew(bean, add_grinder(&app, &boss).await);
    put(&app, "brews", Some(&boss), own.clone()).await;
    let own_id = own["id"].as_str().unwrap();
    assert_eq!(ids(&list(&app, "/api/v1/brews", &boss).await), [own_id]);
    assert_eq!(ids(&list(&app, "/api/v1/brews", &b).await), [""; 0]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_brew_is_deleted_by_its_owner_only(pool: Pool) {
    let (app, [a, b, _]) = setup(&pool).await;
    let brewed = brew(add_bean(&app, &a).await, add_grinder(&app, &a).await);
    put(&app, "brews", Some(&a), brewed.clone()).await;
    let uri = format!("/api/v1/brews/{}", brewed["id"].as_str().unwrap());

    for (token, expected) in [
        (None, StatusCode::UNAUTHORIZED),
        (Some(&b), StatusCode::NOT_FOUND),
        (Some(&a), StatusCode::NO_CONTENT),
        (Some(&a), StatusCode::NOT_FOUND),
    ] {
        let token = token.map(String::as_str);
        let (status, _) = call(&app, "DELETE", &uri, token, None).await;
        assert_eq!(status, expected);
    }

    assert_eq!(list(&app, "/api/v1/brews", &a).await, [Value::Null; 0]);
    let (status, _) = put(&app, "brews", Some(&a), brewed).await;
    assert_eq!(status, StatusCode::NOT_FOUND);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_corrected_brew_keeps_a_recipe_that_is_gone(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let recipe = Uuid::now_v7();
    let fields = json!({
        "id": recipe, "name": "Mine", "method_id": ESPRESSO, "dose_g": 18.0, "target_g": 36.0,
    });
    let (status, _) = put(&app, "me/recipes", Some(&a), fields).await;
    assert_eq!(status, StatusCode::CREATED);
    let plain = brew(add_bean(&app, &a).await, add_grinder(&app, &a).await);
    let followed = with(plain.clone(), json!({"recipe_id": recipe}));
    put(&app, "brews", Some(&a), followed.clone()).await;
    let uri = format!("/api/v1/me/recipes/{recipe}");
    call(&app, "DELETE", &uri, Some(&a), None).await;

    let corrected = with(followed.clone(), json!({"score": 4}));
    let (status, body) = put(&app, "brews", Some(&a), corrected).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(body["recipe_id"], recipe.to_string());

    let another = with(followed, json!({"id": Uuid::now_v7()}));
    let (status, _) = put(&app, "brews", Some(&a), another).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_corrected_brew_keeps_gear_that_is_gone(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let (bean, grinder) = (add_bean(&app, &a).await, add_grinder(&app, &a).await);
    let [bag, brewer, method] = [(); 3].map(|()| Uuid::now_v7());
    let (_, models) = call(&app, "GET", "/api/v1/brewers", None, None).await;
    for (resource, row) in [
        ("bags", json!({"id": bag, "bean_id": bean})),
        (
            "me/brewers",
            json!({"id": brewer, "brewer_id": models[0]["id"]}),
        ),
        (
            "me/methods",
            json!({"id": method, "name": "Moka", "category": "other"}),
        ),
    ] {
        let (status, _) = put(&app, resource, Some(&a), row).await;
        assert_eq!(status, StatusCode::CREATED, "{resource}");
    }
    let references = json!({"bag_id": bag, "user_brewer_id": brewer, "method_id": method});
    let logged = with(brew(bean, grinder), references);
    let (status, _) = put(&app, "brews", Some(&a), logged.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    let gear = [
        ("me/grinders", "user_grinder_id", grinder),
        ("bags", "bag_id", bag),
        ("me/brewers", "user_brewer_id", brewer),
        ("me/methods", "method_id", method),
    ];
    for (resource, _, id) in gear {
        let uri = format!("/api/v1/{resource}/{id}");
        let (status, _) = call(&app, "DELETE", &uri, Some(&a), None).await;
        assert_eq!(status, StatusCode::NO_CONTENT, "{resource}");
    }

    let corrected = with(logged.clone(), json!({"score": 4}));
    let (status, body) = put(&app, "brews", Some(&a), corrected).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(body["score"], 4);
    for (_, field, id) in gear {
        assert_eq!(body[field], id.to_string());
    }

    // The setting still has to fit, and the bag still holds the same bean.
    let other_bean = add_bean(&app, &a).await;
    for change in [
        json!({"grind": {"main": 61.0}}),
        json!({"bean_id": other_bean}),
    ] {
        let (status, _) = put(&app, "brews", Some(&a), with(logged.clone(), change)).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    }
    // Another brew cannot use them, neither a new one nor a stored one that did not have them.
    let plain = brew(bean, add_grinder(&app, &a).await);
    let (status, _) = put(&app, "brews", Some(&a), plain.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    for (_, field, id) in gear {
        for target in [plain["id"].clone(), json!(Uuid::now_v7())] {
            let changed = with(plain.clone(), json!({"id": target, field: id}));
            let (status, _) = put(&app, "brews", Some(&a), changed).await;
            assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY, "{field}");
        }
    }
}
