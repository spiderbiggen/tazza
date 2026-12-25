use crate::AppState;
use crate::application::auth::{self, LoginRequest};
use crate::error::{Error, ErrorBody};
use crate::http::session::Session;
use axum::Json;
use axum::extract::{Path, State};
use axum::http::StatusCode;
use serde::{Deserialize, Serialize};
use utoipa::ToSchema;
use uuid::Uuid;

#[derive(Deserialize, ToSchema)]
pub struct CreateToken {
    username: String,
    password: String,
    /// Label for the device, e.g. "Pixel 9".
    device_name: String,
}

impl From<CreateToken> for LoginRequest {
    fn from(request: CreateToken) -> Self {
        Self {
            username: request.username,
            password: request.password,
            device_name: request.device_name,
        }
    }
}

#[derive(Serialize, ToSchema)]
pub struct NewToken {
    id: Uuid,
    device_name: String,
    /// The bearer token. Shown once; only its hash is stored.
    token: String,
}

/// Exchange a username and password for a bearer token for one device.
#[utoipa::path(
    post,
    path = "/api/v1/auth/tokens", operation_id = "create_token", tag = "auth",
    request_body = CreateToken,
    responses(
        (status = 201, body = NewToken),
        (status = 401, description = "Wrong username or password", body = ErrorBody),
        (status = 422, description = "Missing device name", body = ErrorBody),
        (status = 429, description = "Too many requests, see `Retry-After`", body = ErrorBody),
    )
)]
pub async fn create(
    State(AppState {
        pool, passwords, ..
    }): State<AppState>,
    Json(request): Json<CreateToken>,
) -> Result<(StatusCode, Json<NewToken>), Error> {
    let issued = auth::login(&pool, &passwords, request.into(), None).await?;
    Ok((
        StatusCode::CREATED,
        Json(NewToken {
            id: issued.id,
            device_name: issued.device_name,
            token: issued.token,
        }),
    ))
}

/// Revoke one of your own tokens.
#[utoipa::path(
    delete,
    path = "/api/v1/auth/tokens/{id}", operation_id = "revoke_token", tag = "auth",
    params(("id" = Uuid, Path)),
    security(("bearer" = [])),
    responses(
        (status = 204),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody),
        (status = 429, description = "Too many requests, see `Retry-After`", body = ErrorBody),
    )
)]
pub async fn revoke(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<StatusCode, Error> {
    auth::revoke_token(&pool, &user, id).await?;
    Ok(StatusCode::NO_CONTENT)
}
