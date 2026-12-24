use crate::AppState;
use crate::application::{auth, export, sync};
use crate::error::{Error, ErrorBody};
use crate::http::session::Session;
use crate::http::sync::UserRows;
use axum::Json;
use axum::body::Body;
use axum::extract::State;
use axum::http::header;
use axum::response::IntoResponse;
use jiff::Timestamp;
use serde::Serialize;
use utoipa::ToSchema;

/// Everything of the caller.
#[derive(Serialize, ToSchema)]
pub struct Export {
    #[schema(value_type = String, format = DateTime)]
    exported_at: Timestamp,
    username: String,
    data: UserRows,
}

/// Lets a browser save the response under `name`.
fn attachment(name: &str) -> (header::HeaderName, String) {
    let value = format!("attachment; filename=\"{name}\"");
    (header::CONTENT_DISPOSITION, value)
}

/// Get all data of the caller, with the shared rows that it refers to.
///
/// Photos are in it by id, see `/api/v1/export/images.zip`.
#[utoipa::path(
    get,
    path = "/api/v1/export", operation_id = "get_export", tag = "export",
    security(("bearer" = [])),
    responses((status = 200, body = Export), (status = 401, body = ErrorBody))
)]
pub async fn get(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
) -> Result<impl IntoResponse, Error> {
    let export = Export {
        exported_at: Timestamp::now(),
        data: sync::changes(&pool, &user, None).await?.into(),
        username: auth::profile(&pool, &user).await?.username,
    };
    Ok(([attachment("tazza.json")], Json(export)))
}

/// Get the brews of the caller for a spreadsheet, newest first.
#[utoipa::path(
    get,
    path = "/api/v1/export/brews.csv", operation_id = "get_brews_csv", tag = "export",
    security(("bearer" = [])),
    responses(
        (status = 200, body = String, content_type = "text/csv"),
        (status = 401, body = ErrorBody),
    )
)]
pub async fn brews(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
) -> Result<impl IntoResponse, Error> {
    let content_type = (header::CONTENT_TYPE, "text/csv; charset=utf-8".to_owned());
    let headers = [content_type, attachment("tazza-brews.csv")];
    Ok((headers, export::brews(&pool, &user).await?))
}

/// Get the photos that the caller uploaded or that the beans and roasters in their export show.
///
/// Each is named by its id.
#[utoipa::path(
    get,
    path = "/api/v1/export/images.zip", operation_id = "get_images_zip", tag = "export",
    security(("bearer" = [])),
    responses(
        (status = 200, body = [u8], content_type = "application/zip"),
        (status = 401, body = ErrorBody),
    )
)]
pub async fn images(
    Session(user): Session,
    State(AppState { pool, images, .. }): State<AppState>,
) -> Result<impl IntoResponse, Error> {
    let content_type = (header::CONTENT_TYPE, "application/zip".to_owned());
    let headers = [content_type, attachment("tazza-images.zip")];
    let zip = export::images(&pool, images, &user).await?;
    Ok((headers, Body::from_stream(zip)))
}
