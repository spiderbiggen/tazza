use std::{env, net::SocketAddr, sync::Arc};

use axum::{
    Json, Router,
    extract::DefaultBodyLimit,
    routing::{delete, get, post},
};
use serde::Serialize;
use tazza_data::PgPool;
use tokio::sync::Semaphore;
use utoipa::{
    Modify, OpenApi, ToSchema,
    openapi::security::{HttpAuthScheme, HttpBuilder, SecurityScheme},
};

mod auth;
mod catalog;
mod error;
#[cfg(test)]
mod tests;

/// Password hashes allowed to run at once. Argon2 uses about 19 MiB each, so
/// this bounds memory when many logins arrive together.
const MAX_CONCURRENT_HASHES: usize = 4;

#[derive(Clone)]
pub struct AppState {
    pub pool: PgPool,
    pub hashing: Arc<Semaphore>,
}

impl AppState {
    pub fn new(pool: PgPool) -> Self {
        Self {
            pool,
            hashing: Arc::new(Semaphore::new(MAX_CONCURRENT_HASHES)),
        }
    }
}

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

#[derive(OpenApi)]
#[openapi(
    info(title = "Tazza API", version = "0.1.0"),
    paths(
        health,
        auth::create_token,
        auth::revoke_token,
        catalog::list_roasters,
        catalog::get_roaster,
        catalog::create_roaster,
        catalog::list_flavor_tags,
        catalog::list_beans,
        catalog::get_bean,
        catalog::create_bean,
        catalog::update_bean,
    ),
    components(schemas(Health, error::ErrorBody)),
    modifiers(&BearerAuth)
)]
struct ApiDoc;

/// Public routes ignore the `Authorization` header; routes whose handler takes
/// an `AuthUser` require a valid token.
fn router(state: AppState) -> Router {
    Router::new()
        .route("/v1/health", get(health))
        .route(
            "/v1/auth/tokens",
            // Credentials are tiny; keep unauthenticated bodies small.
            post(auth::create_token).layer(DefaultBodyLimit::max(64 * 1024)),
        )
        .route("/v1/auth/tokens/{id}", delete(auth::revoke_token))
        .route(
            "/v1/roasters",
            get(catalog::list_roasters).post(catalog::create_roaster),
        )
        .route("/v1/roasters/{id}", get(catalog::get_roaster))
        .route("/v1/flavor-tags", get(catalog::list_flavor_tags))
        .route(
            "/v1/beans",
            get(catalog::list_beans).post(catalog::create_bean),
        )
        .route(
            "/v1/beans/{id}",
            get(catalog::get_bean).put(catalog::update_bean),
        )
        .with_state(state)
}

fn addr() -> SocketAddr {
    env::var("TAZZA_BIND")
        .ok()
        .and_then(|v| v.parse().ok())
        .unwrap_or_else(|| ([0, 0, 0, 0], 8080).into())
}

#[tokio::main]
async fn main() {
    match env::args().nth(1).as_deref() {
        // Print the OpenAPI spec; CI compares it with the committed copy.
        Some("openapi") => {
            println!(
                "{}",
                ApiDoc::openapi().to_pretty_json().expect("spec serializes")
            );
        }
        // Distroless has no curl or sh, so the binary checks itself.
        Some("healthcheck") => {
            let url = format!("http://127.0.0.1:{}/v1/health", addr().port());
            let ok = tokio::net::TcpStream::connect(("127.0.0.1", addr().port()))
                .await
                .is_ok();
            std::process::exit(if ok {
                0
            } else {
                eprintln!("unhealthy: {url}");
                1
            });
        }
        _ => {
            tracing_subscriber::fmt()
                .with_env_filter(tracing_subscriber::EnvFilter::from_default_env())
                .init();
            let url = env::var("DATABASE_URL").expect("DATABASE_URL is required");
            let pool = tazza_data::connect(&url).await.expect("database");
            match (
                env::var("TAZZA_ADMIN_USERNAME"),
                env::var("TAZZA_ADMIN_PASSWORD"),
            ) {
                (Ok(user), Ok(pass)) => auth::bootstrap_admin(&pool, &user, &pass)
                    .await
                    .expect("bootstrap admin"),
                _ => tracing::debug!("TAZZA_ADMIN_USERNAME/PASSWORD not set; no bootstrap admin"),
            }
            let listener = tokio::net::TcpListener::bind(addr()).await.expect("bind");
            tracing::info!(addr = %addr(), "listening");
            axum::serve(listener, router(AppState::new(pool)))
                .await
                .expect("serve");
        }
    }
}
