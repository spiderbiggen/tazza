use crate::AppState;
use crate::application::recipes;
use crate::error::{Error, ErrorBody};
use crate::http::methods::{Method, MethodCategory};
use crate::http::session::{EditedAt, Editor, Session};
use crate::http::{DeleteResponses, Deleted, ListQuery, put_response};
use axum::Json;
use axum::extract::{Path, Query, State};
use axum::http::StatusCode;
use data::models;
use serde::Deserialize;
use utoipa::ToSchema;
use uuid::Uuid;

/// The editable fields of a brew method of the caller's own.
#[derive(Deserialize, ToSchema)]
pub struct MethodFields {
    name: String,
    category: MethodCategory,
}

impl From<MethodFields> for models::MethodFields {
    fn from(fields: MethodFields) -> Self {
        Self {
            name: fields.name,
            category: fields.category.into(),
        }
    }
}

/// List the caller's own brew methods, without the built-in ones.
#[utoipa::path(
    get,
    path = "/api/v1/me/methods", operation_id = "list_user_methods", tag = "recipes", params(ListQuery),
    security(("bearer" = [])),
    responses((status = 200, body = Vec<Method>), (status = 401, body = ErrorBody))
)]
pub async fn list(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<ListQuery>,
) -> Result<Json<Vec<Method>>, Error> {
    let methods = recipes::list_methods(&pool, &user, query.changed_since()).await?;
    Ok(Json(methods.into_iter().map(Into::into).collect()))
}

/// Add a brew method, or replace the one with this id.
///
/// A method that is built in, deleted or belongs to someone else responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/me/methods/{id}", operation_id = "put_user_method", tag = "recipes",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = MethodFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = Method),
        (status = 201, description = "Created", body = Method),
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
    Json(request): Json<MethodFields>,
) -> Result<(StatusCode, Json<Method>), Error> {
    let method = recipes::put_method(&pool, &edit, id, request.into()).await?;
    Ok(put_response(method))
}

/// Delete one of the caller's own brew methods. Its recipes and brews stay as they are.
#[utoipa::path(
    delete,
    path = "/api/v1/me/methods/{id}", operation_id = "delete_user_method", tag = "recipes",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(DeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    recipes::delete_method(&pool, &edit, id).await?;
    Ok(Deleted)
}
