package dev.raricy.tvhome;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Prefs {

    public static final int BG_WALLPAPER = 0;
    public static final int BG_GRADIENT = 1;
    public static final int BG_DARK = 2;

    public static final String MI_ALL = "@all";
    public static final String MI_DEFAULT = "com.google.android.youtube.tv";

    private static Prefs instance;
    private final SharedPreferences sp;

    private Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("home", Context.MODE_PRIVATE);
    }

    public static synchronized Prefs get(Context c) {
        if (instance == null) instance = new Prefs(c);
        return instance;
    }

    public int accent() {
        return sp.getInt("accent", 0xFFBF5AF2);
    }

    public void setAccent(int color) {
        sp.edit().putInt("accent", color).apply();
    }

    public int wallId() {
        return sp.getInt("wall_id", 0);
    }

    public void setWallId(int id) {
        sp.edit().putInt("wall_id", id).apply();
    }

    public boolean slideshow() {
        return sp.getBoolean("slideshow", false);
    }

    public void setSlideshow(boolean on) {
        sp.edit().putBoolean("slideshow", on).apply();
    }

    public int background() {
        return sp.getInt("bg", BG_WALLPAPER);
    }

    public void setBackground(int mode) {
        sp.edit().putInt("bg", mode).apply();
    }

    public String miPackage() {
        return sp.getString("mi_pkg", MI_DEFAULT);
    }

    public void setMiPackage(String pkg) {
        sp.edit().putString("mi_pkg", pkg).apply();
    }

    public List<String> favorites() {
        String raw = sp.getString("fav", "");
        List<String> out = new ArrayList<>();
        if (raw != null && raw.length() > 0) {
            for (String p : raw.split(",")) {
                if (p.trim().length() > 0) out.add(p.trim());
            }
        }
        return out;
    }

    public void setFavorites(List<String> pkgs) {
        sp.edit().putString("fav", android.text.TextUtils.join(",", pkgs)).apply();
    }

    public boolean favoritesInitialized() {
        return sp.getBoolean("fav_init", false);
    }

    public void markFavoritesInitialized() {
        sp.edit().putBoolean("fav_init", true).apply();
    }

    public static List<String> defaultFavorites(List<AppRepo.App> apps) {
        String[] wanted = {
                "com.google.android.youtube.tv",
                "ru.kinopoisk.tv",
                "rtb.mobile.android",
                "org.videolan.vlc",
                "com.falcofemoralis.hdrezkaapp",
                "com.lazycatsoftware.lmd"
        };
        List<String> out = new ArrayList<>();
        for (String pkg : wanted) {
            for (AppRepo.App a : apps) {
                if (a.pkg.equals(pkg)) { out.add(pkg); break; }
            }
        }
        if (out.isEmpty()) {
            for (int i = 0; i < Math.min(6, apps.size()); i++) out.add(apps.get(i).pkg);
        }
        return out;
    }

    public static String bgName(int mode) {
        switch (mode) {
            case BG_WALLPAPER: return "TV Wallpaper";
            case BG_GRADIENT: return "Gradient";
            default: return "Dark";
        }
    }



    public static final int[] ACCENTS = {
            0xFFBF5AF2, 0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFFF375F, 0xFFEBEBF5
    };

    public static String accentName(int color) {
        String[] names = {"Purple", "Blue", "Green", "Orange", "Pink", "White"};
        for (int i = 0; i < ACCENTS.length; i++) if (ACCENTS[i] == color) return names[i];
        return "Custom";
    }
}
