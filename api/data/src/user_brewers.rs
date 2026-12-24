use crate::models::{UserBrewer, UserBrewerFields};
use crate::{Error, Timestamp};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The owner's brewers, oldest first.
#[instrument(name = "data.user_brewers.list", skip_all)]
pub async fn list<'e, E>(
    executor: E,
    owner_id: Uuid,
    changed_since: Option<Timestamp>,
) -> Result<Vec<UserBrewer>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        UserBrewer,
        "queries/user_brewers/list.sql",
        owner_id,
        changed_since as _
    );
    Ok(query.fetch_all(executor).await?)
}

/// One of the owner's brewers, locking the row until the transaction ends. [`Error::NotFound`]
/// if it does not exist, is deleted or belongs to someone else.
#[instrument(name = "data.user_brewers.get_for_update", skip_all, fields(user_brewer_id = %id))]
pub async fn get_for_update<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
) -> Result<UserBrewer, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        UserBrewer,
        "queries/user_brewers/get_for_update.sql",
        id,
        owner_id
    );
    Ok(query.fetch_one(executor).await?)
}

/// Adds a brewer. Returns false and changes nothing if the id is taken, whoever has it.
/// [`Error::ForeignKeyViolation`] if the model does not exist.
#[instrument(name = "data.user_brewers.insert", skip_all, fields(user_brewer_id = %id))]
pub async fn insert<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &UserBrewerFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/user_brewers/insert.sql",
        id,
        owner_id,
        fields.brewer_id,
        fields.nickname.as_ref(),
        fields.notes.as_ref()
    );
    let done = query.execute(executor).await?;
    Ok(done.rows_affected() == 1)
}

/// Replaces the fields of one of the owner's brewers, except its model, which is fixed.
/// [`Error::NotFound`] if it does not exist, is deleted or belongs to someone else.
#[instrument(name = "data.user_brewers.update", skip_all, fields(user_brewer_id = %id))]
pub async fn update<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &UserBrewerFields,
) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/user_brewers/update.sql",
        id,
        owner_id,
        fields.nickname.as_ref(),
        fields.notes.as_ref()
    );
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}

/// Deletes one of the owner's brewers; its brews keep referring to it. [`Error::NotFound`] if it
/// does not exist, is already deleted or belongs to someone else.
#[instrument(name = "data.user_brewers.delete", skip_all, fields(user_brewer_id = %id))]
pub async fn delete<'e, E>(executor: E, id: Uuid, owner_id: Uuid) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/user_brewers/delete.sql", id, owner_id);
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
