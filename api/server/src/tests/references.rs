//! The settings a user normally uses on a grinder.

use super::brews::{ESPRESSO, POUR_OVER, add_bean, add_grinder, list, setup, with};
use super::*;

/// A reference for espresso.
fn reference(main: f64) -> Value {
    json!({"method_id": ESPRESSO, "grind": {"main": main}, "set_at": "2026-12-01T08:00:00Z"})
}

async fn replace(app: &Router, token: Option<&str>, uri: &str, rows: Value) -> (StatusCode, Value) {
    call(app, "PUT", uri, token, Some(rows)).await
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn references_are_replaced_as_a_whole(pool: Pool) {
    let (app, [a, ..]) = setup(&pool).await;
    let uri = format!(
        "/api/v1/me/grinders/{}/references",
        add_grinder(&app, &a).await
    );
    assert_eq!(json!(list(&app, &uri, &a).await), json!([]));

    let mut offsets = [
        json!({"bean_id": add_bean(&app, &a).await, "amount": -2.0}),
        json!({"bean_id": add_bean(&app, &a).await, "amount": 1.5}),
    ];
    offsets.sort_by_key(|offset| offset["bean_id"].to_string());
    let espresso = with(reference(12.0), json!({"bean_offsets": offsets}));
    let pour_over = with(reference(35.0), json!({"method_id": POUR_OVER}));
    let both = json!([espresso, pour_over]);
    let (status, stored) = replace(&app, Some(&a), &uri, both.clone()).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(stored, both);
    assert_eq!(json!(list(&app, &uri, &a).await), both);

    replace(&app, Some(&a), &uri, json!([pour_over])).await;
    replace(&app, Some(&a), &uri, json!([reference(13.0)])).await;
    assert_eq!(
        list(&app, &uri, &a).await,
        [reference(13.0)],
        "the offsets went with the reference that was left out"
    );
    replace(&app, Some(&a), &uri, json!([])).await;
    assert_eq!(json!(list(&app, &uri, &a).await), json!([]));
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn invalid_references_change_nothing(pool: Pool) {
    let (app, [a, b, _]) = setup(&pool).await;
    let uri = format!(
        "/api/v1/me/grinders/{}/references",
        add_grinder(&app, &a).await
    );
    replace(&app, Some(&a), &uri, json!([reference(12.0)])).await;
    let foreign = json!({"id": Uuid::now_v7(), "name": "Moka", "category": "other"});
    put(&app, "me/methods", Some(&b), foreign.clone()).await;
    let offset = json!({"bean_id": add_bean(&app, &a).await, "amount": 1.0});

    for rows in [
        json!([reference(61.0)]),
        json!([reference(13.0), reference(14.0)]),
        json!([with(
            reference(13.0),
            json!({"grind": {"main": 13.0, "fine": 1.0}})
        )]),
        json!([with(reference(13.0), json!({"method_id": Uuid::now_v7()}))]),
        json!([with(reference(13.0), json!({"method_id": foreign["id"]}))]),
        json!([with(
            reference(13.0),
            json!({"bean_offsets": [offset, offset]})
        )]),
        json!([with(
            reference(13.0),
            json!({"bean_offsets": [{"bean_id": Uuid::now_v7(), "amount": 1.0}]})
        )]),
    ] {
        let (status, _) = replace(&app, Some(&a), &uri, rows.clone()).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY, "{rows}");
    }
    assert_eq!(list(&app, &uri, &a).await, [reference(12.0)]);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn references_belong_to_the_owner_of_the_grinder(pool: Pool) {
    let (app, [a, b, boss]) = setup(&pool).await;
    let grinder = add_grinder(&app, &a).await;
    let uri = format!("/api/v1/me/grinders/{grinder}/references");
    replace(&app, Some(&a), &uri, json!([reference(12.0)])).await;

    for (token, expected) in [
        (None, StatusCode::UNAUTHORIZED),
        (Some(b.as_str()), StatusCode::NOT_FOUND),
        (Some(boss.as_str()), StatusCode::NOT_FOUND),
    ] {
        assert_eq!(call(&app, "GET", &uri, token, None).await.0, expected);
        assert_eq!(replace(&app, token, &uri, json!([])).await.0, expected);
    }
    assert_eq!(list(&app, &uri, &a).await, [reference(12.0)]);

    let path = format!("/api/v1/me/grinders/{grinder}");
    call(&app, "DELETE", &path, Some(&a), None).await;
    let (status, _) = call(&app, "GET", &uri, Some(&a), None).await;
    assert_eq!(status, StatusCode::NOT_FOUND);
}
