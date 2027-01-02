package com.example.autoclick;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("click", MODE_PRIVATE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(60, 120, 60, 60);

        slider(box, "터치 간격", "ms", "interval", 100, 5000, 1000);
        slider(box, "간격 변화", "%", "vary", 0, 50, 15);
        slider(box, "터치 구역 반지름", "dp", "radius", 10, 100, 30);

        button(box, "1. 접근성에서 '오토클리커' 켜기",
                () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        button(box, "2. 조작 버튼 띄우기", () -> {
            if (ClickService.instance == null) {
                Toast.makeText(this, "1번을 먼저 켜 주세요", Toast.LENGTH_SHORT).show();
                return;
            }
            ClickService.instance.show();
            moveTaskToBack(true);
        });

        TextView help = new TextView(this);
        help.setPadding(0, 40, 0, 0);
        help.setText("회색 원을 끌어 터치할 곳에 놓으세요.\n▶ 시작 · ■ 정지 · 버튼 3번 이상 연속 터치 종료\n"
                + "설정과 원 위치는 저장됩니다.");
        box.addView(help);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);
    }

    // 설정 화면으로 돌아오면 작동 정지
    @Override
    protected void onResume() {
        super.onResume();
        if (ClickService.instance != null) ClickService.instance.hide();
    }

    private void button(LinearLayout box, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
    }

    private void slider(LinearLayout box, String name, String unit, String key,
                        int min, int max, int initial) {
        TextView label = new TextView(this);
        label.setTextSize(17);
        label.setPadding(0, 30, 0, 10);
        SeekBar bar = new SeekBar(this);
        bar.setMin(min);
        bar.setMax(max);
        bar.setProgress(prefs.getInt(key, initial));
        label.setText(name + ": " + bar.getProgress() + unit);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                label.setText(name + ": " + value + unit);
                prefs.edit().putInt(key, value).apply();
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
    }
}
