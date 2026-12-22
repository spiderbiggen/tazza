use crate::AppState;
use crate::application::catalog;
use crate::error::Error;
use axum::Json;
use axum::extract::State;
use data::models;
use serde::Serialize;
use utoipa::ToSchema;
use uuid::Uuid;

/// How a grinder is set: one numbered dial, clicks, or a coarse and a fine dial.
#[derive(Clone, Copy, Serialize, ToSchema)]
#[serde(rename_all = "snake_case")]
pub enum SettingType {
    Single,
    Clicks,
    CoarseFine,
}

impl From<models::SettingType> for SettingType {
    fn from(value: models::SettingType) -> Self {
        match value {
            models::SettingType::Single => Self::Single,
            models::SettingType::Clicks => Self::Clicks,
            models::SettingType::CoarseFine => Self::CoarseFine,
        }
    }
}

/// Whether a lower or a higher setting is finer, on every dial of the grinder.
#[derive(Clone, Copy, Serialize, ToSchema)]
#[serde(rename_all = "snake_case")]
pub enum FinerIs {
    Lower,
    Higher,
}

impl From<models::FinerIs> for FinerIs {
    fn from(value: models::FinerIs) -> Self {
        match value {
            models::FinerIs::Lower => Self::Lower,
            models::FinerIs::Higher => Self::Higher,
        }
    }
}

/// The settings a dial has.
#[derive(Serialize, ToSchema)]
pub struct DialRange {
    min: f64,
    max: f64,
    step: f64,
}

/// A grinder model, shared by everyone who owns one.
#[derive(Serialize, ToSchema)]
pub struct Grinder {
    id: Uuid,
    brand: String,
    name: String,
    /// Other names the same machine is sold under.
    #[serde(skip_serializing_if = "Vec::is_empty")]
    aliases: Vec<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    burr_tag: Option<String>,
    setting_type: SettingType,
    finer_is: FinerIs,
    /// The range of `grind.main`.
    main: DialRange,
    /// The range of `grind.fine`, only for `coarse_fine`.
    #[serde(skip_serializing_if = "Option::is_none")]
    fine: Option<DialRange>,
}

impl From<models::Grinder> for Grinder {
    fn from(grinder: models::Grinder) -> Self {
        let fine = match (grinder.min_fine, grinder.max_fine, grinder.step_fine) {
            (Some(min), Some(max), Some(step)) => Some(DialRange { min, max, step }),
            _ => None,
        };
        Self {
            id: grinder.id,
            brand: grinder.brand,
            name: grinder.name,
            aliases: grinder.aliases,
            burr_tag: grinder.burr_tag,
            setting_type: grinder.setting_type.into(),
            finer_is: grinder.finer_is.into(),
            main: DialRange {
                min: grinder.min_main,
                max: grinder.max_main,
                step: grinder.step_main,
            },
            fine,
        }
    }
}

/// List the grinder models.
#[utoipa::path(get, path = "/v1/grinders", operation_id = "list_grinders", tag = "catalog", responses((status = 200, body = Vec<Grinder>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
) -> Result<Json<Vec<Grinder>>, Error> {
    let grinders = catalog::list_grinders(&pool).await?;
    Ok(Json(grinders.into_iter().map(Into::into).collect()))
}
