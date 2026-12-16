use sqlx::PgPool;
use uuid::Uuid;

use crate::Error;

/// The user a valid token belongs to.
pub struct Caller {
    pub id: Uuid,
    pub is_admin: bool,
}

pub async fn create(
    pool: &PgPool,
    id: Uuid,
    owner_id: Uuid,
    name: &str,
    token_hash: &[u8],
) -> Result<(), Error> {
    sqlx::query_file!("queries/tokens/create.sql", id, owner_id, name, token_hash)
        .execute(pool)
        .await?;
    Ok(())
}

/// Resolves a token hash to its user and records the use. `None` when the
/// token is unknown or revoked, or its user is gone.
pub async fn authenticate(pool: &PgPool, token_hash: &[u8]) -> Result<Option<Caller>, Error> {
    Ok(
        sqlx::query_file_as!(Caller, "queries/tokens/authenticate.sql", token_hash)
            .fetch_optional(pool)
            .await?,
    )
}

/// Revokes one of `owner_id`'s tokens; `NotFound` if there is no such live token.
pub async fn revoke(pool: &PgPool, id: Uuid, owner_id: Uuid) -> Result<(), Error> {
    let done = sqlx::query_file!("queries/tokens/revoke.sql", id, owner_id)
        .execute(pool)
        .await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
