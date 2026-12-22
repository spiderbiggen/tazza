# syntax=docker/dockerfile:1
# Packages the static binaries that the release workflow puts in `exec/<os>/<arch>`. To build from
# source, use `Local.Dockerfile`.
FROM gcr.io/distroless/static-debian13:nonroot

ARG TARGETPLATFORM

# Artifacts lose the executable bit between jobs.
COPY --chmod=0755 "exec/$TARGETPLATFORM" /tazza-api

EXPOSE 8080
HEALTHCHECK CMD ["/tazza-api", "healthcheck"]
ENTRYPOINT ["/tazza-api"]
