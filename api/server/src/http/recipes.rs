use crate::AppState;
use crate::application::recipes;
use crate::error::{Error, ErrorBody};
use crate::http::session::{EditedAt, Editor, Session};
use crate::http::{DeleteResponses, Deleted, put_response};
use axum::Json;
use axum::extract::{Path, Query, State};
use axum::http::StatusCode;
use data::models;
use jiff::Timestamp;
use serde::{Deserialize, Serialize};
use utoipa::{IntoParams, ToSchema};
use uuid::Uuid;

/// What to do in a step.
#[derive(Clone, Copy, Deserialize, Serialize, ToSchema)]
#[serde(rename_all = "snake_case")]
pub enum StepType {
    Bloom,
    Pour,
    Wait,
    Stir,
    Press,
    PreInfuse,
    Extract,
    Stop,
}

impl From<models::StepType> for StepType {
    fn from(value: models::StepType) -> Self {
        match value {
            models::StepType::Bloom => Self::Bloom,
            models::StepType::Pour => Self::Pour,
            models::StepType::Wait => Self::Wait,
            models::StepType::Stir => Self::Stir,
            models::StepType::Press => Self::Press,
            models::StepType::PreInfuse => Self::PreInfuse,
            models::StepType::Extract => Self::Extract,
            models::StepType::Stop => Self::Stop,
        }
    }
}

impl From<StepType> for models::StepType {
    fn from(value: StepType) -> Self {
        match value {
            StepType::Bloom => Self::Bloom,
            StepType::Pour => Self::Pour,
            StepType::Wait => Self::Wait,
            StepType::Stir => Self::Stir,
            StepType::Press => Self::Press,
            StepType::PreInfuse => Self::PreInfuse,
            StepType::Extract => Self::Extract,
            StepType::Stop => Self::Stop,
        }
    }
}

/// A step of a recipe. Steps are in order of time.
#[derive(Deserialize, Serialize, ToSchema)]
pub struct RecipeStep {
    #[serde(rename = "type")]
    step_type: StepType,
    /// Seconds after the start of the brew.
    at_s: f64,
    /// What the scale shows at the end of the step, in grams.
    #[serde(skip_serializing_if = "Option::is_none")]
    to_g: Option<f64>,
    #[serde(skip_serializing_if = "Option::is_none")]
    note: Option<String>,
}

impl From<models::RecipeStep> for RecipeStep {
    fn from(step: models::RecipeStep) -> Self {
        Self {
            step_type: step.step_type.into(),
            at_s: step.at_s,
            to_g: step.to_g,
            note: step.note,
        }
    }
}

impl From<RecipeStep> for models::RecipeStep {
    fn from(step: RecipeStep) -> Self {
        Self {
            step_type: step.step_type.into(),
            at_s: step.at_s,
            to_g: step.to_g,
            note: step.note,
        }
    }
}

/// The settings to start in on a grinder model, both inside the range of its main dial.
#[derive(Deserialize, Serialize, ToSchema)]
pub struct GrindRange {
    /// The model, from `GET /api/v1/grinders`. At most one range per model.
    grinder_id: Uuid,
    min: f64,
    max: f64,
}

impl From<models::GrindRange> for GrindRange {
    fn from(range: models::GrindRange) -> Self {
        Self {
            grinder_id: range.grinder_id,
            min: range.min_main,
            max: range.max_main,
        }
    }
}

impl From<GrindRange> for models::GrindRange {
    fn from(range: GrindRange) -> Self {
        Self {
            grinder_id: range.grinder_id,
            min_main: range.min,
            max_main: range.max,
        }
    }
}

/// The days after the roast that the coffee is at its best with a recipe.
#[derive(Deserialize, Serialize, ToSchema)]
pub struct RestWindow {
    #[schema(minimum = 0)]
    from_day: i16,
    #[schema(minimum = 0)]
    to_day: i16,
}

/// How to brew.
#[derive(Serialize, ToSchema)]
pub struct Recipe {
    id: Uuid,
    /// Ships with the app and belongs to nobody.
    is_builtin: bool,
    /// Can be read without a token.
    is_public: bool,
    name: String,
    method_id: Uuid,
    /// The bean it was made for.
    #[serde(skip_serializing_if = "Option::is_none")]
    bean_id: Option<Uuid>,
    /// The brewer model it was made for.
    #[serde(skip_serializing_if = "Option::is_none")]
    brewer_id: Option<Uuid>,
    /// Coffee in, in grams.
    dose_g: f64,
    /// Drink out for espresso and water in for other methods, in grams.
    target_g: f64,
    #[serde(skip_serializing_if = "Option::is_none")]
    water_temp_c: Option<f64>,
    /// The temperature in words, such as "just off the boil".
    #[serde(skip_serializing_if = "Option::is_none")]
    temp_note: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    time_s: Option<f64>,
    #[serde(skip_serializing_if = "Option::is_none")]
    rest: Option<RestWindow>,
    #[serde(skip_serializing_if = "Vec::is_empty")]
    steps: Vec<RecipeStep>,
    #[serde(skip_serializing_if = "Vec::is_empty")]
    grind_ranges: Vec<GrindRange>,
    #[serde(skip_serializing_if = "Option::is_none")]
    notes: Option<String>,
    #[schema(value_type = String, format = DateTime)]
    created_at: Timestamp,
    #[schema(value_type = String, format = DateTime)]
    updated_at: Timestamp,
}

impl From<models::Recipe> for Recipe {
    fn from(recipe: models::Recipe) -> Self {
        Self {
            id: recipe.id,
            is_builtin: recipe.is_builtin,
            is_public: recipe.is_public,
            name: recipe.name,
            method_id: recipe.method_id,
            bean_id: recipe.bean_id,
            brewer_id: recipe.brewer_id,
            dose_g: recipe.dose_g,
            target_g: recipe.target_g,
            water_temp_c: recipe.water_temp_c,
            temp_note: recipe.temp_note,
            time_s: recipe.time_s,
            rest: recipe
                .rest_from_day
                .zip(recipe.rest_to_day)
                .map(|(from_day, to_day)| RestWindow { from_day, to_day }),
            steps: recipe.steps.0.into_iter().map(Into::into).collect(),
            grind_ranges: recipe.grind_ranges.0.into_iter().map(Into::into).collect(),
            notes: recipe.notes,
            created_at: recipe.created_at.to_jiff(),
            updated_at: recipe.updated_at.to_jiff(),
        }
    }
}

/// The editable fields of a recipe of the caller's own.
#[derive(Deserialize, ToSchema)]
pub struct RecipeFields {
    name: String,
    /// A built-in method or one of the caller's own.
    method_id: Uuid,
    /// The bean it is for. Left out for a recipe for any bean.
    bean_id: Option<Uuid>,
    /// The brewer model it is for, from `GET /api/v1/brewers`. Left out for a recipe for any brewer.
    brewer_id: Option<Uuid>,
    /// Coffee in, in grams.
    dose_g: f64,
    /// Drink out for espresso and water in for other methods, in grams.
    target_g: f64,
    /// Not allowed for a brewer without a known temperature.
    water_temp_c: Option<f64>,
    /// The temperature in words, such as "just off the boil".
    temp_note: Option<String>,
    time_s: Option<f64>,
    rest: Option<RestWindow>,
    #[serde(default)]
    steps: Vec<RecipeStep>,
    #[serde(default)]
    grind_ranges: Vec<GrindRange>,
    notes: Option<String>,
    /// Lets anyone read it. Only for recipes with a built-in method.
    #[serde(default)]
    is_public: bool,
}

impl From<RecipeFields> for models::RecipeFields {
    fn from(fields: RecipeFields) -> Self {
        Self {
            method_id: fields.method_id,
            bean_id: fields.bean_id,
            brewer_id: fields.brewer_id,
            name: fields.name,
            dose_g: fields.dose_g,
            target_g: fields.target_g,
            water_temp_c: fields.water_temp_c,
            temp_note: fields.temp_note,
            time_s: fields.time_s,
            rest_from_day: fields.rest.as_ref().map(|rest| rest.from_day),
            rest_to_day: fields.rest.as_ref().map(|rest| rest.to_day),
            steps: fields.steps.into_iter().map(Into::into).collect(),
            grind_ranges: fields.grind_ranges.into_iter().map(Into::into).collect(),
            notes: fields.notes,
            is_public: fields.is_public,
        }
    }
}

#[derive(Deserialize, IntoParams)]
pub struct RecipeQuery {
    /// Only recipes for this method.
    method_id: Option<Uuid>,
    /// Only recipes that were stored after this moment. It does not tell which were deleted.
    #[param(value_type = Option<String>, format = DateTime)]
    updated_since: Option<Timestamp>,
}

impl RecipeQuery {
    fn rows(&self) -> models::RowFilter {
        models::RowFilter {
            changed_since: self.updated_since.map(Into::into),
            ids: None,
        }
    }
}

/// List the built-in recipes and those their owners share, optionally of one method.
#[utoipa::path(
    get,
    path = "/api/v1/recipes", operation_id = "list_recipes", tag = "recipes",
    params(RecipeQuery),
    responses((status = 200, body = Vec<Recipe>))
)]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<RecipeQuery>,
) -> Result<Json<Vec<Recipe>>, Error> {
    let recipes = recipes::list_public(&pool, query.method_id, &query.rows()).await?;
    Ok(Json(recipes.into_iter().map(Into::into).collect()))
}

/// Get a built-in or shared recipe.
#[utoipa::path(
    get,
    path = "/api/v1/recipes/{id}", operation_id = "get_recipe", tag = "recipes",
    params(("id" = Uuid, Path)),
    responses((status = 200, body = Recipe), (status = 404, body = ErrorBody))
)]
pub async fn get(
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Json<Recipe>, Error> {
    Ok(Json(recipes::get_public(&pool, id).await?.into()))
}

/// List the caller's own recipes, optionally of one method.
#[utoipa::path(
    get,
    path = "/api/v1/me/recipes", operation_id = "list_user_recipes", tag = "recipes",
    params(RecipeQuery),
    security(("bearer" = [])),
    responses((status = 200, body = Vec<Recipe>), (status = 401, body = ErrorBody))
)]
pub async fn list_own(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<RecipeQuery>,
) -> Result<Json<Vec<Recipe>>, Error> {
    let recipes = recipes::list_own(&pool, &user, query.method_id, &query.rows()).await?;
    Ok(Json(recipes.into_iter().map(Into::into).collect()))
}

/// Add a recipe, or replace the one with this id.
///
/// The body is the whole recipe, with its steps and grind ranges: an optional field that is left
/// out is cleared. A recipe that is built in, deleted or belongs to someone else responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/me/recipes/{id}", operation_id = "put_user_recipe", tag = "recipes",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = RecipeFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = Recipe),
        (status = 201, description = "Created", body = Recipe),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody),
        (status = 409, description = "A later edit is stored", body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn put(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
    Json(request): Json<RecipeFields>,
) -> Result<(StatusCode, Json<Recipe>), Error> {
    let recipe = recipes::put(&pool, &edit, id, request.into()).await?;
    Ok(put_response(recipe))
}

/// Delete one of the caller's own recipes. Its brews stay as they are.
#[utoipa::path(
    delete,
    path = "/api/v1/me/recipes/{id}", operation_id = "delete_user_recipe", tag = "recipes",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(DeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    recipes::delete(&pool, &edit, id).await?;
    Ok(Deleted)
}
