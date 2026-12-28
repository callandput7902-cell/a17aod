package com.example.a17aod;

import android.app.Notification;
import android.graphics.drawable.Icon;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 알림 내용은 읽지 않고 아이콘만 모읍니다 */
public class NotificationIcons extends NotificationListenerService {
    private static NotificationIcons instance;
    static Runnable onChange;

    static List<Icon> current() {
        Map<String, Icon> icons = new LinkedHashMap<>();
        if (instance != null) {
            try {
                StatusBarNotification[] active = instance.getActiveNotifications();
                Arrays.sort(active, Comparator.comparingLong(StatusBarNotification::getPostTime));
                for (StatusBarNotification n : active) {
                    Ranking ranking = new Ranking();
                    boolean quiet = instance.getCurrentRanking().getRanking(n.getKey(), ranking)
                            && ranking.getImportance() <= 1;
                    boolean ongoing = (n.getNotification().flags & Notification.FLAG_ONGOING_EVENT) != 0;
                    Icon icon = n.getNotification().getSmallIcon();
                    if (!quiet && !ongoing && icon != null
                            && !n.getPackageName().equals(instance.getPackageName())) {
                        icons.put(n.getPackageName(), icon);
                    }
                }
            } catch (SecurityException e) {
                // 권한이 막 해제된 경우
            }
        }
        return new ArrayList<>(icons.values());
    }

    private void changed() {
        if (onChange != null) onChange.run();
    }

    @Override
    public void onListenerConnected() {
        instance = this;
        changed();
    }

    @Override
    public void onListenerDisconnected() {
        instance = null;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification n) {
        changed();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification n) {
        changed();
    }
}
