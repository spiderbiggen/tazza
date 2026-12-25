//! The login of a browser: a token in a cookie that scripts on the page cannot read.

use axum::Json;
use axum::extract::{FromRequestParts, State};
use axum::http::request::Parts;
use axum::http::{HeaderMap, HeaderName, HeaderValue, Method, StatusCode, header};
use axum::response::AppendHeaders;
use std::future::ready;

use crate::AppState;
use crate::application::auth;
use crate::auth::token::{self, BROWSER_LIFETIME};
use crate::error::{Error, ErrorBody};
use crate::http::tokens::CreateToken;

/// The `__Host-` prefix makes browsers refuse this cookie from any other host.
const COOKIE: &str = "__Host-tazza-session";

/// What browsers say about where a request comes from. Pages cannot set it.
const FETCH_SITE: HeaderName = HeaderName::from_static("sec-fetch-site");

/// The header that stores or removes the cookie.
type SetCookie = AppendHeaders<[(HeaderName, HeaderValue); 1]>;

/// A request that a page of this origin made. `SameSite` cookies are not enough to know that: they
/// are also sent for pages of other hosts on the same domain.
pub struct SameOrigin;

impl<S: Sync> FromRequestParts<S> for SameOrigin {
    type Rejection = Error;

    fn from_request_parts(
        parts: &mut Parts,
        _state: &S,
    ) -> impl Future<Output = Result<Self, Error>> {
        ready(require_same_origin(&parts.headers).map(|()| Self))
    }
}

fn require_same_origin(headers: &HeaderMap) -> Result<(), Error> {
    if headers
        .get(FETCH_SITE)
        .is_some_and(|site| site == "same-origin")
    {
        Ok(())
    } else {
        Err(Error::Forbidden)
    }
}

/// The token in the cookie, if there is one.
fn cookie(headers: &HeaderMap) -> Option<&str> {
    headers
        .get_all(header::COOKIE)
        .iter()
        .filter_map(|value| value.to_str().ok())
        .flat_map(|value| value.split(';'))
        .filter_map(|pair| pair.trim().split_once('='))
        .find_map(|(name, token)| (name == COOKIE && !token.is_empty()).then_some(token))
}

/// The token that a request is made with. The cookie counts only without an `Authorization` header,
/// and for anything that may change something only when a page of this origin made the request.
pub fn request_token<'a>(
    method: &Method,
    headers: &'a HeaderMap,
) -> Result<Option<&'a str>, Error> {
    if let Some(value) = headers.get(header::AUTHORIZATION) {
        return Ok(value.to_str().ok().and_then(token::from_authorization));
    }
    let token = cookie(headers);
    if token.is_some() && !method.is_safe() {
        require_same_origin(headers)?;
    }
    Ok(token)
}

/// The token of a browser that made this request, when it did not use an `Authorization` header.
pub fn browser_token(headers: &HeaderMap) -> Option<&str> {
    if headers.contains_key(header::AUTHORIZATION) {
        None
    } else {
        cookie(headers)
    }
}

/// Makes the browser keep `token` for as long as the login lasts from now.
pub fn keep(token: &str) -> Result<SetCookie, Error> {
    set_cookie(token, BROWSER_LIFETIME.as_secs())
}

fn set_cookie(token: &str, seconds: u64) -> Result<SetCookie, Error> {
    let text =
        format!("{COOKIE}={token}; Max-Age={seconds}; Path=/; HttpOnly; Secure; SameSite=Strict");
    let mut value = HeaderValue::try_from(text).map_err(|_| Error::Unauthorized)?;
    value.set_sensitive(true);
    Ok(AppendHeaders([(header::SET_COOKIE, value)]))
}

/// Log a browser in. The token is only in a cookie that scripts cannot read.
///
/// The login ends 30 days after the last `GET /api/v1/me`. Changes that are made with the cookie
/// must come from a page of the same origin.
#[utoipa::path(
    post,
    path = "/api/v1/auth/session", operation_id = "create_session", tag = "auth",
    request_body = CreateToken,
    responses(
        (status = 204, description = "Logged in", headers(("Set-Cookie" = String))),
        (status = 401, description = "Wrong username or password", body = ErrorBody),
        (status = 403, description = "Not from a page of this origin", body = ErrorBody),
        (status = 422, description = "Missing device name", body = ErrorBody),
        (status = 429, description = "Too many requests, see `Retry-After`", body = ErrorBody),
    )
)]
pub async fn create(
    _: SameOrigin,
    State(AppState {
        pool, passwords, ..
    }): State<AppState>,
    Json(request): Json<CreateToken>,
) -> Result<(StatusCode, SetCookie), Error> {
    let issued = auth::login(&pool, &passwords, request.into(), Some(BROWSER_LIFETIME)).await?;
    Ok((StatusCode::NO_CONTENT, keep(&issued.token)?))
}

/// Log a browser out, also when its login already ended.
#[utoipa::path(
    delete,
    path = "/api/v1/auth/session", operation_id = "delete_session", tag = "auth",
    responses(
        (status = 204, description = "Logged out", headers(("Set-Cookie" = String))),
        (status = 403, description = "Not from a page of this origin", body = ErrorBody),
        (status = 429, description = "Too many requests, see `Retry-After`", body = ErrorBody),
    )
)]
pub async fn delete(
    _: SameOrigin,
    State(AppState { pool, .. }): State<AppState>,
    headers: HeaderMap,
) -> Result<(StatusCode, SetCookie), Error> {
    if let Some(token) = cookie(&headers) {
        auth::end_login(&pool, token).await?;
    }
    Ok((StatusCode::NO_CONTENT, set_cookie("", 0)?))
}
