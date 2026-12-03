package dev.raricy.tvhome;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Перехват кнопки Mi. Прошивка отдаёт KEYCODE_BUTTON_4 (191) / scancode 399-400
 * и потребляет его до приложения, поэтому ловим через фильтр клавиш accessibility
 * (так же работает Button Mapper).
 */
/**
 * Mi Button interceptor. The firmware sends KEYCODE_BUTTON_4 (191) / scancode 399-400
 * and consumes it before the app, so we catch it through the accessibility key filter
 * (Button Mapper works the same way).
 */
public class MiAccessibilityService extends AccessibilityService {

    private static final long THROTTLE_MS = 800;
    private long lastLaunch = 0;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            setServiceInfo(info);
        }
    }

    private boolean isMi(KeyEvent e) {
        int code = e.getKeyCode();
        int scan = e.getScanCode();
        return code == 191 || scan == 399 || scan == 400;
    }

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        android.util.Log.i("TVHome", "a11y key=" + event.getKeyCode() + " scan=" + event.getScanCode()
                + " act=" + event.getAction() + " dev=" + event.getDeviceId());
        if (!isMi(event)) return false;
        if (event.getAction() == KeyEvent.ACTION_UP) return true;
        if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
        long now = System.currentTimeMillis();
        if (now - lastLaunch < THROTTLE_MS) return true;
        lastLaunch = now;
        launch();
        return true;
    }

    private void launch() {
        String target = Prefs.get(this).miPackage();
        Intent i;
        if (Prefs.MI_ALL.equals(target)) {
            i = new Intent(this, HomeActivity.class);
            i.putExtra("open_all", true);
        } else {
            i = getPackageManager().getLeanbackLaunchIntentForPackage(target);
            if (i == null) i = getPackageManager().getLaunchIntentForPackage(target);
        }
        if (i == null) return;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        try {
            startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
