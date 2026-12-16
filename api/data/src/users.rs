use sqlx::PgPool;
use uuid::Uuid;

use crate::Error;

pub struct Login {
    pub id: Uuid,
    pub password_hash: String,
}

/// Finds an active user by username (case-insensitive).
pub async fn find_login(pool: &PgPool, username: &str) -> Result<Option<Login>, Error> {
    Ok(
        sqlx::query_file_as!(Login, "queries/users/find_login.sql", username)
            .fetch_optional(pool)
            .await?,
    )
}

pub async fn create(
    pool: &PgPool,
    id: Uuid,
    username: &str,
    password_hash: &str,
    admin: bool,
) -> Result<(), Error> {
    let role = if admin { "admin" } else { "user" };
    sqlx::query_file!(
        "queries/users/create.sql",
        id,
        username,
        password_hash,
        role
    )
    .execute(pool)
    .await?;
    Ok(())
}

pub async fn count(pool: &PgPool) -> Result<i64, Error> {
    Ok(sqlx::query_file!("queries/users/count.sql")
        .fetch_one(pool)
        .await?
        .count)
}
