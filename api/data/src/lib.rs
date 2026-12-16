//! Postgres access for Tazza: the migrations and every query.
//!
//! Queries live in `queries/` as `.sql` files and are checked against the
//! database schema at compile time (`query_file!`, `query_file_as!`). Building
//! needs either `DATABASE_URL` pointing at a database with the migrations
//! applied, or the committed `.sqlx` cache with `SQLX_OFFLINE=true`.

use sqlx::migrate::Migrator;

pub use sqlx::PgPool;

pub mod beans;
mod error;
pub mod flavor_tags;
pub mod roasters;
pub mod tokens;
pub mod users;

pub use error::Error;

/// The embedded migrations (`migrations/`).
pub static MIGRATOR: Migrator = sqlx::migrate!();

/// Connects and applies the migrations.
pub async fn connect(url: &str) -> Result<PgPool, sqlx::Error> {
    let pool = sqlx::postgres::PgPoolOptions::new()
        .max_connections(5)
        .connect(url)
        .await?;
    MIGRATOR.run(&pool).await?;
    Ok(pool)
}
