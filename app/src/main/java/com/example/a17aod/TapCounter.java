package com.example.a17aod;

import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

/** 연속 탭 수를 세서 2번이면 전환, 3번 이상이면 끄기 */
class TapCounter {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable finish;
    private int count;
    private float downX, downY;
    private boolean moved;

    TapCounter(Runnable onDouble, Runnable onTriple) {
        finish = () -> {
            int taps = count;
            count = 0;
            if (taps == 2) onDouble.run();
            else if (taps >= 3) onTriple.run();
        };
    }

    void touch(MotionEvent e, int slop) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            handler.removeCallbacks(finish);
            downX = e.getRawX();
            downY = e.getRawY();
            moved = false;
        } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
            if (Math.hypot(e.getRawX() - downX, e.getRawY() - downY) > slop) moved = true;
        } else if (e.getAction() == MotionEvent.ACTION_UP) {
            if (moved) {
                count = 0;
            } else {
                count++;
                handler.postDelayed(finish, 400);
            }
        }
    }
}
