package dev.raricy.mi_tv_launcher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Single activity that hosts every launcher screen: home dock, All Apps, Settings,
 * favorites picker, Mi button picker and wallpaper picker.
 *
 * <p>The activity is registered as the home screen in the manifest and switches its
 * content view instead of starting new activities, which keeps focus handling simple on
 * Android TV.</p>
 */
public class HomeActivity extends Activity implements HomeView.Callback,
        AllAppsView.Callback, SettingsView.Callback, FavoritesView.Callback,
        AppPickerView.Callback, PhotoPickerView.Callback {

    /** Intent extra that opens the All Apps screen instead of the home screen. */
    public static final String EXTRA_OPEN_ALL_APPS = "open_all";

    /** Package name of the YouTube application used as a Mi button fallback. */
    public static final String YOUTUBE_PACKAGE_NAME = "com.google.android.youtube.tv";

    /** {@code KEYCODE_YELLOW} was added in API 29, so the numeric value is used here. */
    private static final int MI_BUTTON_KEY_CODE = 401;

    private static final String TV_SETTINGS_PACKAGE = "com.android.tv.settings";
    private static final String TV_SETTINGS_ACTIVITY =
            "com.android.tv.settings.MainSettings";

    private final AppRepository appRepository = new AppRepository();

    private LauncherPreferences preferences;
    private View activeView;
    private HomeView homeView;
    private AllAppsView allAppsView;
    private SettingsView settingsView;
    private FavoritesView favoritesView;
    private AppPickerView miPickerView;
    private PhotoPickerView wallpaperPickerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        UiKit.initialize(this);
        preferences = LauncherPreferences.getInstance(this);
        appRepository.reloadInstalledApps(this);
        initializeDefaultFavoritesIfNeeded();

        homeView = new HomeView(this, appRepository, preferences, this);
        showView(homeView);

        Intent launchingIntent = getIntent();
        if (launchingIntent != null
                && launchingIntent.getBooleanExtra(EXTRA_OPEN_ALL_APPS, false)) {
            onAllAppsRequested();
        }
    }

    private void initializeDefaultFavoritesIfNeeded() {
        if (preferences.areFavoritesInitialized()) {
            return;
        }
        preferences.setFavoritePackageNames(
                LauncherPreferences.createDefaultFavorites(appRepository.installedApps));
        preferences.markFavoritesInitialized();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_ALL_APPS, false)) {
            onAllAppsRequested();
        } else {
            showHome();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        List<AppRepository.AppEntry> previousApps = new ArrayList<>(appRepository.installedApps);
        appRepository.reloadInstalledApps(this);
        if (activeView instanceof GridFocus.Restorable) {
            ((GridFocus.Restorable) activeView).restoreFocus(previousApps);
        }
        UiKit.reloadWallpaper(this);
        if (homeView != null) {
            homeView.refreshFavorites();
        }
    }

    private void showView(View view) {
        activeView = view;
        setContentView(view);
        view.setFocusable(true);
        view.setFocusableInTouchMode(true);
        view.requestFocus();
    }

    private void showHome() {
        if (homeView == null) {
            return;
        }
        homeView.refreshFavorites();
        showView(homeView);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (isMiButtonKeyPressed(event)) {
            openMiTarget();
            return true;
        }
        if (activeView != null && activeView.dispatchKeyEvent(event)) {
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private boolean isMiButtonKeyPressed(KeyEvent event) {
        return event.getAction() == KeyEvent.ACTION_DOWN
                && event.getKeyCode() == MI_BUTTON_KEY_CODE;
    }

    private void openMiTarget() {
        String targetPackage = preferences.miTargetPackage();
        if (LauncherPreferences.MI_TARGET_ALL_APPS.equals(targetPackage)) {
            onAllAppsRequested();
            return;
        }
        if (!AppRepository.launchPackage(this, targetPackage)) {
            if (!AppRepository.launchPackage(this, YOUTUBE_PACKAGE_NAME)) {
                onAllAppsRequested();
            }
        }
    }

    // ---------- HomeView.Callback ----------

    @Override
    public void onAllAppsRequested() {
        if (allAppsView == null) {
            allAppsView = new AllAppsView(this, appRepository, this);
        } else {
            allAppsView.resetToFirstPage();
        }
        showView(allAppsView);
    }

    @Override
    public void onSettingsRequested() {
        settingsView = new SettingsView(this, preferences, this);
        showView(settingsView);
    }

    @Override
    public void onAppSelected(AppRepository.AppEntry appEntry) {
        AppRepository.launchApp(this, appEntry);
    }

    // ---------- AllAppsView.Callback ----------

    @Override
    public void onBackRequested() {
        showHome();
    }

    // ---------- SettingsView.Callback ----------

    @Override
    public void onCloseRequested() {
        showHome();
    }

    @Override
    public void onFavoritesRequested() {
        favoritesView = new FavoritesView(this, appRepository, preferences, this);
        showView(favoritesView);
    }

    @Override
    public void onMiPickerRequested() {
        miPickerView = new AppPickerView(this, appRepository, preferences, this);
        showView(miPickerView);
    }

    @Override
    public void onWallpaperPickerRequested() {
        wallpaperPickerView = new PhotoPickerView(this, preferences, this);
        showView(wallpaperPickerView);
    }

    @Override
    public void onTvSettingsRequested() {
        try {
            Intent tvSettingsIntent = new Intent();
            tvSettingsIntent.setComponent(
                    new ComponentName(TV_SETTINGS_PACKAGE, TV_SETTINGS_ACTIVITY));
            startActivity(tvSettingsIntent);
        } catch (RuntimeException exception) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (RuntimeException ignored) {
                // No settings activity available on this firmware.
            }
        }
    }

    // ---------- FavoritesView.Callback ----------

    @Override
    public void onFavoritesDone() {
        if (settingsView != null) {
            showView(settingsView);
        } else {
            showHome();
        }
    }

    // ---------- AppPickerView.Callback ----------

    @Override
    public void onAppPicked() {
        if (settingsView != null) {
            showView(settingsView);
        } else {
            showHome();
        }
    }

    @Override
    public void onAppPickerCancelled() {
        if (settingsView != null) {
            showView(settingsView);
        } else {
            showHome();
        }
    }

    // ---------- PhotoPickerView.Callback ----------

    @Override
    public void onWallpaperPicked() {
        if (settingsView != null) {
            showView(settingsView);
        } else {
            showHome();
        }
    }

    @Override
    public void onWallpaperPickerCancelled() {
        if (settingsView != null) {
            showView(settingsView);
        } else {
            showHome();
        }
    }
}
