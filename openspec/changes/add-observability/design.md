# Design

## Decisions

### Standard settings

`OTEL_EXPORTER_OTLP_ENDPOINT` turns it on. The other standard variables, such as those for headers, sampling and the service name, are read by the OpenTelemetry crates. A default endpoint would send data somewhere nobody chose, so the one of the standard (localhost) is not used.

### The spans that are there

The code already has `tracing` spans around workflows and queries. They become OpenTelemetry spans, so handlers do not know of it. What goes to the log on the console still follows `RUST_LOG`; what is exported does not, or traces would be empty at its default.

### Routes, not addresses

Spans and metrics have the route (`/v1/beans/{id}`) and never the address, the headers or the body. Those have ids and search texts, and an address gives a metric endless variants. Requests that match no route are not recorded, because a public server gets many of them from scanners. The health check is left out too, since it says nothing and runs all the time.

A `traceparent` of the caller is ignored: anyone can send one, and could so decide what is sampled.

### Over HTTP

The binary has an HTTP client with TLS already, and gRPC would add a second one. The exporters leave out their own requests, which would otherwise make new telemetry forever.
