//! The transport: routes, handlers, extractors and the request and response types.

use crate::AppState;
use axum::extract::DefaultBodyLimit;
use axum::routing::{delete, get, post};
use axum::{Json, Router};
use serde::Serialize;
use utoipa::openapi::security::{HttpAuthScheme, HttpBuilder, SecurityScheme};
use utoipa::{Modify, OpenApi, ToSchema};

mod beans;
mod flavor_tags;
mod roasters;
pub mod session;
mod tokens;

/// The largest body the unauthenticated token endpoint reads.
const TOKEN_BODY_LIMIT: usize = 64 * 1024;

#[derive(Serialize, ToSchema)]
struct Health {
    status: &'static str,
}

/// Liveness check. Also the target of the `healthcheck` subcommand.
#[utoipa::path(get, path = "/v1/health", responses((status = 200, body = Health)))]
async fn health() -> Json<Health> {
    Json(Health { status: "ok" })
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
    info(title = "Tazza API", version = "0.1.0"),
    paths(
        health,
        tokens::create,
        tokens::revoke,
        roasters::list,
        roasters::get,
        roasters::create,
        flavor_tags::list,
        beans::list,
        beans::get,
        beans::create,
        beans::update,
    ),
    components(schemas(Health, crate::error::ErrorBody)),
    modifiers(&BearerAuth)
)]
pub struct ApiDoc;

/// Routes whose handler takes a [`session::Session`] need a valid token; all others are public
/// and ignore the `Authorization` header.
pub fn router(state: AppState) -> Router {
    Router::new()
        .route("/v1/health", get(health))
        .route(
            "/v1/auth/tokens",
            post(tokens::create).layer(DefaultBodyLimit::max(TOKEN_BODY_LIMIT)),
        )
        .route("/v1/auth/tokens/{id}", delete(tokens::revoke))
        .route("/v1/roasters", get(roasters::list).post(roasters::create))
        .route("/v1/roasters/{id}", get(roasters::get))
        .route("/v1/flavor-tags", get(flavor_tags::list))
        .route("/v1/beans", get(beans::list).post(beans::create))
        .route("/v1/beans/{id}", get(beans::get).put(beans::update))
        .with_state(state)
}
