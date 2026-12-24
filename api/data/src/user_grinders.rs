use crate::models::{FinerIs, Grinder, SettingType, UserGrinder, UserGrinderFields};
use crate::{Error, Timestamp};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The owner's grinders, oldest first.
#[instrument(name = "data.user_grinders.list", skip_all)]
pub async fn list<'e, E>(
    executor: E,
    owner_id: Uuid,
    changed_since: Option<Timestamp>,
) -> Result<Vec<UserGrinder>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        UserGrinder,
        "queries/user_grinders/list.sql",
        owner_id,
        changed_since as _
    );
    Ok(query.fetch_all(executor).await?)
}

/// One of the owner's grinders, locking the row until the transaction ends. [`Error::NotFound`]
/// if it does not exist, is deleted or belongs to someone else.
#[instrument(name = "data.user_grinders.get_for_update", skip_all, fields(user_grinder_id = %id))]
pub async fn get_for_update<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
) -> Result<UserGrinder, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        UserGrinder,
        "queries/user_grinders/get_for_update.sql",
        id,
        owner_id
    );
    Ok(query.fetch_one(executor).await?)
}

/// The model of one of the owner's grinders. [`Error::NotFound`] if the grinder does not exist,
/// belongs to someone else, or is deleted, unless `or_deleted`.
#[instrument(name = "data.user_grinders.model", skip_all, fields(user_grinder_id = %id))]
pub async fn model<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    or_deleted: bool,
) -> Result<Grinder, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        Grinder,
        "queries/user_grinders/model.sql",
        id,
        owner_id,
        or_deleted
    );
    Ok(query.fetch_one(executor).await?)
}

/// Adds a grinder. Returns false and changes nothing if the id is taken, whoever has it.
/// [`Error::ForeignKeyViolation`] if the model does not exist.
#[instrument(name = "data.user_grinders.insert", skip_all, fields(user_grinder_id = %id))]
pub async fn insert<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &UserGrinderFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/user_grinders/insert.sql",
        id,
        owner_id,
        fields.grinder_id,
        fields.nickname.as_ref(),
        fields.calibrated_at as _,
        fields.notes.as_ref()
    );
    let done = query.execute(executor).await?;
    Ok(done.rows_affected() == 1)
}

/// Replaces the fields of one of the owner's grinders, except its model, which is fixed.
/// [`Error::NotFound`] if it does not exist, is deleted or belongs to someone else.
#[instrument(name = "data.user_grinders.update", skip_all, fields(user_grinder_id = %id))]
pub async fn update<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &UserGrinderFields,
) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/user_grinders/update.sql",
        id,
        owner_id,
        fields.nickname.as_ref(),
        fields.calibrated_at as _,
        fields.notes.as_ref()
    );
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}

/// Deletes one of the owner's grinders; its brews keep referring to it. [`Error::NotFound`] if it
/// does not exist, is already deleted or belongs to someone else.
#[instrument(name = "data.user_grinders.delete", skip_all, fields(user_grinder_id = %id))]
pub async fn delete<'e, E>(executor: E, id: Uuid, owner_id: Uuid) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/user_grinders/delete.sql", id, owner_id);
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
