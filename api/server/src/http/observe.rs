//! Records each request, by route and never by address: those have ids and search texts.

use std::sync::LazyLock;
use std::time::Instant;

use axum::extract::{MatchedPath, Request};
use axum::http::{HeaderMap, Method};
use axum::middleware::Next;
use axum::response::Response;
use opentelemetry::metrics::Histogram;
use opentelemetry::propagation::{Extractor, TextMapPropagator};
use opentelemetry::trace::TraceContextExt;
use opentelemetry::{Context, KeyValue, global};
use opentelemetry_sdk::propagation::TraceContextPropagator;
use tracing::field::Empty;
use tracing::{Instrument, info_span};
use tracing_opentelemetry::OpenTelemetrySpanExt;

/// In seconds, as the semantic conventions of OpenTelemetry have it.
const BOUNDARIES: [f64; 14] = [
    0.005, 0.01, 0.025, 0.05, 0.075, 0.1, 0.25, 0.5, 0.75, 1.0, 2.5, 5.0, 7.5, 10.0,
];

/// Made at the first request, when the export is set up.
static DURATION: LazyLock<Histogram<f64>> = LazyLock::new(|| {
    global::meter(env!("CARGO_PKG_NAME"))
        .f64_histogram("http.server.request.duration")
        .with_description("Duration of HTTP server requests.")
        .with_unit("s")
        .with_boundaries(BOUNDARIES.to_vec())
        .build()
});

/// The method as a fixed set of names, because a client can make up others.
fn name(method: &Method) -> &'static str {
    match *method {
        Method::GET => "GET",
        Method::HEAD => "HEAD",
        Method::POST => "POST",
        Method::PUT => "PUT",
        Method::DELETE => "DELETE",
        Method::OPTIONS => "OPTIONS",
        Method::PATCH => "PATCH",
        _ => "_OTHER",
    }
}

/// The headers of a caller, of which only this one counts: the others can have any text.
struct TraceParent<'a>(&'a HeaderMap);

impl Extractor for TraceParent<'_> {
    fn get(&self, key: &str) -> Option<&str> {
        (key == "traceparent")
            .then(|| self.0.get(key)?.to_str().ok())
            .flatten()
    }

    fn keys(&self) -> Vec<&str> {
        vec!["traceparent"]
    }
}

/// The span of the caller, such as a proxy, when the request names a valid one.
fn caller(headers: &HeaderMap) -> Option<Context> {
    let context =
        TraceContextPropagator::new().extract_with_context(&Context::new(), &TraceParent(headers));
    context.span().span_context().is_valid().then_some(context)
}

/// Runs a request in a span of its own, and records how long it took.
pub async fn observe(route: MatchedPath, request: Request, next: Next) -> Response {
    let method = name(request.method());
    let route = route.as_str().to_owned();
    let span = info_span!(
        "request",
        otel.name = format!("{method} {route}"),
        otel.kind = "server",
        otel.status_code = Empty,
        http.request.method = method,
        http.route = route,
        http.response.status_code = Empty,
    );
    if let Some(caller) = caller(request.headers()) {
        // Fails when nothing is exported, and then there is no trace to continue.
        _ = span.set_parent(caller);
    }
    let start = Instant::now();
    let response = next.run(request).instrument(span.clone()).await;
    let status = response.status();
    span.record("http.response.status_code", status.as_u16());
    if status.is_server_error() {
        span.record("otel.status_code", "ERROR");
    }
    let attributes = [
        KeyValue::new("http.request.method", method),
        KeyValue::new("http.route", route),
        KeyValue::new("http.response.status_code", i64::from(status.as_u16())),
    ];
    DURATION.record(start.elapsed().as_secs_f64(), &attributes);
    response
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_made_up_method_has_no_name_of_its_own() {
        for method in ["GET", "HEAD", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"] {
            assert_eq!(name(&method.parse().unwrap()), method);
        }
        assert_eq!(name(&"BREW".parse().unwrap()), "_OTHER");
    }

    #[test]
    fn only_a_valid_traceparent_names_the_caller() {
        let valid = "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01";
        let zeros = "00-00000000000000000000000000000000-0000000000000000-01";
        for (value, is_valid) in [(valid, true), (zeros, false), ("espresso", false)] {
            let headers = HeaderMap::from_iter([
                ("traceparent".parse().unwrap(), value.parse().unwrap()),
                (
                    "tracestate".parse().unwrap(),
                    "shop=secret".parse().unwrap(),
                ),
            ]);
            let found = caller(&headers);
            assert_eq!(found.is_some(), is_valid, "{value}");
            if let Some(found) = found {
                let state = found.span().span_context().trace_state().header();
                assert_eq!(state, "");
            }
        }
        assert!(caller(&HeaderMap::new()).is_none());
    }
}
