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

fn bean(name: &str) -> Value {
    json!({"id": Uuid::now_v7(), "name": name, "barcode": "123", "flavor_notes": ["berry"]})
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

    let roaster = json!({"id": Uuid::now_v7(), "name": "Roastery"});
    let (status, _) = call(
        &app,
        "POST",
        "/v1/roasters",
        Some(&token),
        Some(roaster.clone()),
    )
    .await;
    assert_eq!(status, StatusCode::CREATED);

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
        "POST",
        "/v1/roasters",
        Some(&token),
        Some(json!({"id": Uuid::now_v7(), "name": "Again"})),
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
async fn public_reads_and_authenticated_writes(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(AppState::new(pool).unwrap());
    let (_, token) = login(&app, "stefan", "secret").await;

    let b = bean("Yirgacheffe");
    let id = b["id"].as_str().unwrap().to_owned();
    let (status, _) = call(&app, "POST", "/v1/beans", None, Some(b.clone())).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = call(
        &app,
        "POST",
        "/v1/beans",
        Some("tzz_bogus"),
        Some(b.clone()),
    )
    .await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, created) = call(&app, "POST", "/v1/beans", Some(&token), Some(b.clone())).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(created["flavor_notes"], json!(["berry"]));
    let (status, _) = call(&app, "POST", "/v1/beans", Some(&token), Some(b)).await;
    assert_eq!(status, StatusCode::CONFLICT);

    let (status, got) = call(&app, "GET", &format!("/v1/beans/{id}"), None, None).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(got["name"], "Yirgacheffe");
    let (_, hits) = call(&app, "GET", "/v1/beans?barcode=123", None, None).await;
    assert_eq!(hits.as_array().unwrap().len(), 1);
    let (_, none) = call(&app, "GET", "/v1/beans?barcode=999", None, None).await;
    assert_eq!(none.as_array().unwrap().as_slice(), [] as [Value; 0]);
    let (status, _) = call(
        &app,
        "GET",
        &format!("/v1/beans/{}", Uuid::now_v7()),
        None,
        None,
    )
    .await;
    assert_eq!(status, StatusCode::NOT_FOUND);

    let (status, _) = call(
        &app,
        "POST",
        "/v1/beans",
        Some(&token),
        Some(json!({"id": Uuid::now_v7(), "name": "x", "roaster_id": Uuid::now_v7()})),
    )
    .await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn edit_rules(pool: Pool) {
    create_user(&pool, &passwords(), "owner", "pw", false)
        .await
        .unwrap();
    create_user(&pool, &passwords(), "other", "pw", false)
        .await
        .unwrap();
    create_user(&pool, &passwords(), "boss", "pw", true)
        .await
        .unwrap();
    let app = router(AppState::new(pool).unwrap());
    let (_, owner) = login(&app, "owner", "pw").await;
    let (_, other) = login(&app, "other", "pw").await;
    let (_, boss) = login(&app, "boss", "pw").await;

    let b = bean("Original");
    let uri = format!("/v1/beans/{}", b["id"].as_str().unwrap());
    call(&app, "POST", "/v1/beans", Some(&owner), Some(b)).await;
    let edit = json!({"name": "Edited"});

    let (status, _) = call(&app, "PUT", &uri, None, Some(edit.clone())).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = call(&app, "PUT", &uri, Some(&other), Some(edit.clone())).await;
    assert_eq!(status, StatusCode::FORBIDDEN);
    let (status, body) = call(&app, "PUT", &uri, Some(&boss), Some(edit.clone())).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(body["name"], "Edited");
    let (status, _) = call(
        &app,
        "PUT",
        &uri,
        Some(&owner),
        Some(json!({"name": "Mine"})),
    )
    .await;
    assert_eq!(status, StatusCode::OK);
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
async fn bean_filters(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(AppState::new(pool).unwrap());
    let (_, token) = login(&app, "stefan", "secret").await;
    for (name, roast, origin, process) in [
        ("A", "light", "Ethiopia", "washed"),
        ("B", "dark", "Brazil", "natural"),
        ("C", "light", "Brazil", "washed"),
    ] {
        let body = json!({"id": Uuid::now_v7(), "name": name, "roast_level": roast, "origin_country": origin, "process": process});
        call(&app, "POST", "/v1/beans", Some(&token), Some(body)).await;
    }
    let names = |v: Value| -> Vec<String> {
        v.as_array()
            .unwrap()
            .iter()
            .map(|b| b["name"].as_str().unwrap().to_owned())
            .collect()
    };
    let (_, v) = call(&app, "GET", "/v1/beans?roast_level=light", None, None).await;
    assert_eq!(names(v), ["A", "C"]);
    let (_, v) = call(
        &app,
        "GET",
        "/v1/beans?origin_country=Brazil&process=washed",
        None,
        None,
    )
    .await;
    assert_eq!(names(v), ["C"]);
    let (_, v) = call(&app, "GET", "/v1/beans", None, None).await;
    assert_eq!(names(v).len(), 3);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn flavor_tags(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(AppState::new(pool).unwrap());
    let (_, token) = login(&app, "stefan", "secret").await;

    let (status, tags) = call(&app, "GET", "/v1/flavor-tags", None, None).await;
    assert_eq!(status, StatusCode::OK);
    let ids: Vec<&str> = tags
        .as_array()
        .unwrap()
        .iter()
        .map(|t| t["id"].as_str().unwrap())
        .collect();
    assert_eq!(
        ids,
        [
            "fruity",
            "floral",
            "sweet",
            "nutty_cocoa",
            "spicy",
            "roasted"
        ]
    );

    let mk =
        |name: &str, tags: Value| json!({"id": Uuid::now_v7(), "name": name, "flavor_tags": tags});
    let (status, a) = call(
        &app,
        "POST",
        "/v1/beans",
        Some(&token),
        Some(mk("A", json!(["fruity", "floral", "fruity"]))),
    )
    .await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(a["flavor_tags"], json!(["floral", "fruity"]));
    call(
        &app,
        "POST",
        "/v1/beans",
        Some(&token),
        Some(mk("B", json!(["roasted"]))),
    )
    .await;
    call(
        &app,
        "POST",
        "/v1/beans",
        Some(&token),
        Some(mk("C", json!([]))),
    )
    .await;

    let (status, _) = call(
        &app,
        "POST",
        "/v1/beans",
        Some(&token),
        Some(mk("D", json!(["bogus"]))),
    )
    .await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    let (_, v) = call(&app, "GET", "/v1/beans?name=D", None, None).await;
    assert_eq!(
        v.as_array().unwrap().len(),
        3,
        "failed create leaves nothing behind"
    );

    let (_, v) = call(
        &app,
        "GET",
        "/v1/beans?flavor_tags=fruity,roasted",
        None,
        None,
    )
    .await;
    assert_eq!(v.as_array().unwrap().len(), 2);
    let (_, v) = call(&app, "GET", "/v1/beans?flavor_tags=spicy", None, None).await;
    assert_eq!(v.as_array().unwrap().as_slice(), [] as [Value; 0]);
    let (_, v) = call(&app, "GET", "/v1/beans?flavor_tags=", None, None).await;
    assert_eq!(
        v.as_array().unwrap().len(),
        3,
        "empty filter means no filter"
    );

    let uri = format!("/v1/beans/{}", a["id"].as_str().unwrap());
    let (status, edited) = call(
        &app,
        "PUT",
        &uri,
        Some(&token),
        Some(json!({"name": "A", "flavor_tags": ["spicy"]})),
    )
    .await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(edited["flavor_tags"], json!(["spicy"]));
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn bearer_scheme_is_case_insensitive(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(AppState::new(pool).unwrap());
    let (_, token) = login(&app, "stefan", "secret").await;
    let req = Request::builder()
        .method("POST")
        .uri("/v1/roasters")
        .header(header::AUTHORIZATION, format!("bearer {token}"))
        .header(header::CONTENT_TYPE, "application/json")
        .body(Body::from(
            json!({"id": Uuid::now_v7(), "name": "R"}).to_string(),
        ))
        .unwrap();
    assert_eq!(
        app.oneshot(req).await.unwrap().status(),
        StatusCode::CREATED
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
