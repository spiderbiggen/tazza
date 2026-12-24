//! The workflows behind the endpoints. Part of the inner layers: no axum and no status codes,
//! see `layering.rs`.

pub mod auth;
pub mod bags;
pub mod brews;
pub mod catalog;
pub mod export;
pub mod gear;
pub mod images;
pub mod imports;
pub mod recipes;
pub mod sync;

use crate::auth::SessionUser;
use data::{PgTransaction, Pool, Timestamp};

/// Who makes an edit, and when they made it if that was earlier than now.
#[derive(Debug, Clone, Copy)]
pub struct Edit {
    pub user: SessionUser,
    pub made_at: Option<Timestamp>,
}

impl Edit {
    /// Starts the transaction to store the edit in.
    async fn begin(&self, pool: &Pool) -> Result<PgTransaction<'static>, data::Error> {
        data::begin_edit(pool, self.made_at).await
    }
}

/// What a write to a client-made id did. The row is as stored afterwards.
#[derive(Debug)]
pub enum Put<T> {
    Created(T),
    Replaced(T),
}

impl<T> Put<T> {
    fn new(created: bool, row: T) -> Self {
        if created {
            Self::Created(row)
        } else {
            Self::Replaced(row)
        }
    }
}

fn require_name(name: &str) -> Result<(), &'static str> {
    if name.trim().is_empty() {
        return Err("name is required");
    }
    Ok(())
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

/// The row that a field refers to. When there is none, the field is wrong, and not the address.
fn referred<T>(row: Result<T, data::Error>, message: &'static str) -> Result<T, PersonalError> {
    row.map_err(|error| match error {
        data::Error::NotFound => PersonalError::Invalid(message),
        error => error.into(),
    })
}
