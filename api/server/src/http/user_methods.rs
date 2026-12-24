use crate::AppState;
use crate::application::recipes;
use crate::error::{Error, ErrorBody};
use crate::http::methods::{Method, MethodCategory};
use crate::http::session::Session;
use crate::http::{DeleteResponses, Deleted, put_response};
use axum::Json;
use axum::extract::{Path, State};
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
    path = "/v1/me/methods", operation_id = "list_user_methods", tag = "recipes",
    security(("bearer" = [])),
    responses((status = 200, body = Vec<Method>), (status = 401, body = ErrorBody))
)]
pub async fn list(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
) -> Result<Json<Vec<Method>>, Error> {
    let methods = recipes::list_methods(&pool, &user).await?;
    Ok(Json(methods.into_iter().map(Into::into).collect()))
}

/// Add a brew method, or replace the one with this id.
///
/// A method that is built in, deleted or belongs to someone else responds 404.
#[utoipa::path(
    put,
    path = "/v1/me/methods/{id}", operation_id = "put_user_method", tag = "recipes",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`.")),
    request_body = MethodFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = Method),
        (status = 201, description = "Created", body = Method),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn put(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
    Json(request): Json<MethodFields>,
) -> Result<(StatusCode, Json<Method>), Error> {
    let method = recipes::put_method(&pool, &user, id, request.into()).await?;
    Ok(put_response(method))
}

/// Delete one of the caller's own brew methods. Its recipes and brews stay as they are.
#[utoipa::path(
    delete,
    path = "/v1/me/methods/{id}", operation_id = "delete_user_method", tag = "recipes",
    params(("id" = Uuid, Path)),
    security(("bearer" = [])),
    responses(DeleteResponses)
)]
pub async fn delete(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    recipes::delete_method(&pool, &user, id).await?;
    Ok(Deleted)
}
