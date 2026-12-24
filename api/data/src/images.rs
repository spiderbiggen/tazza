use crate::Error;
use crate::models::{Image, ImageFields};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// Adds a photo. Returns false and changes nothing if one with the same file is there.
#[instrument(name = "data.images.insert", skip_all, fields(image_id = %id))]
pub async fn insert<'e, E>(
    executor: E,
    id: Uuid,
    created_by: Uuid,
    fields: &ImageFields,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file!(
        "queries/images/insert.sql",
        id,
        &fields.sha256[..],
        fields.width,
        fields.height,
        created_by
    );
    Ok(query.execute(executor).await?.rows_affected() == 1)
}

/// The photo that was made from the file with this hash. [`Error::NotFound`] if there is none.
#[instrument(name = "data.images.find", skip_all)]
pub async fn find<'e, E>(executor: E, sha256: &[u8; 32]) -> Result<Image, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_as!(Image, "queries/images/find.sql", &sha256[..]);
    Ok(query.fetch_one(executor).await?)
}

/// Whether a bean or roaster shows the photo, so that anyone may see it. [`Error::NotFound`] if the
/// photo does not exist or is deleted.
#[instrument(name = "data.images.is_public", skip_all, fields(image_id = %id))]
pub async fn is_public<'e, E>(executor: E, id: Uuid) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_scalar!("queries/images/is_public.sql", id);
    Ok(query.fetch_one(executor).await?)
}

/// The photos that the user uploaded, and those of the beans and roasters that their rows refer to.
#[instrument(name = "data.images.of_user", skip_all)]
pub async fn of_user<'e, E>(executor: E, user_id: Uuid) -> Result<Vec<Uuid>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_scalar!("queries/images/of_user.sql", user_id);
    Ok(query.fetch_all(executor).await?)
}
