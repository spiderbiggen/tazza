//! The bags of beans a user bought.

use crate::application::{Edit, PersonalError, Put};
use crate::auth::SessionUser;
use data::models::{Bag, BagFields};
use data::{Pool, Timestamp, Uuid};
use tracing::instrument;

#[instrument(name = "application.bags.list", skip_all, fields(user_id = %user.id))]
pub async fn list(
    pool: &Pool,
    user: &SessionUser,
    bean_id: Option<Uuid>,
    changed_since: Option<Timestamp>,
) -> Result<Vec<Bag>, PersonalError> {
    Ok(data::bags::list(pool, user.id, bean_id, changed_since).await?)
}

/// Adds a bag, or replaces its fields when the id exists. The bean of an existing bag cannot
/// change, because its brews are of that bean.
#[instrument(name = "application.bags.put", skip_all, fields(bag_id = %id, user_id = %edit.user.id))]
pub async fn put(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: BagFields,
) -> Result<Put<Bag>, PersonalError> {
    let user = &edit.user;
    check(&fields).map_err(PersonalError::Invalid)?;
    let mut transaction = edit.begin(pool).await?;
    // Inserting first leaves no gap in which a simultaneous request can take the id.
    let created = data::bags::insert(&mut *transaction, id, user.id, &fields).await?;
    if !created {
        let stored = data::bags::get_for_update(&mut *transaction, id, user.id).await?;
        if stored.bean_id != fields.bean_id {
            return Err(PersonalError::Invalid(
                "bean_id of an existing bag cannot change",
            ));
        }
        data::bags::update(&mut *transaction, id, user.id, &fields).await?;
    }
    let bag = data::bags::get_for_update(&mut *transaction, id, user.id).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(bag)
    } else {
        Put::Replaced(bag)
    })
}

/// Deletes a bag. Its brews stay as they are.
#[instrument(name = "application.bags.delete", skip_all, fields(bag_id = %id, user_id = %edit.user.id))]
pub async fn delete(pool: &Pool, edit: &Edit, id: Uuid) -> Result<(), PersonalError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    data::bags::delete(&mut *transaction, id, user.id).await?;
    Ok(data::commit(transaction).await?)
}

fn check(fields: &BagFields) -> Result<(), &'static str> {
    if fields.weight_g.is_some_and(|weight| weight <= 0.0) {
        return Err("weight_g must be above zero");
    }
    if fields.price_cents.is_some_and(|price| price < 0) {
        return Err("price_cents must not be negative");
    }
    if let (Some(opened), Some(finished)) = (fields.opened_on, fields.finished_on)
        && finished.to_jiff() < opened.to_jiff()
    {
        return Err("finished_on must not be before opened_on");
    }
    Ok(())
}
