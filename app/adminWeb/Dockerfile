# syntax=docker/dockerfile:1
# Serves the admin view. Build it first: ./gradlew :adminWeb:wasmJsBrowserDistribution
FROM --platform=$BUILDPLATFORM busybox:1.38.0 AS files
COPY build/dist/wasmJs/productionExecutable /page
# Compressed once here instead of for each visitor. The source map is not for the public.
RUN rm -f /page/*.map \
    && find /page -type f \( -name '*.wasm' -o -name '*.js' -o -name '*.html' -o -name '*.cvr' \) \
        -exec gzip -9 -k {} +

FROM nginxinc/nginx-unprivileged:1.30.6-alpine-slim

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=files /page /page

EXPOSE 8080
HEALTHCHECK CMD ["wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8080/"]
