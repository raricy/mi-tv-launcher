# mi-tv-launcher

Native Java launcher for Android TV (API 28) with an Apple TV inspired home screen.
No Gradle, no third-party dependencies: everything is drawn on a single Canvas and the
“liquid glass” panels use a custom box blur of the wallpaper.

| | |
|:---:|:---:|
| ![home](./pics/home.png) | ![all apps](./pics/apps.png) | ![settings](./pics/settings.png) |

## Structure

| File | Purpose |
|------|---------|
| `AndroidManifest.xml` | Home activity, accessibility service and Mi intent fallback |
| `HomeActivity.java` | Screen switching, Mi button handling, TV settings shortcut |
| `HomeView.java` | Wallpaper, clock, glass dock, focus and slideshow |
| `AllAppsView.java` | Paginated grid of installed applications |
| `SettingsView.java` | Accent color, background, favorites, Mi button, TV settings |
| `FavoritesView.java` | Dock selection (up to 8 applications) |
| `AppPickerView.java` | Mi button target picker |
| `PhotoPickerView.java` | Wallpaper picker and slideshow switch |
| `AppRepository.java` | Installed applications snapshot and launch helpers |
| `LauncherPreferences.java` | SharedPreferences: accent, wallpaper, favorites, Mi target |
| `UiKit.java` | Dimensions, typefaces, blur, icons, glass panels, glyphs |
| `MiAccessibilityService.java` | Captures the physical Mi button through the accessibility key filter |
| `MiKeyActivity.java` | Fallback for firmware that sends the Mi button as an intent |
| `build.sh` | aapt2 → javac → d8 → zipalign → apksigner |
| `deploy.sh` | Build, install, restart and re-enable the Mi accessibility service |

## Development

Install the SDK and JDK 21 once:

```bash
./setup_sdk.sh
```

Build, install and restart the launcher on the TV:

```bash
./deploy.sh 192.168.1.14:5555
```

`deploy.sh` runs `build.sh`, installs the APK, restarts the launcher, re-enables the
accessibility service and reboots the TV. The reboot is required because Android does not
rebind an accessibility service after the APK is replaced. Skip it with
`./deploy.sh 192.168.1.14:5555 --no-reboot`, but the Mi button will not work until the
next reboot.

Useful commands:

```bash
adb -s 192.168.1.14:5555 logcat                       # debug output
adb -s 192.168.1.14:5555 shell pm clear dev.raricy.mi_tv_launcher
```

## Build

Required: JDK 21, Android SDK platform 28 (`android.jar`) and build-tools 36
(`aapt2`, `d8`, `zipalign`, `apksigner`).

```bash
BT=/path/to/build-tools/36.0.0 \
AJ=/path/to/platforms/android-28/android.jar \
JAVA_HOME=/path/to/jdk-21 ./build.sh
# result: build/home.apk
```

The sources are compiled with `-source 8 -target 8` because d8 does not accept newer
class-file versions. Build-tools 34 ships d8 8.2.2, which crashes on some anonymous
classes; build-tools 36 is used instead.

## Install

Download `home.apk` from the Assets section of the
[latest GitHub release](https://github.com/raricy/mi-tv-launcher/releases/latest)

```bash
adb install -r home.apk
adb shell pm disable-user --user 0 com.google.android.tvlauncher
adb shell pm disable-user --user 0 com.google.android.katniss
adb shell cmd package set-home-activity dev.raricy.mi_tv_launcher/.HomeActivity
```

## Releases

Use Conventional Commits on `main`. Release Please opens a PR that bumps
`VERSION` and updates the changelog. When that PR is merged, GitHub Actions
builds the tagged source and attaches `home.apk` to the GitHub release. Enable
**Allow GitHub Actions to create and approve pull requests** in the repository's
Actions settings so the workflow can open the release PR. If the APK job fails
after the release is created, rerun the failed job.

The APK takes its display version from `VERSION`. Stable versions use
`major * 1000000 + minor * 1000 + patch` for Android's update code, with minor
and patch each below 1000. Published APKs use the repository's existing debug
keystore to support in-place upgrades for installs signed with that key.

## Mi button

The firmware reports the physical Mi button as `KEYCODE_BUTTON_4` (191) with hardware scan
codes 399–400 and consumes it before it reaches the focused application. `MiAccessibilityService`
requests the accessibility key filter (`flagRequestFilterKeyEvents`) and intercepts the key,
which is the same mechanism used by Button Mapper. The service is enabled with:

```bash
adb shell settings put secure enabled_accessibility_services \
    dev.raricy.mi_tv_launcher/dev.raricy.mi_tv_launcher.MiAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

The target is configurable in Settings → Mi button: any installed application or the
All Apps screen.
