package com.example.ghost;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private boolean testing;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        showMenu();
    }

    private void showMenu() {
        testing = false;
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
        add(box, "고스트터치 검사 (손 떼기 60초)", true);
        add(box, "안 눌리는 곳 검사 (문지르기)", false);
        setContentView(box);
        if (getWindow().getInsetsController() != null) {
            getWindow().getInsetsController().show(WindowInsets.Type.systemBars());
        }
    }

    private void add(LinearLayout box, String text, boolean ghost) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> {
            testing = true;
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            setContentView(new TouchView(this, ghost));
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
