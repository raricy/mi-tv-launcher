package dev.raricy.mi_tv_launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Loads launchable applications from the system package manager and starts them.
 *
 * <p>The repository keeps a snapshot of every activity that can be started from a TV
 * launcher: it queries both the leanback and the classic launcher categories, removes
 * duplicates and packages that must never appear in the launcher, and sorts the result
 * by display name.</p>
 */
public final class AppRepository {

    /** A single launchable application shown in the launcher grid and the dock. */
    public static final class AppEntry {

        /** Package name of the application, for example {@code com.google.android.youtube.tv}. */
        public final String packageName;

        /** Human readable application name resolved from the package manager. */
        public final String displayLabel;

        /** Activity that must be started when the application has no launch intent. */
        public final ComponentName launcherComponent;

        AppEntry(String packageName, String displayLabel, ComponentName launcherComponent) {
            this.packageName = packageName;
            this.displayLabel = displayLabel;
            this.launcherComponent = launcherComponent;
        }
    }

    /**
     * Packages that are technically launchable but must not be listed:
     * the launcher itself, the stock Google TV home screen, the TV settings app
     * and Xiaomi PatchWall.
     */
    private static final Set<String> HIDDEN_PACKAGE_NAMES = new HashSet<>();

    static {
        HIDDEN_PACKAGE_NAMES.add("dev.raricy.tvhome");
        HIDDEN_PACKAGE_NAMES.add("dev.raricy.mi_tv_launcher");
        HIDDEN_PACKAGE_NAMES.add("com.google.android.tvlauncher");
        HIDDEN_PACKAGE_NAMES.add("com.android.tv.settings");
        HIDDEN_PACKAGE_NAMES.add("com.mitv.tvhome.atv");
    }

    /** Sorted snapshot of the applications that can be started from the launcher. */
    public final List<AppEntry> installedApps = new ArrayList<>();

    /**
     * Rebuilds {@link #installedApps} from the current state of the package manager.
     *
     * @param context any context; only the package manager and the own package name are used
     */
    public void reloadInstalledApps(Context context) {
        installedApps.clear();
        PackageManager packageManager = context.getPackageManager();
        Set<String> collectedPackageNames = new HashSet<>();

        collectLaunchableApps(context, packageManager, collectedPackageNames,
                Intent.CATEGORY_LEANBACK_LAUNCHER);
        collectLaunchableApps(context, packageManager, collectedPackageNames,
                Intent.CATEGORY_LAUNCHER);

        Collections.sort(installedApps, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry first, AppEntry second) {
                return first.displayLabel.compareToIgnoreCase(second.displayLabel);
            }
        });
    }

    private void collectLaunchableApps(Context context, PackageManager packageManager,
            Set<String> collectedPackageNames, String launcherCategory) {
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(launcherCategory);

        List<ResolveInfo> resolvedActivities;
        try {
            resolvedActivities = packageManager.queryIntentActivities(launcherIntent, 0);
        } catch (RuntimeException exception) {
            return;
        }

        for (ResolveInfo resolveInfo : resolvedActivities) {
            if (resolveInfo.activityInfo == null) {
                continue;
            }
            String packageName = resolveInfo.activityInfo.packageName;
            if (packageName == null
                    || HIDDEN_PACKAGE_NAMES.contains(packageName)
                    || collectedPackageNames.contains(packageName)
                    || packageName.equals(context.getPackageName())) {
                continue;
            }
            if (!isApplicationEnabled(packageManager, packageName)) {
                continue;
            }

            String displayLabel = resolveInfo.loadLabel(packageManager).toString();
            ComponentName launcherComponent =
                    new ComponentName(packageName, resolveInfo.activityInfo.name);
            collectedPackageNames.add(packageName);
            installedApps.add(new AppEntry(packageName, displayLabel, launcherComponent));
        }
    }

    private boolean isApplicationEnabled(PackageManager packageManager, String packageName) {
        try {
            ApplicationInfo applicationInfo = packageManager.getApplicationInfo(packageName, 0);
            return applicationInfo.enabled;
        } catch (PackageManager.NameNotFoundException exception) {
            return true;
        }
    }

    /**
     * Finds an installed application by its package name.
     *
     * @param packageName package name to look up
     * @return matching entry or {@code null} when the application is not listed
     */
    public AppEntry findByPackage(String packageName) {
        for (AppEntry appEntry : installedApps) {
            if (appEntry.packageName.equals(packageName)) {
                return appEntry;
            }
        }
        return null;
    }

    /**
     * Starts the given application using its leanback or classic launch intent.
     *
     * @param context context used to start the activity
     * @param appEntry application to start
     * @return {@code true} when an activity was started
     */
    public static boolean launchApp(Context context, AppEntry appEntry) {
        try {
            Intent launchIntent = createLaunchIntent(context.getPackageManager(),
                    appEntry.packageName);
            if (launchIntent == null) {
                launchIntent = new Intent(Intent.ACTION_MAIN);
                launchIntent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
                launchIntent.setComponent(appEntry.launcherComponent);
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(launchIntent);
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    /**
     * Starts an application by package name.
     *
     * @param context context used to start the activity
     * @param packageName package name of the application to start
     * @return {@code true} when an activity was started
     */
    public static boolean launchPackage(Context context, String packageName) {
        try {
            Intent launchIntent = createLaunchIntent(context.getPackageManager(), packageName);
            if (launchIntent == null) {
                return false;
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(launchIntent);
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private static Intent createLaunchIntent(PackageManager packageManager, String packageName) {
        Intent launchIntent = packageManager.getLeanbackLaunchIntentForPackage(packageName);
        if (launchIntent == null) {
            launchIntent = packageManager.getLaunchIntentForPackage(packageName);
        }
        return launchIntent;
    }
}
