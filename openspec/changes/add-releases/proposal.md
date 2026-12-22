# Proposal

## Why

Tazza can only be run from a source checkout: there is no prebuilt API image to host and no installable release build of the app. A repeatable release is needed before the API moves to the home server and the app goes on a real phone.

## What Changes

- Add a release workflow, started by pushing a `vX.Y.Z` tag, that publishes the API image to `ghcr.io/spiderbiggen/tazza-api` and creates a GitHub release with a changelog and a signed APK.
- Release the API and the app together, under one version and one tag.
- Refuse a tag that does not match the versions in the source, or that already has a published release.
- Treat tags such as `v0.2.0-rc.1` as prereleases, which never become `latest` and are never deployed.
- Ask Portainer to redeploy after a stable release, once a webhook is configured.
- Allow a manual run that builds everything and publishes nothing.
- Sign the Android release build, and derive its version code from the version.
- Stop hard-coding the API version in the OpenAPI document.

The API URL is baked into the published APK, so it becomes public. That is accepted.

### Out of scope

- Serving the admin web from the API, or releasing it in any other way.
- Traefik, the Cloudflare Tunnel, the read-only filesystem and the rest of the hosting setup.
- Play Store publishing and app bundles.
- Update checks or a changelog inside the app.
- Automatic version bumps and a committed `CHANGELOG.md`.

## Capabilities

### New Capabilities

- `releases`: how a version of Tazza is built, published and rolled out.

### Modified Capabilities

- `app-api-client`: the release API URL can also come from `local.properties`.
- `ops`: the Deployment requirement no longer lacks a prebuilt release image.

## Impact

- CI: a new `.github/workflows/release.yml`.
- API: a new release Dockerfile, `server/src/http.rs` and `openapi.json` (version only).
- App: `androidApp/build.gradle.kts` (version, version code, signing) and `gradle.properties`.
- Repository settings, made by hand: signing secrets, the `TAZZA_API_BASE_URL` variable and an optional Portainer webhook secret.
- Docs: `README.md`, `AGENTS.md` and `app/AGENTS.md`.
- No endpoint or database changes.
