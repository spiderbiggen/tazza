//! The transport: routes, handlers, extractors and the request and response types.

use crate::AppState;
use crate::application::Put;
use crate::error::ErrorBody;
use axum::extract::DefaultBodyLimit;
use axum::http::StatusCode;
use axum::middleware;
use axum::response::{IntoResponse, Response};
use axum::routing::{delete, get, post, put};
use axum::{Json, Router};
use data::models::RowFilter;
use jiff::Timestamp;
use serde::{Deserialize, Serialize};
use utoipa::openapi::security::{HttpAuthScheme, HttpBuilder, SecurityScheme};
use utoipa::{IntoParams, IntoResponses, Modify, OpenApi, ToSchema};

mod bags;
mod beans;
mod brewers;
mod brews;
mod browser;
mod export;
mod flavor_tags;
mod grind_references;
mod grinders;
mod images;
mod imports;
mod me;
mod methods;
mod observe;
mod origins;
pub mod rate_limit;
mod recipes;
mod roasters;
pub mod session;
mod sync;
mod tokens;
mod user_brewers;
mod user_grinders;
mod user_methods;

/// The largest body the unauthenticated login endpoints read.
const TOKEN_BODY_LIMIT: usize = 64 * 1024;

#[derive(Serialize, ToSchema)]
struct Health {
    status: &'static str,
}

/// Liveness check. Also the target of the `healthcheck` subcommand.
#[utoipa::path(get, path = "/api/v1/health", responses((status = 200, body = Health)))]
async fn health() -> Json<Health> {
    Json(Health { status: "ok" })
}

/// 201 for a row that was created and 200 for one that was replaced, with the row as the body.
fn put_response<T, B: From<T>>(put: Put<T>) -> (StatusCode, Json<B>) {
    match put {
        Put::Created(row) => (StatusCode::CREATED, Json(row.into())),
        Put::Replaced(row) => (StatusCode::OK, Json(row.into())),
    }
}

/// What deleting one of the caller's rows responds with, and its documentation.
struct Deleted;

impl IntoResponse for Deleted {
    fn into_response(self) -> Response {
        StatusCode::NO_CONTENT.into_response()
    }
}

/// The documented responses of a handler that returns [`Deleted`].
#[derive(IntoResponses)]
#[expect(dead_code, reason = "only read by the derive")]
enum DeleteResponses {
    #[response(status = 204, description = "Deleted")]
    Deleted,
    #[response(status = 401)]
    Unauthorized(ErrorBody),
    #[response(status = 404)]
    NotFound(ErrorBody),
    #[response(status = 409, description = "A later edit is stored")]
    Outdated(ErrorBody),
}

/// The documented responses of deleting a shared row.
#[derive(IntoResponses)]
#[expect(dead_code, reason = "only read by the derive")]
enum CatalogDeleteResponses {
    #[response(status = 204, description = "Deleted")]
    Deleted,
    #[response(status = 401)]
    Unauthorized(ErrorBody),
    #[response(status = 403)]
    Forbidden(ErrorBody),
    #[response(status = 404)]
    NotFound(ErrorBody),
    #[response(
        status = 409,
        description = "Something still refers to it, or a later edit is stored"
    )]
    InUse(ErrorBody),
}

/// What every list can be narrowed to.
#[derive(Deserialize, IntoParams)]
#[into_params(parameter_in = Query)]
struct ListQuery {
    /// Only rows that were stored after this moment. It does not tell which were deleted.
    #[param(value_type = Option<String>, format = DateTime)]
    updated_since: Option<Timestamp>,
}

impl ListQuery {
    fn changed_since(&self) -> Option<data::Timestamp> {
        self.updated_since.map(Into::into)
    }
}

impl From<ListQuery> for RowFilter {
    fn from(query: ListQuery) -> Self {
        Self {
            changed_since: query.changed_since(),
            ids: None,
        }
    }
}

struct BearerAuth;

impl Modify for BearerAuth {
    fn modify(&self, openapi: &mut utoipa::openapi::OpenApi) {
        openapi
            .components
            .get_or_insert_default()
            .add_security_scheme(
                "bearer",
                SecurityScheme::Http(HttpBuilder::new().scheme(HttpAuthScheme::Bearer).build()),
            );
    }
}

/// The `OpenAPI` contract, printed by `tazza-api openapi` and committed as `api/openapi.json`.
#[derive(OpenApi)]
#[openapi(
    info(title = "Tazza API"),
    paths(
        health,
        tokens::create,
        tokens::revoke,
        browser::create,
        browser::delete,
        me::get,
        roasters::list,
        roasters::get,
        roasters::put,
        roasters::delete,
        flavor_tags::list,
        origins::list,
        beans::list,
        beans::get,
        beans::put,
        beans::delete,
        methods::list,
        grinders::list,
        grinders::get,
        grinders::put,
        grinders::delete,
        brewers::list,
        brewers::get,
        brewers::put,
        brewers::delete,
        user_grinders::list,
        user_grinders::put,
        user_grinders::delete,
        grind_references::list,
        grind_references::put,
        user_brewers::list,
        user_brewers::put,
        user_brewers::delete,
        user_methods::list,
        user_methods::put,
        user_methods::delete,
        recipes::list,
        recipes::get,
        recipes::list_own,
        recipes::put,
        recipes::delete,
        images::create,
        images::get,
        images::delete,
        imports::preview,
        imports::commit,
        bags::list,
        bags::put,
        bags::delete,
        brews::list,
        brews::put,
        brews::delete,
        sync::get,
        export::get,
        export::brews,
        export::images,
    ),
    components(schemas(Health, ErrorBody)),
    modifiers(&BearerAuth)
)]
pub struct ApiDoc;

/// Routes whose handler takes a [`session::Session`] need a valid token; all others are public
/// and ignore the `Authorization` header and the cookie.
pub fn router(state: AppState) -> Router {
    let token_limit = middleware::from_fn_with_state(state.clone(), rate_limit::limit);
    Router::new()
        .route(
            "/api/v1/auth/tokens",
            post(tokens::create).layer(DefaultBodyLimit::max(TOKEN_BODY_LIMIT)),
        )
        .route("/api/v1/auth/tokens/{id}", delete(tokens::revoke))
        .route(
            "/api/v1/auth/session",
            post(browser::create)
                .delete(browser::delete)
                .layer(DefaultBodyLimit::max(TOKEN_BODY_LIMIT)),
        )
        // Only for the routes above.
        .route_layer(token_limit)
        .route("/api/v1/me", get(me::get))
        .route("/api/v1/roasters", get(roasters::list))
        .route(
            "/api/v1/roasters/{id}",
            get(roasters::get)
                .put(roasters::put)
                .delete(roasters::delete),
        )
        .route("/api/v1/flavor-tags", get(flavor_tags::list))
        .route("/api/v1/origins", get(origins::list))
        .route("/api/v1/beans", get(beans::list))
        .route(
            "/api/v1/beans/{id}",
            get(beans::get).put(beans::put).delete(beans::delete),
        )
        .route("/api/v1/methods", get(methods::list))
        .route("/api/v1/grinders", get(grinders::list))
        .route(
            "/api/v1/grinders/{id}",
            get(grinders::get)
                .put(grinders::put)
                .delete(grinders::delete),
        )
        .route("/api/v1/brewers", get(brewers::list))
        .route(
            "/api/v1/brewers/{id}",
            get(brewers::get).put(brewers::put).delete(brewers::delete),
        )
        .route(
            "/api/v1/images",
            post(images::create).layer(DefaultBodyLimit::max(images::UPLOAD_LIMIT)),
        )
        .route(
            "/api/v1/images/{id}",
            get(images::get).delete(images::delete),
        )
        .route("/api/v1/imports/shopify", post(imports::preview))
        .route("/api/v1/imports/shopify/{id}/commit", post(imports::commit))
        .route("/api/v1/me/grinders", get(user_grinders::list))
        .route(
            "/api/v1/me/grinders/{id}",
            put(user_grinders::put).delete(user_grinders::delete),
        )
        .route(
            "/api/v1/me/grinders/{id}/references",
            get(grind_references::list).put(grind_references::put),
        )
        .route("/api/v1/me/brewers", get(user_brewers::list))
        .route(
            "/api/v1/me/brewers/{id}",
            put(user_brewers::put).delete(user_brewers::delete),
        )
        .route("/api/v1/me/methods", get(user_methods::list))
        .route(
            "/api/v1/me/methods/{id}",
            put(user_methods::put).delete(user_methods::delete),
        )
        .route("/api/v1/recipes", get(recipes::list))
        .route("/api/v1/recipes/{id}", get(recipes::get))
        .route("/api/v1/me/recipes", get(recipes::list_own))
        .route(
            "/api/v1/me/recipes/{id}",
            put(recipes::put).delete(recipes::delete),
        )
        .route("/api/v1/bags", get(bags::list))
        .route("/api/v1/bags/{id}", put(bags::put).delete(bags::delete))
        .route("/api/v1/brews", get(brews::list))
        .route("/api/v1/brews/{id}", put(brews::put).delete(brews::delete))
        .route("/api/v1/sync", get(sync::get))
        .route("/api/v1/export", get(export::get))
        .route("/api/v1/export/brews.csv", get(export::brews))
        .route("/api/v1/export/images.zip", get(export::images))
        .route_layer(middleware::from_fn(observe::observe))
        // Not recorded, because it says nothing and runs all the time.
        .route("/api/v1/health", get(health))
        .with_state(state)
}
