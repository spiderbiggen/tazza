//! The login of a browser, with a cookie.

use axum::response::Response;

use super::*;

const SESSION: &str = "/api/v1/auth/session";

/// Sends a request as a browser does for a page that it calls `site` compared to the API.
async fn browse(
    app: &Router,
    method: &str,
    uri: &str,
    site: &str,
    cookie: Option<&str>,
    body: Option<Value>,
) -> Response {
    let mut request = Request::builder()
        .method(method)
        .uri(uri)
        .header("Sec-Fetch-Site", site)
        .header(header::CONTENT_TYPE, "application/json");
    if let Some(cookie) = cookie {
        request = request.header(header::COOKIE, format!("theme=dark; {cookie}"));
    }
    let body = body.map_or_else(Body::empty, |body| Body::from(body.to_string()));
    let request = request.body(body).unwrap();
    app.clone().oneshot(request).await.unwrap()
}

fn credentials(password: &str) -> Value {
    json!({"username": "a", "password": password, "device_name": "Admin view"})
}

fn set_cookie(response: &Response) -> &str {
    response.headers()[header::SET_COOKIE].to_str().unwrap()
}

/// The app with a user that is logged in, and the cookie of that login.
async fn logged_in(pool: &Pool) -> (Router, String) {
    create_user(pool, &passwords(), "a", "pw", false)
        .await
        .unwrap();
    let app = router(state(pool.clone()));
    let response = browse(
        &app,
        "POST",
        SESSION,
        "same-origin",
        None,
        Some(credentials("pw")),
    )
    .await;
    assert_eq!(response.status(), StatusCode::NO_CONTENT);
    let cookie = set_cookie(&response).split(';').next().unwrap().to_owned();
    (app, cookie)
}

/// Moves the end of every login by this much.
async fn wait(pool: &Pool, days: i32) {
    sqlx::query("UPDATE api_token SET expires_at = expires_at - MAKE_INTERVAL(days => $1)")
        .bind(days)
        .execute(pool)
        .await
        .unwrap();
}

async fn me(app: &Router, cookie: &str) -> Response {
    browse(app, "GET", "/api/v1/me", "same-origin", Some(cookie), None).await
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_browser_logs_in_and_out(pool: Pool) {
    let (app, cookie) = logged_in(&pool).await;

    let response = me(&app, &cookie).await;
    assert_eq!(response.status(), StatusCode::OK);
    let renewed = set_cookie(&response);
    assert!(renewed.starts_with(&cookie));
    for attribute in [
        "HttpOnly",
        "Secure",
        "SameSite=Strict",
        "Path=/",
        "Max-Age=2592000",
    ] {
        assert!(renewed.contains(attribute), "{attribute}");
    }
    let uri = format!("/api/v1/roasters/{}", Uuid::now_v7());
    let roaster = Some(json!({"name": "Roastery"}));
    let response = browse(&app, "PUT", &uri, "same-origin", Some(&cookie), roaster).await;
    assert_eq!(response.status(), StatusCode::CREATED);

    let response = browse(&app, "DELETE", SESSION, "same-origin", Some(&cookie), None).await;
    assert_eq!(response.status(), StatusCode::NO_CONTENT);
    assert!(set_cookie(&response).contains("Max-Age=0"));
    assert_eq!(me(&app, &cookie).await.status(), StatusCode::UNAUTHORIZED);
    // Once more does no harm.
    let response = browse(&app, "DELETE", SESSION, "same-origin", Some(&cookie), None).await;
    assert_eq!(response.status(), StatusCode::NO_CONTENT);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_wrong_password_sets_no_cookie(pool: Pool) {
    let (app, _) = logged_in(&pool).await;

    let response = browse(
        &app,
        "POST",
        SESSION,
        "same-origin",
        None,
        Some(credentials("no")),
    )
    .await;

    assert_eq!(response.status(), StatusCode::UNAUTHORIZED);
    assert!(!response.headers().contains_key(header::SET_COOKIE));
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_browser_login_ends_after_the_last_visit(pool: Pool) {
    let (app, cookie) = logged_in(&pool).await;
    let (_, device) = login(&app, "a", "pw").await;

    for _ in 0..2 {
        wait(&pool, 29).await;
        assert_eq!(me(&app, &cookie).await.status(), StatusCode::OK);
    }
    wait(&pool, 31).await;

    assert_eq!(me(&app, &cookie).await.status(), StatusCode::UNAUTHORIZED);
    let (status, _) = call(&app, "GET", "/api/v1/me", Some(&device), None).await;
    assert_eq!(status, StatusCode::OK, "a device stays logged in");
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn pages_of_other_origins_change_nothing(pool: Pool) {
    let (app, cookie) = logged_in(&pool).await;
    let uri = format!("/api/v1/roasters/{}", Uuid::now_v7());

    for site in ["same-site", "cross-site", "none"] {
        for (method, uri, body) in [
            ("PUT", uri.as_str(), Some(json!({"name": "Roastery"}))),
            ("DELETE", uri.as_str(), None),
            ("DELETE", SESSION, None),
            ("POST", SESSION, Some(credentials("pw"))),
        ] {
            let response = browse(&app, method, uri, site, Some(&cookie), body).await;
            assert_eq!(
                response.status(),
                StatusCode::FORBIDDEN,
                "{method} {uri} {site}"
            );
        }
    }
    // A client that says nothing about it is refused too.
    let request = Request::delete(uri).header(header::COOKIE, &cookie);
    let request = request.body(Body::empty()).unwrap();
    let response = app.clone().oneshot(request).await.unwrap();
    assert_eq!(response.status(), StatusCode::FORBIDDEN);
    assert_eq!(me(&app, &cookie).await.status(), StatusCode::OK);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn an_authorization_header_goes_before_the_cookie(pool: Pool) {
    let (app, cookie) = logged_in(&pool).await;
    let request = Request::get("/api/v1/me")
        .header(header::COOKIE, cookie)
        .header(header::AUTHORIZATION, "Bearer tzz_bogus")
        .body(Body::empty())
        .unwrap();

    let response = app.oneshot(request).await.unwrap();

    assert_eq!(response.status(), StatusCode::UNAUTHORIZED);
}
