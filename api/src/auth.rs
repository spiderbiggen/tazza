use std::sync::OnceLock;

use argon2::{
    Argon2,
    password_hash::{PasswordHasher, PasswordVerifier, phc::PasswordHash},
};
use axum::{
    Json,
    extract::{FromRequestParts, Path, State},
    http::{StatusCode, header, request::Parts},
};
use base64::{Engine, engine::general_purpose::URL_SAFE_NO_PAD};
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};
use sqlx::PgPool;
use utoipa::ToSchema;
use uuid::Uuid;

use crate::{AppState, error::ApiError};

/// The caller, resolved from a valid bearer token. Add it as a handler
/// argument to require authentication.
pub struct AuthUser {
    pub id: Uuid,
    pub is_admin: bool,
}

fn hash_token(token: &str) -> Vec<u8> {
    Sha256::digest(token.as_bytes()).to_vec()
}

impl FromRequestParts<AppState> for AuthUser {
    type Rejection = ApiError;

    async fn from_request_parts(parts: &mut Parts, state: &AppState) -> Result<Self, ApiError> {
        let token = parts
            .headers
            .get(header::AUTHORIZATION)
            .and_then(|v| v.to_str().ok())
            .and_then(|v| {
                let (scheme, token) = v.split_once(' ')?;
                scheme
                    .eq_ignore_ascii_case("bearer")
                    .then_some(token.trim())
            })
            .ok_or(ApiError::Unauthorized)?;
        let row: Option<(Uuid, String)> = sqlx::query_as(
            "with t as (
                 update api_token set last_used_at = now()
                 where token_hash = $1 and deleted_at is null
                 returning id, owner_id
             )
             select u.id, u.role from t
             join app_user u on u.id = t.owner_id and u.deleted_at is null",
        )
        .bind(hash_token(token))
        .fetch_optional(&state.pool)
        .await?;
        let (id, role) = row.ok_or(ApiError::Unauthorized)?;
        Ok(AuthUser {
            id,
            is_admin: role == "admin",
        })
    }
}

fn hash_password(password: &str) -> Result<String, ApiError> {
    Argon2::default()
        .hash_password(password.as_bytes())
        .map(|h| h.to_string())
        .map_err(|_| ApiError::Internal)
}

/// Verified against when the username is unknown, so response time does not
/// reveal which usernames exist.
fn dummy_hash() -> &'static str {
    static HASH: OnceLock<String> = OnceLock::new();
    HASH.get_or_init(|| hash_password("tazza-dummy").expect("hashing works"))
}

async fn verify_password(password: String, hash: String) -> bool {
    tokio::task::spawn_blocking(move || {
        PasswordHash::new(&hash)
            .map(|h| {
                Argon2::default()
                    .verify_password(password.as_bytes(), &h)
                    .is_ok()
            })
            .unwrap_or(false)
    })
    .await
    .unwrap_or(false)
}

/// Creates a user. There is no signup endpoint yet; this is used for the
/// bootstrap admin (`TAZZA_ADMIN_USERNAME` / `TAZZA_ADMIN_PASSWORD`).
pub async fn create_user(
    pool: &PgPool,
    username: &str,
    password: &str,
    admin: bool,
) -> Result<Uuid, ApiError> {
    let (username, password) = (username.to_owned(), password.to_owned());
    let hash = tokio::task::spawn_blocking(move || hash_password(&password))
        .await
        .map_err(|_| ApiError::Internal)??;
    let id = Uuid::now_v7();
    sqlx::query("insert into app_user (id, username, password_hash, role) values ($1, $2, $3, $4)")
        .bind(id)
        .bind(username)
        .bind(hash)
        .bind(if admin { "admin" } else { "user" })
        .execute(pool)
        .await?;
    Ok(id)
}

/// Creates the first admin when the user table is empty.
pub async fn bootstrap_admin(
    pool: &PgPool,
    username: &str,
    password: &str,
) -> Result<(), ApiError> {
    let (users,): (i64,) = sqlx::query_as("select count(*) from app_user")
        .fetch_one(pool)
        .await?;
    if users == 0 {
        create_user(pool, username, password, true).await?;
        tracing::info!(username, "created bootstrap admin");
    }
    Ok(())
}

#[derive(Deserialize, ToSchema)]
pub struct CreateToken {
    username: String,
    password: String,
    /// Label for the device, e.g. "Pixel 9".
    device_name: String,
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
    path = "/v1/auth/tokens",
    request_body = CreateToken,
    responses(
        (status = 201, body = NewToken),
        (status = 401, description = "Wrong username or password", body = crate::error::ErrorBody),
        (status = 422, description = "Missing device name", body = crate::error::ErrorBody),
    )
)]
pub async fn create_token(
    State(state): State<AppState>,
    Json(req): Json<CreateToken>,
) -> Result<(StatusCode, Json<NewToken>), ApiError> {
    if req.device_name.trim().is_empty() {
        return Err(ApiError::Invalid("device_name is required"));
    }
    let user: Option<(Uuid, String)> = sqlx::query_as(
        "select id, password_hash from app_user
         where lower(username) = lower($1) and deleted_at is null",
    )
    .bind(&req.username)
    .fetch_optional(&state.pool)
    .await?;
    let (user_id, hash) = match &user {
        Some((id, hash)) => (Some(*id), hash.clone()),
        None => (None, dummy_hash().to_owned()),
    };
    // Bound concurrent hashing; the permit is held until verification ends.
    let _permit = state
        .hashing
        .acquire()
        .await
        .map_err(|_| ApiError::Internal)?;
    let ok = verify_password(req.password, hash).await;
    let Some(user_id) = user_id.filter(|_| ok) else {
        return Err(ApiError::Unauthorized);
    };

    let mut bytes = [0u8; 32];
    rand::fill(&mut bytes);
    let token = format!("tzz_{}", URL_SAFE_NO_PAD.encode(bytes));
    let id = Uuid::now_v7();
    sqlx::query("insert into api_token (id, owner_id, name, token_hash) values ($1, $2, $3, $4)")
        .bind(id)
        .bind(user_id)
        .bind(&req.device_name)
        .bind(hash_token(&token))
        .execute(&state.pool)
        .await?;
    Ok((
        StatusCode::CREATED,
        Json(NewToken {
            id,
            device_name: req.device_name,
            token,
        }),
    ))
}

/// Revoke one of your own tokens.
#[utoipa::path(
    delete,
    path = "/v1/auth/tokens/{id}",
    params(("id" = Uuid, Path)),
    security(("bearer" = [])),
    responses((status = 204), (status = 401, body = crate::error::ErrorBody), (status = 404, body = crate::error::ErrorBody))
)]
pub async fn revoke_token(
    user: AuthUser,
    State(state): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<StatusCode, ApiError> {
    let done = sqlx::query(
        "update api_token set deleted_at = now(), updated_at = now()
         where id = $1 and owner_id = $2 and deleted_at is null",
    )
    .bind(id)
    .bind(user.id)
    .execute(&state.pool)
    .await?;
    if done.rows_affected() == 0 {
        return Err(ApiError::NotFound);
    }
    Ok(StatusCode::NO_CONTENT)
}
