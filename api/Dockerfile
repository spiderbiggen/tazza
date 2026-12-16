FROM rust:1 AS build
WORKDIR /src
# Queries are checked at compile time; the image build has no database, so it
# uses the committed cache in data/.sqlx.
ENV SQLX_OFFLINE=true
COPY Cargo.toml Cargo.lock ./
COPY server ./server
COPY data ./data
RUN cargo build --release -p tazza-api

FROM gcr.io/distroless/cc-debian12:nonroot
COPY --from=build /src/target/release/tazza-api /tazza-api
USER nonroot
EXPOSE 8080
HEALTHCHECK CMD ["/tazza-api", "healthcheck"]
ENTRYPOINT ["/tazza-api"]
