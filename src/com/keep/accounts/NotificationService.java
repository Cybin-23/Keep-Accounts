package com.keep.accounts;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/** 通知服务：点击通知打开主界面 */
public final class NotificationService {

    public static void notify(Context c, String channel, String title, String msg) {
        try {
            int requestCode = (int) (System.currentTimeMillis() % 100000);
            Intent i = new Intent(c, MainActivity.class);
            i.setPackage(c.getPackageName());
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, requestCode, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = new Notification.Builder(c, channel)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(title)
                    .setContentText(msg)
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.notify(requestCode, b.build());
        } catch (Exception ignored) {}
    }

    private NotificationService() {}
}
