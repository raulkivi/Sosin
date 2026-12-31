#!/usr/bin/env bash
# Checks that a release tag belongs to the app version in the build file and prints that version.
# Usage: release-version.sh <tag> [build file]     e.g. release-version.sh v1.0  ->  1.0
set -euo pipefail
tag="${1:-}"
build_file="${2:-app/build.gradle.kts}"

if ! [[ "$tag" =~ ^v[0-9]+(\.[0-9]+){1,2}$ ]]; then
    echo "The tag must look like v1.0 or v1.0.1, got '$tag'." >&2
    exit 1
fi
version=$(sed -n 's/^ *versionName = "\([^"]*\)".*/\1/p' "$build_file" | head -n 1)
if [ -z "$version" ]; then
    echo "No versionName found in $build_file." >&2
    exit 1
fi
if [ "$tag" != "v$version" ]; then
    echo "Tag $tag does not match versionName $version in $build_file. Change the version first, then tag." >&2
    exit 1
fi
echo "$version"
