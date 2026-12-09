#!/bin/bash
set -e
cd "$(dirname "$0")/.."

assertVersionCode() {
    local actual
    actual="$(bash scripts/version-code.sh "$1")"
    if [[ "$actual" != "$2" ]]; then
        echo "$1: expected code $2, got $actual" >&2
        exit 1
    fi
}

assertVersionCode 1.3.0 1003000
assertVersionCode 1.3.1 1003001
assertVersionCode 1.3.999 1003999
assertVersionCode 1.4.0 1004000
assertVersionCode 1.999.999 1999999
assertVersionCode 2.0.0 2000000
assertVersionCode 2100.0.0 2100000000

for invalidVersion in '' 0.0.0 1.3 1.03.1 1.1000.0 1.0.1000 1.3.1-rc.1 2100.0.1; do
    if bash scripts/version-code.sh "$invalidVersion" >/dev/null 2>&1; then
        echo "Unexpectedly accepted version '$invalidVersion'" >&2
        exit 1
    fi
done

echo "APK version code tests passed"
