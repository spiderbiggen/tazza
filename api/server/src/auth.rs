//! Password and token helpers. Part of the inner layers: this module must not know about the
//! transport, see `layering.rs`.

use data::Uuid;

pub mod password;
pub mod token;

/// The user a request is made for, resolved from a valid token.
#[derive(Debug, Clone, Copy)]
pub struct SessionUser {
    pub id: Uuid,
    pub is_admin: bool,
}

impl From<data::models::Caller> for SessionUser {
    fn from(caller: data::models::Caller) -> Self {
        Self {
            id: caller.id,
            is_admin: caller.is_admin,
        }
    }
}
