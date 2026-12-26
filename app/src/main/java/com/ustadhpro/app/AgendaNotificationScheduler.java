package com.ustadhpro.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class AgendaNotificationScheduler {

    private static final String ACTION_TASK =
            "com.ustadhpro.app.AGENDA_TASK_REMINDER";

    private static final String ACTION_DAILY =
            "com.ustadhpro.app.AGENDA_DAILY_REMINDER";

    private static final int DAILY_MORNING_ID = 70001;
    private static final int DAILY_EVENING_ID = 210001;

    private final Context context;
    private final AlarmManager alarmManager;

    public AgendaNotificationScheduler(Context context) {
        this.context = context.getApplicationContext();

        alarmManager = (AlarmManager)
                this.context.getSystemService(Context.ALARM_SERVICE);
    }

    // إعادة جدولة جميع المهام والتنبيهات اليومية
    public void scheduleAll() {

        if (alarmManager == null) return;

        cancelAllTaskReminders();

        DatabaseHelper helper = new DatabaseHelper(context);
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id, title, task_date, start_time " +
                    "FROM agenda_tasks " +
                    "WHERE is_completed = 0 " +
                    "AND start_time IS NOT NULL " +
                    "AND TRIM(start_time) != ''",
                    null
            );

            while (cursor.moveToNext()) {

                long id = cursor.getLong(0);
                String title = cursor.getString(1);
                String date = cursor.getString(2);
                String time = cursor.getString(3);

                scheduleTask(id, title, date, time);
            }

        } finally {
            if (cursor != null) cursor.close();
            db.close();
            helper.close();
        }

        scheduleDailyReminders();
    }

    // جدولة تذكير مهمة واحدة قبلها بـ30 دقيقة
    public void scheduleTask(
            long taskId,
            String title,
            String taskDate,
            String startTime) {

        if (alarmManager == null || taskId <= 0) return;

        cancelTask(taskId);

        long triggerTime = getTaskTriggerTime(taskDate, startTime);

        if (triggerTime <= System.currentTimeMillis()) return;

        Intent intent = new Intent(context,
                AgendaNotificationReceiver.class);

        intent.setAction(ACTION_TASK);

        intent.putExtra(
                AgendaNotificationReceiver.EXTRA_TITLE,
                "تذكير بموعد مهمة"
        );

        intent.putExtra(
                AgendaNotificationReceiver.EXTRA_MESSAGE,
                title + " - تبدأ بعد 30 دقيقة"
        );

        intent.putExtra(
                "notification_id",
                getTaskRequestCode(taskId)
        );

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                getTaskRequestCode(taskId),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                PendingIntent.FLAG_IMMUTABLE
        );

        setAlarm(triggerTime, pendingIntent);
    }

    // إلغاء تذكير مهمة
    public void cancelTask(long taskId) {

        if (alarmManager == null || taskId <= 0) return;

        int requestCode = getTaskRequestCode(taskId);

        Intent intent = new Intent(context,
                AgendaNotificationReceiver.class);

        intent.setAction(ACTION_TASK);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE |
                PendingIntent.FLAG_IMMUTABLE
        );

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }

    // إلغاء جميع تذكيرات المهام قبل إعادة جدولتها
    private void cancelAllTaskReminders() {

        DatabaseHelper helper = new DatabaseHelper(context);
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id FROM agenda_tasks",
                    null
            );

            while (cursor.moveToNext()) {
                cancelTask(cursor.getLong(0));
            }

        } finally {
            if (cursor != null) cursor.close();
            db.close();
            helper.close();
        }
    }

    // جدولة التذكيرات اليومية
    public void scheduleDailyReminders() {

        scheduleDaily(
                7,
                0,
                DAILY_MORNING_ID,
                "ملخص الأجندة اليومية",
                "راجع مهامك ومواعيدك لهذا اليوم."
        );

        scheduleDaily(
                21,
                0,
                DAILY_EVENING_ID,
                "تذكير بمهام الغد",
                "راجع مهامك ومواعيدك المقررة ليوم غد."
        );
    }

    private void scheduleDaily(
            int hour,
            int minute,
            int requestCode,
            String title,
            String message) {

        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        Intent intent = new Intent(context,
                AgendaNotificationReceiver.class);

        intent.setAction(ACTION_DAILY);

        intent.putExtra(
                AgendaNotificationReceiver.EXTRA_TITLE,
                title
        );

        intent.putExtra(
                AgendaNotificationReceiver.EXTRA_MESSAGE,
                message
        );

        intent.putExtra("daily_hour", hour);
        intent.putExtra("daily_minute", minute);
        intent.putExtra("notification_id", requestCode);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                PendingIntent.FLAG_IMMUTABLE
        );

        setAlarm(calendar.getTimeInMillis(), pendingIntent);
    }

    // حساب وقت التنبيه قبل المهمة بـ30 دقيقة
    private long getTaskTriggerTime(
            String taskDate,
            String startTime) {

        try {
            SimpleDateFormat format =
                    new SimpleDateFormat(
                            "yyyy-MM-dd HH:mm",
                            Locale.US
                    );

            format.setLenient(false);

            Date date = format.parse(
                    taskDate + " " + startTime
            );

            if (date == null) return -1;

            return date.getTime() - (30L * 60L * 1000L);

        } catch (Exception e) {
            return -1;
        }
    }

    // ضبط التنبيه مع مراعاة صلاحية المنبهات الدقيقة
    private void setAlarm(
            long triggerTime,
            PendingIntent pendingIntent) {

        if (alarmManager == null) return;

        if (Build.VERSION.SDK_INT >= 31) {

            if (alarmManager.canScheduleExactAlarms()) {

                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                );

            } else {

                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                );
            }

        } else if (Build.VERSION.SDK_INT >= 23) {

            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );

        } else {

            alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );
        }
    }

    private int getTaskRequestCode(long taskId) {

        return (int) (taskId % 1000000000L) + 1000;
    }
}
