use crate::AppState;
use crate::application::catalog::{self, CatalogKind};
use crate::error::{Error, ErrorBody};
use crate::http::methods::MethodCategory;
use crate::http::session::{EditedAt, Editor};
use crate::http::{CatalogDeleteResponses, Deleted, ListQuery, put_response};
use axum::Json;
use axum::extract::{Path, Query, State};
use axum::http::StatusCode;
use data::models;
use serde::{Deserialize, Serialize};
use utoipa::ToSchema;
use uuid::Uuid;

/// Whether the temperature a brewer brews at is known: `none` when nobody knows it, `fixed` when it
/// has one setting, and `adjustable` when the user chooses it, also with a kettle.
#[derive(Clone, Copy, Deserialize, Serialize, ToSchema)]
#[serde(rename_all = "snake_case")]
pub enum TempControl {
    None,
    Fixed,
    Adjustable,
}

impl From<models::TempControl> for TempControl {
    fn from(value: models::TempControl) -> Self {
        match value {
            models::TempControl::None => Self::None,
            models::TempControl::Fixed => Self::Fixed,
            models::TempControl::Adjustable => Self::Adjustable,
        }
    }
}

impl From<TempControl> for models::TempControl {
    fn from(value: TempControl) -> Self {
        match value {
            TempControl::None => Self::None,
            TempControl::Fixed => Self::Fixed,
            TempControl::Adjustable => Self::Adjustable,
        }
    }
}

/// A brewer model, shared by everyone who owns one.
#[derive(Serialize, ToSchema)]
pub struct Brewer {
    id: Uuid,
    brand: String,
    name: String,
    /// Other names the same brewer is sold under.
    #[serde(skip_serializing_if = "Vec::is_empty")]
    aliases: Vec<String>,
    /// The kind of methods it is for.
    category: MethodCategory,
    temp_control: TempControl,
    #[serde(skip_serializing_if = "Option::is_none")]
    notes: Option<String>,
    /// The user who added it. Left out for a built-in model.
    #[serde(skip_serializing_if = "Option::is_none")]
    created_by: Option<Uuid>,
}

impl From<models::Brewer> for Brewer {
    fn from(brewer: models::Brewer) -> Self {
        Self {
            id: brewer.id,
            brand: brewer.brand,
            name: brewer.name,
            aliases: brewer.aliases,
            category: brewer.category.into(),
            temp_control: brewer.temp_control.into(),
            notes: brewer.notes,
            created_by: brewer.created_by,
        }
    }
}

/// The editable fields of a brewer model.
#[derive(Deserialize, ToSchema)]
pub struct BrewerFields {
    brand: String,
    name: String,
    /// Other names the same brewer is sold under.
    #[serde(default)]
    aliases: Vec<String>,
    category: MethodCategory,
    temp_control: TempControl,
    notes: Option<String>,
}

impl From<BrewerFields> for models::BrewerFields {
    fn from(fields: BrewerFields) -> Self {
        Self {
            brand: fields.brand,
            name: fields.name,
            aliases: fields.aliases,
            category: fields.category.into(),
            temp_control: fields.temp_control.into(),
            notes: fields.notes,
        }
    }
}

/// List the brewer models.
#[utoipa::path(get, path = "/api/v1/brewers", operation_id = "list_brewers", tag = "catalog", params(ListQuery), responses((status = 200, body = Vec<Brewer>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<ListQuery>,
) -> Result<Json<Vec<Brewer>>, Error> {
    let brewers = catalog::list_brewers(&pool, &query.into()).await?;
    Ok(Json(brewers.into_iter().map(Into::into).collect()))
}

/// Get one brewer model.
#[utoipa::path(
    get,
    path = "/api/v1/brewers/{id}", operation_id = "get_brewer", tag = "catalog",
    params(("id" = Uuid, Path)),
    responses((status = 200, body = Brewer), (status = 404, body = ErrorBody))
)]
pub async fn get(
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Json<Brewer>, Error> {
    Ok(Json(catalog::get_brewer(&pool, id).await?.into()))
}

/// Add a brewer model to the shared catalog, or replace the one with this id.
///
/// The body is the whole model: an optional field that is left out is cleared. Replacing is
/// allowed for admins, and for its creator until someone else uses it. The id of a deleted model
/// responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/brewers/{id}", operation_id = "put_brewer", tag = "catalog",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = BrewerFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = Brewer),
        (status = 201, description = "Created", body = Brewer),
        (status = 401, body = ErrorBody),
        (status = 403, body = ErrorBody),
        (status = 404, body = ErrorBody),
        (status = 409, description = "A later edit is stored", body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn put(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
    Json(request): Json<BrewerFields>,
) -> Result<(StatusCode, Json<Brewer>), Error> {
    let brewer = catalog::put_brewer(&pool, &edit, id, request.into()).await?;
    Ok(put_response(brewer))
}

/// Delete a brewer model from the shared catalog.
///
/// The rules for replacing it apply, and no one's gear or recipe may refer to it anymore.
#[utoipa::path(
    delete,
    path = "/api/v1/brewers/{id}", operation_id = "delete_brewer", tag = "catalog",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(CatalogDeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    catalog::delete(&pool, &edit, CatalogKind::Brewer, id).await?;
    Ok(Deleted)
}
