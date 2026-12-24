use crate::AppState;
use crate::application::images::{self, Upload};
use crate::error::{Error, ErrorBody};
use crate::http::session::Session;
use crate::http::{CatalogDeleteResponses, Deleted};
use crate::images::Size;
use axum::Json;
use axum::extract::multipart::{MultipartError, MultipartRejection};
use axum::extract::{FromRequestParts, Multipart, Path, Query, State};
use axum::http::request::Parts;
use axum::http::{StatusCode, header};
use axum::response::IntoResponse;
use data::models;
use jiff::Timestamp;
use serde::{Deserialize, Serialize};
use utoipa::{IntoParams, ToSchema};
use uuid::Uuid;

/// The largest upload.
pub const UPLOAD_LIMIT: usize = 10 * 1024 * 1024;

/// A photo of a bean, or the logo of a roaster.
#[derive(Serialize, ToSchema)]
pub struct Image {
    id: Uuid,
    /// The width of the `full` size in pixels.
    width: i32,
    /// The height of the `full` size in pixels.
    height: i32,
    created_by: Uuid,
    #[schema(value_type = String, format = DateTime)]
    created_at: Timestamp,
}

impl From<models::Image> for Image {
    fn from(image: models::Image) -> Self {
        Self {
            id: image.id,
            width: image.width,
            height: image.height,
            created_by: image.created_by,
            created_at: image.created_at.to_jiff(),
        }
    }
}

/// The multipart form with the photo.
#[derive(ToSchema)]
#[expect(dead_code, reason = "only read by the derive")]
pub struct ImageUpload {
    /// A JPEG, PNG or WebP file of at most 10 MiB.
    #[schema(value_type = String, format = Binary)]
    file: Vec<u8>,
}

/// The sizes of a photo.
#[derive(Deserialize, ToSchema, Default, Clone, Copy)]
#[serde(rename_all = "snake_case")]
pub enum ImageSize {
    /// At most 256 pixels wide and high.
    Thumb,
    /// At most 1024 pixels wide and high.
    #[default]
    Full,
}

impl From<ImageSize> for Size {
    fn from(size: ImageSize) -> Self {
        match size {
            ImageSize::Thumb => Self::Thumb,
            ImageSize::Full => Self::Full,
        }
    }
}

#[derive(Deserialize, IntoParams)]
pub struct ImageQuery {
    /// `full` when it is left out.
    #[serde(default)]
    #[param(inline, required = false)]
    size: ImageSize,
}

fn form_error(error: &MultipartError) -> Error {
    if error.status() == StatusCode::PAYLOAD_TOO_LARGE {
        Error::TooLarge
    } else {
        Error::Invalid("the form cannot be read")
    }
}

/// Upload a photo.
///
/// It is kept in two sizes, as WebP and without its metadata. Uploading the same file again gives
/// the photo that is there.
#[utoipa::path(
    post,
    path = "/api/v1/images", operation_id = "create_image", tag = "images",
    request_body(content = ImageUpload, content_type = "multipart/form-data"),
    security(("bearer" = [])),
    responses(
        (status = 200, description = "The same file was uploaded before", body = Image),
        (status = 201, description = "Created", body = Image),
        (status = 401, body = ErrorBody),
        (status = 413, body = ErrorBody),
        (status = 415, body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn create(
    Session(user): Session,
    State(AppState { pool, images, .. }): State<AppState>,
    form: Result<Multipart, MultipartRejection>,
) -> Result<(StatusCode, Json<Image>), Error> {
    let mut form = form.map_err(|_| Error::Unsupported("expected a multipart form"))?;
    while let Some(field) = form
        .next_field()
        .await
        .map_err(|error| form_error(&error))?
    {
        if field.name() != Some("file") {
            continue;
        }
        let file = field.bytes().await.map_err(|error| form_error(&error))?;
        return Ok(
            match images::upload(&pool, &images, &user, file.into()).await? {
                Upload::Created(image) => (StatusCode::CREATED, Json(image.into())),
                Upload::Existing(image) => (StatusCode::OK, Json(image.into())),
            },
        );
    }
    Err(Error::Invalid("file is required"))
}

/// Get a photo.
///
/// A photo never changes, so it can be cached forever. One that a bean or roaster refers to needs
/// no token.
#[utoipa::path(
    get,
    path = "/api/v1/images/{id}", operation_id = "get_image", tag = "images",
    params(("id" = Uuid, Path), ImageQuery),
    security((), ("bearer" = [])),
    responses(
        (status = 200, body = [u8], content_type = "image/webp"),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody),
    )
)]
pub async fn get(
    State(state): State<AppState>,
    mut request: Parts,
    Path(id): Path<Uuid>,
    Query(ImageQuery { size }): Query<ImageQuery>,
) -> Result<impl IntoResponse, Error> {
    let caching = if images::is_public(&state.pool, id).await? {
        "public, max-age=31536000, immutable"
    } else {
        Session::from_request_parts(&mut request, &state).await?;
        "private, max-age=31536000, immutable"
    };
    let file = images::load(&state.images, id, size.into()).await?;
    let headers = [
        (header::CONTENT_TYPE, "image/webp"),
        (header::CACHE_CONTROL, caching),
        (header::X_CONTENT_TYPE_OPTIONS, "nosniff"),
    ];
    Ok((headers, file))
}

/// Delete a photo.
///
/// Allowed for who uploaded it and for admins, and only when no bean or roaster refers to it.
#[utoipa::path(
    delete,
    path = "/api/v1/images/{id}", operation_id = "delete_image", tag = "images",
    params(("id" = Uuid, Path)),
    security(("bearer" = [])),
    responses(CatalogDeleteResponses)
)]
pub async fn delete(
    Session(user): Session,
    State(AppState { pool, images, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    images::delete(&pool, &images, &user, id).await?;
    Ok(Deleted)
}
