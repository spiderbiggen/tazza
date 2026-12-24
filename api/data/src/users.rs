use crate::Error;
use crate::models::{Login, NewUser, Profile};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// Finds an active user by username, ignoring case.
#[instrument(name = "data.users.find_login", skip_all)]
pub async fn find_login<'e, E>(executor: E, username: &str) -> Result<Option<Login>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Login, "queries/users/find_login.sql", username);
    Ok(query.fetch_optional(executor).await?)
}

#[instrument(name = "data.users.insert", skip_all, fields(user_id = %user.id))]
pub async fn insert<'e, E>(executor: E, user: &NewUser) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let role = if user.is_admin { "admin" } else { "user" };
    let query = sqlx::query_file!(
        "queries/users/insert.sql",
        user.id,
        &user.username,
        &user.password_hash,
        role
    );
    query.execute(executor).await?;
    Ok(())
}

/// The number of users, deleted ones included.
#[instrument(name = "data.users.count", skip_all)]
pub async fn count<'e, E>(executor: E) -> Result<i64, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!("queries/users/count.sql");
    Ok(query.fetch_one(executor).await?.count)
}

/// [`Error::NotFound`] if the user does not exist or is deleted.
#[instrument(name = "data.users.profile", skip_all, fields(user_id = %id))]
pub async fn profile<'e, E>(executor: E, id: Uuid) -> Result<Profile, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Profile, "queries/users/profile.sql", id);
    Ok(query.fetch_one(executor).await?)
}
