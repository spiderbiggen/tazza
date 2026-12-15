use sqlx::{PgPool, postgres::PgPoolOptions};

/// Connects and applies the embedded migrations (`api/migrations`).
pub async fn connect(url: &str) -> Result<PgPool, sqlx::Error> {
    let pool = PgPoolOptions::new().max_connections(5).connect(url).await?;
    sqlx::migrate!().run(&pool).await?;
    Ok(pool)
}
