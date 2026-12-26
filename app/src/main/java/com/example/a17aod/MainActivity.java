package com.example.a17aod;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(60, 60, 60, 60);

        add(box, "1. 다른 앱 위에 표시 허용", () -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));
        add(box, "2. AOD 켜기", () -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "1번 권한을 먼저 허용하세요", Toast.LENGTH_SHORT).show();
                return;
            }
            startForegroundService(new Intent(this, AodService.class));
            Toast.makeText(this, "켜짐. 전원 버튼을 눌러보세요", Toast.LENGTH_SHORT).show();
        });
        add(box, "AOD 끄기", () -> stopService(new Intent(this, AodService.class)));
        SharedPreferences prefs = getSharedPreferences("aod", MODE_PRIVATE);
        TextView label = new TextView(this);
        label.setPadding(0, 60, 0, 20);
        SeekBar bar = new SeekBar(this);
        bar.setMin(1);
        bar.setMax(50);
        bar.setProgress(prefs.getInt("brightness", 2));
        label.setText("AOD 밝기: " + bar.getProgress() + "%");
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                label.setText("AOD 밝기: " + value + "%");
                prefs.edit().putInt("brightness", value).apply();
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        box.addView(label);
        box.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        setContentView(box);

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    private void add(LinearLayout box, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
    }
}
