use crate::application::PersonalError;
use crate::application::auth::{CreateUserError, LoginError, RevokeError};
use crate::application::catalog::CatalogError;
use crate::application::images::ImageError;
use crate::application::imports::ImportError;
use crate::auth::password::PasswordError;
use crate::images::ProcessError;
use crate::shopify::web::FetchError;
use std::time::Duration;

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
    #[error("Too large")]
    TooLarge,
    #[error("{0}")]
    Unsupported(&'static str),
    /// The client has to wait this long.
    #[error("Too many requests")]
    TooManyRequests(Duration),
    /// Another server did not do its part.
    #[error("{0}")]
    Upstream(&'static str),
    #[error(transparent)]
    Image(ImageError),
    #[error(transparent)]
    Data(data::Error),
    #[error(transparent)]
    Password(#[from] PasswordError),
}

/// The body of every error response.
#[derive(Serialize, ToSchema)]
pub struct ErrorBody {
    error: String,
}

impl From<data::Error> for Error {
    fn from(error: data::Error) -> Self {
        match error {
            data::Error::Outdated(_) => Self::Conflict("A later edit is stored"),
            error => Self::Data(error),
        }
    }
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
            CreateUserError::BlankCredentials => {
                Error::Invalid("The username and password must not be blank")
            }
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

impl From<ImageError> for Error {
    fn from(error: ImageError) -> Self {
        match error {
            ImageError::NotFound => Error::NotFound,
            ImageError::Process(ProcessError::Unsupported) => {
                Error::Unsupported("Only JPEG, PNG and WebP images are accepted")
            }
            ImageError::Process(ProcessError::Broken) => Error::Invalid("the image cannot be read"),
            ImageError::Process(ProcessError::TooManyPixels) => {
                Error::Invalid("the image has too many pixels")
            }
            ImageError::Data(error) => error.into(),
            error => Error::Image(error),
        }
    }
}

impl From<ImportError> for Error {
    fn from(error: ImportError) -> Self {
        match error {
            ImportError::Invalid(message) => Error::Invalid(message),
            ImportError::NotFound => Error::NotFound,
            ImportError::Fetch(FetchError::Refused) => {
                Error::Upstream("The shop does not allow this")
            }
            ImportError::Fetch(FetchError::TooLarge) => {
                Error::Upstream("The shop sent too much to read")
            }
            ImportError::Fetch(FetchError::Unreachable | FetchError::NotFound) => {
                Error::Upstream("The shop cannot be reached")
            }
            ImportError::Catalog(error) => error.into(),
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
            Error::TooLarge => StatusCode::PAYLOAD_TOO_LARGE,
            Error::Unsupported(_) => StatusCode::UNSUPPORTED_MEDIA_TYPE,
            Error::TooManyRequests(_) => StatusCode::TOO_MANY_REQUESTS,
            Error::Upstream(_) => StatusCode::BAD_GATEWAY,
            Error::Image(_) | Error::Data(_) | Error::Password(_) => {
                StatusCode::INTERNAL_SERVER_ERROR
            }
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
        if let Error::TooManyRequests(wait) = self {
            let seconds = wait.as_secs() + 1;
            response
                .headers_mut()
                .insert(header::RETRY_AFTER, seconds.into());
        }
        response
    }
}
