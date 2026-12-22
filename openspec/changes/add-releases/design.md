# Design

## Context

See `proposal.md` for motivation. The approach follows the release workflows of `spiderbiggen/manhwa-service` (image, version check, Portainer) and `spiderbiggen/manhwa-reader` (signed APK, changelog). What differs here:

- Both products live in one repository, and GitHub marks only one release per repository as latest.
- The repository is public, so native arm64 runners should be available. manhwa-service is private and cross-compiles.
- The version `0.1.0` is written separately in `api/server/Cargo.toml`, `api/server/src/http.rs` and `app/androidApp/build.gradle.kts`, and `versionCode` is fixed at 1.
- The Android release build has no signing config, so its APK cannot be installed.
- `api/Local.Dockerfile` builds from source against glibc. It stays as it is, for local use.

## Goals / Non-Goals

**Goals:** a release is complete or not visible at all, and a mistake in the version is caught before anything is published.

**Non-Goals:** reproducible builds, image signing and build provenance.

## Decisions

### One tag for the API and the app

A single `vX.Y.Z` tag releases both. This gives one changelog, keeps GitHub's latest release meaningful, and reuses the existing workflows nearly as they are. The admin web also fits: its code is in `app/`, but it is meant to be served from the API's origin, so it belongs to neither prefix.

The cost is that a fix to one side also releases the other: an APK without app changes, or an API restart.

*Alternative:* `api-v*` and `app-v*` tags let each side move alone, as the two manhwa repositories do. They need two version lines, filtered changelogs and a choice of which release is latest. Splitting later is easy, while merging two version lines is not, so start with one. Reconsider when most releases change only one side.

One version does not promise compatibility. An installed app can be older than the server under either scheme, so `/v1` has to stay backwards compatible.

### Version in the source, checked against the tag

The version is bumped in a pull request, in `api/server/Cargo.toml` (with `Cargo.lock`) and as `tazza.version` in `app/gradle.properties`. The OpenAPI document takes it from the crate, so `api/openapi.json` is regenerated in the same pull request; the drift check in CI catches a forgotten one. The first job compares the tag with the manifest, the lock file and the Gradle property.

*Alternative:* injecting the tag at build time needs no bump, but binaries built from `main` would then report a wrong version.

### Version code from the version

`versionCode = major * 10000 + minor * 100 + patch`, so 0.2.0 is 200. Gradle fails when minor or patch is above 99. The prerelease part is ignored, so a release candidate and its final version share a code; Android allows installing one over the other.

*Alternative:* a hand-kept counter, as in manhwa-reader, is one more thing to forget.

### Static binaries on native runners

Each architecture builds on its own runner (`ubuntu-24.04`, `ubuntu-24.04-arm`) for its musl target. The image copies the binary into `gcr.io/distroless/static-debian13:nonroot` and keeps the health check of the local image. The publish job only copies files, so it needs no emulation for the multi-platform image.

`aws-lc-sys` compiles C code, so the runners need `musl-tools`. This is proven for amd64; the first manual run proves arm64. If that fails, fall back to `cross`, as manhwa-service does.

### Signing settings

Gradle reads the keystore path, alias and password, and the API URL, from a Gradle property, then `local.properties`, then an environment variable. `local.properties` suits local release builds, as in manhwa-reader, and the environment suits CI. An explicit `-P` wins, so a value on the command line is never silently ignored. The workflow decodes the keystore from a secret into the runner's temporary directory. Without a keystore a local release build stays unsigned, as now. The workflow requires these settings, and checks the APK with `apksigner verify` before uploading it.

The keystore is new and used only for Tazza. The API URL comes from a repository variable, not a secret, because it is public.

### Publish the release last

```
verify --> api (amd64, arm64) --+--> image --> release --> deploy
       \-> apk -----------------+
```

The image is pushed only after the APK also builds, and the release is created only after the push. In manhwa-service the changelog job waits for the build alone, so a release can appear without its image. The release starts as a draft, gets the APK, and is then published, which also works with immutable releases.

Image tags are the full version, `major.minor`, and `latest` for stable versions. There is no `0` tag while the major version is 0.

### Changelog

The same action as in both manhwa repositories, from the previous published release to this one, leaving out the `deps`, `ci` and `openspec` scopes. The first release has no predecessor and gets a fixed text instead.

### Deploy when configured

The deploy job runs for stable tags only and calls the Portainer webhook. When the secret is not set, it logs that and succeeds, so releases do not depend on hosting being ready.

### Manual run

`workflow_dispatch` builds the binaries, the image and the signed APK without pushing or releasing, so the pipeline can be tested without using up a version.

## Risks / Trade-offs

- [Losing the keystore means installed apps cannot be updated] → Keep a copy outside GitHub, and say so in the README.
- [A failure after the image push leaves an image without a release] → Rerun the failed jobs. The version check only refuses a tag whose release is published.
- [A tag can point at a commit whose CI failed] → The README says to tag a commit on `main` with green CI. The workflow does not enforce it.
- [The published URL exposes the API, and catalog reads need no login] → Accepted. The APK holds no credentials.
- [Migrations are forward-only, so an older image may not run on a newer schema] → Fix forward with a new version; take a dump before deploying a migration that changes existing data.

## Migration Plan

1. Merge the workflow and build changes.
2. Create the keystore and back it up, then set the secrets and the variable.
3. Do a manual run.
4. Bump to a release candidate, tag it, and check the prerelease, the image and the APK on a phone.
5. Bump to 0.2.0 and tag it.
6. Set the Portainer webhook when hosting is ready.

An APK installed from a local build has a different signature and must be uninstalled once.

## Open Questions

- Whether the image package on GHCR is made public or stays private. A new package may start private, in which case the host needs registry credentials. This is a package setting and does not affect the workflow.
