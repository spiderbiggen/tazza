use super::*;
use crate::images::variants::tests::{file, photo};
use axum::http::HeaderMap;
use image::ImageFormat;

pub fn png(width: u32) -> Vec<u8> {
    file(&photo(width, 40), ImageFormat::Png)
}

async fn send(app: &Router, request: Request<Body>) -> (StatusCode, HeaderMap, Vec<u8>) {
    let response = app.clone().oneshot(request).await.unwrap();
    let (parts, body) = response.into_parts();
    let body = body.collect().await.unwrap().to_bytes().to_vec();
    (parts.status, parts.headers, body)
}

async fn upload_as(
    app: &Router,
    token: Option<&str>,
    field: &str,
    file: &[u8],
) -> (StatusCode, Value) {
    let head = format!(
        "--sep\r\nContent-Disposition: form-data; name=\"{field}\"; filename=\"a\"\r\n\r\n"
    );
    let body = [head.as_bytes(), file, b"\r\n--sep--\r\n"].concat();
    let mut request = Request::post("/api/v1/images")
        .header(header::CONTENT_TYPE, "multipart/form-data; boundary=sep");
    if let Some(token) = token {
        request = request.header(header::AUTHORIZATION, format!("Bearer {token}"));
    }
    let (status, _, body) = send(app, request.body(Body::from(body)).unwrap()).await;
    (status, serde_json::from_slice(&body).unwrap_or(Value::Null))
}

pub async fn upload(app: &Router, token: &str, file: &[u8]) -> (StatusCode, Value) {
    upload_as(app, Some(token), "file", file).await
}

pub async fn get(app: &Router, uri: &str, token: Option<&str>) -> (StatusCode, HeaderMap, Vec<u8>) {
    let mut request = Request::get(uri);
    if let Some(token) = token {
        request = request.header(header::AUTHORIZATION, format!("Bearer {token}"));
    }
    send(app, request.body(Body::empty()).unwrap()).await
}

/// An app with the users "a" and "b" and the admin "root", with their tokens.
pub async fn setup(pool: Pool) -> (Router, MemoryStore, [String; 3]) {
    for (name, is_admin) in [("a", false), ("b", false), ("root", true)] {
        create_user(&pool, &passwords(), name, "pw", is_admin)
            .await
            .unwrap();
    }
    let store = MemoryStore::default();
    let app = router(state_with(pool, store.clone(), FakeWeb::default()));
    let mut tokens = [const { String::new() }; 3];
    for (token, name) in tokens.iter_mut().zip(["a", "b", "root"]) {
        *token = login(&app, name, "pw").await.1;
    }
    (app, store, tokens)
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_photo_is_private_until_a_bean_or_roaster_shows_it(pool: Pool) {
    let (app, _, [a, b, _]) = setup(pool).await;
    for (resource, field) in [("beans", "image_id"), ("roasters", "logo_image_id")] {
        let width = if resource == "beans" { 600 } else { 700 };
        let (status, image) = upload(&app, &a, &png(width)).await;
        assert_eq!(status, StatusCode::CREATED);
        assert_eq!(
            (&image["width"], &image["height"]),
            (&json!(width), &json!(40))
        );
        let id = image["id"].as_str().unwrap();
        let uri = format!("/api/v1/images/{id}");

        assert_eq!(get(&app, &uri, None).await.0, StatusCode::UNAUTHORIZED);
        let (status, headers, _) = get(&app, &uri, Some(&b)).await;
        assert_eq!(status, StatusCode::OK);
        assert!(
            headers[header::CACHE_CONTROL]
                .to_str()
                .unwrap()
                .starts_with("private")
        );

        let row = json!({"id": Uuid::now_v7(), "name": "With photo", field: id});
        let (status, stored) = put(&app, resource, Some(&a), row.clone()).await;
        assert_eq!(status, StatusCode::CREATED);
        assert_eq!(stored[field], id);
        let (_, listed) = call(&app, "GET", &format!("/api/v1/{resource}"), None, None).await;
        assert_eq!(listed[0][field], id);

        let (status, headers, full) = get(&app, &uri, None).await;
        assert_eq!(status, StatusCode::OK);
        assert_eq!(headers[header::CONTENT_TYPE], "image/webp");
        assert_eq!(
            headers[header::CACHE_CONTROL],
            "public, max-age=31536000, immutable"
        );
        assert_eq!(image::load_from_memory(&full).unwrap().width(), width);
        let (_, _, thumb) = get(&app, &format!("{uri}?size=thumb"), None).await;
        assert_eq!(image::load_from_memory(&thumb).unwrap().width(), 256);

        // Leaving it out takes it off, and then it is not public anymore.
        let mut without = row;
        without.as_object_mut().unwrap().remove(field);
        let (_, replaced) = put(&app, resource, Some(&a), without).await;
        assert_eq!(replaced[field], Value::Null);
        assert_eq!(get(&app, &uri, None).await.0, StatusCode::UNAUTHORIZED);
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn the_same_file_is_stored_once(pool: Pool) {
    let (app, store, [a, b, _]) = setup(pool).await;

    let (status, first) = upload(&app, &a, &png(50)).await;
    assert_eq!(status, StatusCode::CREATED);
    let (status, second) = upload(&app, &b, &png(50)).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(first, second);

    let file = png(60);
    let uploads = tokio::join!(
        upload(&app, &a, &file),
        upload(&app, &b, &file),
        upload(&app, &a, &file)
    );
    let answers = [uploads.0, uploads.1, uploads.2];
    let created = answers.iter().filter(|it| it.0 == StatusCode::CREATED);
    assert_eq!(created.count(), 1);
    assert!(answers.iter().all(|it| it.1["id"] == answers[0].1["id"]));
    // Two sizes of each of the two files.
    assert_eq!(store.0.lock().unwrap().len(), 4);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn uploads_that_are_refused(pool: Pool) {
    let (app, store, [a, ..]) = setup(pool).await;
    let photo = png(50);

    let (status, _) = upload_as(&app, None, "file", &photo).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
    let (status, _) = upload_as(&app, Some(&a), "other", &photo).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    let svg = b"<svg xmlns='http://www.w3.org/2000/svg'><script/></svg>";
    let (status, body) = upload(&app, &a, svg).await;
    assert_eq!(status, StatusCode::UNSUPPORTED_MEDIA_TYPE);
    assert_eq!(body["error"], "Only JPEG, PNG and WebP images are accepted");
    let (status, _) = upload(&app, &a, &photo[..photo.len() / 2]).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    let (status, _) = upload(&app, &a, &vec![0; 10 * 1024 * 1024 + 1]).await;
    assert_eq!(status, StatusCode::PAYLOAD_TOO_LARGE);
    let (status, _) = call(&app, "POST", "/api/v1/images", Some(&a), Some(json!({}))).await;
    assert_eq!(status, StatusCode::UNSUPPORTED_MEDIA_TYPE);

    assert!(store.0.lock().unwrap().is_empty());
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn only_an_unused_photo_can_be_deleted(pool: Pool) {
    let (app, store, [a, b, root]) = setup(pool).await;
    let (_, image) = upload(&app, &a, &png(50)).await;
    let id = image["id"].as_str().unwrap().to_owned();
    let uri = format!("/api/v1/images/{id}");
    let delete = async |token: &str| call(&app, "DELETE", &uri, Some(token), None).await.0;
    let mut bean = bean("Shown");
    bean["image_id"] = json!(id);
    put(&app, "beans", Some(&a), bean.clone()).await;

    assert_eq!(delete(&b).await, StatusCode::FORBIDDEN);
    assert_eq!(delete(&a).await, StatusCode::CONFLICT);
    assert_eq!(delete(&root).await, StatusCode::CONFLICT);
    assert_eq!(get(&app, &uri, None).await.0, StatusCode::OK);

    let bean_uri = format!("/api/v1/beans/{}", bean["id"].as_str().unwrap());
    call(&app, "DELETE", &bean_uri, Some(&a), None).await;
    assert_eq!(delete(&b).await, StatusCode::FORBIDDEN);
    assert_eq!(delete(&a).await, StatusCode::NO_CONTENT);
    assert!(store.0.lock().unwrap().is_empty());
    assert_eq!(get(&app, &uri, Some(&a)).await.0, StatusCode::NOT_FOUND);
    assert_eq!(delete(&a).await, StatusCode::NOT_FOUND);

    bean["id"] = json!(Uuid::now_v7());
    let (status, _) = put(&app, "beans", Some(&a), bean.clone()).await;
    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);

    // The same file can be uploaded again.
    let (status, again) = upload(&app, &b, &png(50)).await;
    assert_eq!(status, StatusCode::CREATED);
    assert_ne!(again["id"], json!(id));
}
