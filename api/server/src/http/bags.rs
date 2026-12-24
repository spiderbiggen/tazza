use crate::AppState;
use crate::application::bags;
use crate::error::{Error, ErrorBody};
use crate::http::session::{EditedAt, Editor, Session};
use crate::http::{DeleteResponses, Deleted, put_response};
use axum::Json;
use axum::extract::{Path, Query, State};
use axum::http::StatusCode;
use data::models;
use jiff::Timestamp;
use jiff::civil::Date;
use serde::{Deserialize, Serialize};
use utoipa::{IntoParams, ToSchema};
use uuid::Uuid;

/// One purchase of a bean by the caller.
#[derive(Serialize, ToSchema)]
pub struct Bag {
    id: Uuid,
    bean_id: Uuid,
    #[serde(skip_serializing_if = "Option::is_none")]
    #[schema(value_type = Option<String>, format = Date)]
    roasted_on: Option<Date>,
    #[serde(skip_serializing_if = "Option::is_none")]
    #[schema(value_type = Option<String>, format = Date)]
    purchased_on: Option<Date>,
    /// What the bag held when it was bought, in grams.
    #[serde(skip_serializing_if = "Option::is_none")]
    weight_g: Option<f64>,
    #[serde(skip_serializing_if = "Option::is_none")]
    #[schema(minimum = 0)]
    price_cents: Option<i32>,
    #[serde(skip_serializing_if = "Option::is_none")]
    #[schema(value_type = Option<String>, format = Date)]
    opened_on: Option<Date>,
    /// When the bag was empty. A bag without it is still in use.
    #[serde(skip_serializing_if = "Option::is_none")]
    #[schema(value_type = Option<String>, format = Date)]
    finished_on: Option<Date>,
    #[serde(skip_serializing_if = "Option::is_none")]
    notes: Option<String>,
    #[schema(value_type = String, format = DateTime)]
    created_at: Timestamp,
    #[schema(value_type = String, format = DateTime)]
    updated_at: Timestamp,
}

impl From<models::Bag> for Bag {
    fn from(bag: models::Bag) -> Self {
        Self {
            id: bag.id,
            bean_id: bag.bean_id,
            roasted_on: bag.roasted_on.map(data::Date::to_jiff),
            purchased_on: bag.purchased_on.map(data::Date::to_jiff),
            weight_g: bag.weight_g,
            price_cents: bag.price_cents,
            opened_on: bag.opened_on.map(data::Date::to_jiff),
            finished_on: bag.finished_on.map(data::Date::to_jiff),
            notes: bag.notes,
            created_at: bag.created_at.to_jiff(),
            updated_at: bag.updated_at.to_jiff(),
        }
    }
}

/// The fields of a bag.
#[derive(Deserialize, ToSchema)]
pub struct BagFields {
    /// It cannot change once the bag exists.
    bean_id: Uuid,
    #[schema(value_type = Option<String>, format = Date)]
    roasted_on: Option<Date>,
    #[schema(value_type = Option<String>, format = Date)]
    purchased_on: Option<Date>,
    /// What the bag held when it was bought, in grams.
    weight_g: Option<f64>,
    #[schema(minimum = 0)]
    price_cents: Option<i32>,
    #[schema(value_type = Option<String>, format = Date)]
    opened_on: Option<Date>,
    /// When the bag was empty. A bag without it is still in use.
    #[schema(value_type = Option<String>, format = Date)]
    finished_on: Option<Date>,
    notes: Option<String>,
}

impl From<BagFields> for models::BagFields {
    fn from(fields: BagFields) -> Self {
        Self {
            bean_id: fields.bean_id,
            roasted_on: fields.roasted_on.map(Into::into),
            purchased_on: fields.purchased_on.map(Into::into),
            weight_g: fields.weight_g,
            price_cents: fields.price_cents,
            opened_on: fields.opened_on.map(Into::into),
            finished_on: fields.finished_on.map(Into::into),
            notes: fields.notes,
        }
    }
}

#[derive(Deserialize, IntoParams)]
pub struct BagQuery {
    /// Only bags of this bean.
    bean_id: Option<Uuid>,
    /// Only bags that were stored after this moment. It does not tell which were deleted.
    #[param(value_type = Option<String>, format = DateTime)]
    updated_since: Option<Timestamp>,
}

/// List the caller's bags, the latest roast date first and bags without one last.
#[utoipa::path(
    get,
    path = "/api/v1/bags", operation_id = "list_bags", tag = "bags",
    params(BagQuery),
    security(("bearer" = [])),
    responses((status = 200, body = Vec<Bag>), (status = 401, body = ErrorBody))
)]
pub async fn list(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<BagQuery>,
) -> Result<Json<Vec<Bag>>, Error> {
    let bags = bags::list(
        &pool,
        &user,
        query.bean_id,
        query.updated_since.map(Into::into),
    )
    .await?;
    Ok(Json(bags.into_iter().map(Into::into).collect()))
}

/// Add a bag, or replace the one with this id.
///
/// The body is the whole bag: an optional field that is left out is cleared. A bag that is deleted
/// or belongs to someone else responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/bags/{id}", operation_id = "put_bag", tag = "bags",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = BagFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = Bag),
        (status = 201, description = "Created", body = Bag),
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
    Json(request): Json<BagFields>,
) -> Result<(StatusCode, Json<Bag>), Error> {
    let bag = bags::put(&pool, &edit, id, request.into()).await?;
    Ok(put_response(bag))
}

/// Delete one of the caller's bags. Brews made from it stay as they are.
#[utoipa::path(
    delete,
    path = "/api/v1/bags/{id}", operation_id = "delete_bag", tag = "bags",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(DeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    bags::delete(&pool, &edit, id).await?;
    Ok(Deleted)
}
