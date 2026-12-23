//! The shared catalog: roasters, beans, flavour tags, brew methods, and grinder and brewer models.

use crate::application::Put;
use crate::auth::SessionUser;
use data::Pool;
use data::Uuid;
use data::models::{
    Bean, BeanFields, BeanFilter, Brewer, FlavorTag, Grinder, Method, Roaster, RoasterFields,
};
use tracing::instrument;

#[derive(thiserror::Error, Debug)]
pub enum CatalogError {
    #[error("{0}")]
    Invalid(&'static str),
    #[error("Not found")]
    NotFound,
    #[error("Not allowed")]
    Forbidden,
    #[error(transparent)]
    Data(data::Error),
}

impl From<data::Error> for CatalogError {
    fn from(error: data::Error) -> Self {
        match error {
            data::Error::NotFound => Self::NotFound,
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

/// A shared row may be edited by the user who added it and by admins.
fn require_editor(user: &SessionUser, created_by: Uuid) -> Result<(), CatalogError> {
    if created_by != user.id && !user.is_admin {
        return Err(CatalogError::Forbidden);
    }
    Ok(())
}

/// Like [`require_editor`], and a user may no longer edit their own bean once someone else has a
/// bag or brew of it. The bean must be locked.
async fn require_bean_editor(
    transaction: &mut data::PgTransaction<'_>,
    user: &SessionUser,
    id: Uuid,
    created_by: Uuid,
) -> Result<(), CatalogError> {
    require_editor(user, created_by)?;
    if !user.is_admin && data::beans::used_by_others(&mut **transaction, id, user.id).await? {
        return Err(CatalogError::Forbidden);
    }
    Ok(())
}

#[instrument(name = "application.catalog.list_flavor_tags", skip_all)]
pub async fn list_flavor_tags(pool: &Pool) -> Result<Vec<FlavorTag>, CatalogError> {
    Ok(data::flavor_tags::list(pool).await?)
}

#[instrument(name = "application.catalog.list_methods", skip_all)]
pub async fn list_methods(pool: &Pool) -> Result<Vec<Method>, CatalogError> {
    Ok(data::methods::list(pool, None).await?)
}

#[instrument(name = "application.catalog.list_grinders", skip_all)]
pub async fn list_grinders(pool: &Pool) -> Result<Vec<Grinder>, CatalogError> {
    Ok(data::grinders::list(pool).await?)
}

#[instrument(name = "application.catalog.list_brewers", skip_all)]
pub async fn list_brewers(pool: &Pool) -> Result<Vec<Brewer>, CatalogError> {
    Ok(data::brewers::list(pool).await?)
}

#[instrument(name = "application.catalog.list_roasters", skip_all)]
pub async fn list_roasters(pool: &Pool) -> Result<Vec<Roaster>, CatalogError> {
    Ok(data::roasters::list(pool).await?)
}

#[instrument(name = "application.catalog.get_roaster", skip_all, fields(roaster_id = %id))]
pub async fn get_roaster(pool: &Pool, id: Uuid) -> Result<Roaster, CatalogError> {
    Ok(data::roasters::get(pool, id).await?)
}

/// Adds a roaster, or replaces its fields when the id exists. Only its creator or an admin may
/// replace it, and a deleted roaster is not found.
#[instrument(name = "application.catalog.put_roaster", skip_all, fields(roaster_id = %id, user_id = %user.id))]
pub async fn put_roaster(
    pool: &Pool,
    user: &SessionUser,
    id: Uuid,
    fields: RoasterFields,
) -> Result<Put<Roaster>, CatalogError> {
    require_name(&fields.name)?;
    let mut transaction = data::begin(pool).await?;
    // Inserting first leaves no gap in which a simultaneous request can take the id.
    let created = data::roasters::insert(&mut *transaction, id, user.id, &fields).await?;
    if !created {
        let creator = data::roasters::creator_for_update(&mut *transaction, id).await?;
        require_editor(user, creator)?;
        data::roasters::update(&mut *transaction, id, &fields).await?;
    }
    let roaster = data::roasters::get(&mut *transaction, id).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(roaster)
    } else {
        Put::Replaced(roaster)
    })
}

#[instrument(name = "application.catalog.list_beans", skip_all)]
pub async fn list_beans(pool: &Pool, filter: &BeanFilter) -> Result<Vec<Bean>, CatalogError> {
    Ok(data::beans::list(pool, filter).await?)
}

#[instrument(name = "application.catalog.get_bean", skip_all, fields(bean_id = %id))]
pub async fn get_bean(pool: &Pool, id: Uuid) -> Result<Bean, CatalogError> {
    Ok(data::beans::get(pool, id).await?)
}

/// Adds a bean with its flavour tags, or replaces both when the id exists. Only its creator or an
/// admin may replace it, its creator only until someone else uses it, and a deleted bean is not
/// found. Unknown tags are rejected and nothing is saved.
#[instrument(name = "application.catalog.put_bean", skip_all, fields(bean_id = %id, user_id = %user.id))]
pub async fn put_bean(
    pool: &Pool,
    user: &SessionUser,
    id: Uuid,
    fields: BeanFields,
    flavor_tags: &[String],
) -> Result<Put<Bean>, CatalogError> {
    require_name(&fields.name)?;
    let mut transaction = data::begin(pool).await?;
    // Inserting first leaves no gap in which a simultaneous request can take the id.
    let created = data::beans::insert(&mut *transaction, id, user.id, &fields).await?;
    if !created {
        let creator = data::beans::creator_for_update(&mut *transaction, id).await?;
        require_bean_editor(&mut transaction, user, id, creator).await?;
        data::beans::update(&mut *transaction, id, &fields).await?;
    }
    data::beans::set_flavor_tags(&mut transaction, id, flavor_tags).await?;
    let bean = data::beans::get(&mut *transaction, id).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(bean)
    } else {
        Put::Replaced(bean)
    })
}
