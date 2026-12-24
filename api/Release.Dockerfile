# syntax=docker/dockerfile:1
# Packages the static binaries that the release workflow puts in `exec/<os>/<arch>`. To build from
# source, use `Local.Dockerfile`.
FROM --platform=$BUILDPLATFORM busybox:1.38.0 AS folders
RUN mkdir /images

FROM gcr.io/distroless/static-debian13:nonroot

ARG TARGETPLATFORM

# Artifacts lose the executable bit between jobs.
COPY --chmod=0755 "exec/$TARGETPLATFORM" /tazza-api
# A volume that is mounted here takes over the owner of this folder.
COPY --from=folders --chown=nonroot:nonroot /images /images

ENV TAZZA_IMAGES_DIR=/images
VOLUME /images

EXPOSE 8080
HEALTHCHECK CMD ["/tazza-api", "healthcheck"]
ENTRYPOINT ["/tazza-api"]
