//! What a trace tells about a request.

use super::*;
use crate::telemetry::trace_layer;
use opentelemetry::trace::Status;
use opentelemetry_sdk::trace::{InMemorySpanExporter, SdkTracerProvider, SpanData};
use tracing::instrument::WithSubscriber;
use tracing_subscriber::layer::SubscriberExt;

/// The spans of a request to `uri` with this token.
async fn spans(app: &Router, method: &str, uri: &str, token: &str) -> Vec<SpanData> {
    let exporter = InMemorySpanExporter::default();
    let provider = SdkTracerProvider::builder()
        .with_simple_exporter(exporter.clone())
        .build();
    let subscriber = tracing_subscriber::registry().with(trace_layer(&provider));
    call(app, method, uri, Some(token), None)
        .with_subscriber(subscriber)
        .await;
    exporter.get_finished_spans().unwrap()
}

fn attribute(span: &SpanData, key: &str) -> Option<String> {
    let found = span.attributes.iter().find(|a| a.key.as_str() == key);
    found.map(|attribute| attribute.value.to_string())
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_trace_has_the_route_and_the_queries_but_no_secrets(pool: Pool) {
    let app = router(state(pool));

    let spans = spans(&app, "GET", "/api/v1/origins?q=yirga", "s3cret").await;

    let request = spans
        .iter()
        .find(|span| span.name == "GET /api/v1/origins")
        .unwrap();
    assert_eq!(
        attribute(request, "http.route").as_deref(),
        Some("/api/v1/origins")
    );
    assert_eq!(
        attribute(request, "http.response.status_code").as_deref(),
        Some("200")
    );
    assert_eq!(request.status, Status::Unset);
    let query = spans
        .iter()
        .find(|span| span.name.starts_with("data."))
        .unwrap();
    assert_eq!(
        query.span_context.trace_id(),
        request.span_context.trace_id()
    );
    let text = format!("{spans:?}");
    assert!(
        !text.contains("yirga") && !text.contains("s3cret"),
        "{text}"
    );
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn a_failure_of_the_server_is_marked(pool: Pool) {
    let app = router(state(pool.clone()));
    pool.close().await;

    let spans = spans(&app, "GET", "/api/v1/origins", "").await;

    let request = spans
        .iter()
        .find(|span| span.name == "GET /api/v1/origins")
        .unwrap();
    assert!(matches!(request.status, Status::Error { .. }));
}

#[sqlx::test(migrations = "../data/migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL), see README"]
async fn the_health_check_and_unknown_routes_are_not_recorded(pool: Pool) {
    let app = router(state(pool));
    for uri in ["/api/v1/health", "/wp-login.php"] {
        assert!(spans(&app, "GET", uri, "").await.is_empty(), "{uri}");
    }
}
