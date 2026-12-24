use crate::Error;
use crate::models::{Bean, BeanFields, BeanFilter};
use sqlx::{Executor, PgConnection, Postgres};
use tracing::instrument;
use uuid::Uuid;

#[instrument(name = "data.beans.list", skip_all)]
pub async fn list<'e, E>(executor: E, filter: &BeanFilter) -> Result<Vec<Bean>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        Bean,
        "queries/beans/list.sql",
        filter.barcode.as_ref(),
        filter.roast_level.as_ref(),
        filter.origin_country.as_ref(),
        filter.process.as_ref(),
        filter.flavor_tags.as_deref()
    );
    Ok(query.fetch_all(executor).await?)
}

/// [`Error::NotFound`] if the bean does not exist or is deleted.
#[instrument(name = "data.beans.get", skip_all, fields(bean_id = %id))]
pub async fn get<'e, E>(executor: E, id: Uuid) -> Result<Bean, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Bean, "queries/beans/get.sql", id);
    Ok(query.fetch_one(executor).await?)
}

/// The user who added the bean, locking the row until the transaction ends. Call it inside a
/// transaction before an edit that depends on who made the bean.
#[instrument(name = "data.beans.creator_for_update", skip_all, fields(bean_id = %id))]
pub async fn creator_for_update<'e, E>(executor: E, id: Uuid) -> Result<Uuid, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/beans/creator.sql", id);
    Ok(query.fetch_one(executor).await?.created_by)
}

/// Whether a bag or brew of anyone but `user_id` refers to the bean. Lock the bean first, see
/// [`creator_for_update`], so none can be added before the edit that depends on it.
#[instrument(name = "data.beans.used_by_others", skip_all, fields(bean_id = %id))]
pub async fn used_by_others<'e, E>(executor: E, id: Uuid, user_id: Uuid) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_scalar!("queries/beans/used_by_others.sql", id, user_id);
    Ok(query.fetch_one(executor).await?)
}

/// Adds a bean without tags, see [`set_flavor_tags`]. Returns false and changes nothing if the id
/// is taken, also by a deleted bean. [`Error::ForeignKeyViolation`] if the roaster does not exist.
#[instrument(name = "data.beans.insert", skip_all, fields(bean_id = %id))]
pub async fn insert<'e, E>(
    executor: E,
    id: Uuid,
    created_by: Uuid,
    fields: &BeanFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/beans/insert.sql",
        id,
        fields.roaster_id,
        &fields.name,
        fields.origin_country.as_ref(),
        fields.process.as_ref(),
        fields.variety.as_ref(),
        fields.roast_level.as_ref(),
        &fields.flavor_notes,
        fields.is_blend,
        fields.barcode.as_ref(),
        created_by
    );
    let done = query.execute(executor).await?;
    Ok(done.rows_affected() == 1)
}

/// Replaces the editable fields of a bean, except its tags. [`Error::NotFound`] if the bean does
/// not exist.
#[instrument(name = "data.beans.update", skip_all, fields(bean_id = %id))]
pub async fn update<'e, E>(executor: E, id: Uuid, fields: &BeanFields) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/beans/update.sql",
        id,
        fields.roaster_id,
        &fields.name,
        fields.origin_country.as_ref(),
        fields.process.as_ref(),
        fields.variety.as_ref(),
        fields.roast_level.as_ref(),
        &fields.flavor_notes,
        fields.is_blend,
        fields.barcode.as_ref()
    );
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}

/// Replaces the flavour tags of a bean. Repeated slugs count once and an unknown slug gives
/// [`Error::ForeignKeyViolation`], so run it in a transaction with the change it belongs to.
#[instrument(name = "data.beans.set_flavor_tags", skip_all, fields(bean_id = %id))]
pub async fn set_flavor_tags(
    connection: &mut PgConnection,
    id: Uuid,
    tags: &[String],
) -> Result<(), Error> {
    sqlx::query_file!("queries/beans/delete_flavor_tags.sql", id)
        .execute(&mut *connection)
        .await?;
    sqlx::query_file!("queries/beans/insert_flavor_tags.sql", id, tags)
        .execute(connection)
        .await?;
    Ok(())
}
