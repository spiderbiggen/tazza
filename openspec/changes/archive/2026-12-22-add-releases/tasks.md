# Tasks

## 1. API image

- [x] 1.1 Build the API for `x86_64-unknown-linux-musl` with `musl-tools`; verify the binary is statically linked and `openapi` runs. If it does not build, switch to `cross` and update `design.md`
- [x] 1.2 Add the release Dockerfile, which copies a prebuilt binary per platform into the static non-root distroless image, and make sure `.dockerignore` lets the binaries through; verify the container starts against a local Postgres and its health check passes
- [x] 1.3 Take the OpenAPI version from the crate and regenerate `openapi.json`; verify the drift check passes and the version follows a change in `Cargo.toml`

## 2. App version and signing

- [x] 2.1 Move the app version to `tazza.version` in `gradle.properties` and derive `versionCode` from it, failing on a malformed version or a minor or patch above 99; verify the built APK reports 200 for 0.2.0 and for 0.2.0-rc.1, and that 0.100.0 fails
- [x] 2.2 Add a release signing config read from environment variables; verify with a throwaway keystore that `apksigner verify` passes, and that a release build without the variables still works unsigned
- [x] 2.3 Document the version and signing setup in `app/AGENTS.md`; verify the documented commands run as written
- [x] 2.4 Also read the signing settings and the API URL from `local.properties`, after Gradle properties and before the environment; verify a signed build from `local.properties` alone, that `-P` overrides it, and that a keystore without a password fails

## 3. Release workflow

- [x] 3.1 Add `.github/workflows/release.yml` with the `v*.*.*` and manual triggers, minimal permissions per job, SHA-pinned actions and the version check; verify the check script locally with a matching tag, a mismatch in each version location and an existing release
- [x] 3.2 Add the API build jobs on native amd64 and arm64 runners and the signed APK job, which fails without the signing secrets or `TAZZA_API_BASE_URL`; verify with `actionlint`
- [x] 3.3 Add the image job, which pushes only for tags and after both builds; verify the tag rules give `0.2.0`, `0.2` and `latest` for a stable tag and no `latest` for a prerelease
- [x] 3.4 Add the release job: previous release lookup, changelog, first-release text, and a draft that is published once the APK is attached; verify the lookup script locally for a first release, a stable one after a candidate, and a tag without a release
- [x] 3.5 Add the deploy job for stable tags, which skips when the webhook secret is not set; verify the script with and without a value
- [x] 3.6 Document how to release in `README.md` (bump, tag a green commit on `main`, manual run, secrets and variable, keystore backup), replace the "not set up yet" note, and mention the shared version in `AGENTS.md`; verify the names match the workflow

## 4. Integration checks

- [x] 4.1 Create the release keystore, back it up outside GitHub, and set the signing secrets and `TAZZA_API_BASE_URL` (done by the owner); verify they are listed in the repository settings
- [x] 4.2 Start a manual run from `main`; verify everything builds and no image, release or deployment appears
- [x] 4.3 Release a candidate; verify the prerelease and its changelog, the image on amd64 and arm64, `latest` staying put, and that the APK installs and reaches the API
- [x] 4.4 Release the first stable version; verify `latest` moves, the APK updates the candidate in place (there is no login screen yet, so keeping the login cannot be checked), and the deploy step runs or is skipped as configured

## Workflow follow-up

- Run `openspec validate --all --strict` before committing.
- The checks in group 4 need the workflow on `main`, so archive the change in a follow-up pull request after they pass.
