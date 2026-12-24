use crate::Error;
use crate::models::{Brew, BrewFields, BrewFilter, NamedBrew, Rating};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The owner's brews that match `filter`, newest first.
#[instrument(name = "data.brews.list", skip_all)]
pub async fn list<'e, E>(
    executor: E,
    owner_id: Uuid,
    filter: &BrewFilter,
) -> Result<Vec<Brew>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        Brew,
        "queries/brews/list.sql",
        owner_id,
        filter.bean_id,
        filter.user_grinder_id,
        filter.method_id,
        filter.from as _,
        filter.to as _,
        filter.changed_since as _
    );
    Ok(query.fetch_all(executor).await?)
}

/// All brews of the owner with names instead of ids, newest first.
#[instrument(name = "data.brews.named", skip_all)]
pub async fn named<'e, E>(executor: E, owner_id: Uuid) -> Result<Vec<NamedBrew>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(NamedBrew, "queries/brews/named.sql", owner_id);
    Ok(query.fetch_all(executor).await?)
}

/// One of the owner's brews. [`Error::NotFound`] if it does not exist, is deleted or belongs to
/// someone else.
#[instrument(name = "data.brews.get", skip_all, fields(brew_id = %id))]
pub async fn get<'e, E>(executor: E, id: Uuid, owner_id: Uuid) -> Result<Brew, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Brew, "queries/brews/get.sql", id, owner_id);
    Ok(query.fetch_one(executor).await?)
}

/// Adds a brew, or replaces its fields when the id exists. Returns whether it was added.
/// [`Error::NotFound`] if the brew is deleted or belongs to someone else, and
/// [`Error::ForeignKeyViolation`] if the bean, bag, grinder, brewer, method or recipe does not
/// exist. It does not check who owns them.
#[instrument(name = "data.brews.put", skip_all, fields(brew_id = %id))]
pub async fn put<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &BrewFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_scalar!(
        "queries/brews/put.sql",
        id,
        owner_id,
        fields.brewed_at as _,
        fields.bean_id,
        fields.user_grinder_id,
        fields.method_id,
        fields.grind_main,
        fields.grind_fine,
        fields.dose_g,
        fields.yield_g,
        fields.water_g,
        fields.water_temp_c,
        fields.time_s,
        fields.rating as _,
        fields.score,
        &fields.taste_tags,
        fields.notes.as_ref(),
        fields.bag_id,
        fields.user_brewer_id,
        fields.recipe_id
    );
    Ok(query.fetch_one(executor).await?)
}

/// Deletes one of the owner's brews. [`Error::NotFound`] if it does not exist, is already deleted
/// or belongs to someone else.
#[instrument(name = "data.brews.delete", skip_all, fields(brew_id = %id))]
pub async fn delete<'e, E>(executor: E, id: Uuid, owner_id: Uuid) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/brews/delete.sql", id, owner_id);
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
