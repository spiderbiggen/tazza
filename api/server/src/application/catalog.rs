//! The shared catalog: roasters, beans, flavour tags, brew methods, and grinder and brewer models.

use crate::application::{Edit, Put};
use crate::auth::SessionUser;
use data::Uuid;
pub use data::catalog::CatalogKind;
use data::models::{
    Bean, BeanFields, BeanFilter, Brewer, BrewerFields, FlavorTag, Grinder, GrinderFields, Method,
    Origin, Roaster, RoasterFields, RowFilter, SettingType,
};
use data::{Pool, Timestamp};
use tracing::instrument;

#[derive(thiserror::Error, Debug)]
pub enum CatalogError {
    #[error("{0}")]
    Invalid(&'static str),
    #[error("Not found")]
    NotFound,
    #[error("Not allowed")]
    Forbidden,
    #[error("still in use")]
    InUse,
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

/// Locks the row and checks that the user may change it: admins always, and the user who added it
/// until someone else uses it.
async fn require_editor(
    transaction: &mut data::PgTransaction<'_>,
    user: &SessionUser,
    kind: CatalogKind,
    id: Uuid,
) -> Result<(), CatalogError> {
    let creator = data::catalog::creator_for_update(&mut **transaction, kind, id).await?;
    if user.is_admin {
        return Ok(());
    }
    if creator != Some(user.id)
        || data::catalog::is_used(&mut **transaction, kind, id, Some(user.id)).await?
    {
        return Err(CatalogError::Forbidden);
    }
    Ok(())
}

/// Deletes a shared row by the rules for editing it, and only when nothing refers to it anymore.
#[instrument(name = "application.catalog.delete", skip_all, fields(?kind, %id, user_id = %edit.user.id))]
pub async fn delete(
    pool: &Pool,
    edit: &Edit,
    kind: CatalogKind,
    id: Uuid,
) -> Result<(), CatalogError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    require_editor(&mut transaction, user, kind, id).await?;
    if data::catalog::is_used(&mut *transaction, kind, id, None).await? {
        return Err(CatalogError::InUse);
    }
    data::catalog::delete(&mut *transaction, kind, id).await?;
    Ok(data::commit(transaction).await?)
}

#[instrument(name = "application.catalog.list_flavor_tags", skip_all)]
pub async fn list_flavor_tags(pool: &Pool) -> Result<Vec<FlavorTag>, CatalogError> {
    Ok(data::flavor_tags::list(pool).await?)
}

/// The known origins that have each of the `words`, or all without words.
#[instrument(name = "application.catalog.list_origins", skip_all)]
pub async fn list_origins(
    pool: &Pool,
    words: Option<&[String]>,
) -> Result<Vec<Origin>, CatalogError> {
    Ok(data::origins::list(pool, words).await?)
}

#[instrument(name = "application.catalog.list_methods", skip_all)]
pub async fn list_methods(
    pool: &Pool,
    changed_since: Option<Timestamp>,
) -> Result<Vec<Method>, CatalogError> {
    Ok(data::methods::list(pool, None, changed_since).await?)
}

#[instrument(name = "application.catalog.list_grinders", skip_all)]
pub async fn list_grinders(pool: &Pool, rows: &RowFilter) -> Result<Vec<Grinder>, CatalogError> {
    Ok(data::grinders::list(pool, rows).await?)
}

#[instrument(name = "application.catalog.list_brewers", skip_all)]
pub async fn list_brewers(pool: &Pool, rows: &RowFilter) -> Result<Vec<Brewer>, CatalogError> {
    Ok(data::brewers::list(pool, rows).await?)
}

#[instrument(name = "application.catalog.list_roasters", skip_all)]
pub async fn list_roasters(pool: &Pool, rows: &RowFilter) -> Result<Vec<Roaster>, CatalogError> {
    Ok(data::roasters::list(pool, rows).await?)
}

#[instrument(name = "application.catalog.get_roaster", skip_all, fields(roaster_id = %id))]
pub async fn get_roaster(pool: &Pool, id: Uuid) -> Result<Roaster, CatalogError> {
    Ok(data::roasters::get(pool, id).await?)
}

/// Adds a roaster, or replaces its fields when the id exists, see [`require_editor`]. A deleted
/// roaster is not found.
#[instrument(name = "application.catalog.put_roaster", skip_all, fields(roaster_id = %id, user_id = %edit.user.id))]
pub async fn put_roaster(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: RoasterFields,
) -> Result<Put<Roaster>, CatalogError> {
    let user = &edit.user;
    require_name(&fields.name)?;
    let mut transaction = edit.begin(pool).await?;
    // Inserting first leaves no gap in which a simultaneous request can take the id.
    let created = data::roasters::insert(&mut *transaction, id, user.id, &fields).await?;
    if !created {
        require_editor(&mut transaction, user, CatalogKind::Roaster, id).await?;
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

/// Adds a bean with its flavour tags, or replaces both when the id exists, see [`require_editor`].
/// A deleted bean is not found. Unknown tags are rejected and nothing is saved.
#[instrument(name = "application.catalog.put_bean", skip_all, fields(bean_id = %id, user_id = %edit.user.id))]
pub async fn put_bean(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: BeanFields,
    flavor_tags: &[String],
) -> Result<Put<Bean>, CatalogError> {
    let user = &edit.user;
    require_name(&fields.name)?;
    let mut transaction = edit.begin(pool).await?;
    // Inserting first leaves no gap in which a simultaneous request can take the id.
    let created = data::beans::insert(&mut *transaction, id, user.id, &fields).await?;
    if !created {
        require_editor(&mut transaction, user, CatalogKind::Bean, id).await?;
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

#[instrument(name = "application.catalog.get_grinder", skip_all, fields(grinder_id = %id))]
pub async fn get_grinder(pool: &Pool, id: Uuid) -> Result<Grinder, CatalogError> {
    Ok(data::grinders::get(pool, id).await?)
}

/// Adds a grinder model, or replaces its fields when the id exists, see [`require_editor`]. A deleted
/// one is not found.
#[instrument(name = "application.catalog.put_grinder", skip_all, fields(grinder_id = %id, user_id = %edit.user.id))]
pub async fn put_grinder(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: GrinderFields,
) -> Result<Put<Grinder>, CatalogError> {
    let user = &edit.user;
    require_name(&fields.brand)?;
    require_name(&fields.name)?;
    check_dials(&fields).map_err(CatalogError::Invalid)?;
    let mut transaction = edit.begin(pool).await?;
    let created = data::grinders::insert(&mut *transaction, id, user.id, &fields).await?;
    if !created {
        require_editor(&mut transaction, user, CatalogKind::Grinder, id).await?;
        data::grinders::update(&mut *transaction, id, &fields).await?;
    }
    let grinder = data::grinders::get(&mut *transaction, id).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(grinder)
    } else {
        Put::Replaced(grinder)
    })
}

fn check_dials(fields: &GrinderFields) -> Result<(), &'static str> {
    let is_dial = |min: f64, max: f64, step: f64| min < max && step > 0.0;
    if !is_dial(fields.min_main, fields.max_main, fields.step_main) {
        return Err("main needs a min below its max and a step above zero");
    }
    match (
        fields.setting_type,
        fields.min_fine,
        fields.max_fine,
        fields.step_fine,
    ) {
        (SettingType::CoarseFine, Some(min), Some(max), Some(step)) if is_dial(min, max, step) => {
            Ok(())
        }
        (SettingType::CoarseFine, ..) => {
            Err("coarse_fine needs a fine dial with a min below its max and a step above zero")
        }
        (_, None, None, None) => Ok(()),
        _ => Err("only coarse_fine has a fine dial"),
    }
}

#[instrument(name = "application.catalog.get_brewer", skip_all, fields(brewer_id = %id))]
pub async fn get_brewer(pool: &Pool, id: Uuid) -> Result<Brewer, CatalogError> {
    Ok(data::brewers::get(pool, id).await?)
}

/// Adds a brewer model, or replaces its fields when the id exists, see [`require_editor`]. A deleted
/// one is not found.
#[instrument(name = "application.catalog.put_brewer", skip_all, fields(brewer_id = %id, user_id = %edit.user.id))]
pub async fn put_brewer(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: BrewerFields,
) -> Result<Put<Brewer>, CatalogError> {
    let user = &edit.user;
    require_name(&fields.brand)?;
    require_name(&fields.name)?;
    let mut transaction = edit.begin(pool).await?;
    let created = data::brewers::insert(&mut *transaction, id, user.id, &fields).await?;
    if !created {
        require_editor(&mut transaction, user, CatalogKind::Brewer, id).await?;
        data::brewers::update(&mut *transaction, id, &fields).await?;
    }
    let brewer = data::brewers::get(&mut *transaction, id).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(brewer)
    } else {
        Put::Replaced(brewer)
    })
}
