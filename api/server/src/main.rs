use std::env;
use std::net::SocketAddr;
use std::path::PathBuf;
use std::sync::Arc;

use anyhow::Context;
use axum::http::HeaderName;
use data::Pool;
use ipnet::IpNet;
use tokio::net::{TcpListener, TcpStream};
use tracing::{error, info};
use utoipa::OpenApi;

use crate::application::imports::Previews;
use crate::auth::password::Passwords;
use crate::http::rate_limit::{self, RateLimit};
use crate::images::Images;
use crate::images::store::{ImageStore, LocalStore};
use crate::shopify::web::{PublicWeb, Web};

mod application;
mod auth;
mod error;
mod http;
mod images;
#[cfg(test)]
mod layering;
mod shopify;
mod telemetry;
#[cfg(test)]
mod tests;

/// Password hashes allowed to run at once. Each takes about 19 MiB.
const MAX_CONCURRENT_HASHES: usize = 4;

/// Uploaded photos processed at once. Each takes up to 128 MiB, and the same again to turn it.
const MAX_CONCURRENT_IMAGES: usize = 2;

#[derive(Clone)]
pub(crate) struct AppState {
    pool: Pool,
    passwords: Arc<Passwords>,
    images: Arc<Images>,
    web: Arc<dyn Web>,
    previews: Arc<Previews>,
    token_limit: Arc<RateLimit>,
}

impl AppState {
    fn new(pool: Pool, store: Box<dyn ImageStore>, web: Arc<dyn Web>) -> anyhow::Result<Self> {
        Ok(Self {
            pool,
            passwords: Arc::new(Passwords::new(MAX_CONCURRENT_HASHES)?),
            images: Arc::new(Images::new(MAX_CONCURRENT_IMAGES, store)),
            web,
            previews: Arc::default(),
            token_limit: Arc::default(),
        })
    }
}

fn addr() -> SocketAddr {
    env::var("TAZZA_BIND")
        .ok()
        .and_then(|value| value.parse().ok())
        .unwrap_or_else(|| ([0, 0, 0, 0], 8080).into())
}

/// The header in which a proxy puts the address of the client.
fn client_ip_header() -> anyhow::Result<Option<HeaderName>> {
    setting("TAZZA_CLIENT_IP_HEADER")
        .map(|name| name.parse())
        .transpose()
        .context("TAZZA_CLIENT_IP_HEADER is not a header")
}

/// The proxies that may name the address of the client, or none when all may.
fn trusted_proxies() -> anyhow::Result<Vec<IpNet>> {
    rate_limit::parse_networks(&setting("TAZZA_TRUSTED_PROXIES").unwrap_or_default())
        .context("TAZZA_TRUSTED_PROXIES must have addresses or networks, separated by commas")
}

/// An environment variable. Compose sets those without a value to an empty text, so a blank one
/// counts as not set.
fn setting(name: &str) -> Option<String> {
    env::var(name).ok().filter(|value| !value.trim().is_empty())
}

#[tokio::main]
async fn main() -> anyhow::Result<()> {
    match env::args().nth(1).as_deref() {
        // Print the OpenAPI spec; CI compares it with the committed copy.
        Some("openapi") => {
            println!("{}", http::ApiDoc::openapi().to_pretty_json()?);
            Ok(())
        }
        // Distroless has no curl or sh, so the binary checks itself.
        Some("healthcheck") => {
            let port = addr().port();
            if TcpStream::connect(("127.0.0.1", port)).await.is_err() {
                eprintln!("unhealthy: nothing is listening on port {port}");
                std::process::exit(1);
            }
            Ok(())
        }
        _ => serve().await,
    }
}

async fn serve() -> anyhow::Result<()> {
    // The export may use TLS.
    rustls::crypto::aws_lc_rs::default_provider()
        .install_default()
        .expect("Failed to install rustls crypto provider");
    let telemetry = telemetry::start()?;
    let result = run().await;
    if let Err(error) = &result {
        error!("the server cannot go on: {error:#}");
    }
    // Sending blocks, which the runtime does not allow on its own threads.
    tokio::task::spawn_blocking(|| telemetry.stop()).await?;
    result
}

async fn run() -> anyhow::Result<()> {
    let pool = data::connect(env!("CARGO_PKG_NAME"))
        .await
        .context("could not connect to the database")?;
    data::migrate(&pool)
        .await
        .context("could not apply the migrations")?;
    let folder = env::var_os("TAZZA_IMAGES_DIR").map_or_else(|| "images".into(), PathBuf::from);
    let store = LocalStore::open(folder.clone())
        .await
        .with_context(|| format!("cannot write images to {}", folder.display()))?;
    let mut state = AppState::new(pool, Box::new(store), Arc::new(PublicWeb::new()?))?;
    state.token_limit = Arc::new(RateLimit::new(client_ip_header()?, trusted_proxies()?));

    if let (Some(username), Some(password)) = (
        setting("TAZZA_ADMIN_USERNAME"),
        setting("TAZZA_ADMIN_PASSWORD"),
    ) {
        application::auth::bootstrap_admin(&state.pool, &state.passwords, &username, &password)
            .await
            .context("could not create the bootstrap admin")?;
    } else {
        info!("TAZZA_ADMIN_USERNAME and TAZZA_ADMIN_PASSWORD are not set; no bootstrap admin");
    }

    let listener = TcpListener::bind(addr()).await?;
    info!("listening for requests on {}", addr());
    let service = http::router(state).into_make_service_with_connect_info::<SocketAddr>();
    axum::serve(listener, service)
        .with_graceful_shutdown(shutdown_signal())
        .await?;
    info!("server stopped");
    Ok(())
}

/// Completes on Ctrl+C or, on Unix, SIGTERM (what `docker stop` sends).
async fn shutdown_signal() {
    let ctrl_c = async {
        if let Err(error) = tokio::signal::ctrl_c().await {
            error!("failed to listen for Ctrl+C: {error}");
            std::future::pending::<()>().await;
        }
    };

    #[cfg(unix)]
    let terminate = async {
        match tokio::signal::unix::signal(tokio::signal::unix::SignalKind::terminate()) {
            Ok(mut signal) => {
                signal.recv().await;
            }
            Err(error) => {
                error!("failed to listen for SIGTERM: {error}");
                std::future::pending::<()>().await;
            }
        }
    };
    #[cfg(not(unix))]
    let terminate = std::future::pending::<()>();

    tokio::select! {
        () = ctrl_c => {},
        () = terminate => {},
    }
    info!("shutdown requested, draining requests");
}
