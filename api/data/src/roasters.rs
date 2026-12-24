use crate::Error;
use crate::models::{Roaster, RoasterFields, RowFilter};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

#[instrument(name = "data.roasters.list", skip_all)]
pub async fn list<'e, E>(executor: E, rows: &RowFilter) -> Result<Vec<Roaster>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        Roaster,
        "queries/roasters/list.sql",
        rows.changed_since as _,
        rows.ids.as_deref()
    );
    Ok(query.fetch_all(executor).await?)
}

/// [`Error::NotFound`] if the roaster does not exist or is deleted.
#[instrument(name = "data.roasters.get", skip_all, fields(roaster_id = %id))]
pub async fn get<'e, E>(executor: E, id: Uuid) -> Result<Roaster, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Roaster, "queries/roasters/get.sql", id);
    Ok(query.fetch_one(executor).await?)
}

/// Adds a roaster. Returns false and changes nothing if the id is taken, also by a deleted
/// roaster.
#[instrument(name = "data.roasters.insert", skip_all, fields(roaster_id = %id))]
pub async fn insert<'e, E>(
    executor: E,
    id: Uuid,
    created_by: Uuid,
    fields: &RoasterFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/roasters/insert.sql",
        id,
        &fields.name,
        fields.country.as_ref(),
        fields.website.as_ref(),
        created_by,
        fields.logo_image_id
    );
    let done = query.execute(executor).await?;
    Ok(done.rows_affected() == 1)
}

/// Replaces the editable fields of a roaster. [`Error::NotFound`] if the roaster does not exist.
#[instrument(name = "data.roasters.update", skip_all, fields(roaster_id = %id))]
pub async fn update<'e, E>(executor: E, id: Uuid, fields: &RoasterFields) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/roasters/update.sql",
        id,
        &fields.name,
        fields.country.as_ref(),
        fields.website.as_ref(),
        fields.logo_image_id
    );
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
