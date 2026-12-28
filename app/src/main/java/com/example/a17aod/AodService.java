package com.example.a17aod;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

public class AodService extends Service {
    static boolean running;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable show = () -> startActivity(
            new Intent(this, AodActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            handler.removeCallbacks(show);
            boolean off = Intent.ACTION_SCREEN_OFF.equals(intent.getAction());
            if (AodActivity.instance != null) {
                // AOD 중 전원 버튼 또는 잠금 해제: 닫고 다시 띄우지 않음
                AodActivity.instance.finish();
            } else if (off) {
                handler.postDelayed(show, 700);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                "aod", "AOD", NotificationManager.IMPORTANCE_MIN));
        Notification n = new Notification.Builder(this, "aod")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("AOD 실행 중")
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
        IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(receiver, filter);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(show);
        unregisterReceiver(receiver);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
