# releases Specification

## Purpose

How a version of Tazza is built, published and rolled out: one tag releases the API image and the Android app together.

## Requirements

### Requirement: One release for the API and the app
Pushing a tag `vX.Y.Z` SHALL release the API and the Android app together under that version. There MUST NOT be separate tags or versions for the two.

#### Scenario: Stable tag
- **WHEN** the tag `v0.2.0` is pushed
- **THEN** the API image and the APK are both published as version 0.2.0

### Requirement: Version check
A release SHALL stop before building or publishing anything when its tag differs from the version of the API or the app in the source, or when a published release exists for that tag.

#### Scenario: Forgotten bump
- **WHEN** `v0.3.0` is pushed while the app's version is still 0.2.0
- **THEN** the release fails with a message naming the mismatch, and nothing is published

#### Scenario: Existing release
- **WHEN** the release runs for a tag that already has a published release
- **THEN** it fails and the existing release is unchanged

### Requirement: Published API image
A release SHALL publish the API image to the GitHub container registry for amd64 and arm64, tagged with the full version and with `major.minor`. `latest` SHALL point to the newest stable release.

#### Scenario: Pull on either architecture
- **WHEN** a host with an amd64 or arm64 processor pulls `ghcr.io/spiderbiggen/tazza-api:0.2.0`
- **THEN** it gets an image that runs on that processor

### Requirement: Signed Android app
A release SHALL attach an APK signed with Tazza's release key, which talks to the configured https API URL. Its version code MUST increase with every higher `X.Y.Z` version. The signing key and its passwords MUST NOT appear in the repository, the logs or the artifacts.

#### Scenario: Update an installed app
- **WHEN** the APK of 0.2.1 is installed on a phone that has 0.2.0 from an earlier release
- **THEN** it updates the app and keeps its data

#### Scenario: Missing signing key
- **WHEN** the release runs without the signing secrets
- **THEN** it fails and no release is published

### Requirement: Complete releases only
The GitHub release SHALL become visible only after the image is published and the APK is attached. It SHALL list the changes since the previous published release, or since the previous stable one for a stable version.

#### Scenario: Image push fails
- **WHEN** the image cannot be pushed
- **THEN** no GitHub release is published

#### Scenario: Stable release after a candidate
- **WHEN** `v0.2.0` is released after `v0.1.0` and `v0.2.0-rc.1`
- **THEN** its changelog covers everything since `v0.1.0`

### Requirement: Prereleases
A tag with a prerelease part, such as `v0.2.0-rc.1`, SHALL be published as a GitHub prerelease. It MUST NOT become the latest release, move the `latest` image tag or be deployed.

#### Scenario: Release candidate
- **WHEN** `v0.2.0-rc.1` is pushed
- **THEN** a prerelease with an image and an APK is published, and `latest` still points to the previous stable version

### Requirement: Deployment after a release
A stable release SHALL ask the host to redeploy once the release is published. When no deployment webhook is configured, the step SHALL be skipped without failing the release.

#### Scenario: Webhook configured
- **WHEN** a stable release is published and the webhook is set
- **THEN** the host is asked to redeploy

#### Scenario: No webhook
- **WHEN** a stable release is published and no webhook is set
- **THEN** the release succeeds without a deployment

### Requirement: Trial run
The release workflow SHALL offer a manual run that builds the image and the signed APK but publishes and deploys nothing.

#### Scenario: Manual run
- **WHEN** the workflow is started by hand
- **THEN** the image and the APK are built, and no image, release or deployment follows

### Requirement: Published admin view
A release SHALL publish the admin view as the image `tazza-admin` for amd64 and arm64, with the same tags as the API image.

#### Scenario: Stable tag
- **WHEN** the tag `v0.4.0` is pushed
- **THEN** `ghcr.io/spiderbiggen/tazza-admin:0.4.0` has the admin view of that version
