//! Rows read from and written to the database.

use uuid::Uuid;

/// A user as needed to check a password.
#[derive(Debug, Clone)]
pub struct Login {
    pub id: Uuid,
    pub password_hash: String,
}

/// A user to add.
#[derive(Debug, Clone)]
pub struct NewUser {
    pub id: Uuid,
    pub username: String,
    pub password_hash: String,
    pub is_admin: bool,
}

/// A device token to add. Only the hash of the token is stored.
#[derive(Debug, Clone)]
pub struct NewToken {
    pub id: Uuid,
    pub owner_id: Uuid,
    pub name: String,
    pub token_hash: Vec<u8>,
}

/// The user a valid token belongs to.
#[derive(Debug, Clone)]
pub struct Caller {
    pub id: Uuid,
    pub is_admin: bool,
}
