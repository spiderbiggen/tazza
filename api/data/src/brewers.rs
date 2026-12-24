use crate::Error;
use crate::models::{Brewer, BrewerFields, MethodCategory, RowFilter, TempControl};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The shared brewer models, by brand and name.
#[instrument(name = "data.brewers.list", skip_all)]
pub async fn list<'e, E>(executor: E, rows: &RowFilter) -> Result<Vec<Brewer>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        Brewer,
        "queries/brewers/list.sql",
        rows.changed_since as _,
        rows.ids.as_deref()
    );
    Ok(query.fetch_all(executor).await?)
}

/// [`Error::NotFound`] if the brewer model does not exist or is deleted.
#[instrument(name = "data.brewers.get", skip_all, fields(brewer_id = %id))]
pub async fn get<'e, E>(executor: E, id: Uuid) -> Result<Brewer, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Brewer, "queries/brewers/get.sql", id);
    Ok(query.fetch_one(executor).await?)
}

/// Adds a brewer model. Returns false and changes nothing if the id is taken, also by a deleted one.
#[instrument(name = "data.brewers.insert", skip_all, fields(brewer_id = %id))]
pub async fn insert<'e, E>(
    executor: E,
    id: Uuid,
    created_by: Uuid,
    fields: &BrewerFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/brewers/insert.sql",
        id,
        &fields.brand,
        &fields.name,
        &fields.aliases,
        fields.category as _,
        fields.temp_control as _,
        fields.notes.as_ref(),
        created_by
    );
    let done = query.execute(executor).await?;
    Ok(done.rows_affected() == 1)
}

/// Replaces the fields of a brewer model. [`Error::NotFound`] if it does not exist.
#[instrument(name = "data.brewers.update", skip_all, fields(brewer_id = %id))]
pub async fn update<'e, E>(executor: E, id: Uuid, fields: &BrewerFields) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/brewers/update.sql",
        id,
        &fields.brand,
        &fields.name,
        &fields.aliases,
        fields.category as _,
        fields.temp_control as _,
        fields.notes.as_ref(),
    );
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
