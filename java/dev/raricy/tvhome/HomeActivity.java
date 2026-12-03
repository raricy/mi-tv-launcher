package dev.raricy.tvhome;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;

public class HomeActivity extends Activity implements HomeView.Callback,
        AllAppsView.Callback, SettingsView.Callback, FavoritesView.Callback,
        AppPickerView.Callback, PhotoPickerView.Callback {

    public static final String YOUTUBE = "com.google.android.youtube.tv";

    private final AppRepo repo = new AppRepo();
    private Prefs prefs;
    private View current;
    private HomeView home;
    private AllAppsView allApps;
    private SettingsView settings;
    private FavoritesView favorites;
    private AppPickerView miPicker;
    private PhotoPickerView photoPicker;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Ui.init(this);
        prefs = Prefs.get(this);
        repo.load(this);
        if (!prefs.favoritesInitialized()) {
            prefs.setFavorites(Prefs.defaultFavorites(repo.apps));
            prefs.markFavoritesInitialized();
        }
        home = new HomeView(this, repo, prefs, this);
        show(home);
        if (getIntent() != null && getIntent().getBooleanExtra("open_all", false)) {
            onOpenAllApps();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra("open_all", false)) {
            onOpenAllApps();
        } else {
            showHome();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        repo.load(this);
        Ui.reloadWallpaper(this);
        if (home != null) home.refreshFavorites();
    }

    private void show(View v) {
        current = v;
        setContentView(v);
        v.setFocusable(true);
        v.setFocusableInTouchMode(true);
        v.requestFocus();
    }

    private void showHome() {
        if (home == null) return;
        home.refreshFavorites();
        show(home);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (isMiKey(e)) {
            launchMi();
            return true;
        }
        if (current != null && current.dispatchKeyEvent(e)) return true;
        return super.dispatchKeyEvent(e);
    }

    private boolean isMiKey(KeyEvent e) {
        if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
        int code = e.getKeyCode();
        // 401 = KEYCODE_YELLOW (в API 28 константы нет); 185 — на случай другого маппинга
        return code == 401;
    }

    private void launchMi() {
        String target = prefs.miPackage();
        if (Prefs.MI_ALL.equals(target)) {
            onOpenAllApps();
            return;
        }
        if (!AppRepo.launchPackage(this, target)) {
            if (!AppRepo.launchPackage(this, YOUTUBE)) onOpenAllApps();
        }
    }

    @Override
    public void onOpenAllApps() {
        if (allApps == null) allApps = new AllAppsView(this, repo, this);
        else allApps.reload();
        show(allApps);
    }

    @Override
    public void onOpenSettings() {
        settings = new SettingsView(this, prefs, this);
        show(settings);
    }

    @Override
    public void onLaunch(AppRepo.App app) {
        AppRepo.launch(this, app);
    }

    @Override
    public void onAllAppsBack() {
        showHome();
    }

    @Override
    public void onSettingsClose() {
        showHome();
    }

    @Override
    public void onOpenFavorites() {
        favorites = new FavoritesView(this, repo, prefs, this);
        show(favorites);
    }

    @Override
    public void onOpenMiPicker() {
        miPicker = new AppPickerView(this, repo, prefs, this);
        show(miPicker);
    }

    @Override
    public void onOpenPhotoPicker() {
        photoPicker = new PhotoPickerView(this, prefs, this);
        show(photoPicker);
    }

    @Override
    public void onOpenTvSettings() {
        try {
            Intent i = new Intent();
            i.setComponent(new ComponentName("com.android.tv.settings",
                    "com.android.tv.settings.MainSettings"));
            startActivity(i);
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public void onFavoritesDone() {
        if (settings != null) show(settings);
        else showHome();
    }

    @Override
    public void onPicked() {
        if (settings != null) show(settings);
        else showHome();
    }

    @Override
    public void onCancelled() {
        if (settings != null) show(settings);
        else showHome();
    }

    @Override
    public void onPhotoPicked() {
        if (settings != null) show(settings);
        else showHome();
    }

    @Override
    public void onPhotoCancelled() {
        if (settings != null) show(settings);
        else showHome();
    }
}
