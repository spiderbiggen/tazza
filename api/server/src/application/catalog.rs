//! The shared catalog: roasters, beans and flavour tags.

use crate::auth::SessionUser;
use data::Pool;
use data::Uuid;
use data::models::{Bean, BeanFields, BeanFilter, FlavorTag, NewRoaster, Roaster};
use tracing::instrument;

#[derive(thiserror::Error, Debug)]
pub enum CatalogError {
    #[error("{0}")]
    Invalid(&'static str),
    #[error("Not found")]
    NotFound,
    #[error("Not allowed")]
    Forbidden,
    #[error("Already exists")]
    AlreadyExists,
    #[error(transparent)]
    Data(data::Error),
}

impl From<data::Error> for CatalogError {
    fn from(error: data::Error) -> Self {
        match error {
            data::Error::NotFound => Self::NotFound,
            data::Error::UniqueViolation(_) => Self::AlreadyExists,
            data::Error::ForeignKeyViolation(_) => {
                Self::Invalid("references a row that does not exist")
            }
            error => Self::Data(error),
        }
    }
}

fn require_name(name: &str) -> Result<(), CatalogError> {
    if name.trim().is_empty() {
        return Err(CatalogError::Invalid("name is required"));
    }
    Ok(())
}

#[instrument(name = "application.catalog.list_flavor_tags", skip_all)]
pub async fn list_flavor_tags(pool: &Pool) -> Result<Vec<FlavorTag>, CatalogError> {
    Ok(data::flavor_tags::list(pool).await?)
}

#[instrument(name = "application.catalog.list_roasters", skip_all)]
pub async fn list_roasters(pool: &Pool) -> Result<Vec<Roaster>, CatalogError> {
    Ok(data::roasters::list(pool).await?)
}

#[instrument(name = "application.catalog.get_roaster", skip_all, fields(roaster_id = %id))]
pub async fn get_roaster(pool: &Pool, id: Uuid) -> Result<Roaster, CatalogError> {
    Ok(data::roasters::get(pool, id).await?)
}

#[instrument(name = "application.catalog.create_roaster", skip_all, fields(roaster_id = %roaster.id))]
pub async fn create_roaster(
    pool: &Pool,
    user: &SessionUser,
    roaster: NewRoaster,
) -> Result<Roaster, CatalogError> {
    require_name(&roaster.name)?;
    Ok(data::roasters::insert(pool, user.id, &roaster).await?)
}

#[instrument(name = "application.catalog.list_beans", skip_all)]
pub async fn list_beans(pool: &Pool, filter: &BeanFilter) -> Result<Vec<Bean>, CatalogError> {
    Ok(data::beans::list(pool, filter).await?)
}

#[instrument(name = "application.catalog.get_bean", skip_all, fields(bean_id = %id))]
pub async fn get_bean(pool: &Pool, id: Uuid) -> Result<Bean, CatalogError> {
    Ok(data::beans::get(pool, id).await?)
}

/// Adds a bean with its flavour tags. Unknown tags are rejected and nothing is saved.
#[instrument(name = "application.catalog.create_bean", skip_all, fields(bean_id = %id))]
pub async fn create_bean(
    pool: &Pool,
    user: &SessionUser,
    id: Uuid,
    fields: BeanFields,
    flavor_tags: &[String],
) -> Result<Bean, CatalogError> {
    require_name(&fields.name)?;
    let mut transaction = data::begin(pool).await?;
    data::beans::insert(&mut *transaction, id, user.id, &fields).await?;
    data::beans::set_flavor_tags(&mut transaction, id, flavor_tags).await?;
    let bean = data::beans::get(&mut *transaction, id).await?;
    data::commit(transaction).await?;
    Ok(bean)
}

/// Replaces a bean's fields and flavour tags. Only its creator or an admin may edit it.
///
/// The rule that blocks edits once another user's bag references the bean arrives with bags.
#[instrument(name = "application.catalog.update_bean", skip_all, fields(bean_id = %id, user_id = %user.id))]
pub async fn update_bean(
    pool: &Pool,
    user: &SessionUser,
    id: Uuid,
    fields: BeanFields,
    flavor_tags: &[String],
) -> Result<Bean, CatalogError> {
    require_name(&fields.name)?;
    let mut transaction = data::begin(pool).await?;
    let creator = data::beans::creator_for_update(&mut *transaction, id).await?;
    if creator != user.id && !user.is_admin {
        return Err(CatalogError::Forbidden);
    }
    data::beans::update(&mut *transaction, id, &fields).await?;
    data::beans::set_flavor_tags(&mut transaction, id, flavor_tags).await?;
    let bean = data::beans::get(&mut *transaction, id).await?;
    data::commit(transaction).await?;
    Ok(bean)
}
