use crate::models::RowRef;
use crate::{Error, Timestamp};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The moment to ask for changes from next time, when the lists are read in this transaction.
#[instrument(name = "data.sync.cursor", skip_all)]
pub async fn cursor<'e, E>(executor: E) -> Result<Timestamp, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_scalar!("queries/sync/cursor.sql");
    Ok(query.fetch_one(executor).await?)
}

/// The owner's rows that were deleted after `since`.
#[instrument(name = "data.sync.deleted", skip_all)]
pub async fn deleted<'e, E>(
    executor: E,
    owner_id: Uuid,
    since: Timestamp,
) -> Result<Vec<RowRef>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(RowRef, "queries/sync/deleted.sql", owner_id, since as _);
    Ok(query.fetch_all(executor).await?)
}

/// The shared rows that the user's rows refer to, when either changed after `since`, or all.
#[instrument(name = "data.sync.shared", skip_all)]
pub async fn shared<'e, E>(
    executor: E,
    user_id: Uuid,
    since: Option<Timestamp>,
) -> Result<Vec<RowRef>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(RowRef, "queries/sync/shared.sql", user_id, since as _);
    Ok(query.fetch_all(executor).await?)
}
