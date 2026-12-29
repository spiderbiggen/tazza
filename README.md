# Tazza

Personal coffee recipe app: pick a bean, a grinder and a brew method, and get a recipe plus a starting grind setting that improves from your own brew log.

## Status

Early scaffolding: the API serves `/api/v1/health`, password login with per-device bearer tokens, roasters and beans with their photos, brew methods, grinder and brewer models, your own grinders and brewers, your bags of beans, recipes, brew methods and the brew log. The app starts on what to brew now: a recipe for the bag and method you choose, with a grind setting for your grinder and a timer that guides you through the steps. It and the admin view show the shared catalog of beans, roasters, grinders and brewers, with a search and filters, show the details of a bean with your brews of it, and suggest the next grind setting from how the last one tasted. After a login you can add beans, roasters, grinders and brewers to the catalog, correct or delete what you added while nobody else uses it, add your own grinders and brewers, log your brews, and keep track of your bags: how fresh they are, how much is left and which ones you finished. Brews cannot be corrected from them yet, see [Adding and correcting data by hand](#adding-and-correcting-data-by-hand). Specs in `openspec/specs` describe the intended behaviour, and `openspec/changes` holds work in progress.

## Prerequisites

Rust (the toolchain pinned in `api/rust-toolchain.toml`; rustup installs it), JDK 21 and the Android SDK for the app, Node 26 (LTS) for the OpenSpec CLI (`npm i -g @fission-ai/openspec`), Docker for the API image.

## Layout

| Path | What |
| --- | --- |
| `api/` | Rust workspace: `server` (axum REST API) and `data` (migrations and compile-time checked SQL on Postgres). `openapi.json` is generated from the code and checked in CI. |
| `app/` | Kotlin/Compose Multiplatform: `domain`, `data` (API client, storage), `design`, `presentation` (screens, view models, navigation), `androidApp`, `adminWeb` (Kotlin/Wasm admin view). |
| `design/` | Design tokens, principles and clickable mockups (`mockups.html`). |
| `openspec/` | Specs (`specs/`) and change proposals (`changes/`), managed with [OpenSpec](https://github.com/Fission-AI/OpenSpec). |

## Workflow

Behaviour is described in `openspec/specs`. To change it, propose a change under `openspec/changes/<name>/` (proposal, spec deltas, tasks), implement it, then archive it. Use `openspec list` and `openspec validate --all --strict`.

## API

Run from `api/`:

```sh
cargo run                                 # applies the migrations, then serves on :8080 (TAZZA_BIND to change)
cargo run -q -- openapi > openapi.json    # regenerate the committed spec
cargo fmt --all
cargo clippy --locked --all-targets --workspace -- -D warnings
cargo test --locked --workspace --all-targets --no-fail-fast
```

The server is in two layers that depend inward only: `server/src/http` is the transport (routes, handlers, extractors, request and response types, errors in `error.rs`), and `server/src/application` holds the workflows with their own error types, which never see axum or `StatusCode`. `server/src/auth` has the password and token helpers. A test (`layering.rs`) fails if `application` or `auth` mention the http layer. The `data` crate owns all SQL, see below.

sqlx checks queries at compile time. Set `DATABASE_URL` (for example in `api/.env`) to a database that has the migrations applied, or rely on the offline cache in `api/data/.sqlx`, which is what you get when `DATABASE_URL` is not set. After changing a query or migration, refresh the cache with [sqlx-cli](https://crates.io/crates/sqlx-cli) and commit the `.sqlx/` changes:

```sh
cargo install sqlx-cli --no-default-features --features rustls,postgres
cd data && cargo sqlx prepare       # against a database with the migrations applied
```

### Database tests

Tests that need Postgres are ignored by default. To run them, point `DATABASE_URL` at a disposable server whose user may create databases (each test gets its own), and keep `SQLX_OFFLINE=true` so queries are still checked against the offline cache. CI runs them this way.

```sh
docker run --rm -d --name tazza-test-db -e POSTGRES_PASSWORD=postgres -p 127.0.0.1:55432:5432 postgres:19
export DATABASE_URL=postgres://postgres:postgres@127.0.0.1:55432/postgres SQLX_OFFLINE=true
cargo test --locked --workspace --all-targets --no-fail-fast -- --include-ignored
```

### Configuration

The API reads its configuration from environment variables; a `.env` file works locally.

| Key                    | Default                        | Description                                                              |
|------------------------|--------------------------------|--------------------------------------------------------------------------|
| PGHOST                 | `<unix socket>` or `localhost` | Hostname of the database                                                 |
| PGPORT                 | 5432                           | Port of the database                                                     |
| PGUSER                 | `<platform username>`          | Database username                                                        |
| PGPASSWORD             |                                | Password of the database user                                            |
| PGDATABASE             |                                | Name of the database                                                     |
| PGSSLMODE              | `prefer`                       | TLS mode for the database connection (rustls)                            |
| TAZZA_BIND             | `0.0.0.0:8080`                 | Address to listen on                                                     |
| TAZZA_ADMIN_USERNAME   |                                | Username of the first admin, created while there are no users            |
| TAZZA_ADMIN_PASSWORD   |                                | Password of the first admin                                              |
| TAZZA_IMAGES_DIR       | `images`, in a container `/images` | Folder for the photos, made when it is not there                    |
| TAZZA_CLIENT_IP_HEADER |                                | Header in which your proxy puts the address of the client, `CF-Connecting-IP` for Cloudflare. Logins are limited per address. Leave it out when clients connect directly, or they can make one up |
| TAZZA_TRUSTED_PROXIES  |                                | Addresses or networks, separated by commas, of the only proxies whose header counts, as the last address in `X-Forwarded-For` or that of the connection. Set it when clients can also reach your proxy in another way |
| RUST_LOG               | `error`                        | Tracing filter for the log on the console                                |
| OTEL_EXPORTER_OTLP_ENDPOINT |                           | Where to send traces, metrics and logs, for example `http://collector:4318`. Nothing is sent without it |

The API speaks OTLP over HTTP with protobuf, not gRPC, so use the HTTP port of the collector (usually 4318, not 4317). The other [standard variables](https://opentelemetry.io/docs/languages/sdk-configuration/) of OpenTelemetry work too. A collector with a login, and a name for the environment:

```sh
OTEL_EXPORTER_OTLP_ENDPOINT=https://collector.example.com
OTEL_EXPORTER_OTLP_HEADERS=Authorization=Bearer%20<token>
OTEL_RESOURCE_ATTRIBUTES=deployment.environment.name=production
```

- Both lists are `name=value`, with commas between the items. In a value, write a space as `%20` and a comma as `%2C`. For a login with a name and password, use `Authorization=Basic%20<base64 of name:password>`.
- `OTEL_SERVICE_NAME` replaces the name `tazza-api`.
- A request with a `traceparent` header, for example from a proxy that records traces too, continues that trace. The caller then also decides whether it is recorded. Set `OTEL_TRACES_SAMPLER=always_on` to record every request anyway.

### Adding and correcting data by hand

The app can add beans, roasters, grinder and brewer models, your own grinders and brewers, bags and brews, and correct all of them except brews. Use the API to correct those, and for what the forms leave out: the settings you normally use, recipes and your own brew methods, the burr tag of a grinder model, and the price, dates of purchase and opening and notes of a bag. You make the id of every row yourself, a UUIDv7. Sending the same id again replaces the whole row, and a field you leave out is cleared. The commands are for a POSIX shell (Git Bash on Windows) with curl and Python 3.14 or newer.

Log in once per shell. This asks for your username and password and keeps the token for the other commands:

```sh
API=http://localhost:8080
new_id() { python -c 'import uuid; print(uuid.uuid7(), end="")'; }
send() { curl -sS --fail-with-body -X PUT "$API/api/v1/$1" -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d @-; echo; }

read -rp 'Username: ' NAME; read -rsp 'Password: ' PASSWORD; echo
TOKEN=$(NAME=$NAME PASSWORD=$PASSWORD python -c 'import json, os; print(json.dumps({"username": os.environ["NAME"], "password": os.environ["PASSWORD"], "device_name": "curl"}))' |
  curl -sS --fail-with-body "$API/api/v1/auth/tokens" -H 'Content-Type: application/json' -d @- |
  python -c 'import json, sys; print(json.load(sys.stdin)["token"], end="")')
```

Add a bean. Roast levels are `light`, `medium_light`, `medium`, `medium_dark` and `dark`, and `GET /api/v1/flavor-tags` lists the tags. A `roaster_id` is optional; roasters are at `roasters/<id>`, with a `name`, `country` and `website`:

```sh
BEAN=$(new_id)
send "beans/$BEAN" <<EOF
{"name": "Yirgacheffe", "origin_country": "Ethiopia", "process": "Washed", "roast_level": "light", "flavor_notes": ["bergamot"], "flavor_tags": ["floral"]}
EOF
```

Add your grinder. This is the Sage (or Breville) Smart Grinder Pro; `GET /api/v1/grinders` lists the models:

```sh
GRINDER=$(new_id)
send "me/grinders/$GRINDER" <<EOF
{"grinder_id": "019b4300-0000-7000-8000-000000000101", "notes": "upper burr at 6"}
EOF
```

Is your grinder not in the list? Add its model first, and use that id as the `grinder_id`. The `setting_type` is `single`, `clicks` or `coarse_fine`; the last one also needs a `fine` dial. A brewer model goes to `brewers/<id>` with a `brand`, `name`, `category` and `temp_control`:

```sh
send "grinders/$(new_id)" <<EOF
{"brand": "Fellow", "name": "Ode Gen 2", "setting_type": "single", "finer_is": "lower", "main": {"min": 1, "max": 11, "step": 0.33}}
EOF
```

After moving the burrs, turn on "I moved the burrs" in the app, or send the grinder again with the time you did it. Settings from before that time do not compare with later ones:

```sh
send "me/grinders/$GRINDER" <<EOF
{"grinder_id": "019b4300-0000-7000-8000-000000000101", "notes": "upper burr at 5", "calibrated_at": "$(date -u +%Y-%m-%dT%H:%M:%SZ)"}
EOF
```

Say which setting you normally use for a method, and how far a bean is from it. This replaces all such references of the grinder:

```sh
send "me/grinders/$GRINDER/references" <<EOF
[{"method_id": "019b4300-0000-7000-8000-000000000001", "grind": {"main": 14}, "set_at": "$(date -u +%Y-%m-%dT%H:%M:%SZ)",
  "bean_offsets": [{"bean_id": "$BEAN", "amount": -1}]}]
EOF
```

Add your brewer. This is the Sage (or Breville) Bambino Plus; `GET /api/v1/brewers` lists the models:

```sh
BREWER=$(new_id)
send "me/brewers/$BREWER" <<EOF
{"brewer_id": "019b4300-0000-7000-8000-000000000201", "nickname": "Kitchen"}
EOF
```

Add the bag you bought. Only `bean_id` is required, and `finished_on` marks it as empty:

```sh
BAG=$(new_id)
send "bags/$BAG" <<EOF
{"bean_id": "$BEAN", "roasted_on": "2026-12-03", "purchased_on": "2026-12-05", "weight_g": 250,
 "price_cents": 1450, "opened_on": "2026-12-10"}
EOF
```

Add a recipe. `GET /api/v1/recipes` lists the built-in and shared ones. Only the name, method, dose and target weight are required; the target is the drink out for espresso and the water in for other methods. `bean_id` and `brewer_id` (a model from `GET /api/v1/brewers`) limit it to one bean or brewer, and `is_public` shares it with everyone:

```sh
RECIPE=$(new_id)
send "me/recipes/$RECIPE" <<EOF
{"name": "Morning shot", "method_id": "019b4300-0000-7000-8000-000000000001", "dose_g": 18, "target_g": 38, "time_s": 30,
 "bean_id": "$BEAN", "rest": {"from_day": 7, "to_day": 28}, "steps": [{"type": "pre_infuse", "at_s": 0}, {"type": "extract", "at_s": 8}],
 "grind_ranges": [{"grinder_id": "019b4300-0000-7000-8000-000000000101", "min": 12, "max": 16}]}
EOF
```

Add a brew method of your own. Its `category` is `espresso`, `filter`, `immersion` or `other`:

```sh
send "me/methods/$(new_id)" <<EOF
{"name": "Moka pot", "category": "other"}
EOF
```

Log an espresso; `GET /api/v1/methods` lists the other methods. The fields from `user_brewer_id` on are optional, and `rating` is `sour`, `balanced` or `bitter`:

```sh
send "brews/$(new_id)" <<EOF
{"brewed_at": "$(date -u +%Y-%m-%dT%H:%M:%SZ)", "bean_id": "$BEAN", "user_grinder_id": "$GRINDER",
 "method_id": "019b4300-0000-7000-8000-000000000001", "grind": {"main": 14}, "dose_g": 18,
 "user_brewer_id": "$BREWER", "recipe_id": "$RECIPE", "yield_g": 36, "time_s": 28, "rating": "balanced", "score": 4}
EOF
```

Beans, roasters and models are shared. You can change or delete the ones you added until someone else uses them, and an admin can change all of them. Something that is still used, also by your own bags or brews, cannot be deleted. Search with `GET /api/v1/beans?q=`:

```sh
curl -sS --fail-with-body -X DELETE "$API/api/v1/beans/<id>" -H "Authorization: Bearer $TOKEN"
```

Read your grinders and brews back. In a new shell, this and `GET /api/v1/beans` are also where you find the ids for `BEAN` and `GRINDER`:

```sh
curl -sS "$API/api/v1/me/grinders" -H "Authorization: Bearer $TOKEN"
curl -sS "$API/api/v1/brews?bean_id=$BEAN" -H "Authorization: Bearer $TOKEN"
```

## App

```
cd app
./gradlew :androidApp:assembleDebug
./gradlew :adminWeb:wasmJsBrowserDevelopmentRun
./gradlew spotlessApply   # format Kotlin (CI runs spotlessCheck)
./gradlew testAndroidHostTest
```

The app talks to the API through a generated client. The base URL is set per entry point:

- **Android debug** uses `http://10.0.2.2:8080` (the emulator's alias for the host). On Android 17 and up, an app needs a permission to reach local addresses. Debug builds declare it but do not ask for it, so allow it once after installing: `adb shell pm grant com.spiderbiggen.tazza.debug android.permission.ACCESS_LOCAL_NETWORK`. They are called "Tazza debug" and have an application id of their own, so a device can have a debug and a release build at the same time.
- **Android release** needs your own URL, which is not committed: `./gradlew :androidApp:assembleRelease -Ptazza.apiBaseUrl=https://api.example.com`, or set `tazza.apiBaseUrl` in `app/local.properties` or `TAZZA_API_BASE_URL` in the environment. Release tasks (`assembleRelease`, `bundleRelease`, `build`, ...) fail at configuration time without one or if it is not https; debug builds, lint and tests do not need it. The app checks again at start-up.
- **Wasm admin view** is a tool for admins to manage the shared catalog. It uses the origin it is served from. On localhost it uses `http://localhost:8080`, and `?api=http://host:port` points it elsewhere (ignored on any other host, so a crafted link cannot capture a password). The API has no CORS configuration and the login is a cookie, so in a browser on another origin, such as the development server, the admin view cannot log in. So serve both on one host, see "Container". Its image is made with `./gradlew :adminWeb:wasmJsBrowserDistribution` and `docker build adminWeb`, from `app/`.

After login the token is kept in an encrypted store on Android (Tink, key in the Android Keystore). The admin view gets a cookie instead, which scripts on the page cannot read. It stays logged in until 30 days after the last visit. Browsers only keep that cookie over HTTPS, or on localhost.

Versions live in `app/gradle/libs.versions.toml`.

## Container

```sh
cd api
docker build -f Local.Dockerfile -t tazza-api .
```

Distroless image that runs as a non-root user. It applies the migrations at startup and has a `healthcheck` subcommand instead of curl. The photos are in `/images`: mount a named volume there (`-v tazza-images:/images`), or they are lost when the container is replaced. Releases publish a prebuilt static image, `ghcr.io/spiderbiggen/tazza-api`, for amd64 and arm64.

What the server that runs it has to do:

- Put a proxy with TLS in front of it, and set `TAZZA_CLIENT_IP_HEADER` to the header in which that names the client.
- Send paths below `/api/` to the API, and the rest of the host to the admin view. That is an image of its own, `ghcr.io/spiderbiggen/tazza-admin`, which listens on port 8080 too. With a read-only filesystem it needs a writable `/tmp`.
- Back up the database and the folder with the photos, the database first. A photo is stored before the row that names it, so a copy in that order is complete.

The container also works with a read-only filesystem.

Importing from a Shopify shop makes the server request that shop and its photos, over HTTPS (port 443) and only at public addresses. Nothing else needs outgoing access except the database.

## Releases

The API and the app are released together, under one version. Pushing a `vX.Y.Z` tag runs `.github/workflows/release.yml`, which publishes the images of the API and the admin view, creates a GitHub release with a changelog and the signed APK, and asks Portainer to redeploy.

1. In a pull request, set the new version in `api/server/Cargo.toml` and as `tazza.version` in `app/gradle.properties`. Then update the lock file and the OpenAPI document, from `api/`: `cargo run -q -- openapi > openapi.json`. Minor and patch go up to 99, because the Android version code is made from them.
2. Merge it, and wait until CI is green on `main`. The release workflow does not run the tests.
3. Tag that commit and push the tag: `git tag v0.2.0 && git push origin v0.2.0`.

Never create the GitHub release by hand. If a job fails, rerun the failed jobs; once the release is published, the tag cannot be released again.

A version such as `0.2.0-rc.1`, in the source as well as in the tag, becomes a prerelease: it does not move `latest` and is not deployed. To test the workflow itself, start it by hand from the Actions tab; it then builds everything and publishes nothing.

The workflow needs these repository settings:

| Setting | Kind | Description |
| --- | --- | --- |
| `SIGNING_KEY` | secret | The release keystore, base64 encoded |
| `SIGNING_ALIAS` | secret | Alias of the key |
| `SIGNING_PASSWORD` | secret | Password of both the keystore and the key |
| `TAZZA_API_BASE_URL` | variable | The https URL of the API. It can be read from the published APK |
| `PORTAINER_WEBHOOK_URL` | secret | Optional. Without it, nothing is deployed |

Create the keystore once, outside the repository, and keep a copy of it and its password somewhere other than GitHub: without them, installed apps can no longer be updated.

```sh
keytool -genkeypair -keystore tazza-release.jks -alias tazza -keyalg RSA -keysize 4096 -validity 10000
base64 -w 0 tazza-release.jks    # the value of SIGNING_KEY
```

To sign local release builds as well, add the settings to `app/local.properties`, which is not committed. Use forward slashes in the path:

```properties
tazza.apiBaseUrl=https://api.example.com
tazza.signing.keystore=C:/keys/tazza-release.jks
tazza.signing.alias=tazza
tazza.signing.password=...
```

`./gradlew :androidApp:assembleRelease` then makes a signed APK; without a keystore it stays unsigned. A Gradle property (`-P` or `~/.gradle/gradle.properties`) with the same name takes precedence, and the environment variables that the workflow sets (`SIGNING_KEYSTORE`, `SIGNING_ALIAS`, `SIGNING_PASSWORD`) come last.
