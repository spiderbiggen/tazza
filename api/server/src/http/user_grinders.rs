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

/// A grinder the caller owns.
#[derive(Serialize, ToSchema)]
pub struct UserGrinder {
    id: Uuid,
    /// The model, from `GET /v1/grinders`.
    grinder_id: Uuid,
    #[serde(skip_serializing_if = "Option::is_none")]
    nickname: Option<String>,
    /// When the burrs were last moved. Settings from before do not compare with later ones.
    #[serde(skip_serializing_if = "Option::is_none")]
    #[schema(value_type = Option<String>, format = DateTime)]
    calibrated_at: Option<Timestamp>,
    #[serde(skip_serializing_if = "Option::is_none")]
    notes: Option<String>,
    #[schema(value_type = String, format = DateTime)]
    created_at: Timestamp,
    #[schema(value_type = String, format = DateTime)]
    updated_at: Timestamp,
}

impl From<models::UserGrinder> for UserGrinder {
    fn from(grinder: models::UserGrinder) -> Self {
        Self {
            id: grinder.id,
            grinder_id: grinder.grinder_id,
            nickname: grinder.nickname,
            calibrated_at: grinder.calibrated_at.map(data::Timestamp::to_jiff),
            notes: grinder.notes,
            created_at: grinder.created_at.to_jiff(),
            updated_at: grinder.updated_at.to_jiff(),
        }
    }
}

/// The fields of a grinder the caller owns.
#[derive(Deserialize, ToSchema)]
pub struct UserGrinderFields {
    /// The model, from `GET /v1/grinders`. It cannot change once the grinder exists.
    grinder_id: Uuid,
    nickname: Option<String>,
    /// When the burrs were last moved. Settings from before do not compare with later ones.
    #[schema(value_type = Option<String>, format = DateTime)]
    calibrated_at: Option<Timestamp>,
    notes: Option<String>,
}

impl From<UserGrinderFields> for models::UserGrinderFields {
    fn from(fields: UserGrinderFields) -> Self {
        Self {
            grinder_id: fields.grinder_id,
            nickname: fields.nickname,
            calibrated_at: fields.calibrated_at.map(Into::into),
            notes: fields.notes,
        }
    }
}

/// List the caller's grinders.
#[utoipa::path(
    get,
    path = "/v1/me/grinders", operation_id = "list_user_grinders", tag = "gear",
    security(("bearer" = [])),
    responses((status = 200, body = Vec<UserGrinder>), (status = 401, body = ErrorBody))
)]
pub async fn list(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
) -> Result<Json<Vec<UserGrinder>>, Error> {
    let grinders = gear::list_grinders(&pool, &user).await?;
    Ok(Json(grinders.into_iter().map(Into::into).collect()))
}

/// Add a grinder to the caller's gear, or replace the one with this id.
///
/// The body is the whole grinder: an optional field that is left out is cleared. A grinder that is
/// deleted or belongs to someone else responds 404.
#[utoipa::path(
    put,
    path = "/v1/me/grinders/{id}", operation_id = "put_user_grinder", tag = "gear",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`.")),
    request_body = UserGrinderFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = UserGrinder),
        (status = 201, description = "Created", body = UserGrinder),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn put(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
    Json(request): Json<UserGrinderFields>,
) -> Result<(StatusCode, Json<UserGrinder>), Error> {
    let grinder = gear::put_grinder(&pool, &user, id, request.into()).await?;
    Ok(put_response(grinder))
}

/// Delete one of the caller's grinders. Its brews stay as they are.
#[utoipa::path(
    delete,
    path = "/v1/me/grinders/{id}", operation_id = "delete_user_grinder", tag = "gear",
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
    gear::delete_grinder(&pool, &user, id).await?;
    Ok(StatusCode::NO_CONTENT)
}
