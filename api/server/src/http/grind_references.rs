use crate::AppState;
use crate::application::gear;
use crate::error::{Error, ErrorBody};
use crate::http::brews::GrindSetting;
use crate::http::session::{EditedAt, Editor, Session};
use axum::Json;
use axum::extract::{Path, State};
use data::models;
use jiff::Timestamp;
use serde::{Deserialize, Serialize};
use utoipa::ToSchema;
use uuid::Uuid;

/// How far a bean is from a reference.
#[derive(Deserialize, Serialize, ToSchema)]
pub struct BeanOffset {
    bean_id: Uuid,
    /// Added to `fine` on a `coarse_fine` grinder and to `main` on others. It can be negative.
    amount: f64,
}

/// The setting the caller normally uses for a method on their grinder.
#[derive(Deserialize, Serialize, ToSchema)]
pub struct GrindReference {
    /// A built-in method or one of the caller's own. At most one reference per method.
    method_id: Uuid,
    grind: GrindSetting,
    /// When it was set. It does not count when that is before the grinder's `calibrated_at`.
    #[schema(value_type = String, format = DateTime)]
    set_at: Timestamp,
    /// At most one per bean.
    #[serde(default, skip_serializing_if = "Vec::is_empty")]
    bean_offsets: Vec<BeanOffset>,
}

impl From<models::GrindReference> for GrindReference {
    fn from(reference: models::GrindReference) -> Self {
        let offsets = reference.bean_offsets.0.into_iter();
        Self {
            method_id: reference.method_id,
            grind: GrindSetting::new(reference.grind_main, reference.grind_fine),
            set_at: reference.set_at.to_jiff(),
            bean_offsets: offsets
                .map(|models::BeanOffset { bean_id, amount }| BeanOffset { bean_id, amount })
                .collect(),
        }
    }
}

impl From<GrindReference> for models::GrindReference {
    fn from(reference: GrindReference) -> Self {
        let (grind_main, grind_fine) = reference.grind.into_parts();
        let offsets = reference.bean_offsets.into_iter();
        let offsets: Vec<_> = offsets
            .map(|BeanOffset { bean_id, amount }| models::BeanOffset { bean_id, amount })
            .collect();
        Self {
            method_id: reference.method_id,
            grind_main,
            grind_fine,
            set_at: reference.set_at.into(),
            bean_offsets: offsets.into(),
        }
    }
}

/// List the settings the caller normally uses on one of their grinders.
#[utoipa::path(
    get,
    path = "/api/v1/me/grinders/{id}/references", operation_id = "list_grind_references", tag = "gear",
    params(("id" = Uuid, Path)),
    security(("bearer" = [])),
    responses(
        (status = 200, body = Vec<GrindReference>),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody),
    )
)]
pub async fn list(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Json<Vec<GrindReference>>, Error> {
    let references = gear::list_references(&pool, &user, id).await?;
    Ok(Json(references.into_iter().map(Into::into).collect()))
}

/// Replace all references of one of the caller's grinders.
///
/// A reference that is left out is removed, with its offsets.
#[utoipa::path(
    put,
    path = "/api/v1/me/grinders/{id}/references", operation_id = "put_grind_references", tag = "gear",
    params(("id" = Uuid, Path), EditedAt),
    request_body = Vec<GrindReference>,
    security(("bearer" = [])),
    responses(
        (status = 200, body = Vec<GrindReference>),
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
    Json(request): Json<Vec<GrindReference>>,
) -> Result<Json<Vec<GrindReference>>, Error> {
    let references = request.into_iter().map(Into::into).collect();
    let stored = gear::replace_references(&pool, &edit, id, references).await?;
    Ok(Json(stored.into_iter().map(Into::into).collect()))
}
