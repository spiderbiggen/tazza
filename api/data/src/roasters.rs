use crate::Error;
use crate::models::{NewRoaster, Roaster};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

#[instrument(name = "data.roasters.list", skip_all)]
pub async fn list<'e, E>(executor: E) -> Result<Vec<Roaster>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Roaster, "queries/roasters/list.sql");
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

/// Adds a roaster. [`Error::UniqueViolation`] if the id exists.
#[instrument(name = "data.roasters.insert", skip_all, fields(roaster_id = %roaster.id))]
pub async fn insert<'e, E>(
    executor: E,
    created_by: Uuid,
    roaster: &NewRoaster,
) -> Result<Roaster, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        Roaster,
        "queries/roasters/insert.sql",
        roaster.id,
        &roaster.name,
        roaster.country.as_ref(),
        roaster.website.as_ref(),
        created_by
    );
    Ok(query.fetch_one(executor).await?)
}
