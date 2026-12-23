use crate::AppState;
use crate::application::gear;
use crate::error::{Error, ErrorBody};
use crate::http::put_response;
use crate::http::session::Session;
use axum::Json;
use axum::extract::{Path, State};
use axum::http::StatusCode;
use data::models;
use jiff::Timestamp;
use serde::{Deserialize, Serialize};
use utoipa::ToSchema;
use uuid::Uuid;

/// A brewer the caller owns.
#[derive(Serialize, ToSchema)]
pub struct UserBrewer {
    id: Uuid,
    /// The model, from `GET /v1/brewers`.
    brewer_id: Uuid,
    #[serde(skip_serializing_if = "Option::is_none")]
    nickname: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    notes: Option<String>,
    #[schema(value_type = String, format = DateTime)]
    created_at: Timestamp,
    #[schema(value_type = String, format = DateTime)]
    updated_at: Timestamp,
}

impl From<models::UserBrewer> for UserBrewer {
    fn from(brewer: models::UserBrewer) -> Self {
        Self {
            id: brewer.id,
            brewer_id: brewer.brewer_id,
            nickname: brewer.nickname,
            notes: brewer.notes,
            created_at: brewer.created_at.to_jiff(),
            updated_at: brewer.updated_at.to_jiff(),
        }
    }
}

/// The fields of a brewer the caller owns.
#[derive(Deserialize, ToSchema)]
pub struct UserBrewerFields {
    /// The model, from `GET /v1/brewers`. It cannot change once the brewer exists.
    brewer_id: Uuid,
    nickname: Option<String>,
    notes: Option<String>,
}

impl From<UserBrewerFields> for models::UserBrewerFields {
    fn from(fields: UserBrewerFields) -> Self {
        Self {
            brewer_id: fields.brewer_id,
            nickname: fields.nickname,
            notes: fields.notes,
        }
    }
}

/// List the caller's brewers.
#[utoipa::path(
    get,
    path = "/v1/me/brewers", operation_id = "list_user_brewers", tag = "gear",
    security(("bearer" = [])),
    responses((status = 200, body = Vec<UserBrewer>), (status = 401, body = ErrorBody))
)]
pub async fn list(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
) -> Result<Json<Vec<UserBrewer>>, Error> {
    let brewers = gear::list_brewers(&pool, &user).await?;
    Ok(Json(brewers.into_iter().map(Into::into).collect()))
}

/// Add a brewer to the caller's gear, or replace the one with this id.
///
/// The body is the whole brewer: an optional field that is left out is cleared. A brewer that is
/// deleted or belongs to someone else responds 404.
#[utoipa::path(
    put,
    path = "/v1/me/brewers/{id}", operation_id = "put_user_brewer", tag = "gear",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`.")),
    request_body = UserBrewerFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = UserBrewer),
        (status = 201, description = "Created", body = UserBrewer),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn put(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
    Json(request): Json<UserBrewerFields>,
) -> Result<(StatusCode, Json<UserBrewer>), Error> {
    let brewer = gear::put_brewer(&pool, &user, id, request.into()).await?;
    Ok(put_response(brewer))
}

/// Delete one of the caller's brewers. Its brews stay as they are.
#[utoipa::path(
    delete,
    path = "/v1/me/brewers/{id}", operation_id = "delete_user_brewer", tag = "gear",
    params(("id" = Uuid, Path)),
    security(("bearer" = [])),
    responses(
        (status = 204, description = "Deleted"),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody),
    )
)]
pub async fn delete(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<StatusCode, Error> {
    gear::delete_brewer(&pool, &user, id).await?;
    Ok(StatusCode::NO_CONTENT)
}
