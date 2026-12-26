package com.ustadhpro.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

public class AgendaNotificationReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "ustadhpro_agenda";
    public static final String EXTRA_TITLE = "task_title";
    public static final String EXTRA_MESSAGE = "task_message";

    private static final String ACTION_DAILY =
            "com.ustadhpro.app.AGENDA_DAILY_REMINDER";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (context == null || intent == null) return;

        // إعادة جدولة التذكيرات اليومية عند وصول أحدها
        if (ACTION_DAILY.equals(intent.getAction())) {
            new AgendaNotificationScheduler(context)
                    .scheduleDailyReminders();
        }

        if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        String title = intent.getStringExtra(EXTRA_TITLE);
        String message = intent.getStringExtra(EXTRA_MESSAGE);

        if (title == null || title.trim().isEmpty()) {
            title = "تذكير من الأجندة اليومية";
        }

        if (message == null || message.trim().isEmpty()) {
            message = "لديك مهمة مجدولة.";
        }

        NotificationManager manager =
                (NotificationManager) context.getSystemService(
                        Context.NOTIFICATION_SERVICE
                );

        if (manager == null) return;

        createChannel(manager);

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                7001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                PendingIntent.FLAG_IMMUTABLE
        );

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
        }

        Notification notification = builder
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new Notification.BigTextStyle().bigText(message))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(Notification.PRIORITY_HIGH)
                .build();

        int notificationId = intent.getIntExtra(
                "notification_id", 7001
        );

        manager.notify(notificationId, notification);
    }

    private void createChannel(NotificationManager manager) {

        if (Build.VERSION.SDK_INT >= 26) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "تذكيرات الأجندة اليومية",
                    NotificationManager.IMPORTANCE_HIGH
            );

            channel.setDescription(
                    "تذكيرات المهام والمواعيد في UstadhPro"
            );

            manager.createNotificationChannel(channel);
        }
    }
}
