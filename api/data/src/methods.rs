use crate::models::{Method, MethodCategory, MethodFields};
use crate::{Error, Timestamp};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The built-in brew methods, or those of `owner_id`, by name.
#[instrument(name = "data.methods.list", skip_all)]
pub async fn list<'e, E>(
    executor: E,
    owner_id: Option<Uuid>,
    changed_since: Option<Timestamp>,
) -> Result<Vec<Method>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        Method,
        "queries/methods/list.sql",
        owner_id,
        changed_since as _
    );
    Ok(query.fetch_all(executor).await?)
}

/// A built-in method, or one of `owner_id`. [`Error::NotFound`] if it does not exist or is deleted,
/// and for a built-in method when an owner is given.
#[instrument(name = "data.methods.get", skip_all, fields(method_id = %id))]
pub async fn get<'e, E>(executor: E, id: Uuid, owner_id: Option<Uuid>) -> Result<Method, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Method, "queries/methods/get.sql", id, owner_id);
    Ok(query.fetch_one(executor).await?)
}

/// Adds a method, or replaces its fields when the id exists. Returns whether it was added.
/// [`Error::NotFound`] if the method is deleted, built in or belongs to someone else.
#[instrument(name = "data.methods.put", skip_all, fields(method_id = %id))]
pub async fn put<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &MethodFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_scalar!(
        "queries/methods/put.sql",
        id,
        owner_id,
        fields.name,
        fields.category as _
    );
    Ok(query.fetch_one(executor).await?)
}

/// Deletes one of the owner's methods; recipes and brews keep referring to it. [`Error::NotFound`]
/// if it does not exist, is already deleted, is built in or belongs to someone else.
#[instrument(name = "data.methods.delete", skip_all, fields(method_id = %id))]
pub async fn delete<'e, E>(executor: E, id: Uuid, owner_id: Uuid) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/methods/delete.sql", id, owner_id);
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
