use crate::AppState;
use crate::application::auth;
use crate::error::{Error, ErrorBody};
use crate::http::browser::{browser_token, keep};
use crate::http::session::Session;
use axum::Json;
use axum::extract::State;
use axum::http::HeaderMap;
use axum::response::IntoResponseParts;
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

/// Get the user the token belongs to. The login of a browser then lasts another 30 days.
#[utoipa::path(
    get,
    path = "/api/v1/me", operation_id = "get_me", tag = "auth",
    security(("bearer" = [])),
    responses((status = 200, body = Me), (status = 401, body = ErrorBody))
)]
pub async fn get(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    headers: HeaderMap,
) -> Result<(impl IntoResponseParts, Json<Me>), Error> {
    let profile = auth::profile(&pool, &user).await?;
    let cookie = match browser_token(&headers) {
        Some(token) => {
            auth::extend_login(&pool, token).await?;
            Some(keep(token)?)
        }
        None => None,
    };
    let me = Json(Me {
        id: profile.id,
        username: profile.username,
        is_admin: profile.is_admin,
    });
    Ok((cookie, me))
}
