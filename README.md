# mi-tv-launcher

Native Java launcher for Android TV (API 28), without Gradle and external dependencies.
Drawing entirely on Canvas, «liquid glass» — custom box-blur wallpapers.

## Structure

| File | Purpose |
|------|---------|
| `AndroidManifest.xml` | HOME activity, MiKeyActivity (fallback for Mi button intent) |
| `java/.../HomeActivity.java` | screen switching, KEYCODE_YELLOW → YouTube, HOME intent |
| `java/.../HomeView.java` | wallpapers, clock, dock, focus, app launching |
| `java/.../AllAppsView.java` | grid of all apps, pages |
| `java/.../SettingsView.java` | accent, background, favorites, Mi button |
| `java/.../FavoritesView.java` | selection of favorites (up to 8, with checkboxes) |
| `java/.../AppRepo.java` | list of LEANBACK/LAUNCHER applications, app start |
| `java/.../Prefs.java` | SharedPreferences: accent, bg, favorites, mi |
| `java/.../Ui.java` | sizes, fonts, blur, icons, glass, glyphs |
| `res/values/*` | theme and application name |
| `build.sh` | aapt2 → javac → d8 → zipalign → apksigner |

## Development

Install SDK and JDK 21:

```bash
cd app
./setup_sdk.sh          # downloads platform-28 and build-tools 36 in ~/.android-sdk
```

For hot reload:

```bash
# Rebuild + reinstall + restart (and re-enable accessibility for Mi)
./deploy.sh 192.168.1.14:5555
```

`deploy.sh` runs: `build.sh` → `adb install -r` → `am force-stop` → `am start` →
`settings put secure enabled_accessibility_services ...` → **reboot**
(without reboot, accessibility service will not rebind and Mi button will not work). Skip reboot with
`./deploy.sh 192.168.1.14:5555 --no-reboot`.

Useful commands:

```bash
adb -s 192.168.1.14:5555 logcat -s TVHome        # debug
adb -s 192.168.1.14:5555 shell pm clear dev.raricy.tvhome   # clear prefs
```

## Build

Required: JDK 21, Android SDK platform 28 (`android.jar`) and build-tools with `aapt2`, `d8`, `apksigner`, `zipalign`.

```bash
cd app
BT=/path/to/build-tools/36.0.0 \
AJ=/path/to/platforms/android-28/android.jar \
JAVA_HOME=/path/to/jdk-21 ./build.sh
# result: app/build/home.apk
```

`build-tools 34` contains d8 8.2.2 with a bug (NPE on some classes) — used 36.
If d8 crashes on `EnclosingMethod`, check if the anonymous classes are not created in field initializers.

## Install

```bash
adb install -r build/home.apk
adb shell pm disable-user --user 0 com.google.android.tvlauncher
adb shell pm disable-user --user 0 com.google.android.katniss
adb shell cmd package set-home-activity dev.raricy.mi_tv_launcher/.HomeActivity
```

## Mi button limitations

Real Mi button is received as `KEYCODE_BUTTON_4` (191) and consumed by the system policy
(`WindowManager: interceptKeyTq keycode=191`), after which the system tries to launch `com.mitv.tvhome.atv`. The app does not receive this keycode; package replacement is impossible (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`, signatures do not match). Without root/firmware, the button cannot be reassigned. `MiKeyActivity` remains a fallback for the intent `com.mitv.tvhome.action.HotKeyDealIntent`.
