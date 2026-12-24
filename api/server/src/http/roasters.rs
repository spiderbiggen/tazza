use crate::AppState;
use crate::application::catalog::{self, CatalogKind};
use crate::error::{Error, ErrorBody};
use crate::http::session::{EditedAt, Editor};
use crate::http::{CatalogDeleteResponses, Deleted, ListQuery, put_response};
use axum::Json;
use axum::extract::{Path, Query, State};
use axum::http::StatusCode;
use data::models;
use jiff::Timestamp;
use serde::{Deserialize, Serialize};
use utoipa::ToSchema;
use uuid::Uuid;

#[derive(Serialize, ToSchema)]
pub struct Roaster {
    id: Uuid,
    name: String,
    #[serde(skip_serializing_if = "Option::is_none")]
    country: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    website: Option<String>,
    /// The logo, see `GET /api/v1/images/{id}`.
    #[serde(skip_serializing_if = "Option::is_none")]
    logo_image_id: Option<Uuid>,
    created_by: Uuid,
    #[schema(value_type = String, format = DateTime)]
    created_at: Timestamp,
    #[schema(value_type = String, format = DateTime)]
    updated_at: Timestamp,
}

impl From<models::Roaster> for Roaster {
    fn from(roaster: models::Roaster) -> Self {
        Self {
            id: roaster.id,
            name: roaster.name,
            country: roaster.country,
            website: roaster.website,
            logo_image_id: roaster.logo_image_id,
            created_by: roaster.created_by,
            created_at: roaster.created_at.to_jiff(),
            updated_at: roaster.updated_at.to_jiff(),
        }
    }
}

/// The editable fields of a roaster.
#[derive(Deserialize, ToSchema)]
pub struct RoasterFields {
    name: String,
    country: Option<String>,
    website: Option<String>,
    /// A picture from `POST /api/v1/images`.
    logo_image_id: Option<Uuid>,
}

impl From<RoasterFields> for models::RoasterFields {
    fn from(fields: RoasterFields) -> Self {
        Self {
            name: fields.name,
            country: fields.country,
            website: fields.website,
            logo_image_id: fields.logo_image_id,
        }
    }
}

/// List roasters.
#[utoipa::path(get, path = "/api/v1/roasters", operation_id = "list_roasters", tag = "catalog", params(ListQuery), responses((status = 200, body = Vec<Roaster>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<ListQuery>,
) -> Result<Json<Vec<Roaster>>, Error> {
    let roasters = catalog::list_roasters(&pool, &query.into()).await?;
    Ok(Json(roasters.into_iter().map(Into::into).collect()))
}

/// Get one roaster.
#[utoipa::path(
    get,
    path = "/api/v1/roasters/{id}", operation_id = "get_roaster", tag = "catalog",
    params(("id" = Uuid, Path)),
    responses((status = 200, body = Roaster), (status = 404, body = ErrorBody))
)]
pub async fn get(
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Json<Roaster>, Error> {
    Ok(Json(catalog::get_roaster(&pool, id).await?.into()))
}

/// Add a roaster to the shared catalog, or replace the one with this id.
///
/// The body is the whole roaster: an optional field that is left out is cleared. Replacing is allowed
/// for admins, and for its creator until someone else uses it. The id of a deleted roaster responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/roasters/{id}", operation_id = "put_roaster", tag = "catalog",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = RoasterFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = Roaster),
        (status = 201, description = "Created", body = Roaster),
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
    Json(request): Json<RoasterFields>,
) -> Result<(StatusCode, Json<Roaster>), Error> {
    let roaster = catalog::put_roaster(&pool, &edit, id, request.into()).await?;
    Ok(put_response(roaster))
}

/// Delete a roaster from the shared catalog.
///
/// The rules for replacing it apply, and no bean may refer to it anymore.
#[utoipa::path(
    delete,
    path = "/api/v1/roasters/{id}", operation_id = "delete_roaster", tag = "catalog",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(CatalogDeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    catalog::delete(&pool, &edit, CatalogKind::Roaster, id).await?;
    Ok(Deleted)
}
