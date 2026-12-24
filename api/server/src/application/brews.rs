//! The brew log.

use crate::application::recipes::require_method;
use crate::application::{Edit, PersonalError, Put};
use crate::auth::SessionUser;
use data::models::{Brew, BrewFields, BrewFilter, Grinder, SettingType};
use data::{Pool, Uuid};
use tracing::instrument;

#[instrument(name = "application.brews.list", skip_all, fields(user_id = %user.id))]
pub async fn list(
    pool: &Pool,
    user: &SessionUser,
    filter: &BrewFilter,
) -> Result<Vec<Brew>, PersonalError> {
    Ok(data::brews::list(pool, user.id, filter).await?)
}

/// Logs a brew, or replaces its fields when the id exists. The grinder must be the user's own and
/// the grind setting must fit its model. A bag must be the user's own and hold the same bean,
/// and a brewer must be the user's own. The method and recipe must be ones the user can see. A
/// stored brew may keep what it refers to when that was deleted since.
#[instrument(name = "application.brews.put", skip_all, fields(brew_id = %id, user_id = %edit.user.id))]
pub async fn put(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: BrewFields,
) -> Result<Put<Brew>, PersonalError> {
    let user = &edit.user;
    check_measurements(&fields).map_err(PersonalError::Invalid)?;
    let mut transaction = edit.begin(pool).await?;
    let stored = match data::brews::get(&mut *transaction, id, user.id).await {
        Err(data::Error::NotFound) => None,
        brew => Some(brew?),
    };
    let stored = stored.as_ref();
    let keeps_grinder = stored.is_some_and(|brew| brew.user_grinder_id == fields.user_grinder_id);
    let model = match data::user_grinders::model(
        &mut *transaction,
        fields.user_grinder_id,
        user.id,
        keeps_grinder,
    )
    .await
    {
        Err(data::Error::NotFound) => {
            return Err(PersonalError::Invalid(
                "user_grinder_id is not your grinder",
            ));
        }
        model => model?,
    };
    check_grind(&model, fields.grind_main, fields.grind_fine).map_err(PersonalError::Invalid)?;
    // The bean of a bag is fixed, so one that is kept still holds the same.
    if let Some(bag_id) = fields.bag_id
        && !stored.is_some_and(|brew| brew.bag_id == Some(bag_id) && brew.bean_id == fields.bean_id)
    {
        match data::bags::get_for_update(&mut *transaction, bag_id, user.id).await {
            Err(data::Error::NotFound) => {
                return Err(PersonalError::Invalid("bag_id is not your bag"));
            }
            Ok(bag) if bag.bean_id != fields.bean_id => {
                return Err(PersonalError::Invalid("bag_id is a bag of another bean"));
            }
            bag => bag?,
        };
    }
    if let Some(brewer_id) = fields.user_brewer_id
        && stored.and_then(|brew| brew.user_brewer_id) != Some(brewer_id)
    {
        match data::user_brewers::get_for_update(&mut *transaction, brewer_id, user.id).await {
            Err(data::Error::NotFound) => {
                return Err(PersonalError::Invalid("user_brewer_id is not your brewer"));
            }
            brewer => brewer?,
        };
    }
    if stored.is_none_or(|brew| brew.method_id != fields.method_id) {
        require_method(&mut transaction, user, fields.method_id).await?;
    }
    if let Some(recipe_id) = fields.recipe_id
        && stored.and_then(|brew| brew.recipe_id) != Some(recipe_id)
        && !data::recipes::is_readable(&mut *transaction, recipe_id, user.id).await?
    {
        return Err(PersonalError::Invalid(
            "recipe_id is not your recipe or a public one",
        ));
    }
    let created = data::brews::put(&mut *transaction, id, user.id, &fields).await?;
    let brew = data::brews::get(&mut *transaction, id, user.id).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(brew)
    } else {
        Put::Replaced(brew)
    })
}

/// Deletes a brew.
#[instrument(name = "application.brews.delete", skip_all, fields(brew_id = %id, user_id = %edit.user.id))]
pub async fn delete(pool: &Pool, edit: &Edit, id: Uuid) -> Result<(), PersonalError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    data::brews::delete(&mut *transaction, id, user.id).await?;
    Ok(data::commit(transaction).await?)
}

fn check_measurements(fields: &BrewFields) -> Result<(), &'static str> {
    let not_positive = |value: Option<f64>| value.is_some_and(|value| value <= 0.0);
    if fields.dose_g <= 0.0 {
        return Err("dose_g must be above zero");
    }
    if [fields.yield_g, fields.water_g, fields.time_s]
        .into_iter()
        .any(not_positive)
    {
        return Err("yield_g, water_g and time_s must be above zero");
    }
    if fields
        .water_temp_c
        .is_some_and(|celsius| !(0.0..=100.0).contains(&celsius))
    {
        return Err("water_temp_c must be from 0 to 100");
    }
    if fields.score.is_some_and(|score| !(1..=5).contains(&score)) {
        return Err("score must be from 1 to 5");
    }
    Ok(())
}

/// Checks a setting against the range of the grinder's model. The step is not enforced, because
/// people do stop between two marks.
pub(super) fn check_grind(
    model: &Grinder,
    main: f64,
    fine: Option<f64>,
) -> Result<(), &'static str> {
    if !(model.min_main..=model.max_main).contains(&main) {
        return Err("grind.main is outside the range of the grinder");
    }
    match (model.setting_type, fine) {
        (SettingType::Single | SettingType::Clicks, None) => Ok(()),
        (SettingType::Single | SettingType::Clicks, Some(_)) => {
            Err("grind.fine is only for grinders with a fine dial")
        }
        (SettingType::CoarseFine, None) => Err("grind.fine is required for this grinder"),
        (SettingType::CoarseFine, Some(fine)) => {
            let above = model.min_fine.is_some_and(|min| fine >= min);
            let below = model.max_fine.is_some_and(|max| fine <= max);
            if above && below {
                Ok(())
            } else {
                Err("grind.fine is outside the range of the grinder")
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use data::models::FinerIs;

    fn model(setting_type: SettingType) -> Grinder {
        let has_fine = setting_type == SettingType::CoarseFine;
        Grinder {
            id: Uuid::now_v7(),
            brand: "Brand".to_owned(),
            name: "Model".to_owned(),
            aliases: vec![],
            burr_tag: None,
            setting_type,
            finer_is: FinerIs::Lower,
            min_main: 1.0,
            max_main: 60.0,
            step_main: 1.0,
            min_fine: has_fine.then_some(0.0),
            max_fine: has_fine.then_some(9.0),
            step_fine: has_fine.then_some(1.0),
            created_by: None,
        }
    }

    #[test]
    fn main_must_be_inside_the_range() {
        for (setting_type, fine) in [
            (SettingType::Single, None),
            (SettingType::Clicks, None),
            (SettingType::CoarseFine, Some(5.0)),
        ] {
            let model = model(setting_type);
            for main in [1.0, 14.5, 60.0] {
                assert_eq!(check_grind(&model, main, fine), Ok(()), "{main}");
            }
            for main in [0.9, 60.1] {
                assert!(check_grind(&model, main, fine).is_err(), "{main}");
            }
        }
    }

    #[test]
    fn fine_is_rejected_without_a_fine_dial() {
        for setting_type in [SettingType::Single, SettingType::Clicks] {
            assert!(check_grind(&model(setting_type), 14.0, Some(5.0)).is_err());
        }
    }

    #[test]
    fn fine_is_required_and_inside_its_own_range_on_two_dials() {
        let model = model(SettingType::CoarseFine);
        assert!(check_grind(&model, 14.0, None).is_err());
        for fine in [0.0, 9.0] {
            assert_eq!(check_grind(&model, 14.0, Some(fine)), Ok(()), "{fine}");
        }
        for fine in [-0.1, 9.1] {
            assert!(check_grind(&model, 14.0, Some(fine)).is_err(), "{fine}");
        }
    }
}
