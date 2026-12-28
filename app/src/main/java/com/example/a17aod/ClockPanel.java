package com.example.a17aod;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

/** AOD와 전체 화면 초시계가 함께 쓰는 시계·날짜·배터리 묶음 */
class ClockPanel extends LinearLayout {
    private final TextView battery;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent i) {
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            int percent = level * 100 / scale;
            if (status == BatteryManager.BATTERY_STATUS_CHARGING) {
                battery.setText("⚡ 충전 중 " + percent + "%");
            } else if (status == BatteryManager.BATTERY_STATUS_FULL) {
                battery.setText("⚡ 충전 완료 " + percent + "%");
            } else {
                battery.setText("배터리 " + percent + "%");
            }
        }
    };

    ClockPanel(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);

        TextClock time = new TextClock(context);
        time.setFormat12Hour("h:mm:ss");
        time.setFormat24Hour("HH:mm:ss");
        time.setTextSize(94);
        time.setTypeface(Typeface.create("sans-serif-condensed", Typeface.NORMAL));
        time.setFontFeatureSettings("tnum");
        float max = getResources().getDisplayMetrics().widthPixels * 0.9f;
        float width = time.getPaint().measureText("88:88:88");
        if (width > max) {
            time.setTextSize(TypedValue.COMPLEX_UNIT_PX, time.getTextSize() * max / width);
        }
        time.setTextColor(Color.LTGRAY);
        addView(time);

        TextClock date = new TextClock(context);
        date.setFormat12Hour("M월 d일 EEEE");
        date.setFormat24Hour("M월 d일 EEEE");
        date.setTextSize(23);
        date.setTextColor(Color.GRAY);
        addView(date);

        battery = new TextView(context);
        battery.setTextSize(18);
        battery.setPadding(0, (int) (16 * getResources().getDisplayMetrics().density), 0, 0);
        battery.setTextColor(Color.GRAY);
        addView(battery);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getContext().registerReceiver(receiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    @Override
    protected void onDetachedFromWindow() {
        getContext().unregisterReceiver(receiver);
        super.onDetachedFromWindow();
    }
}
