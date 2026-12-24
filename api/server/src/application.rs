//! The workflows behind the endpoints. Part of the inner layers: no axum and no status codes,
//! see `layering.rs`.

pub mod auth;
pub mod bags;
pub mod brews;
pub mod catalog;
pub mod gear;
pub mod images;
pub mod imports;
pub mod recipes;

/// What a write to a client-made id did. The row is as stored afterwards.
#[derive(Debug)]
pub enum Put<T> {
    Created(T),
    Replaced(T),
}

/// Why a workflow on the caller's own rows failed. Someone else's row is [`Self::NotFound`], so
/// that ids cannot be probed.
#[derive(thiserror::Error, Debug)]
pub enum PersonalError {
    #[error("{0}")]
    Invalid(&'static str),
    #[error("Not found")]
    NotFound,
    #[error(transparent)]
    Data(data::Error),
}

impl From<data::Error> for PersonalError {
    fn from(error: data::Error) -> Self {
        match error {
            data::Error::NotFound => Self::NotFound,
            data::Error::ForeignKeyViolation(_) => {
                Self::Invalid("references a row that does not exist")
            }
            error => Self::Data(error),
        }
    }
}
