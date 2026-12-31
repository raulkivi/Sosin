#!/usr/bin/env bash
# Tests for release-version.sh. Run: scripts/test-release-version.sh
set -u
cd "$(dirname "$0")"
failures=0
gradle_file=$(mktemp)
trap 'rm -f "$gradle_file"' EXIT
printf '        versionCode = 3\n        versionName = "1.2"\n' > "$gradle_file"

expect() { # description, expected exit code, expected output, tag
    local output status
    output=$(./release-version.sh "$4" "$gradle_file" 2>/dev/null); status=$?
    if [ "$status" -ne "$2" ] || [ "$output" != "$3" ]; then
        echo "FAIL: $1 (exit $status, output '$output')"; failures=$((failures + 1))
    else
        echo "ok:   $1"
    fi
}

expect "a tag that matches the app version gives the version" 0 "1.2" "v1.2"
expect "a tag for another version is refused" 1 "" "v1.3"
expect "a longer version that only starts the same is refused" 1 "" "v1.2.1"
expect "a tag without the v is refused" 1 "" "1.2"
expect "a tag with characters that do not belong in a version is refused" 1 "" 'v1.2;echo'
expect "an empty tag is refused" 1 "" ""

echo 'no version here' > "$gradle_file"
expect "a build file without a version is refused" 1 "" "v1.2"

[ "$failures" -eq 0 ] && echo "all passed" || { echo "$failures failed"; exit 1; }
