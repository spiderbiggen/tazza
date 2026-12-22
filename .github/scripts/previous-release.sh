#!/usr/bin/env bash
# Prints the release that the changelog of a tag starts from, or nothing for the first release.
# Usage: previous-release.sh <tag> < published-release-tags
set -euo pipefail

current="$1"
published=$(tr -d '\r')

# The suffix setting sorts v0.2.0-rc.1 before v0.2.0; by default git puts it after.
tags=$(git -c versionsort.suffix=- tag --merged "$current" --sort=-version:refname)
while read -r tag; do
  [[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$ ]] || continue
  [[ "$tag" != "$current" ]] || continue
  # A tag whose release failed would hide the changes since the last real release.
  grep -Fxq -- "$tag" <<< "$published" || continue
  # Stable releases start at the previous stable release.
  if [[ "$current" == *-* || "$tag" != *-* ]]; then
    echo "$tag"
    break
  fi
done <<< "$tags"
