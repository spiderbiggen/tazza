//! Recipes and own methods, and the brews that refer to them.

use super::brews::{
    ESPRESSO, POUR_OVER, SMART_GRINDER_PRO, add_bean, add_grinder, brew, ids, list, setup, with,
};
use super::gear::{BAMBINO_PLUS, V60, delete};
use super::*;

const BUILT_IN_POUR_OVER: &str = "019b4300-0000-7000-8000-000000000303";
const COMANDANTE: &str = "019b4300-0000-7000-8000-000000000102";

fn method(name: &str) -> Value {
    json!({"id": Uuid::now_v7(), "name": name, "category": "other"})
}

/// A recipe with only the required fields.
fn recipe(method: &str) -> Value {
    json!({
        "id": Uuid::now_v7(),
        "name": "Mine",
        "method_id": method,
        "dose_g": 16.0,
        "target_g": 256.0,
    })
}

fn id(row: &Value) -> Uuid {
    row["id"].as_str().unwrap().parse().unwrap()
}

/// `row` without the timestamps.
fn untimed(mut row: Value) -> Value {
    for key in ["created_at", "updated_at"] {
        row.as_object_mut().unwrap().remove(key).unwrap();
    }
    row
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn every_built_in_method_has_a_public_recipe(pool: Pool) {
    let app = router(state(pool));
    let (_, methods) = call(&app, "GET", "/api/v1/methods", None, None).await;
    let (_, grinders) = call(&app, "GET", "/api/v1/grinders", None, None).await;
    let grinders = grinders.as_array().unwrap();
    for method in methods.as_array().unwrap() {
        let uri = format!(
            "/api/v1/recipes?method_id={}",
            method["id"].as_str().unwrap()
        );
        let (status, recipes) = call(&app, "GET", &uri, None, None).await;
        assert_eq!(status, StatusCode::OK);
        let recipes = recipes.as_array().unwrap();
        assert!(!recipes.is_empty(), "{}", method["name"]);
        for recipe in recipes {
            assert_eq!(recipe["method_id"], method["id"]);
            assert_eq!(recipe["is_builtin"], true);
            for range in recipe["grind_ranges"].as_array().unwrap() {
                let grinder = grinders.iter().find(|row| row["id"] == range["grinder_id"]);
                let dial = &grinder.unwrap()["main"];
                assert!(range["min"].as_f64() >= dial["min"].as_f64());
                assert!(range["max"].as_f64() <= dial["max"].as_f64());
            }
        }
    }

    let uri = format!("/api/v1/recipes/{BUILT_IN_POUR_OVER}");
    let (status, pour_over) = call(&app, "GET", &uri, None, None).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(pour_over["rest"], json!({"from_day": 7, "to_day": 28}));
    assert_eq!(
        pour_over["steps"][0],
        json!({"type": "bloom", "at_s": 0.0, "to_g": 45.0, "note": "Wet all grounds, swirl"})
    );
    let comandante = json!({"grinder_id": COMANDANTE, "min": 22.0, "max": 28.0});
    assert!(
        pour_over["grind_ranges"]
            .as_array()
            .unwrap()
            .contains(&comandante)
    );

    let (_, recipes) = call(&app, "GET", "/api/v1/recipes", None, None).await;
    let mut recipes = recipes.as_array().unwrap().iter();
    let bambino = recipes
        .find(|row| row["brewer_id"] == BAMBINO_PLUS)
        .unwrap();
    assert_eq!(bambino.get("water_temp_c"), None);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_recipe_is_added_replaced_and_deleted(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let minimal = recipe(POUR_OVER);
    let defaults = json!({"is_builtin": false, "is_public": false});
    let (status, created) = put(&app, "me/recipes", Some(&a), minimal.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(untimed(created), with(minimal.clone(), defaults.clone()));

    let full = with(
        minimal.clone(),
        json!({
            "bean_id": add_bean(&app, &a).await,
            "brewer_id": V60,
            "water_temp_c": 94.0,
            "temp_note": "just off the boil",
            "time_s": 165.0,
            "rest": {"from_day": 7, "to_day": 28},
            "steps": [
                {"type": "bloom", "at_s": 0.0, "to_g": 40.0},
                {"type": "wait", "at_s": 40.0, "note": "patience"},
                {"type": "pour", "at_s": 40.0},
            ],
            "grind_ranges": [
                {"grinder_id": SMART_GRINDER_PRO, "min": 31.0, "max": 40.0},
                {"grinder_id": COMANDANTE, "min": 24.0, "max": 24.0},
            ],
            "notes": "for guests",
        }),
    );
    let (status, replaced) = put(&app, "me/recipes", Some(&a), full.clone()).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(untimed(replaced.clone()), with(full, defaults.clone()));
    let of_method = |method| format!("/api/v1/me/recipes?method_id={method}");
    assert_eq!(list(&app, &of_method(POUR_OVER), &a).await, [replaced]);
    assert_eq!(ids(&list(&app, &of_method(ESPRESSO), &a).await), [""; 0]);

    let (_, cleared) = put(&app, "me/recipes", Some(&a), minimal.clone()).await;
    assert_eq!(untimed(cleared), with(minimal.clone(), defaults));

    let status = delete(&app, Some(&a), "me/recipes", id(&minimal)).await;
    assert_eq!(status, StatusCode::NO_CONTENT);
    assert_eq!(ids(&list(&app, "/api/v1/me/recipes", &a).await), [""; 0]);
    let status = delete(&app, Some(&a), "me/recipes", id(&minimal)).await;
    assert_eq!(status, StatusCode::NOT_FOUND);
    let (status, _) = put(&app, "me/recipes", Some(&a), minimal).await;
    assert_eq!(status, StatusCode::NOT_FOUND, "it stays deleted");
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn invalid_recipes_are_rejected(pool: Pool) {
    let (app, [a, b, _]) = setup(&pool).await;
    let foreign = method("Moka pot");
    put(&app, "me/methods", Some(&b), foreign.clone()).await;
    let range =
        |min: f64, max: f64| json!({"grinder_id": SMART_GRINDER_PRO, "min": min, "max": max});
    for changes in [
        json!({"name": " "}),
        json!({"dose_g": 0.0}),
        json!({"target_g": 0.0}),
        json!({"time_s": 0.0}),
        json!({"water_temp_c": 101.0}),
        json!({"rest": {"from_day": 28, "to_day": 7}}),
        json!({"rest": {"from_day": -1, "to_day": 7}}),
        json!({"rest": {"from_day": 7}}),
        json!({"steps": [{"type": "bloom", "at_s": -1.0}]}),
        json!({"steps": [{"type": "pour", "at_s": 40.0}, {"type": "bloom", "at_s": 0.0}]}),
        json!({"steps": [{"type": "pour", "at_s": 0.0, "to_g": 0.0}]}),
        json!({"steps": [{"type": "shake", "at_s": 0.0}]}),
        json!({"grind_ranges": [range(31.0, 61.0)]}),
        json!({"grind_ranges": [range(0.0, 31.0)]}),
        json!({"grind_ranges": [range(31.0, 30.0)]}),
        json!({"grind_ranges": [range(31.0, 40.0), range(32.0, 41.0)]}),
        json!({"grind_ranges": [{"grinder_id": Uuid::now_v7(), "min": 1.0, "max": 2.0}]}),
        json!({"brewer_id": Uuid::now_v7()}),
        json!({"brewer_id": BAMBINO_PLUS, "water_temp_c": 93.0}),
        json!({"bean_id": Uuid::now_v7()}),
        json!({"method_id": Uuid::now_v7()}),
        json!({"method_id": foreign["id"]}),
    ] {
        let changed = with(recipe(POUR_OVER), changes.clone());
        let (status, _) = put(&app, "me/recipes", Some(&a), changed).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY, "{changes}");
    }
    assert_eq!(ids(&list(&app, "/api/v1/me/recipes", &a).await), [""; 0]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_recipe_is_private_until_it_is_shared(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let mine = recipe(POUR_OVER);
    let uri = format!("/api/v1/recipes/{}", id(&mine));
    put(&app, "me/recipes", Some(&a), mine.clone()).await;
    let (status, _) = call(&app, "GET", &uri, None, None).await;
    assert_eq!(status, StatusCode::NOT_FOUND);
    let (_, public) = call(&app, "GET", "/api/v1/recipes", None, None).await;
    assert!(!ids(public.as_array().unwrap()).contains(&mine["id"].as_str().unwrap()));

    let shared = with(mine.clone(), json!({"is_public": true}));
    put(&app, "me/recipes", Some(&a), shared.clone()).await;
    let (status, read) = call(&app, "GET", &uri, None, None).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(read["is_builtin"], false);

    let built_in = with(shared.clone(), json!({"id": BUILT_IN_POUR_OVER}));
    for (token, row) in [(&b, &shared), (&boss, &shared), (&boss, &built_in)] {
        let (status, _) = put(&app, "me/recipes", Some(token), row.clone()).await;
        assert_eq!(status, StatusCode::NOT_FOUND);
        let status = delete(&app, Some(token), "me/recipes", id(row)).await;
        assert_eq!(status, StatusCode::NOT_FOUND);
    }
    let (status, _) = put(&app, "me/recipes", None, shared.clone()).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = call(&app, "GET", "/api/v1/me/recipes", None, None).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let status = delete(&app, None, "me/recipes", id(&mine)).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    assert_eq!(call(&app, "GET", &uri, None, None).await.1, read);

    let own_method = method("Moka pot");
    put(&app, "me/methods", Some(&a), own_method.clone()).await;
    let hidden = with(shared, json!({"method_id": own_method["id"]}));
    let (status, _) = put(&app, "me/recipes", Some(&a), hidden).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn own_methods_are_personal(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let moka = method("Moka");
    let (status, created) = put(&app, "me/methods", Some(&a), moka.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(created, moka);
    let renamed = with(moka.clone(), json!({"name": "Moka pot"}));
    let (status, _) = put(&app, "me/methods", Some(&a), renamed.clone()).await;
    assert_eq!(status, StatusCode::OK);
    let blank = with(moka.clone(), json!({"name": ""}));
    let (status, _) = put(&app, "me/methods", Some(&a), blank).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);

    let built_in = with(moka.clone(), json!({"id": ESPRESSO}));
    for (token, row) in [(&b, &moka), (&boss, &moka), (&boss, &built_in)] {
        let (status, _) = put(&app, "me/methods", Some(token), row.clone()).await;
        assert_eq!(status, StatusCode::NOT_FOUND);
        let status = delete(&app, Some(token), "me/methods", id(row)).await;
        assert_eq!(status, StatusCode::NOT_FOUND);
    }
    let (status, _) = put(&app, "me/methods", None, moka.clone()).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = call(&app, "GET", "/api/v1/me/methods", None, None).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    assert_eq!(list(&app, "/api/v1/me/methods", &a).await, [renamed]);
    assert_eq!(ids(&list(&app, "/api/v1/me/methods", &b).await), [""; 0]);
    let (_, public) = call(&app, "GET", "/api/v1/methods", None, None).await;
    assert_eq!(public.as_array().unwrap().len(), 4);

    let mine = recipe(moka["id"].as_str().unwrap());
    let (status, _) = put(&app, "me/recipes", Some(&a), mine.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    let status = delete(&app, Some(&a), "me/methods", id(&moka)).await;
    assert_eq!(status, StatusCode::NO_CONTENT);
    assert_eq!(ids(&list(&app, "/api/v1/me/methods", &a).await), [""; 0]);
    assert_eq!(list(&app, "/api/v1/me/recipes", &a).await.len(), 1);
    let (status, _) = put(&app, "me/recipes", Some(&a), mine).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_brew_refers_to_a_recipe_and_method_the_user_can_see(pool: Pool) {
    let (app, [a, b, _]) = setup(&pool).await;
    let brew = brew(add_bean(&app, &a).await, add_grinder(&app, &a).await);
    let (mine, private) = (recipe(ESPRESSO), recipe(ESPRESSO));
    let shared = with(recipe(ESPRESSO), json!({"is_public": true}));
    let (moka, foreign) = (method("Moka"), method("Moka"));
    put(&app, "me/recipes", Some(&a), mine.clone()).await;
    put(&app, "me/recipes", Some(&b), private.clone()).await;
    put(&app, "me/recipes", Some(&b), shared.clone()).await;
    put(&app, "me/methods", Some(&a), moka.clone()).await;
    put(&app, "me/methods", Some(&b), foreign.clone()).await;

    for changes in [
        json!({"recipe_id": BUILT_IN_POUR_OVER}),
        json!({"recipe_id": shared["id"]}),
        json!({"method_id": moka["id"]}),
        json!({"recipe_id": mine["id"]}),
    ] {
        let (status, stored) =
            put(&app, "brews", Some(&a), with(brew.clone(), changes.clone())).await;
        assert!(status.is_success(), "{changes}");
        let (key, value) = changes.as_object().unwrap().iter().next().unwrap();
        assert_eq!(&stored[key], value);
    }
    let status = delete(&app, Some(&a), "me/recipes", id(&mine)).await;
    assert_eq!(status, StatusCode::NO_CONTENT);
    let logged = list(&app, "/api/v1/brews", &a).await;
    assert_eq!(
        logged[0]["recipe_id"], mine["id"],
        "the log does not change"
    );

    let mut errors = Vec::new();
    for changes in [
        json!({"recipe_id": private["id"]}),
        json!({"recipe_id": mine["id"]}),
        json!({"recipe_id": Uuid::now_v7()}),
        json!({"method_id": foreign["id"]}),
        json!({"method_id": Uuid::now_v7()}),
    ] {
        // A stored brew may keep a recipe that is gone, a new one may not start with it.
        let new = with(brew.clone(), json!({"id": Uuid::now_v7()}));
        let (status, error) = put(&app, "brews", Some(&a), with(new, changes.clone())).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY, "{changes}");
        errors.push(error);
    }
    assert_eq!(errors[0], errors[2], "ids of other users cannot be probed");
    assert_eq!(errors[3], errors[4]);
    assert_eq!(list(&app, "/api/v1/brews", &a).await, logged);
}
