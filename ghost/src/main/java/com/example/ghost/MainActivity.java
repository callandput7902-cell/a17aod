package com.example.ghost;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.NumberPicker;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private boolean testing;
    private int minutes = 1;
    private Runnable save;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        showMenu();
    }

    private void showMenu() {
        testing = false;
        brightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(60, 60, 60, 60);

        TextView help = new TextView(this);
        help.setTextSize(17);
        help.setText("화면을 마른 천으로 닦고, 충전기를 뺀 상태와 꽂은 상태에서 각각 검사해 보세요.\n\n"
                + "검사를 끝내려면 뒤로 가기를 하세요.");
        box.addView(help);
        TextView label = new TextView(this);
        label.setText("고스트터치 검사 시간 (시간 : 분, 최대 5시간)");
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, 40, 0, 0);
        box.addView(label);
        LinearLayout pickers = new LinearLayout(this);
        pickers.setGravity(Gravity.CENTER);
        NumberPicker hours = picker(5, minutes / 60);
        NumberPicker mins = picker(59, minutes % 60);
        pickers.addView(hours);
        TextView colon = new TextView(this);
        colon.setText("  :  ");
        colon.setTextSize(24);
        pickers.addView(colon);
        pickers.addView(mins);
        box.addView(pickers);
        save = () -> {
            hours.clearFocus();
            mins.clearFocus();
            minutes = Math.max(1, Math.min(300, hours.getValue() * 60 + mins.getValue()));
        };
        add(box, "고스트터치 검사 시작", true);
        add(box, "안 눌리는 곳 검사 (문지르기)", false);
        setContentView(box);
        if (getWindow().getInsetsController() != null) {
            getWindow().getInsetsController().show(WindowInsets.Type.systemBars());
        }
    }

    private void brightness(float value) {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = value;
        getWindow().setAttributes(lp);
    }

    private NumberPicker picker(int max, int value) {
        NumberPicker p = new NumberPicker(this);
        p.setMinValue(0);
        p.setMaxValue(max);
        p.setValue(value);
        return p;
    }

    private void add(LinearLayout box, String text, boolean ghost) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> {
            save.run();
            testing = true;
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            TouchView view = new TouchView(this, ghost, minutes * 60_000L);
            if (ghost) {
                // 긴 검사에 대비해 화면을 어둡게
                brightness(0.1f);
                FrameLayout root = new FrameLayout(this);
                root.addView(view);
                Button stop = new Button(this);
                stop.setText("검사 멈추고 앱 종료\n(1.5초 길게 누르기)");
                // 고스트터치로 꺼지지 않도록 길게 눌러야 종료
                Runnable exit = this::finishAndRemoveTask;
                stop.setOnTouchListener((b2, e) -> {
                    int action = e.getActionMasked();
                    if (action == MotionEvent.ACTION_DOWN) {
                        b2.postDelayed(exit, 1500);
                    } else if (action == MotionEvent.ACTION_UP
                            || action == MotionEvent.ACTION_CANCEL) {
                        b2.removeCallbacks(exit);
                    }
                    return false;
                });
                root.addView(stop, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
                setContentView(root);
            } else {
                setContentView(view);
            }
            WindowInsetsController c = getWindow().getInsetsController();
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            c.hide(WindowInsets.Type.systemBars());
        });
        box.addView(b);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (testing) showMenu();
        else super.onBackPressed();
    }
}
