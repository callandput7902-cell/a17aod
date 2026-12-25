package com.example.a17aod;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import java.util.Random;

public class AodActivity extends Activity implements SensorEventListener {
    static AodActivity instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private LinearLayout content;
    private TextView battery;
    private SensorManager sensors;
    private GestureDetector gestures;

    // 1분마다 위치를 옮겨 번인 방지
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            content.setTranslationX(random.nextInt(81) - 40);
            content.setTranslationY(random.nextInt(241) - 120);
            Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i != null) {
                int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
                int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                battery.setText("배터리 " + (level * 100 / scale) + "%");
            }
            handler.postDelayed(this, 60_000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        instance = this;
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 0.02f;
        getWindow().setAttributes(lp);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);

        TextClock time = new TextClock(this);
        time.setFormat12Hour("h:mm");
        time.setFormat24Hour("HH:mm");
        time.setTextSize(72);
        time.setTextColor(Color.LTGRAY);
        content.addView(time);

        TextClock date = new TextClock(this);
        date.setFormat12Hour("M월 d일 EEEE");
        date.setFormat24Hour("M월 d일 EEEE");
        date.setTextSize(18);
        date.setTextColor(Color.GRAY);
        content.addView(date);

        battery = new TextView(this);
        battery.setTextSize(14);
        battery.setTextColor(Color.GRAY);
        content.addView(battery);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.addView(content, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        setContentView(root);
        getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());

        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                finish();
                return true;
            }
        });
        sensors = getSystemService(SensorManager.class);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return gestures.onTouchEvent(event);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(tick);
        Sensor proximity = sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        if (proximity != null) {
            sensors.registerListener(this, proximity, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        sensors.unregisterListener(this);
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // 전화 등 다른 화면이 덮으면 종료
        if (getSystemService(PowerManager.class).isInteractive()) {
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    // 주머니 속(근접 센서 가림)에서는 글자 숨김
    @Override
    public void onSensorChanged(SensorEvent e) {
        boolean near = e.values[0] < e.sensor.getMaximumRange();
        content.setVisibility(near ? View.INVISIBLE : View.VISIBLE);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
