//! First catalog slice: roasters and beans. Reads are public; writes need a token.

use axum::{
    Json,
    extract::{Path, Query, State},
    http::StatusCode,
};
use serde::{Deserialize, Serialize};
use sqlx::FromRow;
use time::OffsetDateTime;
use utoipa::{IntoParams, ToSchema};
use uuid::Uuid;

use crate::{
    AppState,
    auth::AuthUser,
    error::{ApiError, ErrorBody},
};

#[derive(Serialize, FromRow, ToSchema)]
pub struct Roaster {
    id: Uuid,
    name: String,
    country: Option<String>,
    website: Option<String>,
    created_by: Uuid,
    #[serde(with = "time::serde::rfc3339")]
    created_at: OffsetDateTime,
    #[serde(with = "time::serde::rfc3339")]
    updated_at: OffsetDateTime,
}

#[derive(Deserialize, ToSchema)]
pub struct NewRoaster {
    /// Client-generated UUIDv7.
    id: Uuid,
    name: String,
    country: Option<String>,
    website: Option<String>,
}

macro_rules! roaster_cols {
    () => {
        "id, name, country, website, created_by, created_at, updated_at"
    };
}

/// List roasters.
#[utoipa::path(get, path = "/v1/roasters", responses((status = 200, body = Vec<Roaster>)))]
pub async fn list_roasters(State(state): State<AppState>) -> Result<Json<Vec<Roaster>>, ApiError> {
    let rows = sqlx::query_as(concat!(
        "select ",
        roaster_cols!(),
        " from roaster where deleted_at is null order by name, id"
    ))
    .fetch_all(&state.pool)
    .await?;
    Ok(Json(rows))
}

/// Get one roaster.
#[utoipa::path(
    get,
    path = "/v1/roasters/{id}",
    params(("id" = Uuid, Path)),
    responses((status = 200, body = Roaster), (status = 404, body = ErrorBody))
)]
pub async fn get_roaster(
    State(state): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Json<Roaster>, ApiError> {
    sqlx::query_as(concat!(
        "select ",
        roaster_cols!(),
        " from roaster where id = $1 and deleted_at is null"
    ))
    .bind(id)
    .fetch_optional(&state.pool)
    .await?
    .map(Json)
    .ok_or(ApiError::NotFound)
}

/// Add a roaster to the shared catalog.
#[utoipa::path(
    post,
    path = "/v1/roasters",
    request_body = NewRoaster,
    security(("bearer" = [])),
    responses(
        (status = 201, body = Roaster),
        (status = 401, body = ErrorBody),
        (status = 409, body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn create_roaster(
    user: AuthUser,
    State(state): State<AppState>,
    Json(req): Json<NewRoaster>,
) -> Result<(StatusCode, Json<Roaster>), ApiError> {
    if req.name.trim().is_empty() {
        return Err(ApiError::Invalid("name is required"));
    }
    let row = sqlx::query_as(concat!(
        "insert into roaster (id, name, country, website, created_by)
         values ($1, $2, $3, $4, $5) returning ",
        roaster_cols!(),
        ""
    ))
    .bind(req.id)
    .bind(req.name)
    .bind(req.country)
    .bind(req.website)
    .bind(user.id)
    .fetch_one(&state.pool)
    .await?;
    Ok((StatusCode::CREATED, Json(row)))
}

#[derive(Serialize, FromRow, ToSchema)]
pub struct Bean {
    id: Uuid,
    roaster_id: Option<Uuid>,
    name: String,
    origin: Option<String>,
    process: Option<String>,
    variety: Option<String>,
    roast_level: Option<String>,
    flavor_notes: Vec<String>,
    is_blend: bool,
    barcode: Option<String>,
    created_by: Uuid,
    #[serde(with = "time::serde::rfc3339")]
    created_at: OffsetDateTime,
    #[serde(with = "time::serde::rfc3339")]
    updated_at: OffsetDateTime,
}

/// The editable fields of a bean.
#[derive(Deserialize, ToSchema)]
pub struct BeanFields {
    roaster_id: Option<Uuid>,
    name: String,
    origin: Option<String>,
    process: Option<String>,
    variety: Option<String>,
    roast_level: Option<String>,
    #[serde(default)]
    flavor_notes: Vec<String>,
    #[serde(default)]
    is_blend: bool,
    /// Not unique: several products may share a barcode.
    barcode: Option<String>,
}

#[derive(Deserialize, ToSchema)]
pub struct NewBean {
    /// Client-generated UUIDv7.
    id: Uuid,
    #[serde(flatten)]
    fields: BeanFields,
}

#[derive(Deserialize, IntoParams)]
pub struct BeanQuery {
    /// Only beans with this barcode (may match several or none).
    barcode: Option<String>,
    /// Only beans with this roast level.
    roast_level: Option<String>,
    /// Only beans with this origin.
    origin: Option<String>,
    /// Only beans with this process.
    process: Option<String>,
}

macro_rules! bean_cols {
    () => {
        "id, roaster_id, name, origin, process, variety, roast_level, flavor_notes, is_blend, \
         barcode, created_by, created_at, updated_at"
    };
}

/// List beans, optionally filtered by barcode, roast level, origin or process.
#[utoipa::path(get, path = "/v1/beans", params(BeanQuery), responses((status = 200, body = Vec<Bean>)))]
pub async fn list_beans(
    State(state): State<AppState>,
    Query(q): Query<BeanQuery>,
) -> Result<Json<Vec<Bean>>, ApiError> {
    let rows = sqlx::query_as(concat!(
        "select ",
        bean_cols!(),
        " from bean
         where deleted_at is null
           and ($1::text is null or barcode = $1)
           and ($2::text is null or roast_level = $2)
           and ($3::text is null or origin = $3)
           and ($4::text is null or process = $4)
         order by name, id"
    ))
    .bind(q.barcode)
    .bind(q.roast_level)
    .bind(q.origin)
    .bind(q.process)
    .fetch_all(&state.pool)
    .await?;
    Ok(Json(rows))
}

/// Get one bean.
#[utoipa::path(
    get,
    path = "/v1/beans/{id}",
    params(("id" = Uuid, Path)),
    responses((status = 200, body = Bean), (status = 404, body = ErrorBody))
)]
pub async fn get_bean(
    State(state): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Json<Bean>, ApiError> {
    sqlx::query_as(concat!(
        "select ",
        bean_cols!(),
        " from bean where id = $1 and deleted_at is null"
    ))
    .bind(id)
    .fetch_optional(&state.pool)
    .await?
    .map(Json)
    .ok_or(ApiError::NotFound)
}

/// Add a bean to the shared catalog.
#[utoipa::path(
    post,
    path = "/v1/beans",
    request_body = NewBean,
    security(("bearer" = [])),
    responses(
        (status = 201, body = Bean),
        (status = 401, body = ErrorBody),
        (status = 409, body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn create_bean(
    user: AuthUser,
    State(state): State<AppState>,
    Json(req): Json<NewBean>,
) -> Result<(StatusCode, Json<Bean>), ApiError> {
    let f = req.fields;
    if f.name.trim().is_empty() {
        return Err(ApiError::Invalid("name is required"));
    }
    let row = sqlx::query_as(concat!(
        "insert into bean (id, roaster_id, name, origin, process, variety, roast_level,
                           flavor_notes, is_blend, barcode, created_by)
         values ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11) returning ",
        bean_cols!(),
        ""
    ))
    .bind(req.id)
    .bind(f.roaster_id)
    .bind(f.name)
    .bind(f.origin)
    .bind(f.process)
    .bind(f.variety)
    .bind(f.roast_level)
    .bind(f.flavor_notes)
    .bind(f.is_blend)
    .bind(f.barcode)
    .bind(user.id)
    .fetch_one(&state.pool)
    .await?;
    Ok((StatusCode::CREATED, Json(row)))
}

/// Edit a bean. Allowed for its creator and for admins.
///
/// The rule that blocks edits once another user's bag references the bean
/// arrives with bags.
#[utoipa::path(
    put,
    path = "/v1/beans/{id}",
    params(("id" = Uuid, Path)),
    request_body = BeanFields,
    security(("bearer" = [])),
    responses(
        (status = 200, body = Bean),
        (status = 401, body = ErrorBody),
        (status = 403, body = ErrorBody),
        (status = 404, body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn update_bean(
    user: AuthUser,
    State(state): State<AppState>,
    Path(id): Path<Uuid>,
    Json(f): Json<BeanFields>,
) -> Result<Json<Bean>, ApiError> {
    if f.name.trim().is_empty() {
        return Err(ApiError::Invalid("name is required"));
    }
    let owner: Option<(Uuid,)> =
        sqlx::query_as("select created_by from bean where id = $1 and deleted_at is null")
            .bind(id)
            .fetch_optional(&state.pool)
            .await?;
    let (created_by,) = owner.ok_or(ApiError::NotFound)?;
    if created_by != user.id && !user.is_admin {
        return Err(ApiError::Forbidden);
    }
    let row = sqlx::query_as(concat!(
        "update bean set roaster_id = $2, name = $3, origin = $4, process = $5, variety = $6,
                roast_level = $7, flavor_notes = $8, is_blend = $9, barcode = $10,
                updated_at = now()
         where id = $1 and deleted_at is null returning ",
        bean_cols!(),
        ""
    ))
    .bind(id)
    .bind(f.roaster_id)
    .bind(f.name)
    .bind(f.origin)
    .bind(f.process)
    .bind(f.variety)
    .bind(f.roast_level)
    .bind(f.flavor_notes)
    .bind(f.is_blend)
    .bind(f.barcode)
    .fetch_optional(&state.pool)
    .await?
    .ok_or(ApiError::NotFound)?;
    Ok(Json(row))
}
