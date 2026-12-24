use crate::AppState;
use crate::application::brews;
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

/// How a brew tasted.
#[derive(Clone, Copy, Deserialize, Serialize, ToSchema)]
#[serde(rename_all = "snake_case")]
pub enum Rating {
    Sour,
    Balanced,
    Bitter,
}

impl From<models::Rating> for Rating {
    fn from(value: models::Rating) -> Self {
        match value {
            models::Rating::Sour => Self::Sour,
            models::Rating::Balanced => Self::Balanced,
            models::Rating::Bitter => Self::Bitter,
        }
    }
}

impl From<Rating> for models::Rating {
    fn from(value: Rating) -> Self {
        match value {
            Rating::Sour => Self::Sour,
            Rating::Balanced => Self::Balanced,
            Rating::Bitter => Self::Bitter,
        }
    }
}

/// A setting of the grinder, inside the range of its model.
#[derive(Deserialize, Serialize, ToSchema)]
pub struct GrindSetting {
    main: f64,
    /// The fine dial, required for `coarse_fine` grinders and not allowed for others.
    #[serde(skip_serializing_if = "Option::is_none")]
    fine: Option<f64>,
}

impl GrindSetting {
    pub fn new(main: f64, fine: Option<f64>) -> Self {
        Self { main, fine }
    }

    /// The main and the fine dial.
    pub fn into_parts(self) -> (f64, Option<f64>) {
        (self.main, self.fine)
    }
}

/// A brew the caller logged.
#[derive(Serialize, ToSchema)]
pub struct Brew {
    id: Uuid,
    #[schema(value_type = String, format = DateTime)]
    brewed_at: Timestamp,
    bean_id: Uuid,
    /// The bag it was made from.
    #[serde(skip_serializing_if = "Option::is_none")]
    bag_id: Option<Uuid>,
    /// One of the caller's grinders.
    user_grinder_id: Uuid,
    /// The brewer it was made with.
    #[serde(skip_serializing_if = "Option::is_none")]
    user_brewer_id: Option<Uuid>,
    method_id: Uuid,
    grind: GrindSetting,
    /// Coffee in, in grams.
    dose_g: f64,
    /// Drink out, in grams. For espresso.
    #[serde(skip_serializing_if = "Option::is_none")]
    yield_g: Option<f64>,
    /// Water in, in grams. For filter methods.
    #[serde(skip_serializing_if = "Option::is_none")]
    water_g: Option<f64>,
    #[serde(skip_serializing_if = "Option::is_none")]
    water_temp_c: Option<f64>,
    #[serde(skip_serializing_if = "Option::is_none")]
    time_s: Option<f64>,
    #[serde(skip_serializing_if = "Option::is_none")]
    rating: Option<Rating>,
    /// From 1 to 5.
    #[serde(skip_serializing_if = "Option::is_none")]
    #[schema(minimum = 1, maximum = 5)]
    score: Option<i16>,
    #[serde(skip_serializing_if = "Vec::is_empty")]
    taste_tags: Vec<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    notes: Option<String>,
    /// The recipe it followed.
    #[serde(skip_serializing_if = "Option::is_none")]
    recipe_id: Option<Uuid>,
    #[schema(value_type = String, format = DateTime)]
    created_at: Timestamp,
    #[schema(value_type = String, format = DateTime)]
    updated_at: Timestamp,
}

impl From<models::Brew> for Brew {
    fn from(brew: models::Brew) -> Self {
        Self {
            id: brew.id,
            brewed_at: brew.brewed_at.to_jiff(),
            bean_id: brew.bean_id,
            bag_id: brew.bag_id,
            user_grinder_id: brew.user_grinder_id,
            user_brewer_id: brew.user_brewer_id,
            method_id: brew.method_id,
            grind: GrindSetting {
                main: brew.grind_main,
                fine: brew.grind_fine,
            },
            dose_g: brew.dose_g,
            yield_g: brew.yield_g,
            water_g: brew.water_g,
            water_temp_c: brew.water_temp_c,
            time_s: brew.time_s,
            rating: brew.rating.map(Into::into),
            score: brew.score,
            taste_tags: brew.taste_tags,
            notes: brew.notes,
            recipe_id: brew.recipe_id,
            created_at: brew.created_at.to_jiff(),
            updated_at: brew.updated_at.to_jiff(),
        }
    }
}

/// The editable fields of a brew.
#[derive(Deserialize, ToSchema)]
pub struct BrewFields {
    #[schema(value_type = String, format = DateTime)]
    brewed_at: Timestamp,
    bean_id: Uuid,
    /// The bag it was made from, one of the caller's own and of the same bean.
    bag_id: Option<Uuid>,
    /// One of the caller's grinders.
    user_grinder_id: Uuid,
    /// The brewer it was made with, one of the caller's own.
    user_brewer_id: Option<Uuid>,
    method_id: Uuid,
    grind: GrindSetting,
    /// Coffee in, in grams.
    dose_g: f64,
    /// Drink out, in grams. For espresso.
    yield_g: Option<f64>,
    /// Water in, in grams. For filter methods.
    water_g: Option<f64>,
    water_temp_c: Option<f64>,
    time_s: Option<f64>,
    rating: Option<Rating>,
    /// From 1 to 5.
    #[schema(minimum = 1, maximum = 5)]
    score: Option<i16>,
    #[serde(default)]
    taste_tags: Vec<String>,
    notes: Option<String>,
    /// The recipe it followed, one of the caller's own or a public one.
    recipe_id: Option<Uuid>,
}

impl From<BrewFields> for models::BrewFields {
    fn from(fields: BrewFields) -> Self {
        Self {
            brewed_at: fields.brewed_at.into(),
            bean_id: fields.bean_id,
            bag_id: fields.bag_id,
            user_grinder_id: fields.user_grinder_id,
            user_brewer_id: fields.user_brewer_id,
            method_id: fields.method_id,
            grind_main: fields.grind.main,
            grind_fine: fields.grind.fine,
            dose_g: fields.dose_g,
            yield_g: fields.yield_g,
            water_g: fields.water_g,
            water_temp_c: fields.water_temp_c,
            time_s: fields.time_s,
            rating: fields.rating.map(Into::into),
            score: fields.score,
            taste_tags: fields.taste_tags,
            notes: fields.notes,
            recipe_id: fields.recipe_id,
        }
    }
}

#[derive(Deserialize, IntoParams)]
pub struct BrewQuery {
    /// Only brews of this bean.
    bean_id: Option<Uuid>,
    /// Only brews made with this grinder.
    user_grinder_id: Option<Uuid>,
    /// Only brews made with this method.
    method_id: Option<Uuid>,
    /// Only brews made at or after this moment.
    #[param(value_type = Option<String>, format = DateTime)]
    from: Option<Timestamp>,
    /// Only brews made before this moment.
    #[param(value_type = Option<String>, format = DateTime)]
    to: Option<Timestamp>,
    /// Only brews that were stored after this moment. It does not tell which were deleted.
    #[param(value_type = Option<String>, format = DateTime)]
    updated_since: Option<Timestamp>,
}

impl From<BrewQuery> for models::BrewFilter {
    fn from(query: BrewQuery) -> Self {
        Self {
            bean_id: query.bean_id,
            user_grinder_id: query.user_grinder_id,
            method_id: query.method_id,
            from: query.from.map(Into::into),
            to: query.to.map(Into::into),
            changed_since: query.updated_since.map(Into::into),
        }
    }
}

/// List the caller's brews, newest first, optionally filtered by bean, grinder, method and date.
#[utoipa::path(
    get,
    path = "/api/v1/brews", operation_id = "list_brews", tag = "brews",
    params(BrewQuery),
    security(("bearer" = [])),
    responses((status = 200, body = Vec<Brew>), (status = 401, body = ErrorBody))
)]
pub async fn list(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<BrewQuery>,
) -> Result<Json<Vec<Brew>>, Error> {
    let brews = brews::list(&pool, &user, &query.into()).await?;
    Ok(Json(brews.into_iter().map(Into::into).collect()))
}

/// Log a brew, or replace the one with this id.
///
/// The body is the whole brew: an optional field that is left out is cleared. A brew that is
/// deleted or belongs to someone else responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/brews/{id}", operation_id = "put_brew", tag = "brews",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = BrewFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = Brew),
        (status = 201, description = "Created", body = Brew),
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
    Json(request): Json<BrewFields>,
) -> Result<(StatusCode, Json<Brew>), Error> {
    let brew = brews::put(&pool, &edit, id, request.into()).await?;
    Ok(put_response(brew))
}

/// Delete one of the caller's brews.
#[utoipa::path(
    delete,
    path = "/api/v1/brews/{id}", operation_id = "delete_brew", tag = "brews",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(DeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    brews::delete(&pool, &edit, id).await?;
    Ok(Deleted)
}
