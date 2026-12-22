#!/usr/bin/env bash
# Checks that the API and the app have the same version, and that it matches the release tag.
# Usage: verify-version.sh [tag]
set -euo pipefail
cd "$(dirname "$0")/../.."

manifest=$(sed -n 's/^version = "\(.*\)"$/\1/p' api/server/Cargo.toml | head -n 1 | tr -d '\r')
lock=$(tr -d '\r' < api/Cargo.lock \
  | awk '$0 == "name = \"tazza-api\"" { getline; print; exit }' \
  | sed -n 's/^version = "\(.*\)"$/\1/p')
app=$(sed -n 's/^tazza\.version=\(.*\)$/\1/p' app/gradle.properties | tr -d '\r')

tag="${1:-}"
expected="${tag#v}"
expected="${expected:-$manifest}"
status=0
check() {
  if [[ "$2" != "$expected" ]]; then
    echo "::error::Expected version $expected${tag:+ for tag $tag}, but $1 has '$2'"
    status=1
  fi
}
check api/server/Cargo.toml "$manifest"
check api/Cargo.lock "$lock"
check app/gradle.properties "$app"
exit "$status"
