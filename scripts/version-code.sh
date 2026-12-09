#!/bin/bash

versionPattern='^(0|[1-9][0-9]{0,3})\.(0|[1-9][0-9]{0,2})\.(0|[1-9][0-9]{0,2})$'
if [[ ! "${1:-}" =~ $versionPattern ]]; then
    echo "Expected a stable version MAJOR.MINOR.PATCH with minor and patch below 1000." >&2
    exit 1
fi

versionCode=$((BASH_REMATCH[1] * 1000000 + BASH_REMATCH[2] * 1000 + BASH_REMATCH[3]))
if (( versionCode < 1 || versionCode > 2100000000 )); then
    echo "APK version code must be between 1 and 2100000000." >&2
    exit 1
fi

printf '%s\n' "$versionCode"
