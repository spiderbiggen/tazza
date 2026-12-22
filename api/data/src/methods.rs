use crate::Error;
use crate::models::{Method, MethodCategory};
use sqlx::{Executor, Postgres};
use tracing::instrument;

/// The built-in brew methods, by name.
#[instrument(name = "data.methods.list", skip_all)]
pub async fn list<'e, E>(executor: E) -> Result<Vec<Method>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Method, "queries/methods/list.sql");
    Ok(query.fetch_all(executor).await?)
}
