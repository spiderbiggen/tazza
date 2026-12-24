# Design

## Decisions

### The trace of the caller counts after all

`add-observability` ignored `traceparent`, because anyone can send one and so decide what is sampled. Without it, the trace of a proxy ends where the API begins. A caller can only do this to the traces of their own requests: the metrics and logs stay complete.

Who does not want it sets `OTEL_TRACES_SAMPLER` to `always_on` or `traceidratio`, which do not look at the caller. The default does.

Only `traceparent` is read, which has nothing but ids and a flag. `tracestate` and `baggage` can have any text.

### No settings of our own

The login goes in `OTEL_EXPORTER_OTLP_HEADERS` and the environment in `OTEL_RESOURCE_ATTRIBUTES`. The OpenTelemetry crates read both, so an example in `README.md` is enough.
