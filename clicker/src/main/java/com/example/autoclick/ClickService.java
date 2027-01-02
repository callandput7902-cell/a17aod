package com.example.autoclick;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.TextView;

import java.util.Random;

public class ClickService extends AccessibilityService {
    static ClickService instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private WindowManager windows;
    private SharedPreferences prefs;
    private View target;
    private TextView control;
    private WindowManager.LayoutParams targetParams, controlParams;
    private boolean running;
    private int taps;

    private final Runnable click = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            int[] at = new int[2];
            target.getLocationOnScreen(at);
            float radius = target.getWidth() / 2f;
            // 원 안의 임의 지점
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(random.nextDouble()) * radius * 0.9;
            float x = (float) Math.max(0, at[0] + radius + Math.cos(angle) * distance);
            float y = (float) Math.max(0, at[1] + radius + Math.sin(angle) * distance);

            int[] c = new int[2];
            control.getLocationOnScreen(c);
            boolean onControl = x >= c[0] && x <= c[0] + control.getWidth()
                    && y >= c[1] && y <= c[1] + control.getHeight();
            if (!onControl) {
                Path path = new Path();
                path.moveTo(x, y);
                dispatchGesture(new GestureDescription.Builder()
                        .addStroke(new GestureDescription.StrokeDescription(
                                path, 0, 30 + random.nextInt(40)))
                        .build(), null, null);
            }
            int interval = prefs.getInt("interval", 1000);
            double vary = prefs.getInt("vary", 15) / 100.0;
            long next = Math.round(interval * (1 + (random.nextDouble() * 2 - 1) * vary));
            handler.postDelayed(this, Math.max(100, next));
        }
    };

    // 연속 터치 횟수 판정
    private final Runnable decide = new Runnable() {
        @Override
        public void run() {
            if (taps == 1 && control.getTag() == Boolean.TRUE) start();
            taps = 0;
        }
    };

    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            stop();
        }
    };

    @Override
    protected void onServiceConnected() {
        instance = this;
        windows = getSystemService(WindowManager.class);
        prefs = getSharedPreferences("click", MODE_PRIVATE);
        registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private WindowManager.LayoutParams params(int size, int x, int y) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(size, size,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = x;
        p.y = y;
        return p;
    }

    private GradientDrawable circle(int fill, int line) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(fill);
        d.setStroke(dp(2), line);
        return d;
    }

    void show() {
        hide();
        target = new View(this);
        target.setBackground(circle(0x80808080, Color.LTGRAY));
        targetParams = params(dp(prefs.getInt("radius", 30)) * 2,
                prefs.getInt("tx", dp(150)), prefs.getInt("ty", dp(350)));

        control = new TextView(this);
        control.setText("▶");
        control.setTextColor(Color.WHITE);
        control.setTextSize(18);
        control.setGravity(Gravity.CENTER);
        control.setBackground(circle(0xAA000000, Color.WHITE));
        controlParams = params(dp(44), prefs.getInt("cx", dp(10)), prefs.getInt("cy", dp(150)));

        drag(target, targetParams, "t", false);
        drag(control, controlParams, "c", true);
        windows.addView(target, targetParams);
        windows.addView(control, controlParams);
    }

    private void drag(View view, WindowManager.LayoutParams p, String key, boolean button) {
        int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        float[] from = new float[4];
        boolean[] moved = new boolean[1];
        view.setOnTouchListener((v, e) -> {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                from[0] = e.getRawX();
                from[1] = e.getRawY();
                from[2] = p.x;
                from[3] = p.y;
                moved[0] = false;
                if (button) handler.removeCallbacks(decide);
            } else if (action == MotionEvent.ACTION_MOVE) {
                float dx = e.getRawX() - from[0], dy = e.getRawY() - from[1];
                if (Math.hypot(dx, dy) > slop) moved[0] = true;
                if (moved[0]) {
                    p.x = (int) (from[2] + dx);
                    p.y = (int) (from[3] + dy);
                    windows.updateViewLayout(v, p);
                }
            } else if (action == MotionEvent.ACTION_UP) {
                if (moved[0]) {
                    prefs.edit().putInt(key + "x", p.x).putInt(key + "y", p.y).apply();
                    taps = 0;
                } else if (button) {
                    tap();
                }
            }
            return true;
        });
    }

    // 정지는 즉시, 시작은 연속 터치가 아닌지 확인한 뒤, 3번이면 종료
    private void tap() {
        taps++;
        if (taps == 1) control.setTag(!running);
        if (running) stop();
        if (taps >= 3) {
            taps = 0;
            hide();
        } else {
            handler.postDelayed(decide, 400);
        }
    }

    private void start() {
        running = true;
        control.setText("■");
        target.setAlpha(0f);
        targetParams.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        windows.updateViewLayout(target, targetParams);
        handler.postDelayed(click, 300);
    }

    private void stop() {
        if (!running) return;
        running = false;
        handler.removeCallbacks(click);
        control.setText("▶");
        target.setAlpha(1f);
        targetParams.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        windows.updateViewLayout(target, targetParams);
    }

    void hide() {
        running = false;
        taps = 0;
        handler.removeCallbacks(click);
        handler.removeCallbacks(decide);
        if (control != null) {
            windows.removeView(control);
            windows.removeView(target);
            control = null;
            target = null;
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
        stop();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        hide();
        unregisterReceiver(screenOff);
        instance = null;
        return false;
    }
}
