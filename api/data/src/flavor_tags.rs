use crate::Error;
use crate::models::FlavorTag;
use sqlx::{Executor, Postgres};
use tracing::instrument;

/// The fixed flavour vocabulary, in display order.
#[instrument(name = "data.flavor_tags.list", skip_all)]
pub async fn list<'e, E>(executor: E) -> Result<Vec<FlavorTag>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(FlavorTag, "queries/flavor_tags/list.sql");
    Ok(query.fetch_all(executor).await?)
}
