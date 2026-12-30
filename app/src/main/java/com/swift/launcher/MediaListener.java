package com.swift.launcher;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class MediaListener extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification n) {}
    @Override public void onNotificationRemoved(StatusBarNotification n) {}
}
