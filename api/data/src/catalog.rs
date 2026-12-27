//! What all shared catalog rows have in common.

use crate::{Error, require_row};
use sqlx::{Executor, Postgres};
use tracing::instrument;
use uuid::Uuid;

/// The kinds of shared rows that users can add.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum CatalogKind {
    Roaster,
    Bean,
    Grinder,
    Brewer,
    Image,
}

impl CatalogKind {
    /// As in the view `catalog_use`.
    fn name(self) -> &'static str {
        match self {
            Self::Roaster => "roaster",
            Self::Bean => "bean",
            Self::Grinder => "grinder",
            Self::Brewer => "brewer",
            Self::Image => "image",
        }
    }
}

/// The user who added the row, or `None` if it is built in. Locks the row until the transaction
/// ends, so call it inside a transaction before an edit that depends on who made the row or on
/// [`is_used`]. [`Error::NotFound`] if the row does not exist or is deleted.
#[instrument(name = "data.catalog.creator_for_update", skip_all, fields(?kind, %id))]
pub async fn creator_for_update<'e, E>(
    executor: E,
    kind: CatalogKind,
    id: Uuid,
) -> Result<Option<Uuid>, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let creator = match kind {
        CatalogKind::Roaster => {
            sqlx::query_file_scalar!("queries/catalog/creator_roaster.sql", id)
                .fetch_one(executor)
                .await
        }
        CatalogKind::Bean => {
            sqlx::query_file_scalar!("queries/catalog/creator_bean.sql", id)
                .fetch_one(executor)
                .await
        }
        CatalogKind::Grinder => {
            sqlx::query_file_scalar!("queries/catalog/creator_grinder.sql", id)
                .fetch_one(executor)
                .await
        }
        CatalogKind::Brewer => {
            sqlx::query_file_scalar!("queries/catalog/creator_brewer.sql", id)
                .fetch_one(executor)
                .await
        }
        CatalogKind::Image => {
            sqlx::query_file_scalar!("queries/catalog/creator_image.sql", id)
                .fetch_one(executor)
                .await
        }
    };
    Ok(creator?)
}

/// Whether anything refers to the row, or with `besides` anything that is not of that user. Lock
/// the row first, see [`creator_for_update`], so no reference can be added before the edit that
/// depends on it.
#[instrument(name = "data.catalog.is_used", skip_all, fields(?kind, %id, ?besides))]
pub async fn is_used<'e, E>(
    executor: E,
    kind: CatalogKind,
    id: Uuid,
    besides: Option<Uuid>,
) -> Result<bool, Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = sqlx::query_file_scalar!("queries/catalog/is_used.sql", kind.name(), id, besides);
    Ok(query.fetch_one(executor).await?)
}

/// Deletes the row. [`Error::NotFound`] if it does not exist or is deleted already.
#[instrument(name = "data.catalog.delete", skip_all, fields(?kind, %id))]
pub async fn delete<'e, E>(executor: E, kind: CatalogKind, id: Uuid) -> Result<(), Error>
where
    E: Executor<'e, Database = Postgres>,
{
    let query = match kind {
        CatalogKind::Roaster => sqlx::query_file!("queries/catalog/delete_roaster.sql", id),
        CatalogKind::Bean => sqlx::query_file!("queries/catalog/delete_bean.sql", id),
        CatalogKind::Grinder => sqlx::query_file!("queries/catalog/delete_grinder.sql", id),
        CatalogKind::Brewer => sqlx::query_file!("queries/catalog/delete_brewer.sql", id),
        CatalogKind::Image => sqlx::query_file!("queries/catalog/delete_image.sql", id),
    };
    require_row(&query.execute(executor).await?)
}
