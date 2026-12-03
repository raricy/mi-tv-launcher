#!/bin/bash
# usage: ./deploy.sh [IP:PORT]
set -e
cd "$(dirname "$0")"
DEV="${1:-192.168.1.14:5555}"

./build.sh

echo "== install"
adb connect "$DEV" >/dev/null 2>&1 || true
adb -s "$DEV" install -r build/home.apk

echo "== restart launcher"
adb -s "$DEV" shell am force-stop dev.raricy.mi_tv_launcher
adb -s "$DEV" shell am start -n dev.raricy.mi_tv_launcher/.HomeActivity

echo "== re-enable Mi accessibility"
adb -s "$DEV" shell settings put secure enabled_accessibility_services \
    dev.raricy.mi_tv_launcher/dev.raricy.mi_tv_launcher.MiAccessibilityService
adb -s "$DEV" shell settings put secure accessibility_enabled 1

# Accessibility-service does not rebind to the app after an update, so we need to reboot the device to make it work again.
# therefore, by default we reboot the TV. Skip: --no-reboot
if [ "$2" != "--no-reboot" ]; then
  echo "== reboot (to make Mi-service rebind; --no-reboot to skip)"
  adb -s "$DEV" reboot
fi

echo "Done."
