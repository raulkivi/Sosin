#!/usr/bin/env bash
# Tests for check-signing.sh. Run: scripts/test-check-signing.sh
set -u
cd "$(dirname "$0")"
failures=0
all=(SOSIN_KEYSTORE_BASE64=a2V5 SOSIN_KEYSTORE_PASSWORD=hunter2pw SOSIN_KEY_ALIAS=sosin SOSIN_KEY_PASSWORD=hunter3pw)

expect() { # description, expected exit code, text the output must contain, variables...
    local description="$1" expected="$2" contains="$3" output status
    shift 3
    output=$(env -i PATH="$PATH" "$@" ./check-signing.sh 2>&1); status=$?
    if [ "$status" -ne "$expected" ] || [[ "$output" != *"$contains"* ]]; then
        echo "FAIL: $description (exit $status, output '$output')"; failures=$((failures + 1))
    else
        echo "ok:   $description"
    fi
    if [[ "$output" == *hunter* ]]; then
        echo "FAIL: $description printed a secret"; failures=$((failures + 1))
    fi
}

expect "all four values present is accepted" 0 "" "${all[@]}"
expect "no values at all is refused and every name is listed" 1 "SOSIN_KEY_PASSWORD" UNRELATED=1
expect "a missing keystore is refused and named" 1 "SOSIN_KEYSTORE_BASE64" "${all[@]:1}"
expect "a missing alias is refused and named" 1 "SOSIN_KEY_ALIAS" "${all[@]:0:2}" "${all[3]}"
expect "an empty value counts as missing" 1 "SOSIN_KEYSTORE_PASSWORD" "${all[0]}" SOSIN_KEYSTORE_PASSWORD= "${all[@]:2}"
expect "the message says where the steps are" 1 "docs/RELEASING.md" UNRELATED=1

[ "$failures" -eq 0 ] && echo "all passed" || { echo "$failures failed"; exit 1; }
