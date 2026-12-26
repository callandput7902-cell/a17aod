package com.example.secclock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.TextClock;

public class ClockService extends Service {
    private WindowManager windows;
    private TextClock clock;

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                "clock", "Clock", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "clock")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("초시계 팝업 실행 중 (시계를 두 번 탭하면 닫힘)")
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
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
        // 글자를 상자 높이의 82%, 폭의 96%까지 채움
        clock.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        clock.setIncludeFontPadding(false);
        clock.setSingleLine(true);
        Rect digits = new Rect();
        clock.getPaint().setTextSize(100);
        clock.getPaint().getTextBounds("0", 0, 1, digits);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, 100 * height * 0.82f / digits.height());
        clock.setTextScaleX(width * 0.96f / clock.getPaint().measureText("88:88:88"));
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

        GestureDetector gestures = new GestureDetector(this,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDoubleTap(MotionEvent e) {
                        stopSelf();
                        return true;
                    }
                });
        final float[] start = new float[4];
        clock.setOnTouchListener((v, e) -> {
            gestures.onTouchEvent(e);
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
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        windows.removeView(clock);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
