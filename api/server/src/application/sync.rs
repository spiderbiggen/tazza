//! What changed since a device last asked.

use crate::application::PersonalError;
use crate::auth::SessionUser;
use data::models::{
    Bag, Bean, BeanFilter, Brew, BrewFilter, Brewer, GrindReference, Grinder, Method, Recipe,
    Roaster, RowFilter, RowRef, UserBrewer, UserGrinder,
};
use data::{Pool, Timestamp, Uuid};
use tracing::instrument;

/// The user's rows that changed, and the shared rows that they refer to and are new or changed.
#[derive(Debug)]
pub struct Changes {
    /// Where to continue next time.
    pub cursor: Timestamp,
    pub bags: Vec<Bag>,
    pub brews: Vec<Brew>,
    pub recipes: Vec<Recipe>,
    pub methods: Vec<Method>,
    /// With all their references.
    pub user_grinders: Vec<(UserGrinder, Vec<GrindReference>)>,
    pub user_brewers: Vec<UserBrewer>,
    /// The public ones that are built in or that the user brewed with.
    pub shared_recipes: Vec<Recipe>,
    /// Those that are built in.
    pub shared_methods: Vec<Method>,
    pub beans: Vec<Bean>,
    pub roasters: Vec<Roaster>,
    pub grinders: Vec<Grinder>,
    pub brewers: Vec<Brewer>,
    pub deleted: Vec<RowRef>,
}

/// What changed after `since`, or everything the user has without it.
#[instrument(name = "application.sync.changes", skip_all, fields(user_id = %user.id))]
pub async fn changes(
    pool: &Pool,
    user: &SessionUser,
    since: Option<Timestamp>,
) -> Result<Changes, PersonalError> {
    let mut snapshot = data::begin_snapshot(pool).await?;
    let db = &mut *snapshot;
    let own = RowFilter {
        changed_since: since,
        ids: None,
    };
    let shared = data::sync::shared(&mut *db, user.id, since).await?;
    let shared = |kind: &str| {
        let rows = shared.iter().filter(|row| row.kind == kind);
        RowFilter {
            changed_since: None,
            ids: Some(rows.map(|row| row.id).collect::<Vec<Uuid>>()),
        }
    };
    let brews = BrewFilter {
        changed_since: since,
        ..BrewFilter::default()
    };
    let beans = BeanFilter {
        rows: shared("bean"),
        ..BeanFilter::default()
    };
    let user_grinders = data::user_grinders::list(&mut *db, user.id, since).await?;
    let ids: Vec<Uuid> = user_grinders.iter().map(|grinder| grinder.id).collect();
    let mut references = data::grind_references::by_grinder(&mut *db, &ids).await?;
    let user_grinders = user_grinders
        .into_iter()
        .map(|grinder| {
            let references = references.remove(&grinder.id).unwrap_or_default();
            (grinder, references)
        })
        .collect();
    Ok(Changes {
        cursor: data::sync::cursor(&mut *db).await?,
        bags: data::bags::list(&mut *db, user.id, None, since).await?,
        brews: data::brews::list(&mut *db, user.id, &brews).await?,
        recipes: data::recipes::list(&mut *db, Some(user.id), None, &own).await?,
        methods: data::methods::list(&mut *db, Some(user.id), since).await?,
        user_grinders,
        user_brewers: data::user_brewers::list(&mut *db, user.id, since).await?,
        shared_recipes: data::recipes::list(&mut *db, None, None, &shared("recipe")).await?,
        shared_methods: data::methods::list(&mut *db, None, since).await?,
        beans: data::beans::list(&mut *db, &beans).await?,
        roasters: data::roasters::list(&mut *db, &shared("roaster")).await?,
        grinders: data::grinders::list(&mut *db, &shared("grinder")).await?,
        brewers: data::brewers::list(&mut *db, &shared("brewer")).await?,
        deleted: match since {
            Some(since) => data::sync::deleted(&mut *db, user.id, since).await?,
            None => Vec::new(),
        },
    })
}
