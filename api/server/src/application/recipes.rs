//! Recipes and the methods they are for, built in and the user's own.

use crate::application::{Edit, PersonalError, Put};
use crate::auth::SessionUser;
use data::models::{
    Grinder, Method, MethodFields, Recipe, RecipeFields, RecipeStep, RowFilter, TempControl,
};
use data::{PgTransaction, Pool, Timestamp, Uuid};
use std::collections::HashSet;
use tracing::instrument;

#[instrument(name = "application.recipes.list_methods", skip_all, fields(user_id = %user.id))]
pub async fn list_methods(
    pool: &Pool,
    user: &SessionUser,
    changed_since: Option<Timestamp>,
) -> Result<Vec<Method>, PersonalError> {
    Ok(data::methods::list(pool, Some(user.id), changed_since).await?)
}

/// Adds a method of the user's own, or replaces its fields when the id exists.
#[instrument(name = "application.recipes.put_method", skip_all, fields(method_id = %id, user_id = %edit.user.id))]
pub async fn put_method(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: MethodFields,
) -> Result<Put<Method>, PersonalError> {
    let user = &edit.user;
    require_name(&fields.name)?;
    let mut transaction = edit.begin(pool).await?;
    let created = data::methods::put(&mut *transaction, id, user.id, &fields).await?;
    let method = data::methods::get(&mut *transaction, id, Some(user.id)).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(method)
    } else {
        Put::Replaced(method)
    })
}

/// Deletes a method of the user's own. Its recipes and brews stay as they are.
#[instrument(name = "application.recipes.delete_method", skip_all, fields(method_id = %id, user_id = %edit.user.id))]
pub async fn delete_method(pool: &Pool, edit: &Edit, id: Uuid) -> Result<(), PersonalError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    data::methods::delete(&mut *transaction, id, user.id).await?;
    Ok(data::commit(transaction).await?)
}

/// The built-in recipes and those their owners share, optionally of one method.
#[instrument(name = "application.recipes.list_public", skip_all)]
pub async fn list_public(
    pool: &Pool,
    method_id: Option<Uuid>,
    rows: &RowFilter,
) -> Result<Vec<Recipe>, PersonalError> {
    Ok(data::recipes::list(pool, None, method_id, rows).await?)
}

#[instrument(name = "application.recipes.get_public", skip_all, fields(recipe_id = %id))]
pub async fn get_public(pool: &Pool, id: Uuid) -> Result<Recipe, PersonalError> {
    Ok(data::recipes::get(pool, id, None).await?)
}

/// The user's own recipes, optionally of one method.
#[instrument(name = "application.recipes.list_own", skip_all, fields(user_id = %user.id))]
pub async fn list_own(
    pool: &Pool,
    user: &SessionUser,
    method_id: Option<Uuid>,
    rows: &RowFilter,
) -> Result<Vec<Recipe>, PersonalError> {
    Ok(data::recipes::list(pool, Some(user.id), method_id, rows).await?)
}

/// Adds a recipe of the user's own, or replaces it when the id exists.
#[instrument(name = "application.recipes.put", skip_all, fields(recipe_id = %id, user_id = %edit.user.id))]
pub async fn put(
    pool: &Pool,
    edit: &Edit,
    id: Uuid,
    fields: RecipeFields,
) -> Result<Put<Recipe>, PersonalError> {
    let user = &edit.user;
    require_name(&fields.name)?;
    check_measurements(&fields).map_err(PersonalError::Invalid)?;
    check_steps(&fields.steps).map_err(PersonalError::Invalid)?;
    let mut transaction = edit.begin(pool).await?;
    let method = require_method(&mut transaction, user, fields.method_id).await?;
    if fields.is_public && method == MethodOrigin::Own {
        return Err(PersonalError::Invalid(
            "a public recipe needs a built-in method",
        ));
    }
    if let Some(brewer_id) = fields.brewer_id {
        let brewer = match data::brewers::get(&mut *transaction, brewer_id).await {
            Err(data::Error::NotFound) => {
                return Err(PersonalError::Invalid("brewer_id does not exist"));
            }
            brewer => brewer?,
        };
        if brewer.temp_control == TempControl::None && fields.water_temp_c.is_some() {
            return Err(PersonalError::Invalid(
                "water_temp_c is not known for this brewer",
            ));
        }
    }
    if !fields.grind_ranges.is_empty() {
        let ids = fields.grind_ranges.iter().map(|range| range.grinder_id);
        let ranged = RowFilter {
            ids: Some(ids.collect()),
            ..RowFilter::default()
        };
        let grinders = data::grinders::list(&mut *transaction, &ranged).await?;
        check_ranges(&fields, &grinders).map_err(PersonalError::Invalid)?;
    }
    let created = data::recipes::put(&mut transaction, id, user.id, &fields).await?;
    let recipe = data::recipes::get(&mut *transaction, id, Some(user.id)).await?;
    data::commit(transaction).await?;
    Ok(if created {
        Put::Created(recipe)
    } else {
        Put::Replaced(recipe)
    })
}

/// Deletes a recipe of the user's own. Its brews stay as they are.
#[instrument(name = "application.recipes.delete", skip_all, fields(recipe_id = %id, user_id = %edit.user.id))]
pub async fn delete(pool: &Pool, edit: &Edit, id: Uuid) -> Result<(), PersonalError> {
    let user = &edit.user;
    let mut transaction = edit.begin(pool).await?;
    data::recipes::delete(&mut *transaction, id, user.id).await?;
    Ok(data::commit(transaction).await?)
}

/// Whose method it is.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub(super) enum MethodOrigin {
    BuiltIn,
    Own,
}

/// Fails unless the user can use the method. Another user's looks like one that does not exist.
pub(super) async fn require_method(
    transaction: &mut PgTransaction<'_>,
    user: &SessionUser,
    id: Uuid,
) -> Result<MethodOrigin, PersonalError> {
    for (owner, origin) in [
        (None, MethodOrigin::BuiltIn),
        (Some(user.id), MethodOrigin::Own),
    ] {
        match data::methods::get(&mut **transaction, id, owner).await {
            Err(data::Error::NotFound) => {}
            method => {
                method?;
                return Ok(origin);
            }
        }
    }
    Err(PersonalError::Invalid(
        "method_id is not a built-in method or your own",
    ))
}

fn require_name(name: &str) -> Result<(), PersonalError> {
    if name.trim().is_empty() {
        return Err(PersonalError::Invalid("name is required"));
    }
    Ok(())
}

fn check_measurements(fields: &RecipeFields) -> Result<(), &'static str> {
    if fields.dose_g <= 0.0 || fields.target_g <= 0.0 {
        return Err("dose_g and target_g must be above zero");
    }
    if fields.time_s.is_some_and(|seconds| seconds <= 0.0) {
        return Err("time_s must be above zero");
    }
    if fields
        .water_temp_c
        .is_some_and(|celsius| !(0.0..=100.0).contains(&celsius))
    {
        return Err("water_temp_c must be from 0 to 100");
    }
    match (fields.rest_from_day, fields.rest_to_day) {
        (Some(from), Some(to)) if from < 0 || to < from => {
            Err("rest must not end before it starts")
        }
        _ => Ok(()),
    }
}

fn check_steps(steps: &[RecipeStep]) -> Result<(), &'static str> {
    if steps.iter().any(|step| step.at_s < 0.0) {
        return Err("a step must not start before the brew");
    }
    if !steps.is_sorted_by_key(|step| step.at_s) {
        return Err("steps must be in order of time");
    }
    if steps
        .iter()
        .any(|step| step.to_g.is_some_and(|grams| grams <= 0.0))
    {
        return Err("to_g of a step must be above zero");
    }
    Ok(())
}

fn check_ranges(fields: &RecipeFields, grinders: &[Grinder]) -> Result<(), &'static str> {
    let mut seen = HashSet::new();
    fields.grind_ranges.iter().try_for_each(|range| {
        let grinder = grinders
            .iter()
            .find(|grinder| grinder.id == range.grinder_id)
            .ok_or("grinder_id of a grind range does not exist")?;
        if !seen.insert(range.grinder_id) {
            return Err("a grinder has more than one grind range");
        }
        if range.max_main < range.min_main {
            return Err("a grind range must not end before it starts");
        }
        if range.min_main < grinder.min_main || range.max_main > grinder.max_main {
            return Err("a grind range is outside the range of the grinder");
        }
        Ok(())
    })
}
