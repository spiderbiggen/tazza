use async_trait::async_trait;
use axum::{
    Router,
    body::Body,
    http::{Request, StatusCode, header},
};
use data::Pool;
use http_body_util::BodyExt;
use reqwest::Url;
use serde_json::{Value, json};
use std::collections::HashMap;
use std::io;
use std::sync::{Arc, Mutex};
use tower::ServiceExt;
use utoipa::OpenApi;
use uuid::Uuid;

use crate::AppState;
use crate::application::auth::{CreateUserError, create_user};
use crate::auth::password::Passwords;
use crate::http::router;
use crate::images::Size;
use crate::images::store::ImageStore;
use crate::shopify::web::{FetchError, Web};

mod bags;
mod brews;
mod catalog;
mod export;
mod gear;
mod images;
mod imports;
mod recipes;
mod references;
mod session;
mod sync;
mod telemetry;

type Files = HashMap<(Uuid, Size), Vec<u8>>;

/// Keeps images in memory, so tests leave nothing behind.
#[derive(Default, Clone)]
struct MemoryStore(Arc<Mutex<Files>>);

#[async_trait]
impl ImageStore for MemoryStore {
    async fn write(&self, id: Uuid, size: Size, file: &[u8]) -> io::Result<()> {
        self.0.lock().unwrap().insert((id, size), file.to_vec());
        Ok(())
    }

    async fn read(&self, id: Uuid, size: Size) -> io::Result<Vec<u8>> {
        let files = self.0.lock().unwrap();
        files
            .get(&(id, size))
            .cloned()
            .ok_or_else(|| io::ErrorKind::NotFound.into())
    }

    async fn remove(&self, id: Uuid, size: Size) -> io::Result<()> {
        self.0.lock().unwrap().remove(&(id, size));
        Ok(())
    }
}

/// A few files under their addresses, instead of the internet.
#[derive(Default)]
struct FakeWeb(HashMap<String, Result<Vec<u8>, FetchError>>);

#[async_trait]
impl Web for FakeWeb {
    async fn get(&self, url: Url, _limit: usize) -> Result<Vec<u8>, FetchError> {
        let file = self.0.get(url.as_str());
        file.cloned().unwrap_or(Err(FetchError::Unreachable))
    }
}

fn state_with(pool: Pool, store: MemoryStore, web: FakeWeb) -> AppState {
    AppState::new(pool, Box::new(store), Arc::new(web)).unwrap()
}

fn state(pool: Pool) -> AppState {
    state_with(pool, MemoryStore::default(), FakeWeb::default())
}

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
    edit(app, method, uri, token, None, body).await
}

/// Like [`call`], for an edit that was made at `edited_at`.
async fn edit(
    app: &Router,
    method: &str,
    uri: &str,
    token: Option<&str>,
    edited_at: Option<&str>,
    body: Option<Value>,
) -> (StatusCode, Value) {
    let mut req = Request::builder().method(method).uri(uri);
    if let Some(time) = edited_at {
        req = req.header("Edited-At", time);
    }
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

/// Sends `body` to the `resource` with the id it holds.
async fn put(
    app: &Router,
    resource: &str,
    token: Option<&str>,
    mut body: Value,
) -> (StatusCode, Value) {
    let id = body.as_object_mut().unwrap().remove("id").unwrap();
    let uri = format!("/api/v1/{resource}/{}", id.as_str().unwrap());
    call(app, "PUT", &uri, token, Some(body)).await
}

async fn login(app: &Router, user: &str, pass: &str) -> (String, String) {
    let (status, body) = call(
        app,
        "POST",
        "/api/v1/auth/tokens",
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
    let app = router(state(pool.clone()));

    let (status, _) = call(
        &app,
        "POST",
        "/api/v1/auth/tokens",
        None,
        Some(json!({"username": "stefan", "password": "wrong", "device_name": "x"})),
    )
    .await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = call(
        &app,
        "POST",
        "/api/v1/auth/tokens",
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
    let (status, _) = put(&app, "roasters", Some(&token), roaster.clone()).await;
    assert_eq!(status, StatusCode::CREATED);

    let (status, _) = call(
        &app,
        "DELETE",
        &format!("/api/v1/auth/tokens/{id}"),
        Some(&token),
        None,
    )
    .await;
    assert_eq!(status, StatusCode::NO_CONTENT);
    let (status, _) = put(
        &app,
        "roasters",
        Some(&token),
        json!({"id": Uuid::now_v7(), "name": "Again"}),
    )
    .await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn passwords_cannot_be_guessed(pool: Pool) {
    create_user(&pool, &passwords(), "a", "pw", false)
        .await
        .unwrap();
    let app = router(state(pool));
    let attempt = async |password: &str| {
        let body = json!({"username": "a", "password": password, "device_name": "t"});
        let request = Request::post("/api/v1/auth/tokens")
            .header(header::CONTENT_TYPE, "application/json")
            .body(Body::from(body.to_string()))
            .unwrap();
        app.clone().oneshot(request).await.unwrap()
    };
    for _ in 0..10 {
        assert_eq!(attempt("wrong").await.status(), StatusCode::UNAUTHORIZED);
    }

    let refused = attempt("pw").await;

    assert_eq!(refused.status(), StatusCode::TOO_MANY_REQUESTS);
    let seconds = refused.headers()[header::RETRY_AFTER].to_str().unwrap();
    assert!((1..=6).contains(&seconds.parse::<u64>().unwrap()));
    // Other routes go on.
    let (status, _) = call(&app, "GET", "/api/v1/beans", None, None).await;
    assert_eq!(status, StatusCode::OK);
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
    let app = router(state(pool));
    let (a_id, _) = login(&app, "a", "pw").await;
    let (_, b_token) = login(&app, "b", "pw").await;
    let (status, _) = call(
        &app,
        "DELETE",
        &format!("/api/v1/auth/tokens/{a_id}"),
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
    let app = router(state(pool));
    let (_, token) = login(&app, "stefan", "secret").await;

    let b = bean("Yirgacheffe");
    let id = b["id"].as_str().unwrap().to_owned();
    let (status, _) = put(&app, "beans", None, b.clone()).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = put(&app, "beans", Some("tzz_bogus"), b.clone()).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, created) = put(&app, "beans", Some(&token), b.clone()).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(created["flavor_notes"], json!(["berry"]));

    let (status, got) = call(&app, "GET", &format!("/api/v1/beans/{id}"), None, None).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(got["name"], "Yirgacheffe");
    let (_, hits) = call(&app, "GET", "/api/v1/beans?barcode=123", None, None).await;
    assert_eq!(hits.as_array().unwrap().len(), 1);
    let (_, none) = call(&app, "GET", "/api/v1/beans?barcode=999", None, None).await;
    assert_eq!(none.as_array().unwrap().as_slice(), [] as [Value; 0]);
    let (status, _) = call(
        &app,
        "GET",
        &format!("/api/v1/beans/{}", Uuid::now_v7()),
        None,
        None,
    )
    .await;
    assert_eq!(status, StatusCode::NOT_FOUND);

    let (status, _) = put(
        &app,
        "beans",
        Some(&token),
        json!({"id": Uuid::now_v7(), "name": "x", "roaster_id": Uuid::now_v7()}),
    )
    .await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
}

/// The resources written with a client-made id, each with an optional field.
const PUT_RESOURCES: [(&str, &str); 2] = [("beans", "barcode"), ("roasters", "country")];

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn put_creates_and_then_replaces_the_whole_row(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(state(pool));
    let (_, token) = login(&app, "stefan", "secret").await;

    for (resource, optional) in PUT_RESOURCES {
        let id = Uuid::now_v7();
        let full = json!({"id": id, "name": "A", optional: "123"});
        let (status, created) = put(&app, resource, Some(&token), full.clone()).await;
        assert_eq!(status, StatusCode::CREATED, "{resource}");
        assert_eq!(created["id"], json!(id));

        let (status, mut repeated) = put(&app, resource, Some(&token), full).await;
        assert_eq!(status, StatusCode::OK, "{resource}");
        repeated["updated_at"] = created["updated_at"].clone();
        assert_eq!(repeated, created);

        let (status, _) = put(&app, resource, Some(&token), json!({"id": id, "name": "B"})).await;
        assert_eq!(status, StatusCode::OK, "{resource}");
        let (_, rows) = call(&app, "GET", &format!("/api/v1/{resource}"), None, None).await;
        assert_eq!(rows.as_array().unwrap().len(), 1, "{resource}");
        assert_eq!(rows[0]["name"], "B");
        assert_eq!(rows[0].get(optional), None, "a field left out is cleared");

        let (status, _) = put(&app, resource, Some(&token), json!({"id": id, "name": " "})).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY, "{resource}");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn only_the_creator_or_an_admin_may_replace(pool: Pool) {
    for (name, is_admin) in [("owner", false), ("other", false), ("boss", true)] {
        create_user(&pool, &passwords(), name, "pw", is_admin)
            .await
            .unwrap();
    }
    let app = router(state(pool));
    let (_, owner) = login(&app, "owner", "pw").await;
    let (_, other) = login(&app, "other", "pw").await;
    let (_, boss) = login(&app, "boss", "pw").await;

    for (resource, _) in PUT_RESOURCES {
        let id = Uuid::now_v7();
        let named = |name: &str| json!({"id": id, "name": name});
        let (_, created) = put(&app, resource, Some(&owner), named("Original")).await;

        let (status, _) = put(&app, resource, None, named("Edited")).await;
        assert_eq!(status, StatusCode::UNAUTHORIZED, "{resource}");
        let (status, _) = put(&app, resource, Some(&other), named("Edited")).await;
        assert_eq!(status, StatusCode::FORBIDDEN, "{resource}");
        let uri = format!("/api/v1/{resource}/{id}");
        let (_, unchanged) = call(&app, "GET", &uri, None, None).await;
        assert_eq!(unchanged, created);

        let (status, edited) = put(&app, resource, Some(&boss), named("Edited")).await;
        assert_eq!(status, StatusCode::OK, "{resource}");
        assert_eq!(edited["name"], "Edited");
        assert_eq!(edited["created_by"], created["created_by"]);
        let (status, _) = put(&app, resource, Some(&owner), named("Mine")).await;
        assert_eq!(status, StatusCode::OK, "{resource}");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_deleted_row_is_not_revived(pool: Pool) {
    create_user(&pool, &passwords(), "boss", "pw", true)
        .await
        .unwrap();
    let app = router(state(pool.clone()));
    let (_, token) = login(&app, "boss", "pw").await;

    let row = json!({"id": Uuid::now_v7(), "name": "A"});
    for (resource, _) in PUT_RESOURCES {
        put(&app, resource, Some(&token), row.clone()).await;
    }
    for delete in [
        "update bean set deleted_at = now()",
        "update roaster set deleted_at = now()",
    ] {
        sqlx::query(delete).execute(&pool).await.unwrap();
    }
    for (resource, _) in PUT_RESOURCES {
        let (status, _) = put(&app, resource, Some(&token), row.clone()).await;
        assert_eq!(status, StatusCode::NOT_FOUND, "{resource}");
        let (_, rows) = call(&app, "GET", &format!("/api/v1/{resource}"), None, None).await;
        assert_eq!(rows, json!([]), "{resource}");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn simultaneous_requests_with_one_id_make_one_row(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(state(pool));
    let (_, token) = login(&app, "stefan", "secret").await;

    for (resource, _) in PUT_RESOURCES {
        for _ in 0..20 {
            let row = json!({"id": Uuid::now_v7(), "name": "A"});
            let send = || put(&app, resource, Some(&token), row.clone());
            let ((first, _), (second, _)) = tokio::join!(send(), send());
            let mut statuses = [first, second];
            statuses.sort();
            assert_eq!(statuses, [StatusCode::OK, StatusCode::CREATED]);
        }
        let (_, rows) = call(&app, "GET", &format!("/api/v1/{resource}"), None, None).await;
        assert_eq!(rows.as_array().unwrap().len(), 20, "{resource}");
    }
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
async fn no_user_has_blank_credentials(pool: Pool) {
    for (username, password) in [("", ""), ("root", ""), ("root", " "), (" ", "pw")] {
        let created =
            crate::application::auth::bootstrap_admin(&pool, &passwords(), username, password)
                .await;
        assert!(matches!(created, Err(CreateUserError::BlankCredentials)));
    }
    assert_eq!(data::users::count(&pool).await.unwrap(), 0);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn health_is_public(pool: Pool) {
    let app = router(state(pool));
    let (status, body) = call(&app, "GET", "/api/v1/health", None, None).await;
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
    let app = router(state(pool));
    let (_, token) = login(&app, "stefan", "secret").await;
    for (name, roast, origin, process) in [
        ("A", "light", "Ethiopia", "washed"),
        ("B", "dark", "Brazil", "natural"),
        ("C", "light", "Brazil", "washed"),
    ] {
        let body = json!({"id": Uuid::now_v7(), "name": name, "roast_level": roast, "origin_country": origin, "process": process});
        put(&app, "beans", Some(&token), body).await;
    }
    let names = |v: Value| -> Vec<String> {
        v.as_array()
            .unwrap()
            .iter()
            .map(|b| b["name"].as_str().unwrap().to_owned())
            .collect()
    };
    let (_, v) = call(&app, "GET", "/api/v1/beans?roast_level=light", None, None).await;
    assert_eq!(names(v), ["A", "C"]);
    let (_, v) = call(
        &app,
        "GET",
        "/api/v1/beans?origin_country=Brazil&process=washed",
        None,
        None,
    )
    .await;
    assert_eq!(names(v), ["C"]);
    let (_, v) = call(&app, "GET", "/api/v1/beans", None, None).await;
    assert_eq!(names(v).len(), 3);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn origins(pool: Pool) {
    let app = router(state(pool));

    let (status, all) = call(&app, "GET", "/api/v1/origins", None, None).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(all[0], json!({"country": "Brazil"}));
    assert_eq!(all[1]["country"], "Brazil");

    let yirga = json!([{"country": "Ethiopia", "region": "Yirgacheffe"}]);
    let narino = json!([{"country": "Colombia", "region": "Nariño"}]);
    let kenya = json!([{"country": "Kenya", "region": "Meru"}]);
    for (search, expected) in [
        ("yirga", yirga),
        ("narino", narino.clone()),
        ("NARI%C3%91O", narino),
        ("meru+kenya", kenya),
        ("mars", json!([])),
    ] {
        let path = format!("/api/v1/origins?q={search}");
        let (status, found) = call(&app, "GET", &path, None, None).await;
        assert_eq!((status, found), (StatusCode::OK, expected), "{search}");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn flavor_tags(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(state(pool));
    let (_, token) = login(&app, "stefan", "secret").await;

    let (status, tags) = call(&app, "GET", "/api/v1/flavor-tags", None, None).await;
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
    let (status, a) = put(
        &app,
        "beans",
        Some(&token),
        mk("A", json!(["fruity", "floral", "fruity"])),
    )
    .await;
    assert_eq!(status, StatusCode::CREATED);
    assert_eq!(a["flavor_tags"], json!(["floral", "fruity"]));
    put(&app, "beans", Some(&token), mk("B", json!(["roasted"]))).await;
    put(&app, "beans", Some(&token), mk("C", json!([]))).await;

    let (status, _) = put(&app, "beans", Some(&token), mk("D", json!(["bogus"]))).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    let (_, v) = call(&app, "GET", "/api/v1/beans?name=D", None, None).await;
    assert_eq!(
        v.as_array().unwrap().len(),
        3,
        "failed create leaves nothing behind"
    );

    let (_, v) = call(
        &app,
        "GET",
        "/api/v1/beans?flavor_tags=fruity,roasted",
        None,
        None,
    )
    .await;
    assert_eq!(v.as_array().unwrap().len(), 2);
    let (_, v) = call(&app, "GET", "/api/v1/beans?flavor_tags=spicy", None, None).await;
    assert_eq!(v.as_array().unwrap().as_slice(), [] as [Value; 0]);
    let (_, v) = call(&app, "GET", "/api/v1/beans?flavor_tags=", None, None).await;
    assert_eq!(
        v.as_array().unwrap().len(),
        3,
        "empty filter means no filter"
    );

    let uri = format!("/api/v1/beans/{}", a["id"].as_str().unwrap());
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

    let (status, _) = call(
        &app,
        "PUT",
        &uri,
        Some(&token),
        Some(json!({"name": "Changed", "flavor_tags": ["bogus"]})),
    )
    .await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    let (_, unchanged) = call(&app, "GET", &uri, None, None).await;
    assert_eq!(unchanged, edited, "a failed replace changes nothing");
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn bearer_scheme_is_case_insensitive(pool: Pool) {
    create_user(&pool, &passwords(), "stefan", "secret", false)
        .await
        .unwrap();
    let app = router(state(pool));
    let (_, token) = login(&app, "stefan", "secret").await;
    let req = Request::builder()
        .method("PUT")
        .uri(format!("/api/v1/roasters/{}", Uuid::now_v7()))
        .header(header::AUTHORIZATION, format!("bearer {token}"))
        .header(header::CONTENT_TYPE, "application/json")
        .body(Body::from(json!({"name": "R"}).to_string()))
        .unwrap();
    assert_eq!(
        app.oneshot(req).await.unwrap().status(),
        StatusCode::CREATED
    );
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn oversized_login_body_is_rejected(pool: Pool) {
    let app = router(state(pool));
    let big = "x".repeat(100 * 1024);
    let (status, _) = call(
        &app,
        "POST",
        "/api/v1/auth/tokens",
        None,
        Some(json!({"username": "a", "password": big, "device_name": "d"})),
    )
    .await;
    assert_eq!(status, StatusCode::PAYLOAD_TOO_LARGE);
}

/// So that a proxy needs one rule for the API.
#[test]
fn every_endpoint_is_below_the_same_path() {
    let document = serde_json::to_value(crate::http::ApiDoc::openapi()).unwrap();
    let paths = document["paths"].as_object().unwrap();
    assert!(!paths.is_empty());
    for path in paths.keys() {
        assert!(path.starts_with("/api/v1/"), "{path}");
    }
}
