package com.example.a17aod;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;

public class FullClockActivity extends Activity {
    static FullClockActivity instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ClockPanel panel;
    private TapCounter taps;
    private int step;

    private final Runnable drift = new Runnable() {
        @Override
        public void run() {
            int[] xs = {0, 30, 45, 30, 0, -30, -45, -30};
            int[] ys = {-150, -100, 0, 100, 150, 100, 0, -100};
            panel.setTranslationX(xs[step % 8]);
            panel.setTranslationY(ys[step % 8]);
            step++;
            handler.postDelayed(this, 30_000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        instance = this;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        panel = new ClockPanel(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.addView(panel, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        setContentView(root);
        getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());
        taps = new TapCounter(this::finish, () -> {
            stopService(new Intent(this, ClockService.class));
            finish();
        });
        ClockService.setFull(true);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        taps.touch(e, ViewConfiguration.get(this).getScaledTouchSlop());
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(drift);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(drift);
        super.onPause();
    }

    // 화면이 꺼지거나 홈으로 나가면 팝업으로 복귀
    @Override
    protected void onStop() {
        super.onStop();
        finish();
    }

    @Override
    protected void onDestroy() {
        if (instance == this) {
            instance = null;
            ClockService.setFull(false);
        }
        super.onDestroy();
    }
}
