//! Rows read from and written to the database.

use chrono::{DateTime, Utc};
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

#[derive(Debug, Clone)]
pub struct Roaster {
    pub id: Uuid,
    pub name: String,
    pub country: Option<String>,
    pub website: Option<String>,
    pub created_by: Uuid,
    pub created_at: DateTime<Utc>,
    pub updated_at: DateTime<Utc>,
}

/// A roaster to add; `created_by` is passed separately.
#[derive(Debug, Clone)]
pub struct NewRoaster {
    pub id: Uuid,
    pub name: String,
    pub country: Option<String>,
    pub website: Option<String>,
}

/// A slug and name from the fixed flavour vocabulary.
#[derive(Debug, Clone)]
pub struct FlavorTag {
    pub id: String,
    pub name: String,
}

#[derive(Debug, Clone)]
pub struct Bean {
    pub id: Uuid,
    pub roaster_id: Option<Uuid>,
    pub name: String,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    pub variety: Option<String>,
    pub roast_level: Option<String>,
    /// Free-text tasting notes.
    pub flavor_notes: Vec<String>,
    /// Slugs of [`FlavorTag`]s, sorted.
    pub flavor_tags: Vec<String>,
    pub is_blend: bool,
    pub barcode: Option<String>,
    pub created_by: Uuid,
    pub created_at: DateTime<Utc>,
    pub updated_at: DateTime<Utc>,
}

/// The editable fields of a bean, except its tags, which are set separately.
#[derive(Debug, Clone)]
pub struct BeanFields {
    pub roaster_id: Option<Uuid>,
    pub name: String,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    pub variety: Option<String>,
    pub roast_level: Option<String>,
    pub flavor_notes: Vec<String>,
    pub is_blend: bool,
    pub barcode: Option<String>,
}

/// Filters for listing beans; `None` means no filter.
#[derive(Debug, Clone, Default)]
pub struct BeanFilter {
    pub barcode: Option<String>,
    pub roast_level: Option<String>,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    /// A bean matches if it has any of these tags.
    pub flavor_tags: Option<Vec<String>>,
}
