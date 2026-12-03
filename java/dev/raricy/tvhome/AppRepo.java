package dev.raricy.tvhome;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AppRepo {

    public static final class App {
        public final String pkg;
        public final String label;
        public final ComponentName component;

        App(String pkg, String label, ComponentName component) {
            this.pkg = pkg;
            this.label = label;
            this.component = component;
        }
    }

    private static final Set<String> HIDDEN = new HashSet<>();
    static {
        HIDDEN.add("dev.raricy.tvhome");
        HIDDEN.add("com.google.android.tvlauncher");
        HIDDEN.add("com.android.tv.settings");
        HIDDEN.add("com.mitv.tvhome.atv");
    }

    public final List<App> apps = new ArrayList<>();

    public void load(Context c) {
        apps.clear();
        PackageManager pm = c.getPackageManager();
        Set<String> seen = new HashSet<>();

        collect(c, pm, seen, Intent.ACTION_MAIN, Intent.CATEGORY_LEANBACK_LAUNCHER);
        collect(c, pm, seen, Intent.ACTION_MAIN, Intent.CATEGORY_LAUNCHER);

        Collections.sort(apps, new Comparator<App>() {
            @Override
            public int compare(App a, App b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
    }

    private void collect(Context c, PackageManager pm, Set<String> seen, String action, String category) {
        Intent intent = new Intent(action);
        intent.addCategory(category);
        List<ResolveInfo> list;
        try {
            list = pm.queryIntentActivities(intent, 0);
        } catch (Throwable t) {
            return;
        }
        for (ResolveInfo ri : list) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg == null || HIDDEN.contains(pkg) || seen.contains(pkg)) continue;
            if (pkg.equals(c.getPackageName())) continue;
            try {
                if (pm.getApplicationInfo(pkg, 0).enabled == false) continue;
            } catch (Throwable ignored) {
            }
            String label = ri.loadLabel(pm).toString();
            ComponentName cn = new ComponentName(pkg, ri.activityInfo.name);
            seen.add(pkg);
            apps.add(new App(pkg, label, cn));
        }
    }

    public App find(String pkg) {
        for (App a : apps) if (a.pkg.equals(pkg)) return a;
        return null;
    }

    public static boolean launch(Context c, App app) {
        try {
            Intent i = c.getPackageManager().getLeanbackLaunchIntentForPackage(app.pkg);
            if (i == null) i = c.getPackageManager().getLaunchIntentForPackage(app.pkg);
            if (i == null) {
                i = new Intent(Intent.ACTION_MAIN);
                i.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
                i.setComponent(app.component);
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean launchPackage(Context c, String pkg) {
        try {
            Intent i = c.getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
            if (i == null) i = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
