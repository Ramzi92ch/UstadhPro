
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;

public class AgendaWeeklyView extends AppCompatActivity {

    private final int navy = Color.rgb(16, 27, 53);
    private final int deepBlue = Color.rgb(25, 52, 95);
    private final int royalBlue = Color.rgb(50, 108, 229);
    private final int gold = Color.rgb(217, 185, 120);
    private final int background = Color.rgb(244, 246, 250);
    private final int white = Color.WHITE;
    private final int green = Color.rgb(39, 155, 131);
    private final int muted = Color.rgb(137, 147, 165);
    private final int border = Color.rgb(233, 237, 244);

    private LinearLayout root;
    private LinearLayout daysContainer;
    private TextView weekTitle;

    private Calendar weekStart;

    private boolean landscape;

    private final HashMap<String, ArrayList<Task>> tasksByDate =
            new HashMap<>();

    private static final String[] DAY_NAMES = {
            "الأحد",
            "الإثنين",
            "الثلاثاء",
            "الأربعاء",
            "الخميس",
            "الجمعة",
            "السبت"
    };

    private static class Task {
        long id;
        String title;
        String date;
        String startTime;
        String endTime;
        String school;
        String notes;
        boolean completed;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;

        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);

        weekStart = Calendar.getInstance();
        setSundayStart(weekStart);

        buildScreen();
        loadWeek();
    }

    // =========================================
    // BUILD SCREEN
    // =========================================

    private void buildScreen() {

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(background);

        root.addView(createHeader());
        root.addView(createWeekNavigation());

        if (!landscape) {

            TextView hint = text(
                    "اسحب أفقياً للتنقل بين أيام الأسبوع",
                    11,
                    muted,
                    false
            );

            hint.setGravity(Gravity.CENTER);
            hint.setPadding(10, dp(10), 10, dp(10));

            root.addView(hint);
        }

        HorizontalScrollView horizontal =
                new HorizontalScrollView(this);

        horizontal.setHorizontalScrollBarEnabled(false);
        horizontal.setFillViewport(true);

        daysContainer = new LinearLayout(this);
        daysContainer.setOrientation(LinearLayout.HORIZONTAL);
        daysContainer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        if (landscape) {
            daysContainer.setPadding(dp(2), dp(2), dp(2), dp(2));
        } else {
            daysContainer.setPadding(
                    dp(10), dp(5), dp(10), dp(15)
            );
        }

        horizontal.addView(
                daysContainer,
                new HorizontalScrollView.LayoutParams(
                        landscape ? -1 : -2,
                        -2
                )
        );

        if (landscape) {
            horizontal.setFillViewport(true);
        }

        ScrollView vertical = new ScrollView(this);
        vertical.setFillViewport(true);
        vertical.setVerticalScrollBarEnabled(false);
        vertical.addView(horizontal);

        root.addView(
                vertical,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1
                )
        );

        setContentView(root);
    }

    // =========================================
    // HEADER
    // =========================================

    private View createHeader() {

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(
                landscape
                        ? LinearLayout.HORIZONTAL
                        : LinearLayout.VERTICAL
        );

        header.setGravity(Gravity.CENTER_VERTICAL);

        if (landscape) {

            header.setPadding(
                    dp(10), dp(4), dp(10), dp(4)
            );

            header.setBackground(
                    gradient(navy, deepBlue, 0)
            );

            TextView brand = text(
                    "U",
                    17,
                    gold,
                    true
            );

            brand.setGravity(Gravity.CENTER);
            header.addView(
                    brand,
                    new LinearLayout.LayoutParams(
                            dp(30),
                            -1
                    )
            );

            TextView title = text(
                    "الجدول الأسبوعي",
                    15,
                    white,
                    true
            );

            title.setGravity(Gravity.CENTER_VERTICAL);

            LinearLayout.LayoutParams titleParams =
                    new LinearLayout.LayoutParams(
                            0,
                            -1,
                            1
                    );

            titleParams.setMargins(dp(8), 0, 0, 0);
            header.addView(title, titleParams);

            TextView subtitle = text(
                    "USTADHPRO",
                    9,
                    gold,
                    true
            );

            subtitle.setGravity(Gravity.CENTER);
            header.addView(subtitle);

            header.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            -1,
                            dp(42)
                    )
            );

        } else {

            header.setPadding(
                    dp(20),
                    dp(20),
                    dp(20),
                    dp(20)
            );

            header.setBackground(
                    gradient(navy, royalBlue, 24)
            );

            header.setElevation(dp(4));

            TextView brand = text(
                    "USTADHPRO",
                    12,
                    gold,
                    true
            );

            brand.setLetterSpacing(0.12f);

            TextView title = text(
                    "الجدول الأسبوعي",
                    23,
                    white,
                    true
            );

            addSpace(header, 8);
            header.addView(brand);
            addSpace(header, 8);
            header.addView(title);

            TextView subtitle = text(
                    "نظرة منظمة على مهامك ومواعيدك",
                    12,
                    Color.rgb(220, 229, 244),
                    false
            );

            addSpace(header, 6);
            header.addView(subtitle);
        }

        return header;
    }

    // =========================================
    // WEEK NAVIGATION
    // =========================================

    private View createWeekNavigation() {

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        if (landscape) {

            box.setPadding(
                    dp(5), dp(3), dp(5), dp(3)
            );

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

            TextView previous = button("‹ السابق", navy);
            TextView next = button("التالي ›", royalBlue);
            TextView today = button("اليوم", deepBlue);

            weekTitle = text(
                    "",
                    10,
                    navy,
                    true
            );

            weekTitle.setGravity(Gravity.CENTER);

            LinearLayout.LayoutParams titleParams =
                    new LinearLayout.LayoutParams(
                            0,
                            -1,
                            1
                    );

            titleParams.setMargins(dp(3), 0, dp(3), 0);

            row.addView(previous);
            row.addView(weekTitle, titleParams);
            row.addView(today);
            row.addView(next);

            previous.setOnClickListener(v -> {
                weekStart.add(Calendar.DAY_OF_MONTH, -7);
                loadWeek();
            });

            next.setOnClickListener(v -> {
                weekStart.add(Calendar.DAY_OF_MONTH, 7);
                loadWeek();
            });

            today.setOnClickListener(v -> {
                weekStart = Calendar.getInstance();
                setSundayStart(weekStart);
                loadWeek();
            });

            box.addView(
                    row,
                    new LinearLayout.LayoutParams(
                            -1,
                            dp(34)
                    )
            );

        } else {

            box.setPadding(
                    dp(14), dp(14), dp(14), dp(5)
            );

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

            TextView previous = button(
                    "الأسبوع السابق",
                    navy
            );

            TextView next = button(
                    "الأسبوع التالي",
                    royalBlue
            );

            weekTitle = text(
                    "",
                    12,
                    navy,
                    true
            );

            weekTitle.setGravity(Gravity.CENTER);

            weekTitle.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            0,
                            -2,
                            1
                    )
            );

            previous.setOnClickListener(v -> {
                weekStart.add(Calendar.DAY_OF_MONTH, -7);
                loadWeek();
            });

            next.setOnClickListener(v -> {
                weekStart.add(Calendar.DAY_OF_MONTH, 7);
                loadWeek();
            });

            row.addView(previous);
            row.addView(weekTitle);
            row.addView(next);

            box.addView(row);

            TextView today = button(
                    "العودة إلى الأسبوع الحالي",
                    deepBlue
            );

            LinearLayout.LayoutParams todayParams =
                    new LinearLayout.LayoutParams(
                            -1,
                            dp(42)
                    );

            todayParams.topMargin = dp(10);

            today.setOnClickListener(v -> {
                weekStart = Calendar.getInstance();
                setSundayStart(weekStart);
                loadWeek();
            });

            box.addView(today, todayParams);
        }

        return box;
    }

    // =========================================
    // LOAD WEEK
    // =========================================

    private void loadWeek() {

        tasksByDate.clear();

        Calendar end = (Calendar) weekStart.clone();
        end.add(Calendar.DAY_OF_MONTH, 6);

        String startDate = dateKey(weekStart);
        String endDate = dateKey(end);

        SimpleDateFormat display =
                new SimpleDateFormat(
                        "dd/MM/yyyy",
                        Locale.US
                );

        weekTitle.setText(
                display.format(weekStart.getTime()) +
                " - " +
                display.format(end.getTime())
        );

        DatabaseHelper helper = new DatabaseHelper(this);
        Cursor cursor = null;

        try {

            SQLiteDatabase db = helper.getReadableDatabase();

            cursor = db.rawQuery(
                    "SELECT a.id, a.title, a.task_date, " +
                    "a.start_time, a.end_time, a.notes, " +
                    "a.is_completed, COALESCE(s.name, '') " +
                    "FROM agenda_tasks a " +
                    "LEFT JOIN schools s ON a.school_id = s.id " +
                    "WHERE a.task_date BETWEEN ? AND ? " +
                    "ORDER BY a.task_date ASC, " +
                    "CASE WHEN a.start_time IS NULL " +
                    "OR TRIM(a.start_time) = '' " +
                    "THEN 1 ELSE 0 END, " +
                    "a.start_time ASC, a.id ASC",
                    new String[]{startDate, endDate}
            );

            while (cursor.moveToNext()) {

                Task task = new Task();

                task.id = cursor.getLong(0);
                task.title = cursor.getString(1);
                task.date = cursor.getString(2);
                task.startTime = cursor.getString(3);
                task.endTime = cursor.getString(4);
                task.notes = cursor.getString(5);
                task.completed = cursor.getInt(6) == 1;
                task.school = cursor.getString(7);

                ArrayList<Task> list =
                        tasksByDate.get(task.date);

                if (list == null) {
                    list = new ArrayList<>();
                    tasksByDate.put(task.date, list);
                }

                list.add(task);
            }

        } catch (Exception e) {

            showDatabaseError();

        } finally {

            if (cursor != null) cursor.close();
            helper.close();
        }

        renderDays();
    }

    // =========================================
    // RENDER DAYS
    // =========================================

    private void renderDays() {

        daysContainer.removeAllViews();

        Calendar day = (Calendar) weekStart.clone();
        Calendar today = Calendar.getInstance();

        for (int i = 0; i < 7; i++) {

            String key = dateKey(day);

            ArrayList<Task> tasks = tasksByDate.get(key);

            if (tasks == null) {
                tasks = new ArrayList<>();
            }

            boolean isToday = dateKey(today).equals(key);

            View column = createDayColumn(
                    DAY_NAMES[i],
                    day.get(Calendar.DAY_OF_MONTH),
                    tasks,
                    isToday
            );

            if (landscape) {

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                0,
                                -1,
                                1
                        );

                params.setMargins(
                        dp(1), dp(1), dp(1), dp(1)
                );

                daysContainer.addView(column, params);

            } else {

                daysContainer.addView(column);
            }

            day.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    // =========================================
    // DAY COLUMN
    // =========================================

    private View createDayColumn(
            String dayName,
            int dayNumber,
            ArrayList<Task> tasks,
            boolean isToday) {

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);

        if (landscape) {
            column.setPadding(
                    dp(2), dp(3), dp(2), dp(3)
            );
        } else {
            column.setPadding(
                    dp(9), dp(10), dp(9), dp(10)
            );
        }

        column.setBackground(shape(white, landscape ? 8 : 19));
        column.setElevation(landscape ? 0 : dp(2));

        if (!landscape) {

            LinearLayout.LayoutParams columnParams =
                    new LinearLayout.LayoutParams(
                            dp(158),
                            -2
                    );

            columnParams.setMargins(
                    dp(5), dp(3), dp(5), dp(3)
            );

            column.setLayoutParams(columnParams);
        }

        LinearLayout dayHeader = new LinearLayout(this);
        dayHeader.setOrientation(
                landscape
                        ? LinearLayout.HORIZONTAL
                        : LinearLayout.VERTICAL
        );

        dayHeader.setGravity(Gravity.CENTER);
        dayHeader.setPadding(
                dp(2),
                landscape ? dp(3) : dp(10),
                dp(2),
                landscape ? dp(3) : dp(10)
        );

        dayHeader.setBackground(
                shape(
                        isToday ? navy : Color.rgb(242, 245, 251),
                        landscape ? 6 : 14
                )
        );

        TextView name = text(
                dayName,
                landscape ? 8 : 13,
                isToday ? gold : navy,
                true
        );

        name.setGravity(Gravity.CENTER);

        TextView number = text(
                String.valueOf(dayNumber),
                landscape ? 10 : 22,
                isToday ? white : royalBlue,
                true
        );

        number.setGravity(Gravity.CENTER);

        dayHeader.addView(name);

        if (!landscape) {
            addSpace(dayHeader, 3);
        }

        dayHeader.addView(number);
        column.addView(dayHeader);

        TextView count = text(
                tasks.size() + " مهمة",
                landscape ? 7 : 10,
                muted,
                false
        );

        count.setGravity(Gravity.CENTER);

        count.setPadding(
                0,
                landscape ? dp(2) : dp(9),
                0,
                landscape ? dp(2) : dp(9)
        );

        column.addView(count);

        if (tasks.isEmpty()) {

            TextView empty = text(
                    "لا توجد مهام",
                    landscape ? 7 : 11,
                    muted,
                    false
            );

            empty.setGravity(Gravity.CENTER);
            empty.setPadding(
                    dp(1),
                    landscape ? dp(5) : dp(20),
                    dp(1),
                    landscape ? dp(5) : dp(20)
            );

            column.addView(empty);

        } else {

            for (Task task : tasks) {

                column.addView(createTaskCard(task));

                if (!landscape) {
                    addSpace(column, 8);
                } else {
                    addSpace(column, 2);
                }
            }
        }

        return column;
    }

    // =========================================
    // TASK CARD
    // =========================================

    private View createTaskCard(Task task) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);

        if (landscape) {

            card.setPadding(
                    dp(3), dp(3), dp(3), dp(3)
            );

        } else {

            card.setPadding(
                    dp(10), dp(11), dp(10), dp(11)
            );
        }

        int accent = task.completed ? green : royalBlue;

        card.setBackground(
                borderedShape(
                        task.completed
                                ? Color.rgb(240, 250, 247)
                                : Color.rgb(246, 248, 253),
                        accent,
                        landscape ? 5 : 14
                )
        );

        TextView status = text(
                task.completed ? "✓" : "●",
                landscape ? 7 : 9,
                accent,
                true
        );

        card.addView(status);

        if (!landscape) {
            addSpace(card, 7);
        }

        TextView title = text(
                safe(task.title),
                landscape ? 8 : 13,
                task.completed ? green : navy,
                true
        );

        if (landscape) {
            title.setMaxLines(3);
            title.setGravity(Gravity.RIGHT);
        }

        card.addView(title);

        String time = formatTime(task);

        if (!time.isEmpty()) {

            TextView timeView = text(
                    time,
                    landscape ? 7 : 10,
                    royalBlue,
                    true
            );

            card.addView(timeView);
        }

        if (!safe(task.school).isEmpty()) {

            TextView school = text(
                    safe(task.school),
                    landscape ? 7 : 10,
                    muted,
                    false
            );

            if (landscape) {
                school.setMaxLines(2);
            }

            card.addView(school);
        }

        if (!landscape) {

            TextView details = text(
                    "التفاصيل  ‹",
                    10,
                    royalBlue,
                    true
            );

            details.setGravity(Gravity.END);
            details.setPadding(0, dp(10), 0, 0);

            card.addView(details);
        }

        card.setClickable(true);
        card.setFocusable(true);

        card.setOnClickListener(v -> showTaskDetails(task));

        return card;
    }

    // =========================================
    // TASK DETAILS
    // =========================================

    private void showTaskDetails(Task task) {

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(5), dp(8), dp(5));
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        addDetail(content, "عنوان المهمة", task.title);
        addDetail(content, "التاريخ", task.date);

        String time = formatTime(task);

        addDetail(
                content,
                "الوقت",
                time.isEmpty() ? "غير محدد" : time
        );

        if (!safe(task.school).isEmpty()) {
            addDetail(content, "المؤسسة", task.school);
        }

        if (!safe(task.notes).isEmpty()) {
            addDetail(content, "الملاحظات", task.notes);
        }

        addDetail(
                content,
                "الحالة",
                task.completed ? "مكتملة" : "غير مكتملة"
        );

        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);

        new AlertDialog.Builder(this)
                .setTitle("تفاصيل المهمة")
                .setView(scroll)
                .setPositiveButton("إغلاق", null)
                .show();
    }

    private void addDetail(
            LinearLayout parent,
            String label,
            String value) {

        TextView heading = text(
                label,
                11,
                royalBlue,
                true
        );

        TextView content = text(
                safe(value),
                13,
                navy,
                false
        );

        content.setPadding(0, dp(4), 0, dp(5));

        parent.addView(heading);
        parent.addView(content);

        View line = new View(this);
        line.setBackgroundColor(border);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(1)
                );

        params.bottomMargin = dp(10);

        parent.addView(line, params);
    }

    // =========================================
    // HELPERS
    // =========================================

    private void setSundayStart(Calendar calendar) {

        int day = calendar.get(Calendar.DAY_OF_WEEK);

        calendar.add(
                Calendar.DAY_OF_MONTH,
                -(day - Calendar.SUNDAY)
        );

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private String dateKey(Calendar calendar) {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }

    private String formatTime(Task task) {

        String start = safe(task.startTime);
        String end = safe(task.endTime);

        if (start.isEmpty() && end.isEmpty()) {
            return "";
        }

        if (start.isEmpty()) return end;
        if (end.isEmpty()) return start;

        return start + " - " + end;
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold) {

        TextView view = new TextView(this);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.RIGHT);
        view.setIncludeFontPadding(false);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private TextView button(String title, int color) {

        TextView view = text(
                title,
                landscape ? 8 : 10,
                white,
                true
        );

        view.setGravity(Gravity.CENTER);

        view.setPadding(
                dp(landscape ? 5 : 9),
                dp(landscape ? 5 : 11),
                dp(landscape ? 5 : 9),
                dp(landscape ? 5 : 11)
        );

        view.setBackground(shape(color, 12));
        view.setClickable(true);
        view.setFocusable(true);

        return view;
    }

    private GradientDrawable shape(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private GradientDrawable borderedShape(
            int color,
            int strokeColor,
            int radius) {

        GradientDrawable drawable = shape(color, radius);
        drawable.setStroke(dp(1), strokeColor);

        return drawable;
    }

    private GradientDrawable gradient(
            int first,
            int second,
            int radius) {

        GradientDrawable drawable =
                new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{first, second}
                );

        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private void addSpace(LinearLayout parent, int height) {

        parent.addView(
                new View(this),
                new LinearLayout.LayoutParams(
                        1,
                        dp(height)
                )
        );
    }

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    private void showDatabaseError() {

        ToastMessage.show(
                this,
                "تعذر تحميل مهام هذا الأسبوع"
        );
    }
// =========================================
    // SIMPLE TOAST
    // =========================================

    private static class ToastMessage {

        static void show(
                android.content.Context context,
                String message) {

            android.widget.Toast.makeText(
                    context,
                    message,
                    android.widget.Toast.LENGTH_LONG
            ).show();
        }
    }
}

 
