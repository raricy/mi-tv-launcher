package dev.raricy.mi_tv_launcher;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Intercepts the physical Mi button.
 *
 * <p>The firmware reports the button as {@code KEYCODE_BUTTON_4} (191) with hardware
 * scan codes 399–400 and consumes it before it reaches the focused application. The
 * accessibility key filter runs earlier, so the event can be captured here and the
 * configured Mi target can be opened.</p>
 */
public class MiAccessibilityService extends AccessibilityService {

    private static final int MI_BUTTON_KEY_CODE = 191;
    private static final int MI_BUTTON_SCAN_CODE_PRIMARY = 399;
    private static final int MI_BUTTON_SCAN_CODE_SECONDARY = 400;
    private static final long LAUNCH_THROTTLE_MS = 800L;

    private long lastLaunchTimestamp;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo serviceInfo = getServiceInfo();
        if (serviceInfo != null) {
            serviceInfo.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            setServiceInfo(serviceInfo);
        }
    }

    private boolean isMiButton(KeyEvent keyEvent) {
        return keyEvent.getKeyCode() == MI_BUTTON_KEY_CODE
                || keyEvent.getScanCode() == MI_BUTTON_SCAN_CODE_PRIMARY
                || keyEvent.getScanCode() == MI_BUTTON_SCAN_CODE_SECONDARY;
    }

    @Override
    public boolean onKeyEvent(KeyEvent keyEvent) {
        if (!isMiButton(keyEvent)) {
            return false;
        }
        if (keyEvent.getAction() == KeyEvent.ACTION_UP) {
            return true;
        }
        if (keyEvent.getAction() != KeyEvent.ACTION_DOWN) {
            return false;
        }

        long currentTimestamp = System.currentTimeMillis();
        if (currentTimestamp - lastLaunchTimestamp < LAUNCH_THROTTLE_MS) {
            return true;
        }
        lastLaunchTimestamp = currentTimestamp;
        openMiTarget();
        return true;
    }

    private void openMiTarget() {
        String targetPackage = LauncherPreferences.getInstance(this).miTargetPackage();
        Intent launchIntent;
        if (LauncherPreferences.MI_TARGET_ALL_APPS.equals(targetPackage)) {
            launchIntent = new Intent(this, HomeActivity.class);
            launchIntent.putExtra(HomeActivity.EXTRA_OPEN_ALL_APPS, true);
        } else {
            launchIntent = getPackageManager().getLeanbackLaunchIntentForPackage(targetPackage);
            if (launchIntent == null) {
                launchIntent = getPackageManager().getLaunchIntentForPackage(targetPackage);
            }
        }
        if (launchIntent == null) {
            return;
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        try {
            startActivity(launchIntent);
        } catch (RuntimeException ignored) {
            // The target application disappeared while the button was pressed.
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent accessibilityEvent) {
        // The service only filters key events.
    }

    @Override
    public void onInterrupt() {
        // Nothing to interrupt.
    }
}
