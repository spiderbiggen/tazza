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

/// A brewer the caller owns.
#[derive(Serialize, ToSchema)]
pub struct UserBrewer {
    id: Uuid,
    /// The model, from `GET /api/v1/brewers`.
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
    /// The model, from `GET /api/v1/brewers`. It cannot change once the brewer exists.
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
    path = "/api/v1/me/brewers", operation_id = "list_user_brewers", tag = "gear", params(ListQuery),
    security(("bearer" = [])),
    responses((status = 200, body = Vec<UserBrewer>), (status = 401, body = ErrorBody))
)]
pub async fn list(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<ListQuery>,
) -> Result<Json<Vec<UserBrewer>>, Error> {
    let brewers = gear::list_brewers(&pool, &user, query.changed_since()).await?;
    Ok(Json(brewers.into_iter().map(Into::into).collect()))
}

/// Add a brewer to the caller's gear, or replace the one with this id.
///
/// The body is the whole brewer: an optional field that is left out is cleared. A brewer that is
/// deleted or belongs to someone else responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/me/brewers/{id}", operation_id = "put_user_brewer", tag = "gear",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = UserBrewerFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = UserBrewer),
        (status = 201, description = "Created", body = UserBrewer),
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
    Json(request): Json<UserBrewerFields>,
) -> Result<(StatusCode, Json<UserBrewer>), Error> {
    let brewer = gear::put_brewer(&pool, &edit, id, request.into()).await?;
    Ok(put_response(brewer))
}

/// Delete one of the caller's brewers. Its brews stay as they are.
#[utoipa::path(
    delete,
    path = "/api/v1/me/brewers/{id}", operation_id = "delete_user_brewer", tag = "gear",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(DeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    gear::delete_brewer(&pool, &edit, id).await?;
    Ok(Deleted)
}
