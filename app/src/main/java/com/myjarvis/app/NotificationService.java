package com.myjarvis.app;

import android.app.Notification;
import android.content.pm.PackageManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** "Notification padho" bolne par hi padhta hai. Kuch save ya bahar nahi bhejta. */
public class NotificationService extends NotificationListenerService {
    static NotificationService instance;

    @Override
    public void onListenerConnected() {
        instance = this;
    }

    @Override
    public void onListenerDisconnected() {
        instance = null;
    }

    String summary() {
        StringBuilder text = new StringBuilder();
        int count = 0;
        try {
            for (StatusBarNotification n : getActiveNotifications()) {
                Notification note = n.getNotification();
                if (n.getPackageName().equals(getPackageName()) || n.isOngoing()
                        || (note.flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
                CharSequence title = note.extras.getCharSequence(Notification.EXTRA_TITLE);
                CharSequence body = note.extras.getCharSequence(Notification.EXTRA_TEXT);
                if (title == null && body == null) continue;
                String app = n.getPackageName();
                try {
                    PackageManager pm = getPackageManager();
                    app = pm.getApplicationLabel(pm.getApplicationInfo(app, 0)).toString();
                } catch (PackageManager.NameNotFoundException ignored) {
                    // package naam hi bol denge
                }
                String line = (body == null ? "" : body.toString());
                // OTP ko zor se mat padho
                if ((title + " " + line).matches("(?is).*(otp|one.time|verification code|ओटीपी).*")) {
                    line = "एक OTP आया है, वो मैं ज़ोर से नहीं पढ़ूँगी।";
                }
                text.append(app).append(" से ").append(title == null ? "" : title).append(": ")
                        .append(line.length() > 120 ? line.substring(0, 120) : line).append("। ");
                if (++count == 5) break;
            }
        } catch (SecurityException e) {
            return "Notification पढ़ने की अनुमति नहीं है।";
        }
        return count == 0 ? "कोई नया notification नहीं है।" : text.toString();
    }
}
