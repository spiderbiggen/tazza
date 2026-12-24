//! The grinders and brewers a user owns.

use crate::application::brews::check_grind;
use crate::application::recipes::require_method;
use crate::application::{Edit, PersonalError, Put};
use crate::auth::SessionUser;
use data::models::{GrindReference, UserBrewer, UserBrewerFields, UserGrinder, UserGrinderFields};
use data::{Pool, Timestamp, Uuid};
use std::collections::HashSet;
use tracing::instrument;

#[instrument(name = "application.gear.list_grinders", skip_all, fields(user_id = %user.id))]
pub async fn list_grinders(
    pool: &Pool,
    user: &SessionUser,
    changed_since: Option<Timestamp>,
) -> Result<Vec<UserGrinder>, PersonalError> {
    Ok(data::user_grinders::list(pool, user.id, changed_since).await?)
}

/// Adds a grinder to the user's gear, or replaces its fields when the id exists. The model of an
/// existing grinder cannot change, because its brews hold settings of that model.
#[instrument(name = "application.gear.put_grinder", skip_all, fields(user_grinder_id = %id, user_id = %edit.user.id))]
pub async fn put_grinder(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: UserGrinderFields,
) -> Result<Put<UserGrinder>, PersonalError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    // Inserting first leaves no gap in which a simultaneous request can take the id.
    let created = data::user_grinders::insert(&mut *transaction, id, user.id, &fields).await?;
    if !created {
        let stored = data::user_grinders::get_for_update(&mut *transaction, id, user.id).await?;
        if stored.grinder_id != fields.grinder_id {
            return Err(PersonalError::Invalid(
                "grinder_id of an existing grinder cannot change",
            ));
        }
        data::user_grinders::update(&mut *transaction, id, user.id, &fields).await?;
    }
    let grinder = data::user_grinders::get_for_update(&mut *transaction, id, user.id).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(grinder)
    } else {
        Put::Replaced(grinder)
    })
}

/// Deletes a grinder. Its brews stay as they are.
#[instrument(name = "application.gear.delete_grinder", skip_all, fields(user_grinder_id = %id, user_id = %edit.user.id))]
pub async fn delete_grinder(pool: &Pool, edit: &Edit, id: Uuid) -> Result<(), PersonalError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    data::user_grinders::delete(&mut *transaction, id, user.id).await?;
    Ok(data::commit(transaction).await?)
}

#[instrument(name = "application.gear.list_brewers", skip_all, fields(user_id = %user.id))]
pub async fn list_brewers(
    pool: &Pool,
    user: &SessionUser,
    changed_since: Option<Timestamp>,
) -> Result<Vec<UserBrewer>, PersonalError> {
    Ok(data::user_brewers::list(pool, user.id, changed_since).await?)
}

/// Adds a brewer to the user's gear, or replaces its fields when the id exists. The model of an
/// existing brewer cannot change, because its brews were made with that model.
#[instrument(name = "application.gear.put_brewer", skip_all, fields(user_brewer_id = %id, user_id = %edit.user.id))]
pub async fn put_brewer(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: UserBrewerFields,
) -> Result<Put<UserBrewer>, PersonalError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    // Inserting first leaves no gap in which a simultaneous request can take the id.
    let created = data::user_brewers::insert(&mut *transaction, id, user.id, &fields).await?;
    if !created {
        let stored = data::user_brewers::get_for_update(&mut *transaction, id, user.id).await?;
        if stored.brewer_id != fields.brewer_id {
            return Err(PersonalError::Invalid(
                "brewer_id of an existing brewer cannot change",
            ));
        }
        data::user_brewers::update(&mut *transaction, id, user.id, &fields).await?;
    }
    let brewer = data::user_brewers::get_for_update(&mut *transaction, id, user.id).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(brewer)
    } else {
        Put::Replaced(brewer)
    })
}

/// Deletes a brewer. Its brews stay as they are.
#[instrument(name = "application.gear.delete_brewer", skip_all, fields(user_brewer_id = %id, user_id = %edit.user.id))]
pub async fn delete_brewer(pool: &Pool, edit: &Edit, id: Uuid) -> Result<(), PersonalError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    data::user_brewers::delete(&mut *transaction, id, user.id).await?;
    Ok(data::commit(transaction).await?)
}

/// The settings the user normally uses on one of their grinders.
#[instrument(name = "application.gear.list_references", skip_all, fields(user_grinder_id = %id, user_id = %user.id))]
pub async fn list_references(
    pool: &Pool,
    user: &SessionUser,
    id: Uuid,
) -> Result<Vec<GrindReference>, PersonalError> {
    data::user_grinders::model(pool, id, user.id, false).await?;
    Ok(data::grind_references::list(pool, id).await?)
}

/// Replaces all references of one of the user's grinders. Each setting must fit the grinder.
#[instrument(name = "application.gear.replace_references", skip_all, fields(user_grinder_id = %id, user_id = %edit.user.id))]
pub async fn replace_references(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    references: Vec<GrindReference>,
) -> Result<Vec<GrindReference>, PersonalError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    // Locks the grinder, so two requests cannot mix their references.
    data::user_grinders::get_for_update(&mut *transaction, id, user.id).await?;
    let model = data::user_grinders::model(&mut *transaction, id, user.id, false).await?;
    let mut methods = HashSet::new();
    for reference in &references {
        if !methods.insert(reference.method_id) {
            return Err(PersonalError::Invalid(
                "a method has more than one reference",
            ));
        }
        let mut beans = HashSet::new();
        if !reference
            .bean_offsets
            .iter()
            .all(|offset| beans.insert(offset.bean_id))
        {
            return Err(PersonalError::Invalid("a bean has more than one offset"));
        }
        check_grind(&model, reference.grind_main, reference.grind_fine)
            .map_err(PersonalError::Invalid)?;
        require_method(&mut transaction, user, reference.method_id).await?;
    }
    data::grind_references::replace(&mut transaction, id, &references).await?;
    let stored = data::grind_references::list(&mut *transaction, id).await?;
    data::commit(transaction).await?;
    Ok(stored)
}
