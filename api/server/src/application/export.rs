//! A copy of what a user has, to keep outside the service.

use crate::application::PersonalError;
use crate::auth::SessionUser;
use crate::images::Images;
use crate::images::archive::archive;
use data::Pool;
use data::models::NamedBrew;
use futures_util::Stream;
use std::io;
use std::sync::Arc;
use tracing::instrument;

/// Excel takes a file without it for another encoding.
const BYTE_ORDER_MARK: &str = "\u{feff}";

const COLUMNS: [&str; 19] = [
    "brewed_at_utc",
    "method",
    "roaster",
    "bean",
    "roasted_on",
    "grinder",
    "grind",
    "grind_fine",
    "brewer",
    "recipe",
    "dose_g",
    "yield_g",
    "water_g",
    "water_temp_c",
    "time_s",
    "rating",
    "score",
    "taste_tags",
    "notes",
];

/// A text that a spreadsheet does not run as a formula. Other users typed the names of beans.
fn harmless(text: String) -> String {
    if text.starts_with(['=', '+', '-', '@', '\t', '\r']) {
        format!("'{text}")
    } else {
        text
    }
}

fn text(value: Option<String>) -> String {
    value.map_or_default(harmless)
}

fn number<T: ToString>(value: Option<T>) -> String {
    value.map_or_default(|value| value.to_string())
}

fn record(brew: NamedBrew) -> [String; COLUMNS.len()] {
    let brewed_at = brew.brewed_at.to_jiff().strftime("%Y-%m-%d %H:%M:%S");
    [
        brewed_at.to_string(),
        harmless(brew.method),
        text(brew.roaster),
        harmless(brew.bean),
        number(brew.roasted_on.map(data::Date::to_jiff)),
        harmless(brew.grinder),
        brew.grind_main.to_string(),
        number(brew.grind_fine),
        text(brew.brewer),
        text(brew.recipe),
        brew.dose_g.to_string(),
        number(brew.yield_g),
        number(brew.water_g),
        number(brew.water_temp_c),
        number(brew.time_s),
        text(brew.rating),
        number(brew.score),
        harmless(brew.taste_tags.join(", ")),
        text(brew.notes),
    ]
}

/// The user's brews as CSV, newest first.
#[instrument(name = "application.export.brews", skip_all, fields(user_id = %user.id))]
pub async fn brews(pool: &Pool, user: &SessionUser) -> Result<Vec<u8>, PersonalError> {
    let brews = data::brews::named(pool, user.id).await?;
    let mut csv = csv::Writer::from_writer(BYTE_ORDER_MARK.as_bytes().to_vec());
    // Writing to memory does not fail, and every record has the same number of fields.
    csv.write_record(COLUMNS).expect("the columns fit");
    for brew in brews {
        csv.write_record(record(brew)).expect("the record fits");
    }
    Ok(csv.into_inner().expect("memory can be flushed"))
}

/// A zip with the photos that belong to the user's data, in parts.
#[instrument(name = "application.export.images", skip_all, fields(user_id = %user.id))]
pub async fn images(
    pool: &Pool,
    images: Arc<Images>,
    user: &SessionUser,
) -> Result<impl Stream<Item = io::Result<Vec<u8>>> + use<>, PersonalError> {
    let ids = data::images::of_user(pool, user.id).await?;
    Ok(archive(images, ids))
}
