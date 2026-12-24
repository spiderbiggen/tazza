use crate::Error;
use crate::models::{Brewer, MethodCategory, TempControl};
use sqlx::{Executor, Postgres};
use tracing::instrument;

/// The shared brewer models, by brand and name.
#[instrument(name = "data.brewers.list", skip_all)]
pub async fn list<'e, E>(executor: E) -> Result<Vec<Brewer>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Brewer, "queries/brewers/list.sql");
    Ok(query.fetch_all(executor).await?)
}
