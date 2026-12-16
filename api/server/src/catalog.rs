//! First catalog slice: roasters and beans. Reads are public; writes need a token.

use axum::{
    Json,
    extract::{Path, Query, State},
    http::StatusCode,
};
use serde::{Deserialize, Serialize};
use tazza_data::{beans, flavor_tags, roasters};
use time::OffsetDateTime;
use utoipa::{IntoParams, ToSchema};
use uuid::Uuid;

use crate::{
    AppState,
    auth::AuthUser,
    error::{ApiError, ErrorBody},
};

#[derive(Serialize, ToSchema)]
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

impl From<roasters::Roaster> for Roaster {
    fn from(r: roasters::Roaster) -> Self {
        Self {
            id: r.id,
            name: r.name,
            country: r.country,
            website: r.website,
            created_by: r.created_by,
            created_at: r.created_at,
            updated_at: r.updated_at,
        }
    }
}

#[derive(Deserialize, ToSchema)]
pub struct NewRoaster {
    /// Client-generated UUIDv7.
    id: Uuid,
    name: String,
    country: Option<String>,
    website: Option<String>,
}

/// List roasters.
#[utoipa::path(get, path = "/v1/roasters", responses((status = 200, body = Vec<Roaster>)))]
pub async fn list_roasters(State(state): State<AppState>) -> Result<Json<Vec<Roaster>>, ApiError> {
    let rows = roasters::list(&state.pool).await?;
    Ok(Json(rows.into_iter().map(Into::into).collect()))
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
    Ok(Json(roasters::get(&state.pool, id).await?.into()))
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
    let new = roasters::NewRoaster {
        id: req.id,
        name: req.name,
        country: req.country,
        website: req.website,
    };
    let row = roasters::create(&state.pool, user.id, new).await?;
    Ok((StatusCode::CREATED, Json(row.into())))
}

#[derive(Serialize, ToSchema)]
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
    let rows = flavor_tags::list(&state.pool).await?;
    Ok(Json(
        rows.into_iter()
            .map(|t| FlavorTag {
                id: t.id,
                name: t.name,
            })
            .collect(),
    ))
}

#[derive(Serialize, ToSchema)]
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

impl From<beans::Bean> for Bean {
    fn from(b: beans::Bean) -> Self {
        Self {
            id: b.id,
            roaster_id: b.roaster_id,
            name: b.name,
            origin_country: b.origin_country,
            process: b.process,
            variety: b.variety,
            roast_level: b.roast_level,
            flavor_notes: b.flavor_notes,
            flavor_tags: b.flavor_tags,
            is_blend: b.is_blend,
            barcode: b.barcode,
            created_by: b.created_by,
            created_at: b.created_at,
            updated_at: b.updated_at,
        }
    }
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

impl From<BeanFields> for beans::BeanFields {
    fn from(f: BeanFields) -> Self {
        Self {
            roaster_id: f.roaster_id,
            name: f.name,
            origin_country: f.origin_country,
            process: f.process,
            variety: f.variety,
            roast_level: f.roast_level,
            flavor_notes: f.flavor_notes,
            flavor_tags: f.flavor_tags,
            is_blend: f.is_blend,
            barcode: f.barcode,
        }
    }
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
    let filter = beans::Filter {
        barcode: q.barcode,
        roast_level: q.roast_level,
        origin_country: q.origin_country,
        process: q.process,
        flavor_tags: (!tags.is_empty()).then_some(tags),
    };
    let rows = beans::list(&state.pool, filter).await?;
    Ok(Json(rows.into_iter().map(Into::into).collect()))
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
    Ok(Json(beans::get(&state.pool, id).await?.into()))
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
    if req.fields.name.trim().is_empty() {
        return Err(ApiError::Invalid("name is required"));
    }
    let bean = beans::create(&state.pool, user.id, req.id, req.fields.into()).await?;
    Ok((StatusCode::CREATED, Json(bean.into())))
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
    let bean = beans::update(&state.pool, id, user.id, user.is_admin, f.into()).await?;
    Ok(Json(bean.into()))
}
