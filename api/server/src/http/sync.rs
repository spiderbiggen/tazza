use crate::AppState;
use crate::application::sync::{self, Changes};
use crate::error::{Error, ErrorBody};
use crate::http::bags::Bag;
use crate::http::beans::Bean;
use crate::http::brewers::Brewer;
use crate::http::brews::Brew;
use crate::http::grind_references::GrindReference;
use crate::http::grinders::Grinder;
use crate::http::methods::Method;
use crate::http::recipes::Recipe;
use crate::http::roasters::Roaster;
use crate::http::session::Session;
use crate::http::user_brewers::UserBrewer;
use crate::http::user_grinders::UserGrinder;
use axum::Json;
use axum::extract::{Query, State};
use data::models::RowRef;
use jiff::Timestamp;
use serde::{Deserialize, Serialize};
use utoipa::{IntoParams, ToSchema};
use uuid::Uuid;

/// All references of one grinder.
#[derive(Serialize, ToSchema)]
pub struct GrinderReferences {
    user_grinder_id: Uuid,
    references: Vec<GrindReference>,
}

/// A row of the caller that was deleted.
#[derive(Serialize, ToSchema)]
pub struct DeletedRow {
    /// What it was: `bag`, `brew`, `recipe`, `method`, `user_grinder` or `user_brewer`.
    kind: String,
    id: Uuid,
}

/// Rows of the caller, with the shared rows that they refer to.
#[derive(Serialize, ToSchema)]
pub struct UserRows {
    bags: Vec<Bag>,
    brews: Vec<Brew>,
    recipes: Vec<Recipe>,
    methods: Vec<Method>,
    user_grinders: Vec<UserGrinder>,
    /// The references of each of the `user_grinders`.
    grind_references: Vec<GrinderReferences>,
    user_brewers: Vec<UserBrewer>,
    /// The public recipes of others that are built in or that the caller brewed with.
    shared_recipes: Vec<Recipe>,
    /// The built-in ones.
    shared_methods: Vec<Method>,
    /// The shared rows that the caller's rows refer to.
    beans: Vec<Bean>,
    /// The roasters of the beans that the caller's rows refer to.
    roasters: Vec<Roaster>,
    grinders: Vec<Grinder>,
    brewers: Vec<Brewer>,
}

/// The rows to add to, or replace in, what a device has of the caller.
#[derive(Serialize, ToSchema)]
pub struct SyncChanges {
    /// The `since` of the next request.
    #[schema(value_type = String, format = DateTime)]
    cursor: Timestamp,
    #[serde(flatten)]
    rows: UserRows,
    deleted: Vec<DeletedRow>,
}

fn all<T, B: From<T>>(rows: Vec<T>) -> Vec<B> {
    rows.into_iter().map(Into::into).collect()
}

impl From<RowRef> for DeletedRow {
    fn from(row: RowRef) -> Self {
        Self {
            kind: row.kind,
            id: row.id,
        }
    }
}

impl From<Changes> for SyncChanges {
    fn from(mut changes: Changes) -> Self {
        Self {
            cursor: changes.cursor.to_jiff(),
            deleted: all(std::mem::take(&mut changes.deleted)),
            rows: changes.into(),
        }
    }
}

impl From<Changes> for UserRows {
    fn from(changes: Changes) -> Self {
        let (user_grinders, grind_references) = changes
            .user_grinders
            .into_iter()
            .map(|(grinder, references)| {
                let references = GrinderReferences {
                    user_grinder_id: grinder.id,
                    references: all(references),
                };
                (UserGrinder::from(grinder), references)
            })
            .unzip();
        Self {
            bags: all(changes.bags),
            brews: all(changes.brews),
            recipes: all(changes.recipes),
            methods: all(changes.methods),
            shared_recipes: all(changes.shared_recipes),
            shared_methods: all(changes.shared_methods),
            user_grinders,
            grind_references,
            user_brewers: all(changes.user_brewers),
            beans: all(changes.beans),
            roasters: all(changes.roasters),
            grinders: all(changes.grinders),
            brewers: all(changes.brewers),
        }
    }
}

#[derive(Deserialize, IntoParams)]
#[into_params(parameter_in = Query)]
pub struct SyncQuery {
    /// The `cursor` of the previous response. Without it everything is returned.
    #[param(value_type = Option<String>, format = DateTime)]
    since: Option<Timestamp>,
}

/// Get what changed in the caller's rows, with the shared rows that they refer to.
///
/// A row may be returned again when it did not change.
#[utoipa::path(
    get,
    path = "/api/v1/sync", operation_id = "get_changes", tag = "sync",
    params(SyncQuery),
    security(("bearer" = [])),
    responses((status = 200, body = SyncChanges), (status = 401, body = ErrorBody))
)]
pub async fn get(
    Session(user): Session,
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<SyncQuery>,
) -> Result<Json<SyncChanges>, Error> {
    let changes = sync::changes(&pool, &user, query.since.map(Into::into)).await?;
    Ok(Json(changes.into()))
}
