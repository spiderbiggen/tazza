use crate::models::{Bag, BagFields};
use crate::{Error, Timestamp};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The owner's bags, optionally of one bean or stored after `changed_since`, the latest roast date first and bags without one last.
#[instrument(name = "data.bags.list", skip_all)]
pub async fn list<'e, E>(
    executor: E,
    owner_id: Uuid,
    bean_id: Option<Uuid>,
    changed_since: Option<Timestamp>,
) -> Result<Vec<Bag>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(
        Bag,
        "queries/bags/list.sql",
        owner_id,
        bean_id,
        changed_since as _
    );
    Ok(query.fetch_all(executor).await?)
}

/// One of the owner's bags, locking the row until the transaction ends. [`Error::NotFound`] if it
/// does not exist, is deleted or belongs to someone else.
#[instrument(name = "data.bags.get_for_update", skip_all, fields(bag_id = %id))]
pub async fn get_for_update<'e, E>(executor: E, id: Uuid, owner_id: Uuid) -> Result<Bag, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Bag, "queries/bags/get_for_update.sql", id, owner_id);
    Ok(query.fetch_one(executor).await?)
}

/// Adds a bag. Returns false and changes nothing if the id is taken, whoever has it.
/// [`Error::ForeignKeyViolation`] if the bean does not exist.
#[instrument(name = "data.bags.insert", skip_all, fields(bag_id = %id))]
pub async fn insert<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &BagFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/bags/insert.sql",
        id,
        owner_id,
        fields.bean_id,
        fields.roasted_on as _,
        fields.purchased_on as _,
        fields.weight_g,
        fields.price_cents,
        fields.opened_on as _,
        fields.finished_on as _,
        fields.notes.as_ref()
    );
    let done = query.execute(executor).await?;
    Ok(done.rows_affected() == 1)
}

/// Replaces the fields of one of the owner's bags, except its bean, which is fixed.
/// [`Error::NotFound`] if it does not exist, is deleted or belongs to someone else.
#[instrument(name = "data.bags.update", skip_all, fields(bag_id = %id))]
pub async fn update<'e, E>(
    executor: E,
    id: Uuid,
    owner_id: Uuid,
    fields: &BagFields,
) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/bags/update.sql",
        id,
        owner_id,
        fields.roasted_on as _,
        fields.purchased_on as _,
        fields.weight_g,
        fields.price_cents,
        fields.opened_on as _,
        fields.finished_on as _,
        fields.notes.as_ref()
    );
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}

/// Deletes one of the owner's bags; its brews keep referring to it. [`Error::NotFound`] if it does
/// not exist, is already deleted or belongs to someone else.
#[instrument(name = "data.bags.delete", skip_all, fields(bag_id = %id))]
pub async fn delete<'e, E>(executor: E, id: Uuid, owner_id: Uuid) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/bags/delete.sql", id, owner_id);
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
