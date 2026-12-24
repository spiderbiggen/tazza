//! What the service tells about itself: a log on the console, and traces, metrics and logs over
//! OTLP when an endpoint is configured.

use std::env;

use anyhow::Context;
use opentelemetry::global;
use opentelemetry::trace::TracerProvider;
use opentelemetry_appender_tracing::layer::OpenTelemetryTracingBridge;
use opentelemetry_otlp::{LogExporter, MetricExporter, SpanExporter};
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
    fn connect() -> anyhow::Result<Self> {
        let mut resource = Resource::builder().with_attribute(opentelemetry::KeyValue::new(
            "service.version",
            env!("CARGO_PKG_VERSION"),
        ));
        if env::var_os("OTEL_SERVICE_NAME").is_none() {
            resource = resource.with_service_name(env!("CARGO_PKG_NAME"));
        }
        let resource = resource.build();
        Ok(Self {
            traces: SdkTracerProvider::builder()
                .with_batch_exporter(SpanExporter::builder().with_http().build()?)
                .with_resource(resource.clone())
                .build(),
            metrics: SdkMeterProvider::builder()
                .with_periodic_exporter(MetricExporter::builder().with_http().build()?)
                .with_resource(resource.clone())
                .build(),
            logs: SdkLoggerProvider::builder()
                .with_batch_exporter(LogExporter::builder().with_http().build()?)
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

/// Starts the log on the console, and the export when an endpoint is configured.
pub fn start() -> anyhow::Result<Telemetry> {
    let console = tracing_subscriber::fmt::layer().with_filter(EnvFilter::from_default_env());
    let is_on = env::var_os(ENDPOINT).is_some_and(|endpoint| !endpoint.is_empty());
    let providers = is_on
        .then(Providers::connect)
        .transpose()
        .with_context(|| format!("could not set up the export to {ENDPOINT}"))?;
    let traces = providers.as_ref().map(|on| trace_layer(&on.traces));
    let logs = providers
        .as_ref()
        .map(|on| OpenTelemetryTracingBridge::new(&on.logs).with_filter(exported()));
    tracing_subscriber::registry()
        .with(console)
        .with(traces)
        .with(logs)
        .init();
    if let Some(on) = &providers {
        global::set_meter_provider(on.metrics.clone());
    }
    Ok(Telemetry(providers))
}

impl Telemetry {
    /// Sends what is left. It blocks until that is done or takes too long.
    pub fn stop(self) {
        let Some(Providers {
            traces,
            metrics,
            logs,
        }) = self.0
        else {
            return;
        };
        for result in [traces.shutdown(), metrics.shutdown(), logs.shutdown()] {
            if let Err(error) = result {
                warn!("the last telemetry may be lost: {error}");
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use tracing::Level;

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
