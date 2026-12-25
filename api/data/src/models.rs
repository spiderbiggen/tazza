//! Rows read from and written to the database.

use std::time::Duration;

use jiff_sqlx::{Date, Timestamp};
use serde::{Deserialize, Serialize};
use sqlx::types::Json;
use uuid::Uuid;

/// A user as needed to check a password.
#[derive(Debug, Clone)]
pub struct Login {
    pub id: Uuid,
    pub password_hash: String,
}

/// A user to add.
#[derive(Debug, Clone)]
pub struct NewUser {
    pub id: Uuid,
    pub username: String,
    pub password_hash: String,
    pub is_admin: bool,
}

/// A device token to add. Only the hash of the token is stored.
#[derive(Debug, Clone)]
pub struct NewToken {
    pub id: Uuid,
    pub owner_id: Uuid,
    pub name: String,
    pub token_hash: Vec<u8>,
    /// How long it works from now, or `None` when it does not end.
    pub lifetime: Option<Duration>,
}

/// The user a valid token belongs to.
#[derive(Debug, Clone)]
pub struct Caller {
    pub id: Uuid,
    pub is_admin: bool,
}

#[derive(Debug, Clone)]
pub struct Roaster {
    pub id: Uuid,
    pub name: String,
    pub country: Option<String>,
    pub website: Option<String>,
    pub logo_image_id: Option<Uuid>,
    pub created_by: Uuid,
    pub created_at: Timestamp,
    pub updated_at: Timestamp,
}

/// The editable fields of a roaster.
#[derive(Debug, Clone)]
pub struct RoasterFields {
    pub name: String,
    pub country: Option<String>,
    pub website: Option<String>,
    pub logo_image_id: Option<Uuid>,
}

/// A country that coffee comes from, or a region of it.
#[derive(Debug, Clone)]
pub struct Origin {
    pub country: String,
    pub region: Option<String>,
}

/// A slug and name from the fixed flavour vocabulary.
#[derive(Debug, Clone)]
pub struct FlavorTag {
    pub id: String,
    pub name: String,
}

/// Which rows of a list to return. The default is all.
#[derive(Debug, Clone, Default)]
pub struct RowFilter {
    /// Rows that were stored after this moment.
    pub changed_since: Option<Timestamp>,
    /// Rows with one of these ids.
    pub ids: Option<Vec<Uuid>>,
}

/// A row of the table `kind`.
#[derive(Debug, Clone)]
pub struct RowRef {
    pub kind: String,
    pub id: Uuid,
}

#[derive(Debug, Clone)]
pub struct Bean {
    pub id: Uuid,
    pub roaster_id: Option<Uuid>,
    pub name: String,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    pub variety: Option<String>,
    pub roast_level: Option<String>,
    /// Free-text tasting notes.
    pub flavor_notes: Vec<String>,
    /// Slugs of [`FlavorTag`]s, sorted.
    pub flavor_tags: Vec<String>,
    pub is_blend: bool,
    pub barcode: Option<String>,
    pub image_id: Option<Uuid>,
    pub created_by: Uuid,
    pub created_at: Timestamp,
    pub updated_at: Timestamp,
}

/// The editable fields of a bean, except its tags, which are set separately.
#[derive(Debug, Clone)]
pub struct BeanFields {
    pub roaster_id: Option<Uuid>,
    pub name: String,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    pub variety: Option<String>,
    pub roast_level: Option<String>,
    pub flavor_notes: Vec<String>,
    pub is_blend: bool,
    pub barcode: Option<String>,
    pub image_id: Option<Uuid>,
}

/// A photo. Its files are stored elsewhere, under its id.
#[derive(Debug, Clone)]
pub struct Image {
    pub id: Uuid,
    /// The size of the largest variant.
    pub width: i32,
    pub height: i32,
    pub created_by: Uuid,
    pub created_at: Timestamp,
}

/// What is stored of a new photo.
#[derive(Debug, Clone)]
pub struct ImageFields {
    /// Of the uploaded file.
    pub sha256: [u8; 32],
    pub width: i32,
    pub height: i32,
}

/// Filters for listing beans; `None` means no filter.
#[derive(Debug, Clone, Default)]
pub struct BeanFilter {
    pub roaster_id: Option<Uuid>,
    pub barcode: Option<String>,
    pub roast_level: Option<String>,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    /// A bean matches if it has any of these tags.
    pub flavor_tags: Option<Vec<String>>,
    /// Each of these has to be in what the bean says about itself or in the name of its roaster.
    pub words: Option<Vec<String>>,
    pub rows: RowFilter,
}

/// Groups brew methods, and the brewers for them, that work alike.
#[derive(Debug, Clone, Copy, PartialEq, Eq, sqlx::Type)]
#[sqlx(type_name = "text", rename_all = "snake_case")]
pub enum MethodCategory {
    Espresso,
    Filter,
    Immersion,
    Other,
}

/// A brew method, such as espresso or pour-over.
#[derive(Debug, Clone)]
pub struct Method {
    pub id: Uuid,
    pub name: String,
    pub category: MethodCategory,
}

/// The editable fields of someone's own [`Method`].
#[derive(Debug, Clone)]
pub struct MethodFields {
    pub name: String,
    pub category: MethodCategory,
}

/// How a grinder is set.
#[derive(Debug, Clone, Copy, PartialEq, Eq, sqlx::Type)]
#[sqlx(type_name = "text", rename_all = "snake_case")]
pub enum SettingType {
    /// One dial with numbers.
    Single,
    /// Clicks from the closed position.
    Clicks,
    /// A coarse and a fine dial.
    CoarseFine,
}

/// Which way of a grinder's scale is finer.
#[derive(Debug, Clone, Copy, PartialEq, Eq, sqlx::Type)]
#[sqlx(type_name = "text", rename_all = "snake_case")]
pub enum FinerIs {
    Lower,
    Higher,
}

/// A shared grinder model. The fine range is set exactly for [`SettingType::CoarseFine`].
#[derive(Debug, Clone)]
pub struct Grinder {
    pub id: Uuid,
    pub brand: String,
    pub name: String,
    /// Other names the same machine is sold under.
    pub aliases: Vec<String>,
    pub burr_tag: Option<String>,
    pub setting_type: SettingType,
    pub finer_is: FinerIs,
    pub min_main: f64,
    pub max_main: f64,
    pub step_main: f64,
    pub min_fine: Option<f64>,
    pub max_fine: Option<f64>,
    pub step_fine: Option<f64>,
    /// `None` when it is built in.
    pub created_by: Option<Uuid>,
}

/// The editable fields of a [`Grinder`].
#[derive(Debug, Clone)]
pub struct GrinderFields {
    pub brand: String,
    pub name: String,
    /// Other names the same machine is sold under.
    pub aliases: Vec<String>,
    pub burr_tag: Option<String>,
    pub setting_type: SettingType,
    pub finer_is: FinerIs,
    pub min_main: f64,
    pub max_main: f64,
    pub step_main: f64,
    pub min_fine: Option<f64>,
    pub max_fine: Option<f64>,
    pub step_fine: Option<f64>,
}

/// A grinder someone owns.
#[derive(Debug, Clone)]
pub struct UserGrinder {
    pub id: Uuid,
    pub grinder_id: Uuid,
    pub nickname: Option<String>,
    pub calibrated_at: Option<Timestamp>,
    pub notes: Option<String>,
    pub created_at: Timestamp,
    pub updated_at: Timestamp,
}

/// The fields of a user's grinder. The model is fixed once the grinder exists.
#[derive(Debug, Clone)]
pub struct UserGrinderFields {
    pub grinder_id: Uuid,
    pub nickname: Option<String>,
    pub calibrated_at: Option<Timestamp>,
    pub notes: Option<String>,
}

/// Whether the temperature a brewer brews at is known.
#[derive(Debug, Clone, Copy, PartialEq, Eq, sqlx::Type)]
#[sqlx(type_name = "text", rename_all = "snake_case")]
pub enum TempControl {
    /// Nobody knows the temperature.
    None,
    /// One setting.
    Fixed,
    /// The user chooses it, on the brewer or with a kettle.
    Adjustable,
}

/// A shared brewer model.
#[derive(Debug, Clone)]
pub struct Brewer {
    pub id: Uuid,
    pub brand: String,
    pub name: String,
    /// Other names the same brewer is sold under.
    pub aliases: Vec<String>,
    pub category: MethodCategory,
    pub temp_control: TempControl,
    pub notes: Option<String>,
    /// `None` when it is built in.
    pub created_by: Option<Uuid>,
}

/// The editable fields of a [`Brewer`].
#[derive(Debug, Clone)]
pub struct BrewerFields {
    pub brand: String,
    pub name: String,
    /// Other names the same brewer is sold under.
    pub aliases: Vec<String>,
    pub category: MethodCategory,
    pub temp_control: TempControl,
    pub notes: Option<String>,
}

/// A brewer someone owns.
#[derive(Debug, Clone)]
pub struct UserBrewer {
    pub id: Uuid,
    pub brewer_id: Uuid,
    pub nickname: Option<String>,
    pub notes: Option<String>,
    pub created_at: Timestamp,
    pub updated_at: Timestamp,
}

/// The fields of a user's brewer. The model is fixed once the brewer exists.
#[derive(Debug, Clone)]
pub struct UserBrewerFields {
    pub brewer_id: Uuid,
    pub nickname: Option<String>,
    pub notes: Option<String>,
}

/// One purchase of a bean.
#[derive(Debug, Clone)]
pub struct Bag {
    pub id: Uuid,
    pub bean_id: Uuid,
    pub roasted_on: Option<Date>,
    pub purchased_on: Option<Date>,
    pub weight_g: Option<f64>,
    pub price_cents: Option<i32>,
    pub opened_on: Option<Date>,
    pub finished_on: Option<Date>,
    pub notes: Option<String>,
    pub created_at: Timestamp,
    pub updated_at: Timestamp,
}

/// The fields of a bag. The bean is fixed once the bag exists.
#[derive(Debug, Clone)]
pub struct BagFields {
    pub bean_id: Uuid,
    pub roasted_on: Option<Date>,
    pub purchased_on: Option<Date>,
    pub weight_g: Option<f64>,
    pub price_cents: Option<i32>,
    pub opened_on: Option<Date>,
    pub finished_on: Option<Date>,
    pub notes: Option<String>,
}

/// How a brew tasted.
#[derive(Debug, Clone, Copy, PartialEq, Eq, sqlx::Type)]
#[sqlx(type_name = "text", rename_all = "snake_case")]
pub enum Rating {
    Sour,
    Balanced,
    Bitter,
}

#[derive(Debug, Clone)]
pub struct Brew {
    pub id: Uuid,
    pub brewed_at: Timestamp,
    pub bean_id: Uuid,
    pub bag_id: Option<Uuid>,
    pub user_grinder_id: Uuid,
    pub user_brewer_id: Option<Uuid>,
    pub method_id: Uuid,
    pub grind_main: f64,
    pub grind_fine: Option<f64>,
    pub dose_g: f64,
    pub yield_g: Option<f64>,
    pub water_g: Option<f64>,
    pub water_temp_c: Option<f64>,
    pub time_s: Option<f64>,
    pub rating: Option<Rating>,
    pub score: Option<i16>,
    pub taste_tags: Vec<String>,
    pub notes: Option<String>,
    pub recipe_id: Option<Uuid>,
    pub created_at: Timestamp,
    pub updated_at: Timestamp,
}

/// A brew with the names of what it refers to, for people to read.
#[derive(Debug, Clone)]
pub struct NamedBrew {
    pub brewed_at: Timestamp,
    pub method: String,
    pub roaster: Option<String>,
    pub bean: String,
    /// The roast date of the bag.
    pub roasted_on: Option<Date>,
    pub grinder: String,
    pub grind_main: f64,
    pub grind_fine: Option<f64>,
    pub brewer: Option<String>,
    pub recipe: Option<String>,
    pub dose_g: f64,
    pub yield_g: Option<f64>,
    pub water_g: Option<f64>,
    pub water_temp_c: Option<f64>,
    pub time_s: Option<f64>,
    pub rating: Option<String>,
    pub score: Option<i16>,
    pub taste_tags: Vec<String>,
    pub notes: Option<String>,
}

/// The editable fields of a brew.
#[derive(Debug, Clone)]
pub struct BrewFields {
    pub brewed_at: Timestamp,
    pub bean_id: Uuid,
    pub bag_id: Option<Uuid>,
    pub user_grinder_id: Uuid,
    pub user_brewer_id: Option<Uuid>,
    pub method_id: Uuid,
    pub grind_main: f64,
    /// Set exactly when the grinder has a fine dial.
    pub grind_fine: Option<f64>,
    pub dose_g: f64,
    /// Drink out, for espresso.
    pub yield_g: Option<f64>,
    /// Water in, for filter methods.
    pub water_g: Option<f64>,
    pub water_temp_c: Option<f64>,
    pub time_s: Option<f64>,
    pub rating: Option<Rating>,
    /// From 1 to 5.
    pub score: Option<i16>,
    pub taste_tags: Vec<String>,
    pub notes: Option<String>,
    pub recipe_id: Option<Uuid>,
}

/// Filters for listing brews; `None` means no filter.
#[derive(Debug, Clone, Default)]
pub struct BrewFilter {
    pub bean_id: Option<Uuid>,
    pub user_grinder_id: Option<Uuid>,
    pub method_id: Option<Uuid>,
    /// Brews made at or after this moment.
    pub from: Option<Timestamp>,
    /// Brews made before this moment.
    pub to: Option<Timestamp>,
    /// Brews that were stored after this moment.
    pub changed_since: Option<Timestamp>,
}

/// What to do in a step of a recipe.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum StepType {
    Bloom,
    Pour,
    Wait,
    Stir,
    Press,
    PreInfuse,
    Extract,
    Stop,
}

/// A step of a recipe, as stored in its JSON column.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct RecipeStep {
    #[serde(rename = "type")]
    pub step_type: StepType,
    /// Seconds after the start of the brew.
    pub at_s: f64,
    /// What the scale shows at the end of the step.
    #[serde(default, skip_serializing_if = "Option::is_none")]
    pub to_g: Option<f64>,
    #[serde(default, skip_serializing_if = "Option::is_none")]
    pub note: Option<String>,
}

/// The settings of the main dial that a recipe suggests on a grinder model.
#[derive(Debug, Clone, PartialEq, Deserialize)]
pub struct GrindRange {
    pub grinder_id: Uuid,
    pub min_main: f64,
    pub max_main: f64,
}

/// How to brew. Built in or someone's own.
#[derive(Debug, Clone)]
pub struct Recipe {
    pub id: Uuid,
    pub is_builtin: bool,
    pub method_id: Uuid,
    pub bean_id: Option<Uuid>,
    pub brewer_id: Option<Uuid>,
    pub name: String,
    pub dose_g: f64,
    pub target_g: f64,
    pub water_temp_c: Option<f64>,
    pub temp_note: Option<String>,
    pub time_s: Option<f64>,
    pub rest_from_day: Option<i16>,
    pub rest_to_day: Option<i16>,
    pub steps: Json<Vec<RecipeStep>>,
    pub grind_ranges: Json<Vec<GrindRange>>,
    pub notes: Option<String>,
    pub is_public: bool,
    pub created_at: Timestamp,
    pub updated_at: Timestamp,
}

/// The editable fields of someone's own [`Recipe`].
#[derive(Debug, Clone)]
pub struct RecipeFields {
    pub method_id: Uuid,
    /// The bean it was made for, if not for any.
    pub bean_id: Option<Uuid>,
    /// The brewer model it was made for, if not for any.
    pub brewer_id: Option<Uuid>,
    pub name: String,
    pub dose_g: f64,
    /// Drink out for espresso, water in for other methods.
    pub target_g: f64,
    pub water_temp_c: Option<f64>,
    pub temp_note: Option<String>,
    pub time_s: Option<f64>,
    /// The first and last day after the roast that the coffee is at its best. Both or neither.
    pub rest_from_day: Option<i16>,
    pub rest_to_day: Option<i16>,
    pub steps: Vec<RecipeStep>,
    pub grind_ranges: Vec<GrindRange>,
    pub notes: Option<String>,
    pub is_public: bool,
}

/// How far a bean is from a [`GrindReference`], on the dial that a nudge moves.
#[derive(Debug, Clone, PartialEq, Deserialize)]
pub struct BeanOffset {
    pub bean_id: Uuid,
    pub amount: f64,
}

/// The setting an owner normally uses for a method on their grinder.
#[derive(Debug, Clone)]
pub struct GrindReference {
    pub method_id: Uuid,
    pub grind_main: f64,
    /// Set exactly when the grinder has a fine dial.
    pub grind_fine: Option<f64>,
    /// Does not count when it is from before the grinder was calibrated.
    pub set_at: Timestamp,
    pub bean_offsets: Json<Vec<BeanOffset>>,
}

/// What a user may know about themselves.
#[derive(Debug, Clone)]
pub struct Profile {
    pub id: Uuid,
    pub username: String,
    pub is_admin: bool,
}
