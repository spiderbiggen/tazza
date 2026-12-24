use crate::AppState;
use crate::application::auth;
use crate::error::{Error, ErrorBody};
use crate::http::session::Session;
use axum::Json;
use axum::extract::State;
use serde::Serialize;
use utoipa::ToSchema;
use uuid::Uuid;

/// The user a token belongs to.
#[derive(Serialize, ToSchema)]
pub struct Me {
    /// As in the `created_by` of shared rows.
    id: Uuid,
    username: String,
    /// Admins may edit all shared rows.
    is_admin: bool,
}

/// Get the user the token belongs to.
#[utoipa::path(
    get,
    path = "/api/v1/me", operation_id = "get_me", tag = "auth",
    security(("bearer" = [])),
    responses((status = 200, body = Me), (status = 401, body = ErrorBody))
)]
pub async fn get(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
) -> Result<Json<Me>, Error> {
    let profile = auth::profile(&pool, &user).await?;
    Ok(Json(Me {
        id: profile.id,
        username: profile.username,
        is_admin: profile.is_admin,
    }))
}
