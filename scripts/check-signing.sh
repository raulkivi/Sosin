#!/usr/bin/env bash
# Checks that the values needed to sign a release are present, without printing any of them.
# They come from the repository's secrets; docs/RELEASING.md says how to create them.
set -euo pipefail
missing=()
for name in SOSIN_KEYSTORE_BASE64 SOSIN_KEYSTORE_PASSWORD SOSIN_KEY_ALIAS SOSIN_KEY_PASSWORD; do
    [ -n "${!name:-}" ] || missing+=("$name")
done
if [ "${#missing[@]}" -gt 0 ]; then
    echo "A release must be signed, but these repository secrets are missing: ${missing[*]}." >&2
    echo "See docs/RELEASING.md, 'Signing key', for how to create them." >&2
    exit 1
fi
