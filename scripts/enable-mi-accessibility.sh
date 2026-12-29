#!/bin/bash
set -e

device="${1:?Usage: bash scripts/enable-mi-accessibility.sh IP:PORT}"
miService=dev.raricy.mi_tv_launcher/dev.raricy.mi_tv_launcher.MiAccessibilityService
services="$(adb -s "$device" shell settings get secure enabled_accessibility_services)"
services="${services%$'\r'}"

case ":$services:" in
    *":$miService:"*) ;;
    *)
        case "$services" in
            ""|null) services="$miService" ;;
            *) services="$services:$miService" ;;
        esac
        # ADB sends a shell command string, so quote service names for the device shell.
        quotedServices="${services//\'/\'\\\'\'}"
        adb -s "$device" shell "settings put secure enabled_accessibility_services '$quotedServices'"
        ;;
esac
adb -s "$device" shell settings put secure accessibility_enabled 1
