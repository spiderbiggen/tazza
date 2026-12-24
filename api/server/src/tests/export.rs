//! What a user can take with them.

use super::brews::{add_bean, add_grinder, brew};
use super::images::{get, png, setup, upload};
use super::sync::add_all;
use super::*;
use std::io::{Cursor, Read};

/// The lines of the brews as CSV, the header included.
async fn csv(app: &Router, token: &str) -> Vec<csv::StringRecord> {
    let (status, headers, body) = get(app, "/api/v1/export/brews.csv", Some(token)).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(headers[header::CONTENT_TYPE], "text/csv; charset=utf-8");
    let text = String::from_utf8(body).unwrap();
    let text = text.strip_prefix('\u{feff}').unwrap();
    csv::ReaderBuilder::new()
        .has_headers(false)
        .from_reader(text.as_bytes())
        .into_records()
        .map(Result::unwrap)
        .collect()
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn an_export_needs_a_login(pool: Pool) {
    let (app, ..) = setup(pool).await;
    for path in ["", "/brews.csv", "/images.zip"] {
        let (status, ..) = get(&app, &format!("/api/v1/export{path}"), None).await;
        assert_eq!(status, StatusCode::UNAUTHORIZED, "{path}");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn the_document_has_all_rows_of_the_user_only(pool: Pool) {
    let (app, _, [a, b, _]) = setup(pool).await;
    add_all(&app, &a).await;

    let (status, export) = call(&app, "GET", "/api/v1/export", Some(&a), None).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(export["username"], "a");
    let personal = [
        "bags",
        "brews",
        "recipes",
        "methods",
        "user_grinders",
        "user_brewers",
    ];
    for part in personal {
        assert_eq!(export["data"][part].as_array().unwrap().len(), 1, "{part}");
    }
    assert_eq!(export["data"]["beans"][0]["name"], "A");

    let (_, export) = call(&app, "GET", "/api/v1/export", Some(&b), None).await;
    for part in personal {
        assert_eq!(export["data"][part], json!([]), "{part}");
    }
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn the_brew_log_has_names_that_are_no_formulas(pool: Pool) {
    let (app, _, [a, b, _]) = setup(pool).await;
    let (bean, grinder) = (add_bean(&app, &a).await, add_grinder(&app, &a).await);
    let named = json!({"id": bean, "name": "=1+1"});
    assert_eq!(put(&app, "beans", Some(&a), named).await.0, StatusCode::OK);
    let mut kept = brew(bean, grinder);
    kept["brewed_at"] = json!("2026-12-24T07:30:00Z");
    kept["notes"] = json!("sweet, \"round\"\nand é");
    kept["taste_tags"] = json!(["sweet", "round"]);
    assert_eq!(
        put(&app, "brews", Some(&a), kept).await.0,
        StatusCode::CREATED
    );
    let uri = format!("/api/v1/me/grinders/{grinder}");
    let (status, _) = call(&app, "DELETE", &uri, Some(&a), None).await;
    assert_eq!(status, StatusCode::NO_CONTENT);

    let lines = csv(&app, &a).await;
    assert_eq!(lines.len(), 2);
    let cell = |name: &str| {
        let column = lines[0].iter().position(|column| column == name).unwrap();
        lines[1][column].to_owned()
    };
    assert_eq!(cell("brewed_at_utc"), "2026-12-24 07:30:00");
    assert_eq!(cell("bean"), "'=1+1");
    assert_eq!(cell("grinder"), "Sage the Smart Grinder Pro");
    assert_eq!(cell("method"), "Espresso");
    assert_eq!(cell("roaster"), "");
    assert_eq!(cell("notes"), "sweet, \"round\"\nand é");
    assert_eq!(cell("taste_tags"), "sweet, round");
    assert_eq!(cell("dose_g"), "18");

    assert_eq!(csv(&app, &b).await.len(), 1);
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn the_zip_has_the_photos_that_belong_to_the_export(pool: Pool) {
    let (app, store, [a, b, _]) = setup(pool).await;
    let mut ids = Vec::new();
    for (token, width) in [(&a, 100), (&b, 200), (&b, 300), (&b, 400), (&a, 500)] {
        let (_, image) = upload(&app, token, &png(width)).await;
        ids.push(image["id"].as_str().unwrap().parse::<Uuid>().unwrap());
    }
    let [own, logo, photo, unrelated, lost] = ids[..] else {
        unreachable!()
    };
    // A bean of someone else that the user has a bag of.
    let (roaster, bean) = (Uuid::now_v7(), Uuid::now_v7());
    let row = json!({"id": roaster, "name": "Kiln", "logo_image_id": logo});
    put(&app, "roasters", Some(&b), row).await;
    let row = json!({"id": bean, "name": "A", "roaster_id": roaster, "image_id": photo});
    put(&app, "beans", Some(&b), row).await;
    let bag = json!({"id": Uuid::now_v7(), "bean_id": bean});
    assert_eq!(
        put(&app, "bags", Some(&a), bag).await.0,
        StatusCode::CREATED
    );
    store.remove(lost, Size::Full).await.unwrap();

    let (status, headers, body) = get(&app, "/api/v1/export/images.zip", Some(&a)).await;

    assert_eq!(status, StatusCode::OK);
    assert_eq!(headers[header::CONTENT_TYPE], "application/zip");
    let mut zip = zip::ZipArchive::new(Cursor::new(body)).unwrap();
    let mut names: Vec<_> = zip
        .file_names()
        .map(|name| name.unwrap().into_owned())
        .collect();
    names.sort();
    assert_eq!(names, [own, logo, photo].map(|id| format!("{id}.webp")));
    assert!(!names.contains(&format!("{unrelated}.webp")));
    let mut file = Vec::new();
    zip.by_name(&names[0])
        .unwrap()
        .read_to_end(&mut file)
        .unwrap();
    assert_eq!(file, store.read(own, Size::Full).await.unwrap());
}
