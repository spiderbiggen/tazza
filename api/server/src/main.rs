use std::{env, net::SocketAddr};

use axum::{Json, Router, routing::get};
use serde::Serialize;
use utoipa::{OpenApi, ToSchema};

#[derive(Serialize, ToSchema)]
struct Health {
    status: &'static str,
}

/// Liveness check. Also the target of the `healthcheck` subcommand.
#[utoipa::path(get, path = "/v1/health", responses((status = 200, body = Health)))]
async fn health() -> Json<Health> {
    Json(Health { status: "ok" })
}

#[derive(OpenApi)]
#[openapi(
    info(title = "Tazza API", version = "0.1.0"),
    paths(health),
    components(schemas(Health))
)]
struct ApiDoc;

fn router() -> Router {
    Router::new().route("/v1/health", get(health))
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
            let listener = tokio::net::TcpListener::bind(addr()).await.expect("bind");
            tracing::info!(addr = %addr(), "listening");
            axum::serve(listener, router()).await.expect("serve");
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[tokio::test]
    async fn health_is_ok() {
        assert_eq!(health().await.0.status, "ok");
    }
}
