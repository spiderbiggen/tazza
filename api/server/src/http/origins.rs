use crate::AppState;
use crate::application::catalog;
use crate::error::Error;
use crate::http::beans::parse_words;
use axum::Json;
use axum::extract::{Query, State};
use data::models;
use serde::{Deserialize, Serialize};
use utoipa::{IntoParams, ToSchema};

/// A country that coffee comes from, or a region of it.
#[derive(Serialize, ToSchema)]
pub struct Origin {
    country: String,
    /// Left out for the country itself.
    #[serde(skip_serializing_if = "Option::is_none")]
    region: Option<String>,
}

impl From<models::Origin> for Origin {
    fn from(origin: models::Origin) -> Self {
        Self {
            country: origin.country,
            region: origin.region,
        }
    }
}

#[derive(Deserialize, IntoParams)]
#[into_params(parameter_in = Query)]
pub struct OriginQuery {
    /// Only origins that have each of these words in their country or region, ignoring case and
    /// accents.
    q: Option<String>,
}

/// List the known origins of coffee, by country, optionally only those that match a search.
///
/// They help to enter a bean, which may also have an origin that is not listed.
#[utoipa::path(get, path = "/api/v1/origins", operation_id = "list_origins", tag = "catalog", params(OriginQuery), responses((status = 200, body = Vec<Origin>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<OriginQuery>,
) -> Result<Json<Vec<Origin>>, Error> {
    let words = parse_words(query.q.as_deref());
    let origins = catalog::list_origins(&pool, words.as_deref()).await?;
    Ok(Json(origins.into_iter().map(Into::into).collect()))
}
