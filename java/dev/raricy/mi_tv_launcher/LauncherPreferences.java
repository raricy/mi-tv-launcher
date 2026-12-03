package dev.raricy.mi_tv_launcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent launcher settings backed by {@link SharedPreferences}.
 *
 * <p>The class is a process wide singleton: every view receives the same instance from
 * {@link #getInstance(Context)} and observes changes immediately after they are written.</p>
 */
public final class LauncherPreferences {

    /** Background mode that shows the selected wallpaper image. */
    public static final int BACKGROUND_WALLPAPER = 0;

    /** Background mode that shows the built-in purple gradient. */
    public static final int BACKGROUND_GRADIENT = 1;

    /** Background mode that shows a solid dark color. */
    public static final int BACKGROUND_DARK = 2;

    /** Pseudo package name that makes the Mi button open the All Apps screen. */
    public static final String MI_TARGET_ALL_APPS = "@all";

    /** Package that the Mi button opens by default. */
    public static final String DEFAULT_MI_TARGET_PACKAGE = "com.google.android.youtube.tv";

    /** Accent colors available in Settings, in display order. */
    public static final int[] ACCENT_COLORS = {
            0xFFBF5AF2, 0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFFF375F, 0xFFEBEBF5
    };

    private static final String PREFERENCES_NAME = "home";
    private static final String KEY_ACCENT_COLOR = "accent";
    private static final String KEY_WALLPAPER_ID = "wall_id";
    private static final String KEY_SLIDESHOW_ENABLED = "slideshow";
    private static final String KEY_BACKGROUND_MODE = "bg";
    private static final String KEY_MI_TARGET_PACKAGE = "mi_pkg";
    private static final String KEY_FAVORITE_PACKAGES = "fav";
    private static final String KEY_FAVORITES_INITIALIZED = "fav_init";
    private static final String FAVORITE_SEPARATOR = ",";
    private static final int DEFAULT_ACCENT_COLOR = 0xFFBF5AF2;
    private static final int DEFAULT_WALLPAPER_ID = 0;
    private static final int MINIMUM_DEFAULT_FAVORITES = 6;

    private static LauncherPreferences instance;

    private final SharedPreferences sharedPreferences;

    private LauncherPreferences(Context context) {
        sharedPreferences = context.getApplicationContext()
                .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Returns the process wide preferences instance, creating it on first use.
     *
     * @param context any context; the application context is used internally
     * @return shared preferences wrapper
     */
    public static synchronized LauncherPreferences getInstance(Context context) {
        if (instance == null) {
            instance = new LauncherPreferences(context);
        }
        return instance;
    }

    /** Returns the accent color used for focus rings and highlights. */
    public int accentColor() {
        return sharedPreferences.getInt(KEY_ACCENT_COLOR, DEFAULT_ACCENT_COLOR);
    }

    /** Stores the accent color used for focus rings and highlights. */
    public void setAccentColor(int color) {
        sharedPreferences.edit().putInt(KEY_ACCENT_COLOR, color).apply();
    }

    /** Returns the identifier of the selected wallpaper (0 means the ambient image). */
    public int wallpaperId() {
        return sharedPreferences.getInt(KEY_WALLPAPER_ID, DEFAULT_WALLPAPER_ID);
    }

    /** Stores the identifier of the selected wallpaper. */
    public void setWallpaperId(int wallpaperId) {
        sharedPreferences.edit().putInt(KEY_WALLPAPER_ID, wallpaperId).apply();
    }

    /** Returns whether the wallpaper slideshow is enabled. */
    public boolean isSlideshowEnabled() {
        return sharedPreferences.getBoolean(KEY_SLIDESHOW_ENABLED, false);
    }

    /** Enables or disables the wallpaper slideshow. */
    public void setSlideshowEnabled(boolean isEnabled) {
        sharedPreferences.edit().putBoolean(KEY_SLIDESHOW_ENABLED, isEnabled).apply();
    }

    /** Returns the current background mode. */
    public int backgroundMode() {
        return sharedPreferences.getInt(KEY_BACKGROUND_MODE, BACKGROUND_WALLPAPER);
    }

    /** Stores the current background mode. */
    public void setBackgroundMode(int backgroundMode) {
        sharedPreferences.edit().putInt(KEY_BACKGROUND_MODE, backgroundMode).apply();
    }

    /** Returns the package name that the Mi button opens. */
    public String miTargetPackage() {
        return sharedPreferences.getString(KEY_MI_TARGET_PACKAGE, DEFAULT_MI_TARGET_PACKAGE);
    }

    /** Stores the package name that the Mi button opens. */
    public void setMiTargetPackage(String packageName) {
        sharedPreferences.edit().putString(KEY_MI_TARGET_PACKAGE, packageName).apply();
    }

    /**
     * Returns favorite package names in the order they appear in the dock.
     *
     * @return ordered list of package names; empty when nothing is selected
     */
    public List<String> favoritePackageNames() {
        String serializedFavorites =
                sharedPreferences.getString(KEY_FAVORITE_PACKAGES, "");
        List<String> packageNames = new ArrayList<>();
        if (serializedFavorites == null || serializedFavorites.isEmpty()) {
            return packageNames;
        }
        for (String packageName : serializedFavorites.split(FAVORITE_SEPARATOR)) {
            String trimmedPackageName = packageName.trim();
            if (!trimmedPackageName.isEmpty()) {
                packageNames.add(trimmedPackageName);
            }
        }
        return packageNames;
    }

    /** Stores favorite package names preserving the given order. */
    public void setFavoritePackageNames(List<String> packageNames) {
        sharedPreferences.edit()
                .putString(KEY_FAVORITE_PACKAGES,
                        android.text.TextUtils.join(FAVORITE_SEPARATOR, packageNames))
                .apply();
    }

    /** Returns whether favorites were ever initialized for this installation. */
    public boolean areFavoritesInitialized() {
        return sharedPreferences.getBoolean(KEY_FAVORITES_INITIALIZED, false);
    }

    /** Marks favorites as initialized so they are not overwritten on the next launch. */
    public void markFavoritesInitialized() {
        sharedPreferences.edit().putBoolean(KEY_FAVORITES_INITIALIZED, true).apply();
    }

    /**
     * Builds the default dock selection.
     *
     * <p>The method tries to use a tasteful set of preinstalled streaming applications and
     * falls back to the first few installed applications when none of them is present.</p>
     *
     * @param installedApps applications currently available on the device
     * @return package names for the default favorites
     */
    public static List<String> createDefaultFavorites(List<AppRepository.AppEntry> installedApps) {
        String[] preferredPackages = {
                "com.google.android.youtube.tv",
                "ru.kinopoisk.tv",
                "rtb.mobile.android",
                "org.videolan.vlc",
                "com.falcofemoralis.hdrezkaapp",
                "com.lazycatsoftware.lmd"
        };
        List<String> favoritePackageNames = new ArrayList<>();
        for (String preferredPackage : preferredPackages) {
            for (AppRepository.AppEntry appEntry : installedApps) {
                if (appEntry.packageName.equals(preferredPackage)) {
                    favoritePackageNames.add(preferredPackage);
                    break;
                }
            }
        }
        if (favoritePackageNames.isEmpty()) {
            int candidateCount = Math.min(MINIMUM_DEFAULT_FAVORITES, installedApps.size());
            for (int index = 0; index < candidateCount; index++) {
                favoritePackageNames.add(installedApps.get(index).packageName);
            }
        }
        return favoritePackageNames;
    }
}
