use crate::AppState;
use crate::application::catalog;
use crate::error::Error;
use crate::http::methods::MethodCategory;
use axum::Json;
use axum::extract::State;
use data::models;
use serde::Serialize;
use utoipa::ToSchema;
use uuid::Uuid;

/// Whether the temperature a brewer brews at is known: `none` when nobody knows it, `fixed` when it
/// has one setting, and `adjustable` when the user chooses it, also with a kettle.
#[derive(Clone, Copy, Serialize, ToSchema)]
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
        }
    }
}

/// List the brewer models.
#[utoipa::path(get, path = "/v1/brewers", operation_id = "list_brewers", tag = "catalog", responses((status = 200, body = Vec<Brewer>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
) -> Result<Json<Vec<Brewer>>, Error> {
    let brewers = catalog::list_brewers(&pool).await?;
    Ok(Json(brewers.into_iter().map(Into::into).collect()))
}
