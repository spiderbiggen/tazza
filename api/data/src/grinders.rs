use crate::Error;
use crate::models::{FinerIs, Grinder, SettingType};
use sqlx::{Executor, Postgres};
use tracing::instrument;

/// The shared grinder models, by brand and name.
#[instrument(name = "data.grinders.list", skip_all)]
pub async fn list<'e, E>(executor: E) -> Result<Vec<Grinder>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Grinder, "queries/grinders/list.sql");
    Ok(query.fetch_all(executor).await?)
}
