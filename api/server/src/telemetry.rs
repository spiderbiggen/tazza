//! What the service tells about itself: a log on the console, and traces, metrics and logs over
//! OTLP when an endpoint is configured.

use std::env;
use std::thread;

use anyhow::Context;
use opentelemetry::global;
use opentelemetry::trace::TracerProvider;
use opentelemetry_appender_tracing::layer::OpenTelemetryTracingBridge;
use opentelemetry_otlp::{LogExporter, MetricExporter, SpanExporter, WithExportConfig};
use opentelemetry_sdk::Resource;
use opentelemetry_sdk::logs::SdkLoggerProvider;
use opentelemetry_sdk::metrics::SdkMeterProvider;
use opentelemetry_sdk::trace::SdkTracerProvider;
use tracing::{Subscriber, warn};
use tracing_subscriber::filter::{EnvFilter, LevelFilter, Targets};
use tracing_subscriber::layer::{Layer, SubscriberExt};
use tracing_subscriber::registry::LookupSpan;
use tracing_subscriber::util::SubscriberInitExt;

/// Turns the export on. The other standard variables are read by the OpenTelemetry crates.
const ENDPOINT: &str = "OTEL_EXPORTER_OTLP_ENDPOINT";

/// Sends what is recorded, until [`Telemetry::stop`].
pub struct Telemetry(Option<Providers>);

struct Providers {
    traces: SdkTracerProvider,
    metrics: SdkMeterProvider,
    logs: SdkLoggerProvider,
}

impl Providers {
    /// Exports to the standard paths below `endpoint`, or without it to where the environment says.
    fn connect(endpoint: Option<&str>) -> anyhow::Result<Self> {
        let mut resource = Resource::builder().with_attribute(opentelemetry::KeyValue::new(
            "service.version",
            env!("CARGO_PKG_VERSION"),
        ));
        if env::var_os("OTEL_SERVICE_NAME").is_none() {
            resource = resource.with_service_name(env!("CARGO_PKG_NAME"));
        }
        let resource = resource.build();
        let mut traces = SpanExporter::builder().with_http();
        let mut metrics = MetricExporter::builder().with_http();
        let mut logs = LogExporter::builder().with_http();
        if let Some(endpoint) = endpoint {
            traces = traces.with_endpoint(format!("{endpoint}/v1/traces"));
            metrics = metrics.with_endpoint(format!("{endpoint}/v1/metrics"));
            logs = logs.with_endpoint(format!("{endpoint}/v1/logs"));
        }
        Ok(Self {
            traces: SdkTracerProvider::builder()
                .with_batch_exporter(traces.build()?)
                .with_resource(resource.clone())
                .build(),
            metrics: SdkMeterProvider::builder()
                .with_periodic_exporter(metrics.build()?)
                .with_resource(resource.clone())
                .build(),
            logs: SdkLoggerProvider::builder()
                .with_batch_exporter(logs.build()?)
                .with_resource(resource)
                .build(),
        })
    }
}

/// What is exported, whatever `RUST_LOG` says about the console. The crates that do the export are
/// left out, or each export would lead to another. A target stands for all that start with it.
fn exported() -> Targets {
    Targets::new()
        .with_default(LevelFilter::INFO)
        .with_target("opentelemetry", LevelFilter::OFF)
        .with_target("reqwest", LevelFilter::OFF)
        .with_target("hyper", LevelFilter::OFF)
        .with_target("rustls", LevelFilter::OFF)
}

/// Turns the spans of `tracing` into those of OpenTelemetry.
pub fn trace_layer<S>(provider: &SdkTracerProvider) -> impl Layer<S> + use<S>
where
    S: Subscriber + for<'span> LookupSpan<'span>,
{
    tracing_opentelemetry::layer()
        .with_tracer(provider.tracer(env!("CARGO_PKG_NAME")))
        // Which thread ran it and where it is in the code say little and cost space.
        .with_threads(false)
        .with_location(false)
        .with_filter(exported())
}

/// Writes to the console, and to the `providers` when there are any.
fn subscriber(providers: Option<&Providers>) -> impl Subscriber + Send + Sync + use<> {
    let console = tracing_subscriber::fmt::layer().with_filter(EnvFilter::from_default_env());
    let traces = providers.map(|on| trace_layer(&on.traces));
    let logs =
        providers.map(|on| OpenTelemetryTracingBridge::new(&on.logs).with_filter(exported()));
    tracing_subscriber::registry()
        .with(console)
        .with(traces)
        .with(logs)
}

/// Starts the log on the console, and the export when an endpoint is configured.
pub fn start() -> anyhow::Result<Telemetry> {
    let is_on = env::var_os(ENDPOINT).is_some_and(|endpoint| !endpoint.is_empty());
    let providers = is_on
        .then(|| Providers::connect(None))
        .transpose()
        .with_context(|| format!("could not set up the export to {ENDPOINT}"))?;
    subscriber(providers.as_ref()).init();
    if let Some(on) = &providers {
        global::set_meter_provider(on.metrics.clone());
    }
    Ok(Telemetry(providers))
}

impl Telemetry {
    /// Sends what is left. It blocks until that is done or takes too long. All at the same time,
    /// because Docker does not wait for three time limits in a row.
    pub fn stop(self) {
        let Some(Providers {
            traces,
            metrics,
            logs,
        }) = self.0
        else {
            return;
        };
        let results = thread::scope(|scope| {
            let traces = scope.spawn(|| traces.shutdown());
            let metrics = scope.spawn(|| metrics.shutdown());
            [traces.join(), metrics.join(), Ok(logs.shutdown())]
        });
        for result in results {
            match result {
                Ok(Ok(())) => {}
                Ok(Err(error)) => warn!("the last telemetry may be lost: {error}"),
                Err(_) => warn!("the last telemetry may be lost: the export panicked"),
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use axum::Router;
    use axum::body::Bytes;
    use axum::http::Uri;
    use opentelemetry::metrics::MeterProvider;
    use std::collections::BTreeMap;
    use std::sync::{Arc, Mutex};
    use tokio::sync::Barrier;
    use tracing::subscriber::with_default;
    use tracing::{Level, info, info_span};

    fn contains(body: &[u8], text: &str) -> bool {
        body.windows(text.len()).any(|part| part == text.as_bytes())
    }

    #[tokio::test(flavor = "multi_thread")]
    async fn a_collector_gets_everything_at_once_before_the_end() {
        // It answers when traces, metrics and logs are all there, so sending them in turn fails.
        let all = Arc::new(Barrier::new(3));
        let received = Arc::new(Mutex::new(BTreeMap::new()));
        let collector = {
            let received = received.clone();
            Router::new().fallback(async move |uri: Uri, body: Bytes| {
                all.wait().await;
                received.lock().unwrap().insert(uri.to_string(), body);
            })
        };
        let listener = tokio::net::TcpListener::bind("127.0.0.1:0").await.unwrap();
        let endpoint = format!("http://{}", listener.local_addr().unwrap());
        tokio::spawn(async move { axum::serve(listener, collector).await });

        let providers = Providers::connect(Some(&endpoint)).unwrap();
        with_default(subscriber(Some(&providers)), || {
            info_span!("a workflow").in_scope(|| info!("something happened"));
        });
        let counter = providers.metrics.meter("test").u64_counter("cups").build();
        counter.add(1, &[]);
        tokio::task::spawn_blocking(|| Telemetry(Some(providers)).stop())
            .await
            .unwrap();

        let received = received.lock().unwrap();
        assert!(contains(&received["/v1/traces"], "a workflow"));
        assert!(contains(&received["/v1/logs"], "something happened"));
        assert!(contains(&received["/v1/metrics"], "cups"));
        assert!(
            received
                .values()
                .all(|body| contains(body, env!("CARGO_PKG_NAME")))
        );
    }

    #[test]
    fn without_a_collector_stopping_does_nothing() {
        with_default(subscriber(None), || info!("only for the console"));
        Telemetry(None).stop();
    }

    #[test]
    fn the_export_does_not_record_itself() {
        let filter = exported();
        for target in [
            "opentelemetry",
            "opentelemetry_sdk",
            "opentelemetry-otlp",
            "hyper_util::client",
            "reqwest::blocking",
        ] {
            assert!(!filter.would_enable(target, &Level::ERROR), "{target}");
        }
        assert!(filter.would_enable("tazza_api::application", &Level::INFO));
        assert!(!filter.would_enable("tazza_api::application", &Level::DEBUG));
    }
}
