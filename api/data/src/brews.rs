use crate::Error;
use crate::models::{Brew, BrewFields, BrewFilter, Rating};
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
        filter.to as _
    );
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

/// Adds a brew. Returns false and changes nothing if the id is taken, whoever has it.
/// [`Error::ForeignKeyViolation`] if the bean, grinder or method does not exist. It does not check
/// who owns the grinder.
#[instrument(name = "data.brews.insert", skip_all, fields(brew_id = %id))]
pub async fn insert<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &BrewFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/brews/insert.sql",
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
        fields.notes.as_ref()
    );
    let done = query.execute(executor).await?;
    Ok(done.rows_affected() == 1)
}

/// Replaces the fields of one of the owner's brews. [`Error::NotFound`] if it does not exist, is
/// deleted or belongs to someone else, and otherwise like [`insert`].
#[instrument(name = "data.brews.update", skip_all, fields(brew_id = %id))]
pub async fn update<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &BrewFields,
) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/brews/update.sql",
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
        fields.notes.as_ref()
    );
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
