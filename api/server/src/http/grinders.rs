use crate::AppState;
use crate::application::catalog::{self, CatalogKind};
use crate::error::{Error, ErrorBody};
use crate::http::session::{EditedAt, Editor};
use crate::http::{CatalogDeleteResponses, Deleted, ListQuery, put_response};
use axum::Json;
use axum::extract::{Path, Query, State};
use axum::http::StatusCode;
use data::models;
use serde::{Deserialize, Serialize};
use utoipa::ToSchema;
use uuid::Uuid;

/// How a grinder is set: one numbered dial, clicks, or a coarse and a fine dial.
#[derive(Clone, Copy, Deserialize, Serialize, ToSchema)]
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

impl From<SettingType> for models::SettingType {
    fn from(value: SettingType) -> Self {
        match value {
            SettingType::Single => Self::Single,
            SettingType::Clicks => Self::Clicks,
            SettingType::CoarseFine => Self::CoarseFine,
        }
    }
}

/// Whether a lower or a higher setting is finer, on every dial of the grinder.
#[derive(Clone, Copy, Deserialize, Serialize, ToSchema)]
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

impl From<FinerIs> for models::FinerIs {
    fn from(value: FinerIs) -> Self {
        match value {
            FinerIs::Lower => Self::Lower,
            FinerIs::Higher => Self::Higher,
        }
    }
}

/// The settings a dial has.
#[derive(Deserialize, Serialize, ToSchema)]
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
    /// The user who added it. Left out for a built-in model.
    #[serde(skip_serializing_if = "Option::is_none")]
    created_by: Option<Uuid>,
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
            created_by: grinder.created_by,
        }
    }
}

/// The editable fields of a grinder model.
#[derive(Deserialize, ToSchema)]
pub struct GrinderFields {
    brand: String,
    name: String,
    /// Other names the same machine is sold under.
    #[serde(default)]
    aliases: Vec<String>,
    burr_tag: Option<String>,
    setting_type: SettingType,
    finer_is: FinerIs,
    main: DialRange,
    /// Required for `coarse_fine`, and not allowed for others.
    fine: Option<DialRange>,
}

impl From<GrinderFields> for models::GrinderFields {
    fn from(fields: GrinderFields) -> Self {
        Self {
            brand: fields.brand,
            name: fields.name,
            aliases: fields.aliases,
            burr_tag: fields.burr_tag,
            setting_type: fields.setting_type.into(),
            finer_is: fields.finer_is.into(),
            min_main: fields.main.min,
            max_main: fields.main.max,
            step_main: fields.main.step,
            min_fine: fields.fine.as_ref().map(|fine| fine.min),
            max_fine: fields.fine.as_ref().map(|fine| fine.max),
            step_fine: fields.fine.as_ref().map(|fine| fine.step),
        }
    }
}

/// List the grinder models.
#[utoipa::path(get, path = "/api/v1/grinders", operation_id = "list_grinders", tag = "catalog", params(ListQuery), responses((status = 200, body = Vec<Grinder>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<ListQuery>,
) -> Result<Json<Vec<Grinder>>, Error> {
    let grinders = catalog::list_grinders(&pool, &query.into()).await?;
    Ok(Json(grinders.into_iter().map(Into::into).collect()))
}

/// Get one grinder model.
#[utoipa::path(
    get,
    path = "/api/v1/grinders/{id}", operation_id = "get_grinder", tag = "catalog",
    params(("id" = Uuid, Path)),
    responses((status = 200, body = Grinder), (status = 404, body = ErrorBody))
)]
pub async fn get(
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Json<Grinder>, Error> {
    Ok(Json(catalog::get_grinder(&pool, id).await?.into()))
}

/// Add a grinder model to the shared catalog, or replace the one with this id.
///
/// The body is the whole model: an optional field that is left out is cleared. Replacing is
/// allowed for admins, and for its creator until someone else uses it. The id of a deleted model
/// responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/grinders/{id}", operation_id = "put_grinder", tag = "catalog",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = GrinderFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = Grinder),
        (status = 201, description = "Created", body = Grinder),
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
    Json(request): Json<GrinderFields>,
) -> Result<(StatusCode, Json<Grinder>), Error> {
    let grinder = catalog::put_grinder(&pool, &edit, id, request.into()).await?;
    Ok(put_response(grinder))
}

/// Delete a grinder model from the shared catalog.
///
/// The rules for replacing it apply, and no one's gear or recipe may refer to it anymore.
#[utoipa::path(
    delete,
    path = "/api/v1/grinders/{id}", operation_id = "delete_grinder", tag = "catalog",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(CatalogDeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    catalog::delete(&pool, &edit, CatalogKind::Grinder, id).await?;
    Ok(Deleted)
}
