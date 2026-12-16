use crate::AppState;
use crate::application::catalog;
use crate::error::{Error, ErrorBody};
use crate::http::session::Session;
use axum::Json;
use axum::extract::{Path, State};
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
            created_by: roaster.created_by,
            created_at: roaster.created_at.to_jiff(),
            updated_at: roaster.updated_at.to_jiff(),
        }
    }
}

#[derive(Deserialize, ToSchema)]
pub struct NewRoaster {
    /// Client-generated `UUIDv7`.
    id: Uuid,
    name: String,
    country: Option<String>,
    website: Option<String>,
}

/// List roasters.
#[utoipa::path(get, path = "/v1/roasters", operation_id = "list_roasters", tag = "catalog", responses((status = 200, body = Vec<Roaster>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
) -> Result<Json<Vec<Roaster>>, Error> {
    let roasters = catalog::list_roasters(&pool).await?;
    Ok(Json(roasters.into_iter().map(Into::into).collect()))
}

/// Get one roaster.
#[utoipa::path(
    get,
    path = "/v1/roasters/{id}", operation_id = "get_roaster", tag = "catalog",
    params(("id" = Uuid, Path)),
    responses((status = 200, body = Roaster), (status = 404, body = ErrorBody))
)]
pub async fn get(
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Json<Roaster>, Error> {
    Ok(Json(catalog::get_roaster(&pool, id).await?.into()))
}

/// Add a roaster to the shared catalog.
#[utoipa::path(
    post,
    path = "/v1/roasters", operation_id = "create_roaster", tag = "catalog",
    request_body = NewRoaster,
    security(("bearer" = [])),
    responses(
        (status = 201, body = Roaster),
        (status = 401, body = ErrorBody),
        (status = 409, body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn create(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Json(request): Json<NewRoaster>,
) -> Result<(StatusCode, Json<Roaster>), Error> {
    let roaster = models::NewRoaster {
        id: request.id,
        name: request.name,
        country: request.country,
        website: request.website,
    };
    let roaster = catalog::create_roaster(&pool, &user, roaster).await?;
    Ok((StatusCode::CREATED, Json(roaster.into())))
}
