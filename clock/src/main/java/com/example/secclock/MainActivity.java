package com.example.secclock;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

public class MainActivity extends Activity {
    private boolean asked;

    @Override
    protected void onResume() {
        super.onResume();
        if (Settings.canDrawOverlays(this)) {
            startForegroundService(new Intent(this, ClockService.class));
            finish();
        } else if (!asked) {
            asked = true;
            Toast.makeText(this, "'다른 앱 위에 표시'를 허용해 주세요", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        } else {
            finish();
        }
    }
}
