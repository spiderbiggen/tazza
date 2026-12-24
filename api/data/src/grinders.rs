use crate::Error;
use crate::models::{FinerIs, Grinder, GrinderFields, RowFilter, SettingType};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The shared grinder models, by brand and name.
#[instrument(name = "data.grinders.list", skip_all)]
pub async fn list<'e, E>(executor: E, rows: &RowFilter) -> Result<Vec<Grinder>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        Grinder,
        "queries/grinders/list.sql",
        rows.changed_since as _,
        rows.ids.as_deref()
    );
    Ok(query.fetch_all(executor).await?)
}

/// [`Error::NotFound`] if the grinder model does not exist or is deleted.
#[instrument(name = "data.grinders.get", skip_all, fields(grinder_id = %id))]
pub async fn get<'e, E>(executor: E, id: Uuid) -> Result<Grinder, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Grinder, "queries/grinders/get.sql", id);
    Ok(query.fetch_one(executor).await?)
}

/// Adds a grinder model. Returns false and changes nothing if the id is taken, also by a deleted one.
#[instrument(name = "data.grinders.insert", skip_all, fields(grinder_id = %id))]
pub async fn insert<'e, E>(
    executor: E,
    id: Uuid,
    created_by: Uuid,
    fields: &GrinderFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/grinders/insert.sql",
        id,
        &fields.brand,
        &fields.name,
        &fields.aliases,
        fields.burr_tag.as_ref(),
        fields.setting_type as _,
        fields.finer_is as _,
        fields.min_main,
        fields.max_main,
        fields.step_main,
        fields.min_fine,
        fields.max_fine,
        fields.step_fine,
        created_by
    );
    let done = query.execute(executor).await?;
    Ok(done.rows_affected() == 1)
}

/// Replaces the fields of a grinder model. [`Error::NotFound`] if it does not exist.
#[instrument(name = "data.grinders.update", skip_all, fields(grinder_id = %id))]
pub async fn update<'e, E>(executor: E, id: Uuid, fields: &GrinderFields) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/grinders/update.sql",
        id,
        &fields.brand,
        &fields.name,
        &fields.aliases,
        fields.burr_tag.as_ref(),
        fields.setting_type as _,
        fields.finer_is as _,
        fields.min_main,
        fields.max_main,
        fields.step_main,
        fields.min_fine,
        fields.max_fine,
        fields.step_fine,
    );
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
