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
pub struct FlavorTag {
    /// Stable slug, e.g. `nutty_cocoa`.
    id: String,
    name: String,
}

/// List the fixed flavour tags beans can carry.
#[utoipa::path(get, path = "/v1/flavor-tags", responses((status = 200, body = Vec<FlavorTag>)))]
pub async fn list_flavor_tags(
    State(state): State<AppState>,
) -> Result<Json<Vec<FlavorTag>>, ApiError> {
    let rows = sqlx::query_as("select id, name from flavor_tag order by sort_order")
        .fetch_all(&state.pool)
        .await?;
    Ok(Json(rows))
}

#[derive(Serialize, FromRow, ToSchema)]
pub struct Bean {
    id: Uuid,
    roaster_id: Option<Uuid>,
    name: String,
    origin_country: Option<String>,
    process: Option<String>,
    variety: Option<String>,
    roast_level: Option<String>,
    /// Free-text tasting notes.
    flavor_notes: Vec<String>,
    /// Slugs from `GET /v1/flavor-tags`.
    flavor_tags: Vec<String>,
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
    origin_country: Option<String>,
    process: Option<String>,
    variety: Option<String>,
    roast_level: Option<String>,
    #[serde(default)]
    flavor_notes: Vec<String>,
    /// Slugs from `GET /v1/flavor-tags`; unknown slugs are rejected.
    #[serde(default)]
    flavor_tags: Vec<String>,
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
    /// Only beans from this origin country.
    origin_country: Option<String>,
    /// Only beans with this process.
    process: Option<String>,
    /// Comma-separated flavour tag slugs; a bean matches if it has any of them.
    flavor_tags: Option<String>,
}

macro_rules! bean_select {
    () => {
        "select id, roaster_id, name, origin_country, process, variety, roast_level,
                flavor_notes,
                array(select tag_id from bean_flavor_tag t where t.bean_id = bean.id
                      order by tag_id) as flavor_tags,
                is_blend, barcode, created_by, created_at, updated_at
         from bean"
    };
}

async fn fetch_bean(conn: &mut sqlx::PgConnection, id: Uuid) -> Result<Option<Bean>, sqlx::Error> {
    sqlx::query_as(concat!(
        bean_select!(),
        " where id = $1 and deleted_at is null"
    ))
    .bind(id)
    .fetch_optional(conn)
    .await
}

/// List beans, optionally filtered by barcode, roast level, origin country,
/// process or flavour tags.
#[utoipa::path(get, path = "/v1/beans", params(BeanQuery), responses((status = 200, body = Vec<Bean>)))]
pub async fn list_beans(
    State(state): State<AppState>,
    Query(q): Query<BeanQuery>,
) -> Result<Json<Vec<Bean>>, ApiError> {
    let tags: Vec<String> = q
        .flavor_tags
        .iter()
        .flat_map(|s| s.split(','))
        .map(str::trim)
        .filter(|t| !t.is_empty())
        .map(str::to_owned)
        .collect();
    let tags = (!tags.is_empty()).then_some(tags);
    let rows = sqlx::query_as(concat!(
        bean_select!(),
        " where deleted_at is null
           and ($1::text is null or barcode = $1)
           and ($2::text is null or roast_level = $2)
           and ($3::text is null or origin_country = $3)
           and ($4::text is null or process = $4)
           and ($5::text[] is null or exists (
                 select 1 from bean_flavor_tag t
                 where t.bean_id = bean.id and t.tag_id = any($5)))
         order by name, id"
    ))
    .bind(q.barcode)
    .bind(q.roast_level)
    .bind(q.origin_country)
    .bind(q.process)
    .bind(tags)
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
    let mut conn = state.pool.acquire().await?;
    fetch_bean(&mut conn, id)
        .await?
        .map(Json)
        .ok_or(ApiError::NotFound)
}

async fn set_tags(
    conn: &mut sqlx::PgConnection,
    id: Uuid,
    tags: &[String],
) -> Result<(), sqlx::Error> {
    sqlx::query("delete from bean_flavor_tag where bean_id = $1")
        .bind(id)
        .execute(&mut *conn)
        .await?;
    sqlx::query(
        "insert into bean_flavor_tag (bean_id, tag_id)
         select $1, distinct_tag from unnest($2::text[]) as distinct_tag group by distinct_tag",
    )
    .bind(id)
    .bind(tags)
    .execute(conn)
    .await?;
    Ok(())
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
    let mut tx = state.pool.begin().await?;
    sqlx::query(
        "insert into bean (id, roaster_id, name, origin_country, process, variety, roast_level,
                           flavor_notes, is_blend, barcode, created_by)
         values ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11)",
    )
    .bind(req.id)
    .bind(f.roaster_id)
    .bind(f.name)
    .bind(f.origin_country)
    .bind(f.process)
    .bind(f.variety)
    .bind(f.roast_level)
    .bind(f.flavor_notes)
    .bind(f.is_blend)
    .bind(f.barcode)
    .bind(user.id)
    .execute(&mut *tx)
    .await?;
    set_tags(&mut tx, req.id, &f.flavor_tags).await?;
    let bean = fetch_bean(&mut tx, req.id)
        .await?
        .ok_or(ApiError::Internal)?;
    tx.commit().await?;
    Ok((StatusCode::CREATED, Json(bean)))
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
    let mut tx = state.pool.begin().await?;
    let owner: Option<(Uuid,)> = sqlx::query_as(
        "select created_by from bean where id = $1 and deleted_at is null for update",
    )
    .bind(id)
    .fetch_optional(&mut *tx)
    .await?;
    let (created_by,) = owner.ok_or(ApiError::NotFound)?;
    if created_by != user.id && !user.is_admin {
        return Err(ApiError::Forbidden);
    }
    sqlx::query(
        "update bean set roaster_id = $2, name = $3, origin_country = $4, process = $5,
                variety = $6, roast_level = $7, flavor_notes = $8, is_blend = $9,
                barcode = $10, updated_at = now()
         where id = $1",
    )
    .bind(id)
    .bind(f.roaster_id)
    .bind(f.name)
    .bind(f.origin_country)
    .bind(f.process)
    .bind(f.variety)
    .bind(f.roast_level)
    .bind(f.flavor_notes)
    .bind(f.is_blend)
    .bind(f.barcode)
    .execute(&mut *tx)
    .await?;
    set_tags(&mut tx, id, &f.flavor_tags).await?;
    let bean = fetch_bean(&mut tx, id).await?.ok_or(ApiError::Internal)?;
    tx.commit().await?;
    Ok(Json(bean))
}
