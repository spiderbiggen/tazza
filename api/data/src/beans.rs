use sqlx::{PgConnection, PgPool};
use time::OffsetDateTime;
use uuid::Uuid;

use crate::Error;

pub struct Bean {
    pub id: Uuid,
    pub roaster_id: Option<Uuid>,
    pub name: String,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    pub variety: Option<String>,
    pub roast_level: Option<String>,
    pub flavor_notes: Vec<String>,
    pub flavor_tags: Vec<String>,
    pub is_blend: bool,
    pub barcode: Option<String>,
    pub created_by: Uuid,
    pub created_at: OffsetDateTime,
    pub updated_at: OffsetDateTime,
}

/// The editable fields of a bean.
pub struct BeanFields {
    pub roaster_id: Option<Uuid>,
    pub name: String,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    pub variety: Option<String>,
    pub roast_level: Option<String>,
    pub flavor_notes: Vec<String>,
    /// Slugs of `flavor_tag` rows; unknown slugs give `Error::MissingReference`.
    pub flavor_tags: Vec<String>,
    pub is_blend: bool,
    pub barcode: Option<String>,
}

/// List filters; `None` means no filter.
#[derive(Default)]
pub struct Filter {
    pub barcode: Option<String>,
    pub roast_level: Option<String>,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    /// A bean matches if it has any of these tags.
    pub flavor_tags: Option<Vec<String>>,
}

pub async fn list(pool: &PgPool, f: Filter) -> Result<Vec<Bean>, Error> {
    Ok(sqlx::query_file_as!(
        Bean,
        "queries/beans/list.sql",
        f.barcode,
        f.roast_level,
        f.origin_country,
        f.process,
        f.flavor_tags.as_deref()
    )
    .fetch_all(pool)
    .await?)
}

pub async fn get(pool: &PgPool, id: Uuid) -> Result<Bean, Error> {
    sqlx::query_file_as!(Bean, "queries/beans/get.sql", id)
        .fetch_optional(pool)
        .await?
        .ok_or(Error::NotFound)
}

async fn set_tags(conn: &mut PgConnection, id: Uuid, tags: &[String]) -> Result<(), Error> {
    sqlx::query_file!("queries/beans/clear_tags.sql", id)
        .execute(&mut *conn)
        .await?;
    sqlx::query_file!("queries/beans/add_tags.sql", id, tags)
        .execute(conn)
        .await?;
    Ok(())
}

/// Adds a bean with its tags in one transaction.
pub async fn create(
    pool: &PgPool,
    created_by: Uuid,
    id: Uuid,
    f: BeanFields,
) -> Result<Bean, Error> {
    let mut tx = pool.begin().await?;
    sqlx::query_file!(
        "queries/beans/insert.sql",
        id,
        f.roaster_id,
        f.name,
        f.origin_country,
        f.process,
        f.variety,
        f.roast_level,
        &f.flavor_notes,
        f.is_blend,
        f.barcode,
        created_by
    )
    .execute(&mut *tx)
    .await?;
    set_tags(&mut tx, id, &f.flavor_tags).await?;
    let bean = sqlx::query_file_as!(Bean, "queries/beans/get.sql", id)
        .fetch_one(&mut *tx)
        .await?;
    tx.commit().await?;
    Ok(bean)
}

/// Replaces a bean's fields and tags. Only its creator or an admin may edit it.
///
/// The rule that blocks edits once another user's bag references the bean
/// arrives with bags.
pub async fn update(
    pool: &PgPool,
    id: Uuid,
    editor: Uuid,
    editor_is_admin: bool,
    f: BeanFields,
) -> Result<Bean, Error> {
    let mut tx = pool.begin().await?;
    let creator = sqlx::query_file!("queries/beans/creator.sql", id)
        .fetch_optional(&mut *tx)
        .await?
        .ok_or(Error::NotFound)?
        .created_by;
    if creator != editor && !editor_is_admin {
        return Err(Error::Forbidden);
    }
    sqlx::query_file!(
        "queries/beans/update.sql",
        id,
        f.roaster_id,
        f.name,
        f.origin_country,
        f.process,
        f.variety,
        f.roast_level,
        &f.flavor_notes,
        f.is_blend,
        f.barcode
    )
    .execute(&mut *tx)
    .await?;
    set_tags(&mut tx, id, &f.flavor_tags).await?;
    let bean = sqlx::query_file_as!(Bean, "queries/beans/get.sql", id)
        .fetch_one(&mut *tx)
        .await?;
    tx.commit().await?;
    Ok(bean)
}
