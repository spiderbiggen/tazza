use sqlx::PgPool;

use crate::Error;

pub struct FlavorTag {
    pub id: String,
    pub name: String,
}

pub async fn list(pool: &PgPool) -> Result<Vec<FlavorTag>, Error> {
    Ok(
        sqlx::query_file_as!(FlavorTag, "queries/flavor_tags/list.sql")
            .fetch_all(pool)
            .await?,
    )
}
