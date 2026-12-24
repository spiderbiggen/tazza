//! Database access for the Tazza API.
//!
//! # Contract
//!
//! This crate is a toolkit of composable SQL functions, not a repository layer.
//!
//! - **`data` owns the SQL.** Queries live in `queries/` and migrations in `migrations/`; both are
//!   checked at compile time by sqlx. Callers never write SQL.
//! - **Callers own transactions.** Functions run against whatever connection, pool or transaction
//!   the caller passes in and never commit on the caller's behalf, so several calls can join one
//!   transaction.
//! - **Errors are typed.** A missing row and constraint violations surface as the matching
//!   [`Error`] variants instead of raw database errors.
//! - **Deletes are soft.** Reads skip rows with `deleted_at` set.
//!
//! # Known exceptions
//!
//! - [`Pool`] and [`PgTransaction`] are aliases of the sqlx types, so callers pass `&pool` and
//!   `&mut *tx`. Use [`begin`] and [`commit`] to get [`Error`] instead of `sqlx::Error`.
//! - Query functions are generic over `sqlx::Executor` or take a `sqlx::PgConnection`.
//! - [`migrate`] returns sqlx's migration error.
//! - [`Error::Sqlx`] exposes a `sqlx::Error` for failures that are not constraint violations or a
//!   missing row.
use sqlx::Postgres;
use sqlx::error::{DatabaseError, ErrorKind};
use sqlx::postgres::{PgConnectOptions, PgDatabaseError, PgPoolOptions, PgQueryResult};

pub mod bags;
pub mod beans;
pub mod brewers;
pub mod brews;
pub mod catalog;
pub mod flavor_tags;
pub mod grind_references;
pub mod grinders;
pub mod images;
pub mod methods;
pub mod models;
pub mod origins;
pub mod recipes;
pub mod roasters;
pub mod sync;
pub mod tokens;
pub mod user_brewers;
pub mod user_grinders;
pub mod users;

pub use jiff_sqlx::{Date, Timestamp};
pub use uuid::Uuid;

#[derive(thiserror::Error, Debug)]
pub enum Error {
    #[error("Row not found")]
    NotFound,
    #[error("Unique violation: {}", .0.message())]
    UniqueViolation(#[source] Box<PgDatabaseError>),
    #[error("Foreign key violation: {}", .0.message())]
    ForeignKeyViolation(#[source] Box<PgDatabaseError>),
    #[error("Not null violation: {}", .0.message())]
    NotNullViolation(#[source] Box<PgDatabaseError>),
    /// The edit was made before the one that is stored, see [`begin_edit`].
    #[error("Outdated: {}", .0.message())]
    Outdated(#[source] Box<PgDatabaseError>),
    #[error("Check violation: {}", .0.message())]
    CheckViolation(#[source] Box<PgDatabaseError>),
    #[error("Internal database error: {}", .0.message())]
    Other(#[source] Box<PgDatabaseError>),
    #[error("{0}")]
    Sqlx(#[source] sqlx::Error),
}

/// What the trigger `stamp_edit` fails with.
const OUTDATED: &str = "TZ001";

impl From<sqlx::Error> for Error {
    fn from(value: sqlx::Error) -> Self {
        match value {
            sqlx::Error::RowNotFound => Self::NotFound,
            sqlx::Error::Database(db_err) => {
                let pg_err = db_err.downcast::<PgDatabaseError>();
                match pg_err.kind() {
                    _ if pg_err.code() == OUTDATED => Self::Outdated(pg_err),
                    ErrorKind::UniqueViolation => Self::UniqueViolation(pg_err),
                    ErrorKind::ForeignKeyViolation => Self::ForeignKeyViolation(pg_err),
                    ErrorKind::NotNullViolation => Self::NotNullViolation(pg_err),
                    ErrorKind::CheckViolation => Self::CheckViolation(pg_err),
                    _ => Self::Other(pg_err),
                }
            }
            _ => Self::Sqlx(value),
        }
    }
}

/// [`Error::NotFound`] when the statement changed nothing.
fn require_row(done: &PgQueryResult) -> Result<(), Error> {
    if done.rows_affected() == 0 {
        return Err(Error::NotFound);
    }
    Ok(())
}

fn opts(name: &str) -> (PgConnectOptions, PgPoolOptions) {
    let connect_opts = PgConnectOptions::new().application_name(name);
    let pool_opts = PgPoolOptions::new().max_connections(5);
    (connect_opts, pool_opts)
}

/// The connection pool shared by the handlers.
pub type Pool = sqlx::Pool<Postgres>;
/// A transaction started with [`Pool::begin`](sqlx::Pool::begin).
pub type PgTransaction<'c> = sqlx::Transaction<'c, Postgres>;

/// Connects to the database named by the `PG*` environment variables (`PGHOST`, `PGPORT`,
/// `PGUSER`, `PGPASSWORD`, `PGDATABASE`, `PGSSLMODE`), tagging connections with `name`.
pub async fn connect(name: &str) -> Result<Pool, Error> {
    let (connect_opts, pool_opts) = opts(name);
    Ok(pool_opts.connect_with(connect_opts).await?)
}

/// Like [`connect`], but opens connections on first use. Useful for tests that never query.
#[must_use]
pub fn connect_lazy(name: &str) -> Pool {
    let (connect_opts, pool_opts) = opts(name);
    pool_opts.connect_lazy_with(connect_opts)
}

/// Starts a transaction on `pool`.
pub async fn begin(pool: &Pool) -> Result<PgTransaction<'static>, Error> {
    Ok(pool.begin().await?)
}

/// Starts a transaction for an edit that the user made at `edited_at`, or now. Writing to a row with
/// a later edit fails with [`Error::Outdated`], after which nothing of the transaction is stored.
pub async fn begin_edit(
    pool: &Pool,
    edited_at: Option<Timestamp>,
) -> Result<PgTransaction<'static>, Error> {
    let mut transaction = begin(pool).await?;
    if let Some(edited_at) = edited_at {
        let query = sqlx::query_file!("queries/sync/set_edited_at.sql", edited_at as _);
        query.fetch_one(&mut *transaction).await?;
    }
    Ok(transaction)
}

/// Starts a transaction in which every query sees the database as it is now.
pub async fn begin_snapshot(pool: &Pool) -> Result<PgTransaction<'static>, Error> {
    let statement = "BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY";
    Ok(pool.begin_with(statement).await?)
}

/// Commits `transaction`.
pub async fn commit(transaction: PgTransaction<'_>) -> Result<(), Error> {
    Ok(transaction.commit().await?)
}

/// Applies the pending migrations in `migrations/`.
pub async fn migrate(pool: &Pool) -> Result<(), sqlx::migrate::MigrateError> {
    sqlx::migrate!("./migrations").run(pool).await
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_missing_row_becomes_not_found() {
        assert!(matches!(
            Error::from(sqlx::Error::RowNotFound),
            Error::NotFound
        ));
    }

    #[test]
    fn other_sqlx_errors_are_kept() {
        assert!(matches!(
            Error::from(sqlx::Error::PoolClosed),
            Error::Sqlx(sqlx::Error::PoolClosed)
        ));
    }
}
