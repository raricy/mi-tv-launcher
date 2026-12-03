package dev.raricy.mi_tv_launcher;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * Fallback receiver for the firmware intent {@code com.mitv.tvhome.action.HotKeyDealIntent}.
 *
 * <p>Some firmware builds deliver the Mi button as an intent instead of a key event. This
 * transparent activity opens the configured Mi target and immediately finishes.</p>
 */
public class MiKeyActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String targetPackage = LauncherPreferences.getInstance(this).miTargetPackage();

        if (LauncherPreferences.MI_TARGET_ALL_APPS.equals(targetPackage)) {
            Intent allAppsIntent = new Intent(this, HomeActivity.class);
            allAppsIntent.putExtra(HomeActivity.EXTRA_OPEN_ALL_APPS, true);
            allAppsIntent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(allAppsIntent);
        } else if (!AppRepository.launchPackage(this, targetPackage)) {
            startActivity(new Intent(this, HomeActivity.class));
        }
        finish();
    }
}
