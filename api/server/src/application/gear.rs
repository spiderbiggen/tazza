//! The grinders and brewers a user owns.

use crate::application::{PersonalError, Put};
use crate::auth::SessionUser;
use data::models::{UserBrewer, UserBrewerFields, UserGrinder, UserGrinderFields};
use data::{Pool, Uuid};
use tracing::instrument;

#[instrument(name = "application.gear.list_grinders", skip_all, fields(user_id = %user.id))]
pub async fn list_grinders(
    pool: &Pool,
    user: &SessionUser,
) -> Result<Vec<UserGrinder>, PersonalError> {
    Ok(data::user_grinders::list(pool, user.id).await?)
}

/// Adds a grinder to the user's gear, or replaces its fields when the id exists. The model of an
/// existing grinder cannot change, because its brews hold settings of that model.
#[instrument(name = "application.gear.put_grinder", skip_all, fields(user_grinder_id = %id, user_id = %user.id))]
pub async fn put_grinder(
    pool: &Pool,
    user: &SessionUser,
    id: Uuid,
    fields: UserGrinderFields,
) -> Result<Put<UserGrinder>, PersonalError> {
    let mut transaction = data::begin(pool).await?;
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
#[instrument(name = "application.gear.delete_grinder", skip_all, fields(user_grinder_id = %id, user_id = %user.id))]
pub async fn delete_grinder(
    pool: &Pool,
    user: &SessionUser,
    id: Uuid,
) -> Result<(), PersonalError> {
    Ok(data::user_grinders::delete(pool, id, user.id).await?)
}

#[instrument(name = "application.gear.list_brewers", skip_all, fields(user_id = %user.id))]
pub async fn list_brewers(
    pool: &Pool,
    user: &SessionUser,
) -> Result<Vec<UserBrewer>, PersonalError> {
    Ok(data::user_brewers::list(pool, user.id).await?)
}

/// Adds a brewer to the user's gear, or replaces its fields when the id exists. The model of an
/// existing brewer cannot change, because its brews were made with that model.
#[instrument(name = "application.gear.put_brewer", skip_all, fields(user_brewer_id = %id, user_id = %user.id))]
pub async fn put_brewer(
    pool: &Pool,
    user: &SessionUser,
    id: Uuid,
    fields: UserBrewerFields,
) -> Result<Put<UserBrewer>, PersonalError> {
    let mut transaction = data::begin(pool).await?;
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
#[instrument(name = "application.gear.delete_brewer", skip_all, fields(user_brewer_id = %id, user_id = %user.id))]
pub async fn delete_brewer(pool: &Pool, user: &SessionUser, id: Uuid) -> Result<(), PersonalError> {
    Ok(data::user_brewers::delete(pool, id, user.id).await?)
}
