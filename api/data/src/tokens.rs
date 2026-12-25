use crate::Error;
use crate::models::{Caller, NewToken};
use sqlx::{Executor, Postgres};
use std::time::Duration;
use tracing::instrument;
use uuid::Uuid;

#[instrument(name = "data.tokens.insert", skip_all, fields(token_id = %token.id))]
pub async fn insert<'e, E>(executor: E, token: &NewToken) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/tokens/insert.sql",
        token.id,
        token.owner_id,
        &token.name,
        &token.token_hash,
        token.lifetime.map(|lifetime| lifetime.as_secs_f64())
    );
    query.execute(executor).await?;
    Ok(())
}

/// Resolves a token hash to its user and records the use, to the minute. `None` when the token is
/// unknown, ended or revoked, or its user is gone.
#[instrument(name = "data.tokens.authenticate", skip_all)]
pub async fn authenticate<'e, E>(executor: E, token_hash: &[u8]) -> Result<Option<Caller>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Caller, "queries/tokens/authenticate.sql", token_hash);
    Ok(query.fetch_optional(executor).await?)
}

/// Revokes a token of `owner_id`. [`Error::NotFound`] if there is no such live token.
#[instrument(name = "data.tokens.revoke", skip_all, fields(token_id = %id, owner_id = %owner_id))]
pub async fn revoke<'e, E>(executor: E, id: Uuid, owner_id: Uuid) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/tokens/revoke.sql", id, owner_id);
    query.fetch_one(executor).await?;
    Ok(())
}

/// Makes a token that ends, and has not yet, last for `lifetime` from now.
#[instrument(name = "data.tokens.extend", skip_all)]
pub async fn extend<'e, E>(executor: E, token_hash: &[u8], lifetime: Duration) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/tokens/extend.sql",
        token_hash,
        lifetime.as_secs_f64()
    );
    query.execute(executor).await?;
    Ok(())
}

/// Revokes the token with this hash, if there is one.
#[instrument(name = "data.tokens.revoke_by_hash", skip_all)]
pub async fn revoke_by_hash<'e, E>(executor: E, token_hash: &[u8]) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/tokens/revoke_by_hash.sql", token_hash);
    query.execute(executor).await?;
    Ok(())
}
