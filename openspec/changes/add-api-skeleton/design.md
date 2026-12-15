## Decisions

- The `healthcheck` subcommand only checks that the port accepts connections for now; it will call `/v1/health` once an HTTP client is justified.
- The spec is dumped by the binary itself (`tazza-api openapi`), so CI needs no extra tooling.
- The app skeleton was not built in the authoring environment (no Android SDK access); the first CI job for it is a follow-up change.
