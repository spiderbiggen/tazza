use crate::Error;
use crate::models::{BeanOffset, GrindReference};
use sqlx::types::Json;
use sqlx::{Executor, PgConnection, Postgres};
use std::collections::HashMap;
use tracing::instrument;
use uuid::Uuid;

/// The references of a grinder. It does not check who owns the grinder.
#[instrument(name = "data.grind_references.list", skip_all, fields(user_grinder_id = %user_grinder_id))]
pub async fn list<'e, E>(executor: E, user_grinder_id: Uuid) -> Result<Vec<GrindReference>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let mut references = by_grinder(executor, &[user_grinder_id]).await?;
    Ok(references.remove(&user_grinder_id).unwrap_or_default())
}

/// The references of these grinders, by grinder. One without references is left out. It does not
/// check who owns the grinders.
#[instrument(name = "data.grind_references.by_grinder", skip_all)]
pub async fn by_grinder<'e, E>(
    executor: E,
    user_grinder_ids: &[Uuid],
) -> Result<HashMap<Uuid, Vec<GrindReference>>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/grind_references/list.sql", user_grinder_ids);
    let mut references: HashMap<Uuid, Vec<GrindReference>> = HashMap::new();
    for row in query.fetch_all(executor).await? {
        let reference = GrindReference {
            method_id: row.method_id,
            grind_main: row.grind_main,
            grind_fine: row.grind_fine,
            set_at: row.set_at,
            bean_offsets: row.bean_offsets,
        };
        references
            .entry(row.user_grinder_id)
            .or_default()
            .push(reference);
    }
    Ok(references)
}

/// Replaces all references of a grinder with their offsets, and marks the grinder as updated.
/// [`Error::ForeignKeyViolation`] if a method or bean does not exist, and
/// [`Error::UniqueViolation`] if one is repeated. It does not check who owns the grinder. Run it in a
/// transaction, because it takes several statements.
#[instrument(name = "data.grind_references.replace", skip_all, fields(user_grinder_id = %user_grinder_id))]
pub async fn replace(
    connection: &mut PgConnection,
    user_grinder_id: Uuid,
    references: &[GrindReference],
) -> Result<(), Error> {
    sqlx::query_file!("queries/grind_references/delete.sql", user_grinder_id)
        .execute(&mut *connection)
        .await?;
    for reference in references {
        sqlx::query_file!(
            "queries/grind_references/insert.sql",
            user_grinder_id,
            reference.method_id,
            reference.grind_main,
            reference.grind_fine,
            reference.set_at as _
        )
        .execute(&mut *connection)
        .await?;
        for offset in &reference.bean_offsets.0 {
            sqlx::query_file!(
                "queries/grind_references/insert_offset.sql",
                user_grinder_id,
                reference.method_id,
                offset.bean_id,
                offset.amount
            )
            .execute(&mut *connection)
            .await?;
        }
    }
    sqlx::query_file!(
        "queries/grind_references/touch_grinder.sql",
        user_grinder_id
    )
    .execute(&mut *connection)
    .await?;
    Ok(())
}
