use super::*;
use crate::images::variants::tests::{file, photo};
use image::ImageFormat;

const PREVIEW: &str = "/api/v1/imports/shopify";

fn products() -> Value {
    json!({"products": [
        {"title": "Gesha", "vendor": "Kiln & Co", "product_type": "Coffee", "tags": ["Panama"],
         "images": [{"src": "https://photos.example/gesha.png"}]},
        {"title": "Kiambu", "vendor": "Kiln & Co", "product_type": "Coffee", "tags": ["Kenya"],
         "images": [{"src": "https://photos.example/gone.png"}]},
        {"title": "Mug", "vendor": "Kiln & Co"},
    ]})
}

/// The internet with one shop, `kiln.example`.
fn web() -> FakeWeb {
    let photo = file(&photo(300, 40), ImageFormat::Png);
    let feed = |host: &str| format!("https://{host}/products.json?limit=250");
    FakeWeb(HashMap::from([
        (
            feed("kiln.example"),
            Ok(products().to_string().into_bytes()),
        ),
        (feed("site.example"), Ok(b"<html>".to_vec())),
        (feed("empty.example"), Err(FetchError::NotFound)),
        (feed("strict.example"), Err(FetchError::Refused)),
        (feed("huge.example"), Err(FetchError::TooLarge)),
        ("https://photos.example/gesha.png".into(), Ok(photo)),
    ]))
}

/// An app with the users "a" and "b", with their tokens.
async fn setup(pool: Pool) -> (Router, MemoryStore, [String; 2]) {
    let store = MemoryStore::default();
    let app = router(state_with(pool.clone(), store.clone(), web()));
    let mut tokens = [const { String::new() }; 2];
    for (token, name) in tokens.iter_mut().zip(["a", "b"]) {
        create_user(&pool, &passwords(), name, "pw", false)
            .await
            .unwrap();
        *token = login(&app, name, "pw").await.1;
    }
    (app, store, tokens)
}

async fn preview(app: &Router, token: &str, url: &str) -> (StatusCode, Value) {
    call(app, "POST", PREVIEW, Some(token), Some(json!({"url": url}))).await
}

async fn commit(app: &Router, token: &str, id: &Value, body: Value) -> (StatusCode, Value) {
    let uri = format!("{PREVIEW}/{}/commit", id.as_str().unwrap());
    call(app, "POST", &uri, Some(token), Some(body)).await
}

async fn list(app: &Router, resource: &str) -> Vec<Value> {
    let (_, rows) = call(app, "GET", &format!("/api/v1/{resource}"), None, None).await;
    rows.as_array().unwrap().clone()
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_preview_saves_nothing_and_a_commit_what_was_chosen(pool: Pool) {
    let (app, store, [a, _]) = setup(pool).await;

    let (status, shop) = preview(&app, &a, "kiln.example/collections/").await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(shop["roaster_name"], "Kiln & Co");
    assert_eq!(shop["is_complete"], true);
    assert!(shop.get("roaster_id").is_none());
    let beans = shop["beans"].as_array().unwrap();
    assert_eq!(beans[0]["origin_country"], "Panama");
    assert_eq!(beans[0]["has_photo"], true);
    let coffees: Vec<&Value> = beans.iter().map(|bean| &bean["is_coffee"]).collect();
    assert_eq!(coffees, [true, true, false]);
    assert_eq!(list(&app, "beans").await.len(), 0);
    assert_eq!(list(&app, "roasters").await.len(), 0);

    let chosen = json!({"bean_ids": [beans[0]["id"], beans[1]["id"]]});
    let (status, saved) = commit(&app, &a, &shop["id"], chosen.clone()).await;
    assert_eq!(status, StatusCode::OK);
    let roasters = list(&app, "roasters").await;
    assert_eq!(roasters.len(), 1);
    assert_eq!(roasters[0]["website"], "https://kiln.example");
    assert_eq!(saved[0]["id"], beans[0]["id"]);
    assert_eq!(saved[0]["roaster_id"], roasters[0]["id"]);
    assert!(saved[0]["image_id"].is_string());
    // The second photo cannot be downloaded.
    assert_eq!(saved[1]["name"], "Kiambu");
    assert!(saved[1].get("image_id").is_none());

    let (status, again) = commit(&app, &a, &shop["id"], chosen).await;
    assert_eq!((status, again), (StatusCode::OK, saved));
    assert_eq!(list(&app, "beans").await.len(), 2);
    assert_eq!(list(&app, "roasters").await.len(), 1);
    assert_eq!(store.0.lock().unwrap().len(), 2, "one photo in two sizes");
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn beans_and_roasters_that_exist_are_recognised(pool: Pool) {
    let (app, _, [a, b]) = setup(pool).await;
    let roaster = json!({"id": Uuid::now_v7(), "name": "kiln & co"});
    put(&app, "roasters", Some(&b), roaster.clone()).await;
    let bean = json!({"id": Uuid::now_v7(), "name": "GESHA", "roaster_id": roaster["id"]});
    put(&app, "beans", Some(&b), bean.clone()).await;

    let (_, shop) = preview(&app, &a, "https://kiln.example").await;
    assert_eq!(shop["roaster_id"], roaster["id"]);
    assert_eq!(shop["beans"][0]["existing_id"], bean["id"]);
    assert!(shop["beans"][1].get("existing_id").is_none());

    let ids = json!([shop["beans"][1]["id"]]);
    let (_, saved) = commit(&app, &a, &shop["id"], json!({"bean_ids": ids})).await;
    assert_eq!(saved[0]["roaster_id"], roaster["id"]);
    let ids = json!([shop["beans"][0]["id"]]);
    let named = json!({"bean_ids": ids, "roaster_name": "Other"});
    let (_, saved) = commit(&app, &a, &shop["id"], named).await;
    assert_ne!(saved[0]["roaster_id"], roaster["id"]);
    assert_eq!(list(&app, "roasters").await.len(), 2);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_shop_that_cannot_be_read_says_why(pool: Pool) {
    let (app, _, [a, _]) = setup(pool).await;
    for (url, status, message) in [
        ("nothing", 422, "url has to be the address of a shop"),
        (
            "site.example",
            422,
            "there is no Shopify shop at this address",
        ),
        (
            "empty.example",
            422,
            "there is no Shopify shop at this address",
        ),
        ("strict.example", 502, "The shop does not allow this"),
        ("huge.example", 502, "The shop sent too much to read"),
        ("away.example", 502, "The shop cannot be reached"),
    ] {
        let (got, body) = preview(&app, &a, url).await;
        assert_eq!((got.as_u16(), &body["error"]), (status, &json!(message)));
    }
    let body = json!({"url": "kiln.example"});
    let (status, _) = call(&app, "POST", PREVIEW, None, Some(body)).await;
    assert_eq!(status, StatusCode::UNAUTHORIZED);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_commit_needs_an_own_preview_and_beans_from_it(pool: Pool) {
    let (app, store, [a, b]) = setup(pool).await;
    let (_, shop) = preview(&app, &a, "kiln.example").await;
    let bean = &shop["beans"][0]["id"];

    let (status, _) = commit(&app, &b, &shop["id"], json!({"bean_ids": [bean]})).await;
    assert_eq!(status, StatusCode::NOT_FOUND);
    for body in [
        json!({"bean_ids": []}),
        json!({"bean_ids": [bean, Uuid::now_v7()]}),
        json!({"bean_ids": [bean], "roaster_name": " "}),
    ] {
        let (status, _) = commit(&app, &a, &shop["id"], body).await;
        assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    }
    assert_eq!(list(&app, "beans").await.len(), 0);
    assert!(store.0.lock().unwrap().is_empty());
}
