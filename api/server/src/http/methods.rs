use crate::AppState;
use crate::application::catalog;
use crate::error::Error;
use crate::http::ListQuery;
use axum::Json;
use axum::extract::{Query, State};
use data::models;
use serde::{Deserialize, Serialize};
use utoipa::ToSchema;
use uuid::Uuid;

/// Groups methods that brew alike.
#[derive(Clone, Copy, Deserialize, Serialize, ToSchema)]
#[serde(rename_all = "snake_case")]
pub enum MethodCategory {
    Espresso,
    Filter,
    Immersion,
    Other,
}

impl From<models::MethodCategory> for MethodCategory {
    fn from(value: models::MethodCategory) -> Self {
        match value {
            models::MethodCategory::Espresso => Self::Espresso,
            models::MethodCategory::Filter => Self::Filter,
            models::MethodCategory::Immersion => Self::Immersion,
            models::MethodCategory::Other => Self::Other,
        }
    }
}

impl From<MethodCategory> for models::MethodCategory {
    fn from(value: MethodCategory) -> Self {
        match value {
            MethodCategory::Espresso => Self::Espresso,
            MethodCategory::Filter => Self::Filter,
            MethodCategory::Immersion => Self::Immersion,
            MethodCategory::Other => Self::Other,
        }
    }
}

/// A brew method.
#[derive(Serialize, ToSchema)]
pub struct Method {
    id: Uuid,
    name: String,
    category: MethodCategory,
}

impl From<models::Method> for Method {
    fn from(method: models::Method) -> Self {
        Self {
            id: method.id,
            name: method.name,
            category: method.category.into(),
        }
    }
}

/// List the built-in brew methods.
#[utoipa::path(get, path = "/api/v1/methods", operation_id = "list_methods", tag = "catalog", params(ListQuery), responses((status = 200, body = Vec<Method>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<ListQuery>,
) -> Result<Json<Vec<Method>>, Error> {
    let methods = catalog::list_methods(&pool, query.changed_since()).await?;
    Ok(Json(methods.into_iter().map(Into::into).collect()))
}
