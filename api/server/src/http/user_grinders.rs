use crate::AppState;
use crate::application::gear;
use crate::error::{Error, ErrorBody};
use crate::http::session::{EditedAt, Editor, Session};
use crate::http::{DeleteResponses, Deleted, ListQuery, put_response};
use axum::Json;
use axum::extract::{Path, Query, State};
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
    /// The model, from `GET /api/v1/grinders`.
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
    /// The model, from `GET /api/v1/grinders`. It cannot change once the grinder exists.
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
    path = "/api/v1/me/grinders", operation_id = "list_user_grinders", tag = "gear", params(ListQuery),
    security(("bearer" = [])),
    responses((status = 200, body = Vec<UserGrinder>), (status = 401, body = ErrorBody))
)]
pub async fn list(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<ListQuery>,
) -> Result<Json<Vec<UserGrinder>>, Error> {
    let grinders = gear::list_grinders(&pool, &user, query.changed_since()).await?;
    Ok(Json(grinders.into_iter().map(Into::into).collect()))
}

/// Add a grinder to the caller's gear, or replace the one with this id.
///
/// The body is the whole grinder: an optional field that is left out is cleared. A grinder that is
/// deleted or belongs to someone else responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/me/grinders/{id}", operation_id = "put_user_grinder", tag = "gear",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = UserGrinderFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = UserGrinder),
        (status = 201, description = "Created", body = UserGrinder),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody),
        (status = 409, description = "A later edit is stored", body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn put(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
    Json(request): Json<UserGrinderFields>,
) -> Result<(StatusCode, Json<UserGrinder>), Error> {
    let grinder = gear::put_grinder(&pool, &edit, id, request.into()).await?;
    Ok(put_response(grinder))
}

/// Delete one of the caller's grinders. Its brews stay as they are.
#[utoipa::path(
    delete,
    path = "/api/v1/me/grinders/{id}", operation_id = "delete_user_grinder", tag = "gear",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(DeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    gear::delete_grinder(&pool, &edit, id).await?;
    Ok(Deleted)
}
