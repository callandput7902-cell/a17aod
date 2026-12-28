package com.example.a17aod;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Random;

public class AodActivity extends Activity implements SensorEventListener {
    static AodActivity instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private LinearLayout content;
    private LinearLayout icons;
    private TextView battery;
    private SensorManager sensors;
    private GestureDetector gestures;

    private int x, y, dx = 14, dy = 34;

    // 10초마다 위아래·좌우로 조금씩 옮겨 번인 줄이기
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (Math.abs(x + dx) > 60) dx = -dx;
            if (Math.abs(y + dy) > 250) dy = -dy;
            x += dx;
            y += dy;
            content.setTranslationX(x);
            content.setTranslationY(y);
            handler.postDelayed(this, 10_000);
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
        int percent = getSharedPreferences("aod", MODE_PRIVATE).getInt("brightness", 2);
        lp.screenBrightness = percent / 100f;
        getWindow().setAttributes(lp);

        x = random.nextInt(121) - 60;
        y = random.nextInt(501) - 250;

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        ClockPanel panel = new ClockPanel(this);
        content.addView(panel, new LinearLayout.LayoutParams(-2, -2));
        battery = panel.battery;
        icons = new LinearLayout(this);
        icons.setOrientation(LinearLayout.VERTICAL);
        // 날짜-배터리와 같은 16dp 간격
        icons.setPadding(0, (int) (16 * getResources().getDisplayMetrics().density), 0, 0);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(-2, -2);
        iconParams.gravity = Gravity.START;
        content.addView(icons, iconParams);
        // 배터리 줄의 시작 위치에 아이콘 시작을 맞춤
        battery.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (l != ol) v.post(this::showIcons);
        });
        NotificationIcons.onChange = this::showIcons;
        showIcons();
        ClockService.setAod(true);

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

    private void showIcons() {
        icons.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int size = (int) (22 * density);
        int gap = (int) (10 * density);
        int start = battery.getLeft();
        LinearLayout.LayoutParams row = (LinearLayout.LayoutParams) icons.getLayoutParams();
        row.leftMargin = start;
        icons.setLayoutParams(row);
        // 시계 폭을 넘으면 같은 세로열에서 다음 줄로
        int clockWidth = ((View) battery.getParent()).getWidth();
        int columns = Math.max(1, (clockWidth - start + gap) / (size + gap));
        LinearLayout line = null;
        int count = 0;
        for (Icon icon : NotificationIcons.current()) {
            Drawable drawable = icon.loadDrawable(this);
            if (drawable == null) continue;
            if (count % columns == 0) {
                line = new LinearLayout(this);
                line.setPadding(0, count == 0 ? 0 : gap, 0, 0);
                icons.addView(line);
            }
            ImageView view = new ImageView(this);
            view.setImageDrawable(drawable.mutate());
            view.setColorFilter(Color.LTGRAY);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(size, size);
            p.rightMargin = gap;
            line.addView(view, p);
            if (++count == 12) break;
        }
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
        if (instance == this) {
            instance = null;
            NotificationIcons.onChange = null;
            ClockService.setAod(false);
        }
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
