#!/bin/bash
set -e
cd "$(dirname "$0")/.."

adb() {
    case "$*" in
        "-s test-tv shell settings get secure enabled_accessibility_services")
            printf '%s\r\n' "$EXISTING_SERVICES"
            ;;
        "-s test-tv shell settings put secure enabled_accessibility_services "*)
            printf '%s\n' "${4#settings put secure enabled_accessibility_services }"
            ;;
        "-s test-tv shell settings put secure accessibility_enabled 1")
            printf '%s\n' enabled
            ;;
        *) printf 'Unexpected adb command: %s\n' "$*" >&2; return 1 ;;
    esac
}
export -f adb

check() {
    local actual
    actual="$(EXISTING_SERVICES="$1" bash scripts/enable-mi-accessibility.sh test-tv)"
    if [[ "$actual" != "$2" ]]; then
        printf 'Expected [%s], got [%s]\n' "$2" "$actual" >&2
        exit 1
    fi
}

miService=dev.raricy.mi_tv_launcher/dev.raricy.mi_tv_launcher.MiAccessibilityService
otherServices='reader/.Reader:mapper/.Buttons$Service'
check null "'$miService'"$'\nenabled'
check '' "'$miService'"$'\nenabled'
check "$otherServices" "'$otherServices:$miService'"$'\nenabled'
check "$otherServices:$miService" enabled
check "$miService:$otherServices" enabled
