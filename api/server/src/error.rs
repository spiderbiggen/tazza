use crate::application::PersonalError;
use crate::application::auth::{CreateUserError, LoginError, RevokeError};
use crate::application::catalog::CatalogError;
use crate::auth::password::PasswordError;
use axum::Json;
use axum::http::{StatusCode, header};
use axum::response::{IntoResponse, Response};
use serde::Serialize;
use tracing::error;
use utoipa::ToSchema;

/// Everything a handler can fail with, and how each is shown to the client.
#[derive(thiserror::Error, Debug)]
pub enum Error {
    #[error("Authentication required")]
    Unauthorized,
    #[error("Not allowed")]
    Forbidden,
    #[error("Not found")]
    NotFound,
    #[error("{0}")]
    Conflict(&'static str),
    #[error("{0}")]
    Invalid(&'static str),
    #[error(transparent)]
    Data(#[from] data::Error),
    #[error(transparent)]
    Password(#[from] PasswordError),
}

/// The body of every error response.
#[derive(Serialize, ToSchema)]
pub struct ErrorBody {
    error: String,
}

impl From<LoginError> for Error {
    fn from(error: LoginError) -> Self {
        match error {
            LoginError::MissingDeviceName => Error::Invalid("device_name is required"),
            LoginError::InvalidCredentials => Error::Unauthorized,
            LoginError::Password(error) => error.into(),
            LoginError::Data(error) => error.into(),
        }
    }
}

impl From<RevokeError> for Error {
    fn from(error: RevokeError) -> Self {
        match error {
            RevokeError::NotFound => Error::NotFound,
            RevokeError::Data(error) => error.into(),
        }
    }
}

impl From<CreateUserError> for Error {
    fn from(error: CreateUserError) -> Self {
        match error {
            CreateUserError::UsernameTaken => Error::Conflict("That username is taken"),
            CreateUserError::Password(error) => error.into(),
            CreateUserError::Data(error) => error.into(),
        }
    }
}

impl From<CatalogError> for Error {
    fn from(error: CatalogError) -> Self {
        match error {
            CatalogError::Invalid(message) => Error::Invalid(message),
            CatalogError::NotFound => Error::NotFound,
            CatalogError::Forbidden => Error::Forbidden,
            CatalogError::InUse => Error::Conflict("Still in use"),
            CatalogError::Data(error) => error.into(),
        }
    }
}

impl From<PersonalError> for Error {
    fn from(error: PersonalError) -> Self {
        match error {
            PersonalError::Invalid(message) => Error::Invalid(message),
            PersonalError::NotFound => Error::NotFound,
            PersonalError::Data(error) => error.into(),
        }
    }
}

impl IntoResponse for Error {
    fn into_response(self) -> Response {
        let status = match &self {
            Error::Unauthorized => StatusCode::UNAUTHORIZED,
            Error::Forbidden => StatusCode::FORBIDDEN,
            Error::NotFound => StatusCode::NOT_FOUND,
            Error::Conflict(_) => StatusCode::CONFLICT,
            Error::Invalid(_) => StatusCode::UNPROCESSABLE_ENTITY,
            Error::Data(_) | Error::Password(_) => StatusCode::INTERNAL_SERVER_ERROR,
        };
        // Internal errors are logged in full and shown to the client without details.
        let message = if status == StatusCode::INTERNAL_SERVER_ERROR {
            error!("request failed: {self}");
            "Internal error".to_owned()
        } else {
            self.to_string()
        };
        let mut response = (status, Json(ErrorBody { error: message })).into_response();
        if status == StatusCode::UNAUTHORIZED {
            response.headers_mut().insert(
                header::WWW_AUTHENTICATE,
                header::HeaderValue::from_static("Bearer"),
            );
        }
        response
    }
}
