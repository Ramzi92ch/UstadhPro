package com.ustadhpro.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AgendaNotificationScheduler {

    private static final String ACTION_TASK =
            "com.ustadhpro.app.AGENDA_TASK_REMINDER";

    private static final String ACTION_DAILY =
            "com.ustadhpro.app.AGENDA_DAILY_REMINDER";

    private static final int DAILY_MORNING_ID = 70001;
    private static final int DAILY_EVENING_ID = 210001;

    private static final String PREFS =
            "ustadhpro_agenda_notifications";

    private static final String MORNING_ENABLED = "morning_enabled";
    private static final String EVENING_ENABLED = "evening_enabled";
    private static final String MORNING_HOUR = "morning_hour";
    private static final String MORNING_MINUTE = "morning_minute";
    private static final String EVENING_HOUR = "evening_hour";
    private static final String EVENING_MINUTE = "evening_minute";
    private static final String LEAD_MINUTES = "lead_minutes";

    private final Context context;
    private final AlarmManager alarmManager;
    private final SharedPreferences preferences;

    public AgendaNotificationScheduler(Context context) {

        this.context = context.getApplicationContext();

        alarmManager = (AlarmManager)
                this.context.getSystemService(Context.ALARM_SERVICE);

        preferences = this.context.getSharedPreferences(
                PREFS,
                Context.MODE_PRIVATE
        );
    }

    // ==============================
    // قراءة الإعدادات
    // ==============================

    public boolean isMorningEnabled() {
        return preferences.getBoolean(MORNING_ENABLED, true);
    }

    public boolean isEveningEnabled() {
        return preferences.getBoolean(EVENING_ENABLED, true);
    }

    public int getMorningHour() {
        return preferences.getInt(MORNING_HOUR, 7);
    }

    public int getMorningMinute() {
        return preferences.getInt(MORNING_MINUTE, 0);
    }

    public int getEveningHour() {
        return preferences.getInt(EVENING_HOUR, 21);
    }

    public int getEveningMinute() {
        return preferences.getInt(EVENING_MINUTE, 0);
    }

    public int getLeadMinutes() {
        return preferences.getInt(LEAD_MINUTES, 30);
    }

    // ==============================
    // حفظ الإعدادات
    // ==============================

    public void saveReminderSettings(
            boolean morningEnabled,
            int morningHour,
            int morningMinute,
            boolean eveningEnabled,
            int eveningHour,
            int eveningMinute,
            int leadMinutes) {

        if (morningHour < 0 || morningHour > 23 ||
                eveningHour < 0 || eveningHour > 23 ||
                morningMinute < 0 || morningMinute > 59 ||
                eveningMinute < 0 || eveningMinute > 59 ||
                leadMinutes < 0 || leadMinutes > 1440) {
            return;
        }

        preferences.edit()
                .putBoolean(MORNING_ENABLED, morningEnabled)
                .putInt(MORNING_HOUR, morningHour)
                .putInt(MORNING_MINUTE, morningMinute)
                .putBoolean(EVENING_ENABLED, eveningEnabled)
                .putInt(EVENING_HOUR, eveningHour)
                .putInt(EVENING_MINUTE, eveningMinute)
                .putInt(LEAD_MINUTES, leadMinutes)
                .apply();

        scheduleAll();
    }

    // ==============================
    // إعادة جدولة جميع التنبيهات
    // ==============================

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

    // ==============================
    // تذكير المهمة
    // ==============================

    public void scheduleTask(
            long taskId,
            String title,
            String taskDate,
            String startTime) {

        if (alarmManager == null || taskId <= 0) return;

        cancelTask(taskId);

        if (startTime == null || startTime.trim().isEmpty()) {
            return;
        }

        int leadMinutes = getLeadMinutes();

        if (leadMinutes <= 0) return;

        long triggerTime = getTaskTriggerTime(
                taskDate,
                startTime,
                leadMinutes
        );

        if (triggerTime <= System.currentTimeMillis()) return;

        Intent intent = new Intent(
                context,
                AgendaNotificationReceiver.class
        );

        intent.setAction(ACTION_TASK);

        intent.putExtra(
                AgendaNotificationReceiver.EXTRA_TITLE,
                "تذكير بموعد مهمة"
        );

        intent.putExtra(
                AgendaNotificationReceiver.EXTRA_MESSAGE,
                title + " - تبدأ بعد " + leadMinutes + " دقيقة"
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

    public void cancelTask(long taskId) {

        if (alarmManager == null || taskId <= 0) return;

        int requestCode = getTaskRequestCode(taskId);

        Intent intent = new Intent(
                context,
                AgendaNotificationReceiver.class
        );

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

    // ==============================
    // التذكيرات اليومية
    // ==============================

    public void scheduleDailyReminders() {

        cancelDaily(DAILY_MORNING_ID);
        cancelDaily(DAILY_EVENING_ID);

        if (isMorningEnabled()) {

            scheduleDaily(
                    getMorningHour(),
                    getMorningMinute(),
                    DAILY_MORNING_ID,
                    "ملخص الأجندة اليومية",
                    "راجع مهامك ومواعيدك لهذا اليوم."
            );
        }

        if (isEveningEnabled()) {

            scheduleDaily(
                    getEveningHour(),
                    getEveningMinute(),
                    DAILY_EVENING_ID,
                    "تذكير بمهام الغد",
                    "راجع مهامك ومواعيدك المقررة ليوم غد."
            );
        }
    }

    private void scheduleDaily(
            int hour,
            int minute,
            int requestCode,
            String title,
            String message) {

        if (alarmManager == null) return;

        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        Intent intent = new Intent(
                context,
                AgendaNotificationReceiver.class
        );

        intent.setAction(ACTION_DAILY);

        intent.putExtra(
                AgendaNotificationReceiver.EXTRA_TITLE,
                title
        );

        intent.putExtra(
                AgendaNotificationReceiver.EXTRA_MESSAGE,
                message
        );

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

    private void cancelDaily(int requestCode) {

        if (alarmManager == null) return;

        Intent intent = new Intent(
                context,
                AgendaNotificationReceiver.class
        );

        intent.setAction(ACTION_DAILY);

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

    // ==============================
    // حساب وقت التنبيه
    // ==============================

    private long getTaskTriggerTime(
            String taskDate,
            String startTime,
            int leadMinutes) {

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

            return date.getTime() -
                    (leadMinutes * 60L * 1000L);

        } catch (Exception e) {

            return -1;
        }
    }

    // ==============================
    // ضبط المنبه
    // ==============================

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
