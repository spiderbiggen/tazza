use sqlx::PgPool;
use time::OffsetDateTime;
use uuid::Uuid;

use crate::Error;

pub struct Roaster {
    pub id: Uuid,
    pub name: String,
    pub country: Option<String>,
    pub website: Option<String>,
    pub created_by: Uuid,
    pub created_at: OffsetDateTime,
    pub updated_at: OffsetDateTime,
}

pub struct NewRoaster {
    pub id: Uuid,
    pub name: String,
    pub country: Option<String>,
    pub website: Option<String>,
}

pub async fn list(pool: &PgPool) -> Result<Vec<Roaster>, Error> {
    Ok(sqlx::query_file_as!(Roaster, "queries/roasters/list.sql")
        .fetch_all(pool)
        .await?)
}

pub async fn get(pool: &PgPool, id: Uuid) -> Result<Roaster, Error> {
    sqlx::query_file_as!(Roaster, "queries/roasters/get.sql", id)
        .fetch_optional(pool)
        .await?
        .ok_or(Error::NotFound)
}

pub async fn create(pool: &PgPool, created_by: Uuid, r: NewRoaster) -> Result<Roaster, Error> {
    Ok(sqlx::query_file_as!(
        Roaster,
        "queries/roasters/create.sql",
        r.id,
        r.name,
        r.country,
        r.website,
        created_by
    )
    .fetch_one(pool)
    .await?)
}
