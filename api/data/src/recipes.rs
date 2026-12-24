use crate::models::{GrindRange, Recipe, RecipeFields, RecipeStep, RowFilter};
use crate::{Error, Timestamp};
use sqlx::types::Json;
use sqlx::{Executor, PgConnection, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The public recipes, or all of `owner_id`, by name. Optionally of one method.
#[instrument(name = "data.recipes.list", skip_all)]
pub async fn list<'e, E>(
    executor: E,
    owner_id: Option<Uuid>,
    method_id: Option<Uuid>,
    rows: &RowFilter,
) -> Result<Vec<Recipe>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let id = None::<Uuid>;
    let query = sqlx::query_file_as!(
        Recipe,
        "queries/recipes/list.sql",
        owner_id,
        id,
        method_id,
        rows.changed_since as _,
        rows.ids.as_deref()
    );
    Ok(query.fetch_all(executor).await?)
}

/// A public recipe, or one of `owner_id`. [`Error::NotFound`] if there is no such recipe.
#[instrument(name = "data.recipes.get", skip_all, fields(recipe_id = %id))]
pub async fn get<'e, E>(executor: E, id: Uuid, owner_id: Option<Uuid>) -> Result<Recipe, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let method_id = None::<Uuid>;
    let query = sqlx::query_file_as!(
        Recipe,
        "queries/recipes/list.sql",
        owner_id,
        id,
        method_id,
        None::<Timestamp> as _,
        None::<&[Uuid]>
    );
    Ok(query.fetch_one(executor).await?)
}

/// Whether `user_id` can read the recipe, because it is public or their own.
#[instrument(name = "data.recipes.is_readable", skip_all, fields(recipe_id = %id))]
pub async fn is_readable<'e, E>(executor: E, id: Uuid, user_id: Uuid) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_scalar!("queries/recipes/is_readable.sql", id, user_id);
    Ok(query.fetch_one(executor).await?)
}

/// Adds a recipe with its grind ranges, or replaces both when the id exists. Returns whether it was
/// added. [`Error::NotFound`] if the recipe is deleted, built in or belongs to someone else, and
/// [`Error::ForeignKeyViolation`] if the method, bean, brewer or a grinder does not exist. Run it in
/// a transaction, because it takes several statements.
#[instrument(name = "data.recipes.put", skip_all, fields(recipe_id = %id))]
pub async fn put(
    connection: &mut PgConnection,
    id: Uuid,
    owner_id: Uuid,
    fields: &RecipeFields,
) -> Result<bool, Error> {
    let query = sqlx::query_file_scalar!(
        "queries/recipes/put.sql",
        id,
        owner_id,
        fields.method_id,
        fields.bean_id,
        fields.brewer_id,
        fields.name,
        fields.dose_g,
        fields.target_g,
        fields.water_temp_c,
        fields.temp_note.as_ref(),
        fields.time_s,
        fields.rest_from_day,
        fields.rest_to_day,
        Json(&fields.steps) as _,
        fields.notes.as_ref(),
        fields.is_public
    );
    let created = query.fetch_one(&mut *connection).await?;
    sqlx::query_file!("queries/recipes/delete_ranges.sql", id)
        .execute(&mut *connection)
        .await?;
    for range in &fields.grind_ranges {
        sqlx::query_file!(
            "queries/recipes/insert_range.sql",
            id,
            range.grinder_id,
            range.min_main,
            range.max_main
        )
        .execute(&mut *connection)
        .await?;
    }
    Ok(created)
}

/// Deletes one of the owner's recipes; brews keep referring to it. [`Error::NotFound`] if it does
/// not exist, is already deleted, is built in or belongs to someone else.
#[instrument(name = "data.recipes.delete", skip_all, fields(recipe_id = %id))]
pub async fn delete<'e, E>(executor: E, id: Uuid, owner_id: Uuid) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/recipes/delete.sql", id, owner_id);
    let done = query.execute(executor).await?;
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}
