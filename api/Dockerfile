FROM rust:1 AS build
WORKDIR /src
COPY Cargo.toml Cargo.lock ./
COPY migrations ./migrations
COPY src ./src
RUN cargo build --release

FROM gcr.io/distroless/cc-debian12:nonroot
COPY --from=build /src/target/release/tazza-api /tazza-api
USER nonroot
EXPOSE 8080
HEALTHCHECK CMD ["/tazza-api", "healthcheck"]
ENTRYPOINT ["/tazza-api"]
