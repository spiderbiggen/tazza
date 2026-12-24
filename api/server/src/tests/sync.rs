//! Edits that arrive late, and what changed since a device last asked.

use super::brews::{ESPRESSO, SMART_GRINDER_PRO, add_bean, add_grinder, brew, ids, list, setup};
use super::gear::{BAMBINO_PLUS, delete};
use super::*;
use jiff::{SignedDuration, Timestamp};

const NINE: &str = "2026-12-20T09:00:00Z";
const TEN: &str = "2026-12-20T10:00:00Z";
const ELEVEN: &str = "2026-12-20T11:00:00Z";
const LONG_AGO: &str = "2020-01-01T00:00:00Z";

/// The ids in the part `name` of a sync response.
fn part<'a>(changes: &'a Value, name: &str) -> Vec<&'a str> {
    ids(changes[name].as_array().unwrap())
}

async fn sync(app: &Router, token: &str, since: Option<&str>) -> Value {
    let query = since.map_or_else(String::new, |since| format!("?since={since}"));
    let (status, changes) = call(
        app,
        "GET",
        &format!("/api/v1/sync{query}"),
        Some(token),
        None,
    )
    .await;
    assert_eq!(status, StatusCode::OK);
    changes
}

/// Adds one row of everything a user can have, and returns the path and body of each.
pub async fn add_all(app: &Router, token: &str) -> Vec<(String, Value)> {
    let bean = add_bean(app, token).await;
    let grinder = add_grinder(app, token).await;
    let mut log = brew(bean, grinder);
    let brew_id = log.as_object_mut().unwrap().remove("id").unwrap();
    let path = |resource: &str| format!("/api/v1/{resource}/{}", Uuid::now_v7());
    let range = json!({"min": 1.0, "max": 9.0, "step": 1.0});
    let rows = [
        (format!("/api/v1/beans/{bean}"), json!({"name": "A"})),
        (path("roasters"), json!({"name": "Kiln"})),
        (
            path("grinders"),
            json!({"brand": "B", "name": "G", "setting_type": "single", "finer_is": "lower", "main": range}),
        ),
        (
            path("brewers"),
            json!({"brand": "B", "name": "P", "category": "filter", "temp_control": "none"}),
        ),
        (path("bags"), json!({"bean_id": bean})),
        (format!("/api/v1/brews/{}", brew_id.as_str().unwrap()), log),
        (
            path("me/recipes"),
            json!({"name": "R", "method_id": ESPRESSO, "dose_g": 18.0, "target_g": 36.0}),
        ),
        (
            path("me/methods"),
            json!({"name": "M", "category": "other"}),
        ),
        (
            format!("/api/v1/me/grinders/{grinder}"),
            json!({"grinder_id": SMART_GRINDER_PRO}),
        ),
        (path("me/brewers"), json!({"brewer_id": BAMBINO_PLUS})),
    ];
    for (path, body) in &rows {
        let (status, answer) = call(app, "PUT", path, Some(token), Some(body.clone())).await;
        assert!(status.is_success(), "{path}: {status} {answer}");
    }
    rows.into()
}

/// A table with rows that devices sync has to be covered by the rules.
#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn every_table_with_an_owner_stamps_edits(pool: Pool) {
    let forgotten: Vec<String> = sqlx::query_scalar(
        "SELECT DISTINCT c.table_name::text
         FROM information_schema.columns c
                  JOIN information_schema.columns d USING (table_schema, table_name)
         WHERE c.table_schema = 'public'
           AND c.table_name <> 'api_token'
           AND c.column_name IN ('owner_id', 'created_by')
           AND d.column_name = 'deleted_at'
           AND NOT EXISTS (SELECT 1
                           FROM information_schema.triggers t
                           WHERE t.event_object_table = c.table_name
                             AND t.action_statement LIKE '%stamp_edit%')",
    )
    .fetch_all(&pool)
    .await
    .unwrap();
    assert_eq!(forgotten, Vec::<String>::new());
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn the_latest_edit_wins(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let path = format!("/api/v1/bags/{}", Uuid::now_v7());
    let put = async |time: &str, notes: &str| {
        let body = json!({"bean_id": bean, "notes": notes});
        let (status, _) = edit(&app, "PUT", &path, Some(&a), Some(time), Some(body)).await;
        let bag = list(&app, "/api/v1/bags", &a).await.remove(0);
        (status.as_u16(), bag["notes"].as_str().unwrap().to_owned())
    };

    assert_eq!(put(TEN, "ten").await, (201, "ten".to_owned()));
    assert_eq!(put(NINE, "nine").await, (409, "ten".to_owned()));
    assert_eq!(put(TEN, "ten").await, (200, "ten".to_owned()));
    assert_eq!(put(ELEVEN, "eleven").await, (200, "eleven".to_owned()));
    let bag = list(&app, "/api/v1/bags", &a).await.remove(0);
    assert_eq!(bag["updated_at"], ELEVEN);

    let status = async |time| {
        edit(&app, "DELETE", &path, Some(&a), Some(time), None)
            .await
            .0
    };
    assert_eq!(status(TEN).await, StatusCode::CONFLICT);
    assert_eq!(status("soon").await, StatusCode::UNPROCESSABLE_ENTITY);
    assert_eq!(status(ELEVEN).await, StatusCode::NO_CONTENT);
    assert_eq!(status(ELEVEN).await, StatusCode::NOT_FOUND);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_clock_that_is_ahead_does_not_block_later_edits(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let bean = add_bean(&app, &a).await;
    let path = format!("/api/v1/bags/{}", Uuid::now_v7());
    let body = Some(json!({"bean_id": bean}));

    let ahead = Some("2999-01-01T00:00:00Z");
    let (status, bag) = edit(&app, "PUT", &path, Some(&a), ahead, body.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    let stored: Timestamp = bag["updated_at"].as_str().unwrap().parse().unwrap();
    assert!(stored <= Timestamp::now() + SignedDuration::from_mins(1));
    let (status, _) = call(&app, "PUT", &path, Some(&a), body).await;
    assert_eq!(status, StatusCode::OK);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn every_write_refuses_an_earlier_edit(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    for (path, body) in add_all(&app, &a).await {
        let put = edit(&app, "PUT", &path, Some(&a), Some(LONG_AGO), Some(body)).await;
        assert_eq!(put.0, StatusCode::CONFLICT, "PUT {path}");
        let brew = path.contains("brews");
        if !brew {
            // The bean is in use, which is a conflict too.
            let delete = edit(&app, "DELETE", &path, Some(&a), Some(LONG_AGO), None).await;
            assert_eq!(delete.0, StatusCode::CONFLICT, "DELETE {path}");
        }
        if path.contains("me/grinders") {
            let path = format!("{path}/references");
            let rows =
                Some(json!([{"method_id": ESPRESSO, "grind": {"main": 14.0}, "set_at": NINE}]));
            let put = edit(&app, "PUT", &path, Some(&a), Some(LONG_AGO), rows).await;
            assert_eq!(put.0, StatusCode::CONFLICT, "PUT {path}");
            assert_eq!(list(&app, &path, &a).await, [] as [Value; 0]);
        }
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_refused_edit_keeps_the_tags_of_a_bean(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let path = format!("/api/v1/beans/{}", Uuid::now_v7());
    let tagged = |tag: &str| Some(json!({"name": "A", "flavor_tags": [tag]}));
    let (status, _) = edit(&app, "PUT", &path, Some(&a), Some(TEN), tagged("floral")).await;
    assert_eq!(status, StatusCode::CREATED);

    let (status, _) = edit(&app, "PUT", &path, Some(&a), Some(NINE), tagged("spicy")).await;

    assert_eq!(status, StatusCode::CONFLICT);
    let (_, bean) = call(&app, "GET", &path, None, None).await;
    assert_eq!(bean["flavor_tags"], json!(["floral"]));
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn every_list_can_leave_out_what_did_not_change(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let rows = add_all(&app, &a).await;
    for (path, _) in rows {
        let resource = path.rsplit_once('/').unwrap().0;
        let all = list(&app, &format!("{resource}?updated_since={LONG_AGO}"), &a).await;
        assert!(!all.is_empty(), "{resource}");
        let since = Timestamp::now() + SignedDuration::from_mins(1);
        let none = list(&app, &format!("{resource}?updated_since={since}"), &a).await;
        assert_eq!(none, [] as [Value; 0], "{resource}");
    }
    for resource in ["methods", "recipes"] {
        let since = Timestamp::now() + SignedDuration::from_mins(1);
        let uri = format!("/api/v1/{resource}?updated_since={since}");
        assert_eq!(list(&app, &uri, &a).await, [] as [Value; 0], "{resource}");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn the_first_sync_has_everything_of_the_user(pool: Pool) {
    let (app, [a, b, _]) = setup(&pool).await;
    let rows = add_all(&app, &a).await;
    let id = |resource: &str| {
        let prefix = format!("/api/v1/{resource}/");
        let mut found = rows
            .iter()
            .filter_map(|(path, _)| path.strip_prefix(&prefix));
        found.next().unwrap()
    };
    let references = format!("/api/v1/me/grinders/{}/references", id("me/grinders"));
    let reference = Some(json!([{"method_id": ESPRESSO, "grind": {"main": 14.0}, "set_at": NINE}]));
    call(&app, "PUT", &references, Some(&a), reference).await;

    let changes = sync(&app, &a, None).await;

    assert_eq!(part(&changes, "bags"), [id("bags")]);
    assert_eq!(part(&changes, "brews"), [id("brews")]);
    assert_eq!(part(&changes, "user_grinders"), [id("me/grinders")]);
    assert_eq!(part(&changes, "user_brewers"), [id("me/brewers")]);
    assert_eq!(part(&changes, "recipes"), [id("me/recipes")]);
    assert_eq!(part(&changes, "methods"), [id("me/methods")]);
    assert_ne!(part(&changes, "shared_recipes"), [] as [&str; 0]);
    assert!(part(&changes, "shared_methods").contains(&ESPRESSO));
    assert_eq!(
        changes["grind_references"][0]["references"][0]["grind"]["main"],
        14.0
    );
    // Only the shared rows that are used.
    assert_eq!(part(&changes, "beans"), [id("beans")]);
    assert_eq!(part(&changes, "grinders"), [SMART_GRINDER_PRO]);
    assert_eq!(part(&changes, "brewers"), [BAMBINO_PLUS]);
    assert_eq!(part(&changes, "roasters"), [] as [&str; 0]);
    assert_eq!(changes["deleted"], json!([]));

    let other = sync(&app, &b, None).await;
    for name in ["bags", "brews", "user_grinders", "beans", "grinders"] {
        assert_eq!(part(&other, name), [] as [&str; 0], "{name}");
    }
    assert_eq!(part(&other, "recipes"), [] as [&str; 0]);
    let (status, _) = call(&app, "GET", "/api/v1/sync", None, None).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_later_sync_has_only_what_changed(pool: Pool) {
    let (app, [a, b, _]) = setup(&pool).await;
    let roaster = Uuid::now_v7();
    put(
        &app,
        "roasters",
        Some(&b),
        json!({"id": roaster, "name": "Kiln"}),
    )
    .await;
    let bean = Uuid::now_v7();
    let fields = json!({"id": bean, "name": "A", "roaster_id": roaster});
    put(&app, "beans", Some(&b), fields).await;
    let gone = Uuid::now_v7();
    put(&app, "bags", Some(&a), json!({"id": gone, "bean_id": bean})).await;
    // As if all of that was long ago, and the device asked since.
    let mut transaction = pool.begin().await.unwrap();
    let without_triggers = sqlx::query("SET LOCAL session_replication_role = replica");
    without_triggers.execute(&mut *transaction).await.unwrap();
    for table in [
        "bag", "bean", "roaster", "recipe", "method", "grinder", "brewer",
    ] {
        let age = format!("UPDATE {table} SET changed_at = changed_at - INTERVAL '1 day'");
        let age = sqlx::query(sqlx::AssertSqlSafe(age));
        age.execute(&mut *transaction).await.unwrap();
    }
    transaction.commit().await.unwrap();
    let first = sync(&app, &a, None).await;
    let cursor = first["cursor"].as_str().unwrap();
    assert_eq!(part(&first, "bags"), [gone.to_string()]);

    let unchanged = sync(&app, &a, Some(cursor)).await;
    for name in [
        "bags",
        "beans",
        "roasters",
        "shared_recipes",
        "shared_methods",
        "deleted",
    ] {
        assert_eq!(unchanged[name], json!([]), "{name}");
    }

    // An edit that was made before the cursor and arrives after it.
    let bag = format!("/api/v1/bags/{}", Uuid::now_v7());
    let body = Some(json!({"bean_id": bean}));
    edit(&app, "PUT", &bag, Some(&a), Some(NINE), body).await;
    assert_eq!(
        delete(&app, Some(&a), "bags", gone).await,
        StatusCode::NO_CONTENT
    );
    let changes = sync(&app, &a, Some(cursor)).await;
    assert_eq!(part(&changes, "bags"), [bag.rsplit_once('/').unwrap().1]);
    assert_eq!(changes["bags"][0]["updated_at"], NINE);
    assert_eq!(part(&changes, "beans"), [bean.to_string()]);
    assert_eq!(part(&changes, "roasters"), [roaster.to_string()]);
    assert_eq!(changes["deleted"], json!([{"kind": "bag", "id": gone}]));

    let other = sync(&app, &b, Some(cursor)).await;
    assert_eq!(other["bags"], json!([]));
    assert_eq!(other["deleted"], json!([]));
}
