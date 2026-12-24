# syntax=docker/dockerfile:1
# Builds the API from source for a local `docker build -f Local.Dockerfile -t tazza-api .` (run in
# `api/`). The queries are checked against the committed `.sqlx/` cache, so no database is needed.
FROM --platform=$BUILDPLATFORM rust:1.100.1-bookworm AS builder

ENV CARGO_TARGET_AARCH64_UNKNOWN_LINUX_GNU_LINKER=aarch64-linux-gnu-gcc
ENV CC_aarch64_unknown_linux_gnu=aarch64-linux-gnu-gcc
ENV CXX_aarch64_unknown_linux_gnu=aarch64-linux-gnu-g++

WORKDIR /app/builder
COPY . ./

ARG TARGETPLATFORM
RUN <<-EOF
    case "$TARGETPLATFORM" in
      "linux/arm64")
        apt-get update && apt-get install -qq g++-aarch64-linux-gnu libc6-dev-arm64-cross
        echo aarch64-unknown-linux-gnu > /rust_target.txt ;;
      "linux/amd64")
        echo x86_64-unknown-linux-gnu > /rust_target.txt ;;
      *)
        exit 1 ;;
    esac
EOF

RUN rustup target add $(cat /rust_target.txt)
RUN cargo build --release --locked --target $(cat /rust_target.txt) -p tazza-api
RUN cp ./target/$(cat /rust_target.txt)/release/tazza-api /tazza-api
RUN mkdir /images

FROM gcr.io/distroless/cc-debian13:nonroot AS application

COPY --from=builder /tazza-api /
# A volume that is mounted here takes over the owner of this folder.
COPY --from=builder --chown=nonroot:nonroot /images /images

ENV TAZZA_IMAGES_DIR=/images
VOLUME /images

EXPOSE 8080
HEALTHCHECK CMD ["/tazza-api", "healthcheck"]
ENTRYPOINT ["/tazza-api"]
