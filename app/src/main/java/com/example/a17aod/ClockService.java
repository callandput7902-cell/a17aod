package com.example.a17aod;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.TextClock;

public class ClockService extends Service {
    private WindowManager windows;
    private TextClock clock;
    static ClockService instance;
    private static boolean full, aod;

    static void setFull(boolean value) {
        full = value;
        refresh();
    }

    static void setAod(boolean value) {
        aod = value;
        refresh();
    }

    // 전체 화면이나 AOD가 떠 있으면 팝업을 숨김
    private static void refresh() {
        if (instance != null) {
            instance.clock.setVisibility(full || aod ? View.GONE : View.VISIBLE);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                "clock", "Clock", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "clock")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("초시계 팝업 실행 중 (두 번: 전체 화면, 세 번: 끄기)")
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(2, n);
        }

        // 가로는 화면의 1/3보다 10% 크게, 세로는 3:1 비율
        int screen = getResources().getDisplayMetrics().widthPixels;
        int width = Math.round(screen / 3f * 1.1f);
        int height = width / 3;

        clock = new TextClock(this);
        clock.setFormat12Hour("h:mm:ss");
        clock.setFormat24Hour("HH:mm:ss");
        clock.setTextColor(Color.WHITE);
        clock.setGravity(Gravity.CENTER);
        clock.setFontFeatureSettings("tnum");
        // 처음 글꼴 그대로, 비율 왜곡 없이 폭을 채우고 상자 높이는 글자에 맞춤
        clock.setIncludeFontPadding(false);
        clock.setSingleLine(true);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, 100);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                100 * width * 0.95f / clock.getPaint().measureText("88:88:88"));
        Rect digits = new Rect();
        clock.getPaint().getTextBounds("0", 0, 1, digits);
        height = Math.round(digits.height() * 1.6f);
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xCC000000);
        background.setCornerRadius(height / 4f);
        clock.setBackground(background);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                width, height,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = (screen - width) / 2;
        lp.y = 200;

        TapCounter taps = new TapCounter(
                () -> startActivity(new Intent(this, FullClockActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)),
                this::stopSelf);
        int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        final float[] start = new float[4];
        clock.setOnTouchListener((v, e) -> {
            taps.touch(e, slop);
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                start[0] = e.getRawX();
                start[1] = e.getRawY();
                start[2] = lp.x;
                start[3] = lp.y;
            } else if (e.getAction() == MotionEvent.ACTION_MOVE && clock.isAttachedToWindow()) {
                lp.x = (int) (start[2] + e.getRawX() - start[0]);
                lp.y = (int) (start[3] + e.getRawY() - start[1]);
                windows.updateViewLayout(clock, lp);
            }
            return true;
        });

        windows = getSystemService(WindowManager.class);
        windows.addView(clock, lp);
        instance = this;
        refresh();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        instance = null;
        windows.removeView(clock);
        if (FullClockActivity.instance != null) FullClockActivity.instance.finish();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
