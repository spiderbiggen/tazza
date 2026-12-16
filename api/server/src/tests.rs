use axum::{
    Router,
    body::Body,
    http::{Request, StatusCode, header},
};
use data::Pool;
use http_body_util::BodyExt;
use serde_json::{Value, json};
use tower::ServiceExt;
use uuid::Uuid;

use crate::AppState;
use crate::application::auth::create_user;
use crate::auth::password::Passwords;
use crate::http::router;

fn passwords() -> Passwords {
    Passwords::new(2).unwrap()
}

async fn call(
    app: &Router,
    method: &str,
    uri: &str,
    token: Option<&str>,
    body: Option<Value>,
) -> (StatusCode, Value) {
    let mut req = Request::builder().method(method).uri(uri);
    if let Some(t) = token {
        req = req.header(header::AUTHORIZATION, format!("Bearer {t}"));
    }
    let body = match body {
        Some(v) => {
            req = req.header(header::CONTENT_TYPE, "application/json");
            Body::from(v.to_string())
        }
        None => Body::empty(),
    };
    let res = app.clone().oneshot(req.body(body).unwrap()).await.unwrap();
    let status = res.status();
    let bytes = res.into_body().collect().await.unwrap().to_bytes();
    let json = serde_json::from_slice(&bytes).unwrap_or(Value::Null);
    (status, json)
}

async fn login(app: &Router, user: &str, pass: &str) -> (String, String) {
    let (status, body) = call(
        app,
        "POST",
        "/v1/auth/tokens",
        None,
        Some(json!({"username": user, "password": pass, "device_name": "test"})),
    )
    .await;
    assert_eq!(status, StatusCode::CREATED);
    (
        body["id"].as_str().unwrap().into(),
        body["token"].as_str().unwrap().into(),
    )
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn token_lifecycle(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(AppState::new(pool.clone()).unwrap());

    let (status, _) = call(
        &app,
        "POST",
        "/v1/auth/tokens",
        None,
        Some(json!({"username": "stefan", "password": "wrong", "device_name": "x"})),
    )
    .await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = call(
        &app,
        "POST",
        "/v1/auth/tokens",
        None,
        Some(json!({"username": "nobody", "password": "secret", "device_name": "x"})),
    )
    .await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);

    let (id, token) = login(&app, "Stefan", "secret").await;
    let stored: (Vec<u8>,) = sqlx::query_as("select token_hash from api_token where id = $1")
        .bind(Uuid::parse_str(&id).unwrap())
        .fetch_one(&pool)
        .await
        .unwrap();
    assert_ne!(stored.0, token.as_bytes(), "token must be stored hashed");

    // A second device, revoked with the first one's token: proves the token authenticates.
    let (other_id, other_token) = login(&app, "stefan", "secret").await;
    let (status, _) = call(
        &app,
        "DELETE",
        &format!("/v1/auth/tokens/{other_id}"),
        Some(&token),
        None,
    )
    .await;
    assert_eq!(status, StatusCode::NO_CONTENT);

    let (status, _) = call(
        &app,
        "DELETE",
        &format!("/v1/auth/tokens/{id}"),
        Some(&token),
        None,
    )
    .await;
    assert_eq!(status, StatusCode::NO_CONTENT);
    let (status, _) = call(
        &app,
        "DELETE",
        &format!("/v1/auth/tokens/{other_id}"),
        Some(&other_token),
        None,
    )
    .await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn tokens_belong_to_their_owner(pool: Pool) {
    create_user(&pool, &passwords(), "a", "pw", false)
        .await
        .unwrap();
    create_user(&pool, &passwords(), "b", "pw", false)
        .await
        .unwrap();
    let app = router(AppState::new(pool).unwrap());
    let (a_id, _) = login(&app, "a", "pw").await;
    let (_, b_token) = login(&app, "b", "pw").await;
    let (status, _) = call(
        &app,
        "DELETE",
        &format!("/v1/auth/tokens/{a_id}"),
        Some(&b_token),
        None,
    )
    .await;
    assert_eq!(status, StatusCode::NOT_FOUND);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn bootstrap_admin_only_when_empty(pool: Pool) {
    crate::application::auth::bootstrap_admin(&pool, &passwords(), "root", "pw")
        .await
        .unwrap();
    crate::application::auth::bootstrap_admin(&pool, &passwords(), "second", "pw")
        .await
        .unwrap();
    let (n, admins): (i64, i64) =
        sqlx::query_as("select count(*), count(*) filter (where role = 'admin') from app_user")
            .fetch_one(&pool)
            .await
            .unwrap();
    assert_eq!((n, admins), (1, 1));
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn health_is_public(pool: Pool) {
    let app = router(AppState::new(pool).unwrap());
    let (status, body) = call(&app, "GET", "/v1/health", None, None).await;
    assert_eq!(
        (status, body["status"].as_str()),
        (StatusCode::OK, Some("ok"))
    );
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn bearer_scheme_is_case_insensitive(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(AppState::new(pool).unwrap());
    let (_, token) = login(&app, "stefan", "secret").await;
    let (id, _) = login(&app, "stefan", "secret").await;
    let req = Request::builder()
        .method("DELETE")
        .uri(format!("/v1/auth/tokens/{id}"))
        .header(header::AUTHORIZATION, format!("bearer {token}"))
        .body(Body::empty())
        .unwrap();
    assert_eq!(
        app.oneshot(req).await.unwrap().status(),
        StatusCode::NO_CONTENT
    );
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn oversized_login_body_is_rejected(pool: Pool) {
    let app = router(AppState::new(pool).unwrap());
    let big = "x".repeat(100 * 1024);
    let (status, _) = call(
        &app,
        "POST",
        "/v1/auth/tokens",
        None,
        Some(json!({"username": "a", "password": big, "device_name": "d"})),
    )
    .await;
    assert_eq!(status, StatusCode::PAYLOAD_TOO_LARGE);
}
