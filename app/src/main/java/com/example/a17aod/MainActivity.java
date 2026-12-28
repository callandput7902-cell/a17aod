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
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private Switch aodSwitch, clockSwitch;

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
        add(box, "2. 알림 아이콘 표시 허용", () -> startActivity(
                new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        aodSwitch = addSwitch(box, "AOD", AodService.class);
        clockSwitch = addSwitch(box, "초시계 팝업", ClockService.class);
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

    private Switch addSwitch(LinearLayout box, String text, Class<?> service) {
        Switch s = new Switch(this);
        s.setText(text);
        s.setTextSize(20);
        s.setPadding(0, 40, 0, 40);
        s.setOnCheckedChangeListener((v, on) -> {
            if (!v.isPressed()) return;
            if (!on) {
                stopService(new Intent(this, service));
            } else if (Settings.canDrawOverlays(this)) {
                startForegroundService(new Intent(this, service));
            } else {
                v.setChecked(false);
                Toast.makeText(this, "1번 권한을 먼저 허용하세요", Toast.LENGTH_SHORT).show();
            }
        });
        box.addView(s, new LinearLayout.LayoutParams(-1, -2));
        return s;
    }

    @Override
    protected void onResume() {
        super.onResume();
        aodSwitch.setChecked(AodService.running);
        clockSwitch.setChecked(ClockService.instance != null);
    }

    private void add(LinearLayout box, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
    }
}
