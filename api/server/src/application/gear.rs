//! The grinders a user owns.

use crate::application::{PersonalError, Put};
use crate::auth::SessionUser;
use data::models::{UserGrinder, UserGrinderFields};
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
