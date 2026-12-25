use axum::extract::FromRequestParts;
use axum::http::request::Parts;

use crate::AppState;
use crate::application::Edit;
use crate::application::auth::authenticate;
use crate::auth::SessionUser;
use crate::error::Error;
use crate::http::browser::request_token;
use jiff::Timestamp;
use utoipa::IntoParams;

/// The user making the request, taken from the bearer token in the `Authorization` header, or else
/// from the cookie of a browser that is logged in.
/// Taking it as a handler argument makes the route require a token.
#[derive(Debug, Clone, Copy)]
pub struct Session(pub SessionUser);

/// An edit by the user making the request, for handlers that write a row with a client-made id. The
/// `Edited-At` header says when it was made, see [`EditedAt`].
#[derive(Debug, Clone, Copy)]
pub struct Editor(pub Edit);

/// Documents the header that [`Editor`] reads.
#[derive(IntoParams)]
#[into_params(parameter_in = Header)]
#[expect(dead_code, reason = "only read by the derive")]
pub struct EditedAt {
    /// When the user made this edit, if that was earlier. Responds 409 when a later edit is stored.
    #[param(rename = "Edited-At", value_type = Option<String>, format = DateTime)]
    edited_at: Option<String>,
}

impl FromRequestParts<AppState> for Editor {
    type Rejection = Error;

    async fn from_request_parts(parts: &mut Parts, state: &AppState) -> Result<Self, Error> {
        let Session(user) = Session::from_request_parts(parts, state).await?;
        let made_at = parts
            .headers
            .get("edited-at")
            .map(|value| value.to_str().ok()?.parse::<Timestamp>().ok())
            .map(|time| time.ok_or(Error::Invalid("Edited-At is not a time")))
            .transpose()?;
        Ok(Self(Edit {
            user,
            made_at: made_at.map(Into::into),
        }))
    }
}

impl FromRequestParts<AppState> for Session {
    type Rejection = Error;

    async fn from_request_parts(parts: &mut Parts, state: &AppState) -> Result<Self, Error> {
        let token = request_token(&parts.method, &parts.headers)?.ok_or(Error::Unauthorized)?;
        authenticate(&state.pool, token)
            .await?
            .map(Session)
            .ok_or(Error::Unauthorized)
    }
}
