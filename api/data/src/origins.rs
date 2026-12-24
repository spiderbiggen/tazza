use crate::Error;
use crate::models::Origin;
use sqlx::{Executor, Postgres};
use tracing::instrument;

/// The origins that have each of the `words` in their country or region, or all without words.
#[instrument(name = "data.origins.list", skip_all)]
pub async fn list<'e, E>(executor: E, words: Option<&[String]>) -> Result<Vec<Origin>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Origin, "queries/origins/list.sql", words);
    Ok(query.fetch_all(executor).await?)
}
