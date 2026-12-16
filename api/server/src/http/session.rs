use axum::extract::FromRequestParts;
use axum::http::header;
use axum::http::request::Parts;

use crate::AppState;
use crate::application::auth::authenticate;
use crate::auth::SessionUser;
use crate::auth::token::from_authorization;
use crate::error::Error;

/// The user making the request, taken from the bearer token in the `Authorization` header.
/// Taking it as a handler argument makes the route require a token.
#[derive(Debug, Clone, Copy)]
pub struct Session(pub SessionUser);

impl FromRequestParts<AppState> for Session {
    type Rejection = Error;

    async fn from_request_parts(parts: &mut Parts, state: &AppState) -> Result<Self, Error> {
        let token = parts
            .headers
            .get(header::AUTHORIZATION)
            .and_then(|value| value.to_str().ok())
            .and_then(from_authorization)
            .ok_or(Error::Unauthorized)?;
        authenticate(&state.pool, token)
            .await?
            .map(Session)
            .ok_or(Error::Unauthorized)
    }
}
