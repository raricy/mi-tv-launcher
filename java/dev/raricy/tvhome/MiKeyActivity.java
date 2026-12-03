package dev.raricy.tvhome;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class MiKeyActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String target = Prefs.get(this).miPackage();
        if (Prefs.MI_ALL.equals(target)) {
            Intent i = new Intent(this, HomeActivity.class);
            i.putExtra("open_all", true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        } else if (!AppRepo.launchPackage(this, target)) {
            startActivity(new Intent(this, HomeActivity.class));
        }
        finish();
    }
}
