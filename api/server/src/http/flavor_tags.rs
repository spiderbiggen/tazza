use crate::AppState;
use crate::application::catalog;
use crate::error::Error;
use axum::Json;
use axum::extract::State;
use data::models;
use serde::Serialize;
use utoipa::ToSchema;

#[derive(Serialize, ToSchema)]
pub struct FlavorTag {
    /// Stable slug, e.g. `nutty_cocoa`.
    id: String,
    name: String,
}

impl From<models::FlavorTag> for FlavorTag {
    fn from(tag: models::FlavorTag) -> Self {
        Self {
            id: tag.id,
            name: tag.name,
        }
    }
}

/// List the fixed flavour tags beans can carry.
#[utoipa::path(get, path = "/api/v1/flavor-tags", operation_id = "list_flavor_tags", tag = "catalog", responses((status = 200, body = Vec<FlavorTag>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
) -> Result<Json<Vec<FlavorTag>>, Error> {
    let tags = catalog::list_flavor_tags(&pool).await?;
    Ok(Json(tags.into_iter().map(Into::into).collect()))
}
