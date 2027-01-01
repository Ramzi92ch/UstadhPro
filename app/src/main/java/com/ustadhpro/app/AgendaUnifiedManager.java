package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.res.Configuration;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AgendaUnifiedManager {

    private final Context context;
    private final DatabaseHelper dbHelper;
    private final AgendaNotificationScheduler notificationScheduler;

    private AlertDialog dialog;

    private LinearLayout root;
    private LinearLayout content;
    private LinearLayout filterBar;

    private ReliableVerticalScrollView mainScroll;

    private Button dailyTab;
    private Button weeklyTab;
    private Button addButton;

    private static final int DAILY = 0;
    private static final int WEEKLY = 1;

    private static final int FILTER_ALL = 0;
    private static final int FILTER_TODAY = 1;
    private static final int FILTER_WEEK = 2;
    private static final int FILTER_MONTH = 3;

    private static final int REPEAT_NONE = 0;
    private static final int REPEAT_DAILY = 1;
    private static final int REPEAT_WEEKLY = 2;

    private int currentView = DAILY;
    private int dailyFilter = FILTER_TODAY;

    private Calendar selectedWeek;
    private long selectedSchoolId = -1;

    private static final int NAVY = Color.rgb(16, 27, 53);
    private static final int DEEP_BLUE = Color.rgb(25, 52, 95);
    private static final int ROYAL_BLUE = Color.rgb(50, 108, 229);
    private static final int GOLD = Color.rgb(217, 185, 120);
    private static final int BACKGROUND = Color.rgb(244, 246, 250);
    private static final int GREEN = Color.rgb(39, 155, 131);
    private static final int RED = Color.rgb(211, 106, 106);
    private static final int WHITE = Color.WHITE;
    private static final int MUTED = Color.rgb(115, 125, 145);
    private static final int BORDER = Color.rgb(225, 230, 238);

    private static class AgendaTask {
        long id;
        long seriesId = -1;
        long schoolId = -1;

        String title = "";
        String date = "";
        String start = "";
        String end = "";
        String school = "";
        String notes = "";

        boolean completed;
    }

    private static class AgendaSeries {
        long id;
        long schoolId = -1;

        String title = "";
        String startDate = "";
        String endDate = "";
        String startTime = "";
        String endTime = "";
        String weekDays = "";
        String notes = "";

        int repeatType;
        boolean active;
    }

    public AgendaUnifiedManager(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
        this.notificationScheduler = new AgendaNotificationScheduler(context);

        selectedWeek = Calendar.getInstance();
        setSundayStart(selectedWeek);
    }

    private boolean isLandscape() {
        return context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
    }

    public void show() {
        buildMainWindow();

        dialog = new AlertDialog.Builder(context)
                .setView(root)
                .create();

        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(
                    android.R.color.transparent
            );
            dialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
        }

        renderContent();
    }

    private void buildMainWindow() {
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(BACKGROUND);
        root.setPadding(dp(10), dp(8), dp(10), dp(8));

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER);
        header.setPadding(dp(12), dp(10), dp(12), dp(10));
        header.setBackground(rounded(NAVY, dp(18), GOLD));

        TextView title = new TextView(context);
        title.setText("الأجندة اليومية");
        title.setTextColor(WHITE);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);

        TextView subtitle = new TextView(context);
        subtitle.setText("تنظيم ومتابعة المهام والمواعيد");
        subtitle.setTextColor(GOLD);
        subtitle.setTextSize(12);
        subtitle.setGravity(Gravity.CENTER);

        header.addView(title);
        header.addView(subtitle);

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout tabs = new LinearLayout(context);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER);
        tabs.setPadding(0, dp(8), 0, dp(6));

        dailyTab = button("العرض اليومي", DEEP_BLUE, WHITE);
        weeklyTab = button("الجدول الأسبوعي", DEEP_BLUE, WHITE);

        LinearLayout.LayoutParams tabParams =
                new LinearLayout.LayoutParams(0, dp(42), 1);

        tabParams.setMargins(dp(3), 0, dp(3), 0);

        tabs.addView(dailyTab, tabParams);
        tabs.addView(weeklyTab, tabParams);

        root.addView(tabs);

        filterBar = new LinearLayout(context);
        filterBar.setOrientation(LinearLayout.HORIZONTAL);
        filterBar.setGravity(Gravity.CENTER);
        filterBar.setPadding(0, dp(2), 0, dp(5));

        root.addView(filterBar);

        mainScroll = new ReliableVerticalScrollView(context);
        mainScroll.setFillViewport(true);
        mainScroll.setVerticalScrollBarEnabled(true);
        mainScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        content.setPadding(dp(2), dp(3), dp(2), dp(8));

        mainScroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        root.addView(mainScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1
        ));

        addButton = button("＋ إضافة مهمة", ROYAL_BLUE, WHITE);
        addButton.setTextSize(15);
        addButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        addButton.setOnClickListener(v -> showTaskForm(null, false));

        LinearLayout.LayoutParams addParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(48)
                );

        addParams.setMargins(0, dp(6), 0, 0);
        root.addView(addButton, addParams);

        dailyTab.setOnClickListener(v -> {
            currentView = DAILY;
            renderContent();
        });

        weeklyTab.setOnClickListener(v -> {
            currentView = WEEKLY;
            renderContent();
        });
    }

    private void renderContent() {
        if (content == null) return;

        content.removeAllViews();
        filterBar.removeAllViews();

        dailyTab.setBackground(rounded(
                currentView == DAILY ? ROYAL_BLUE : DEEP_BLUE,
                dp(12),
                currentView == DAILY ? GOLD : BORDER
        ));

        weeklyTab.setBackground(rounded(
                currentView == WEEKLY ? ROYAL_BLUE : DEEP_BLUE,
                dp(12),
                currentView == WEEKLY ? GOLD : BORDER
        ));

        if (currentView == DAILY) {
            renderDailyFilters();
            renderDaily();
        } else {
            renderWeekly();
        }
    }

    private void renderDailyFilters() {
        String[] names = {
                "الكل",
                "اليوم",
                "هذا الأسبوع",
                "هذا الشهر"
        };

        for (int i = 0; i < names.length; i++) {
            final int filter = i;

            Button b = button(
                    names[i],
                    dailyFilter == filter ? ROYAL_BLUE : WHITE,
                    dailyFilter == filter ? WHITE : DEEP_BLUE
            );

            b.setTextSize(11);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, dp(36), 1);

            params.setMargins(dp(2), 0, dp(2), 0);

            filterBar.addView(b, params);

            b.setOnClickListener(v -> {
                dailyFilter = filter;
                renderContent();
            });
        }
    }

    private void renderDaily() {
        Calendar today = normalizeDate(Calendar.getInstance());

        Calendar through = (Calendar) today.clone();
        through.add(Calendar.DAY_OF_YEAR, 365);

        ensureOccurrencesThrough(getDateString(through));

        ArrayList<AgendaTask> tasks = getTasks();

        Calendar weekStart = (Calendar) today.clone();
        setSundayStart(weekStart);

        Calendar weekEnd = (Calendar) weekStart.clone();
        weekEnd.add(Calendar.DAY_OF_YEAR, 6);

        Calendar monthStart = (Calendar) today.clone();
        monthStart.set(Calendar.DAY_OF_MONTH, 1);

        Calendar monthEnd = (Calendar) monthStart.clone();
        monthEnd.add(Calendar.MONTH, 1);
        monthEnd.add(Calendar.DAY_OF_YEAR, -1);

        ArrayList<AgendaTask> filtered = new ArrayList<>();

        for (AgendaTask task : tasks) {
            Calendar taskDate = parseDate(task.date);
            if (taskDate == null) continue;

            taskDate = normalizeDate(taskDate);

            boolean include = false;

            if (dailyFilter == FILTER_ALL) {
                include = true;
            } else if (dailyFilter == FILTER_TODAY) {
                include = sameDay(taskDate, today);
            } else if (dailyFilter == FILTER_WEEK) {
                include = !taskDate.before(weekStart)
                        && !taskDate.after(weekEnd);
            } else if (dailyFilter == FILTER_MONTH) {
                include = !taskDate.before(monthStart)
                        && !taskDate.after(monthEnd);
            }

            if (include) {
                filtered.add(task);
            }
        }

        if (filtered.isEmpty()) {
            showEmptyMessage(
                    dailyFilter == FILTER_TODAY
                            ? "لا توجد مهام اليوم"
                            : "لا توجد مهام في هذه الفترة"
            );
            return;
        }

        String lastDate = "";

        for (AgendaTask task : filtered) {
            if (!task.date.equals(lastDate)) {
                addDateSection(task.date);
                lastDate = task.date;
            }

            addDailyTaskCard(task);
        }
    }

    private void addDateSection(String date) {
        Calendar calendar = parseDate(date);

        String heading = calendar == null
                ? date
                : formatArabicDate(calendar);

        TextView label = new TextView(context);
        label.setText(heading);
        label.setTextColor(NAVY);
        label.setTextSize(14);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        label.setPadding(dp(10), dp(8), dp(10), dp(8));
        label.setBackground(rounded(WHITE, dp(10), BORDER));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(5), 0, dp(5));
        content.addView(label, params);
    }

    private void addDailyTaskCard(AgendaTask task) {
        content.addView(createTaskCard(task));
    }

    private class ReliableVerticalScrollView extends ScrollView {

        private float downX;
        private float downY;

        ReliableVerticalScrollView(Context context) {
            super(context);
            setFillViewport(true);
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getX();
                    downY = event.getY();
                    break;

                case MotionEvent.ACTION_MOVE:
                    float dx = Math.abs(event.getX() - downX);
                    float dy = Math.abs(event.getY() - downY);

                    if (dy > dp(6) && dy > dx) {
                        requestDisallowInterceptTouchEvent(false);
                        return true;
                    }
                    break;
            }

            return super.onInterceptTouchEvent(event);
        }
    }    private void renderWeekly() {
        Calendar weekStart = (Calendar) selectedWeek.clone();
        setSundayStart(weekStart);

        Calendar weekEnd = (Calendar) weekStart.clone();
        weekEnd.add(Calendar.DAY_OF_YEAR, 6);

        ensureOccurrencesThrough(getDateString(weekEnd));

        LinearLayout navigation = new LinearLayout(context);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        navigation.setPadding(dp(4), dp(5), dp(4), dp(5));

        Button previous = button("‹", DEEP_BLUE, WHITE);
        Button next = button("›", DEEP_BLUE, WHITE);

        TextView weekTitle = new TextView(context);
        weekTitle.setText(
                formatArabicDate(weekStart)
                        + " - "
                        + formatArabicDate(weekEnd)
        );
        weekTitle.setTextColor(NAVY);
        weekTitle.setTextSize(13);
        weekTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        weekTitle.setGravity(Gravity.CENTER);

        navigation.addView(previous, new LinearLayout.LayoutParams(
                dp(42), dp(38)
        ));

        navigation.addView(weekTitle, new LinearLayout.LayoutParams(
                0, dp(38), 1
        ));

        navigation.addView(next, new LinearLayout.LayoutParams(
                dp(42), dp(38)
        ));

        content.addView(navigation);

        previous.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_YEAR, -7);
            renderContent();
        });

        next.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_YEAR, 7);
            renderContent();
        });

        HorizontalScrollView horizontal = new HorizontalScrollView(context);
        horizontal.setHorizontalScrollBarEnabled(true);
        horizontal.setFillViewport(false);
        horizontal.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        LinearLayout daysContainer = new LinearLayout(context);
        daysContainer.setOrientation(LinearLayout.HORIZONTAL);
        daysContainer.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        daysContainer.setPadding(dp(3), dp(3), dp(3), dp(8));

        String[] dayNames = {
                "الأحد",
                "الاثنين",
                "الثلاثاء",
                "الأربعاء",
                "الخميس",
                "الجمعة",
                "السبت"
        };

        ArrayList<AgendaTask> allTasks = getTasks();

        int columnWidth = dp(isLandscape() ? 158 : 145);

        for (int i = 0; i < 7; i++) {
            Calendar day = (Calendar) weekStart.clone();
            day.add(Calendar.DAY_OF_YEAR, i);

            LinearLayout column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            column.setPadding(dp(4), dp(5), dp(4), dp(6));
            column.setBackground(rounded(WHITE, dp(12), BORDER));

            LinearLayout.LayoutParams columnParams =
                    new LinearLayout.LayoutParams(
                            columnWidth,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            columnParams.setMargins(dp(3), 0, dp(3), 0);

            TextView dayHeader = new TextView(context);
            dayHeader.setText(
                    dayNames[i] + " " + day.get(Calendar.DAY_OF_MONTH)
            );
            dayHeader.setTextColor(NAVY);
            dayHeader.setTextSize(12);
            dayHeader.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            dayHeader.setGravity(Gravity.CENTER);
            dayHeader.setPadding(dp(2), dp(8), dp(2), dp(8));
            dayHeader.setBackground(rounded(
                    BACKGROUND, dp(8), BORDER
            ));

            column.addView(dayHeader);

            boolean hasTasks = false;

            for (AgendaTask task : allTasks) {
                Calendar taskDate = parseDate(task.date);

                if (taskDate != null && sameDay(taskDate, day)) {
                    hasTasks = true;
                    column.addView(createWeeklyTaskCard(task));
                }
            }

            if (!hasTasks) {
                TextView empty = new TextView(context);
                empty.setText("لا توجد مهام");
                empty.setTextColor(MUTED);
                empty.setTextSize(10);
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(dp(3), dp(12), dp(3), dp(12));
                column.addView(empty);
            }

            daysContainer.addView(column, columnParams);
        }

        horizontal.addView(daysContainer);

        content.addView(horizontal, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
    }

    private View createWeeklyTaskCard(AgendaTask task) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(7), dp(7), dp(7), dp(7));

        int cardColor;

        if (task.completed) {
            cardColor = Color.rgb(45, 175, 115);
        } else {
            Calendar taskDate = parseDate(task.date);
            Calendar today = normalizeDate(Calendar.getInstance());

            if (taskDate != null && normalizeDate(taskDate).before(today)) {
                cardColor = Color.rgb(238, 145, 145);
            } else {
                cardColor = Color.rgb(112, 190, 235);
            }
        }

        card.setBackground(rounded(cardColor, dp(9), WHITE));

        TextView title = new TextView(context);
        title.setText(safe(task.title));
        title.setTextColor(NAVY);
        title.setTextSize(11);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.RIGHT);
        title.setMaxLines(3);

        TextView time = new TextView(context);

        String timeText = "";

        if (!safe(task.start).isEmpty()) {
            timeText = task.start;
        }

        if (!safe(task.end).isEmpty()) {
            if (!timeText.isEmpty()) {
                timeText += " - ";
            }
            timeText += task.end;
        }

        time.setText(timeText);
        time.setTextColor(NAVY);
        time.setTextSize(10);
        time.setGravity(Gravity.RIGHT);

        card.addView(title);
        card.addView(time);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(5), 0, dp(2));

        card.setOnClickListener(v -> showTaskDetails(task));

        card.setClickable(true);
        card.setFocusable(true);

        return card;
    }

    private View createTaskCard(AgendaTask task) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackground(rounded(WHITE, dp(12), BORDER));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, dp(3), 0, dp(5));

        TextView title = new TextView(context);
        title.setText(safe(task.title));
        title.setTextColor(NAVY);
        title.setTextSize(14);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.RIGHT);

        card.addView(title);

        String timeText = "";

        if (!safe(task.start).isEmpty()) {
            timeText = task.start;
        }

        if (!safe(task.end).isEmpty()) {
            if (!timeText.isEmpty()) {
                timeText += " - ";
            }
            timeText += task.end;
        }

        if (!timeText.isEmpty()) {
            TextView time = new TextView(context);
            time.setText("الوقت: " + timeText);
            time.setTextColor(DEEP_BLUE);
            time.setTextSize(12);
            time.setPadding(0, dp(4), 0, 0);
            card.addView(time);
        }

        if (!safe(task.school).isEmpty()) {
            TextView school = new TextView(context);
            school.setText("المؤسسة: " + task.school);
            school.setTextColor(MUTED);
            school.setTextSize(11);
            school.setPadding(0, dp(3), 0, 0);
            card.addView(school);
        }

        TextView status = new TextView(context);
        status.setText(task.completed ? "مكتملة" : "غير مكتملة");
        status.setTextColor(task.completed ? GREEN : MUTED);
        status.setTextSize(11);
        status.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        status.setPadding(0, dp(5), 0, 0);

        card.addView(status);

        card.setOnClickListener(v -> showTaskDetails(task));

        card.setClickable(true);
        card.setFocusable(true);

        return card;
    }

    private ArrayList<AgendaTask> getTasks() {
        ArrayList<AgendaTask> tasks = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT a.id, a.series_id, a.school_id, " +
                            "a.title, a.task_date, a.start_time, a.end_time, " +
                            "a.notes, a.is_completed, " +
                            "COALESCE(s.name, '') AS school_name " +
                            "FROM agenda_tasks a " +
                            "LEFT JOIN schools s ON s.id = a.school_id " +
                            "ORDER BY a.task_date ASC, " +
                            "CASE WHEN a.start_time IS NULL " +
                            "OR a.start_time = '' THEN 1 ELSE 0 END, " +
                            "a.start_time ASC, a.id ASC",
                    null
            );

            while (cursor.moveToNext()) {
                AgendaTask task = new AgendaTask();

                task.id = cursor.getLong(0);
                task.seriesId = cursor.isNull(1) ? -1 : cursor.getLong(1);
                task.schoolId = cursor.isNull(2) ? -1 : cursor.getLong(2);

                task.title = safe(cursor.getString(3));
                task.date = safe(cursor.getString(4));
                task.start = safe(cursor.getString(5));
                task.end = safe(cursor.getString(6));
                task.notes = safe(cursor.getString(7));
                task.completed = cursor.getInt(8) == 1;
                task.school = safe(cursor.getString(9));

                tasks.add(task);
            }

        } catch (Exception e) {
            showMessage("تعذر تحميل المهام: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return tasks;
    }

    private ArrayList<AgendaTask> getTasksForDate(String date) {
        ArrayList<AgendaTask> result = new ArrayList<>();

        for (AgendaTask task : getTasks()) {
            if (safe(task.date).equals(safe(date))) {
                result.add(task);
            }
        }

        return result;
    }

    private void showEmptyMessage(String message) {
        TextView empty = new TextView(context);
        empty.setText(message);
        empty.setTextColor(MUTED);
        empty.setTextSize(14);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(15), dp(35), dp(15), dp(35));
        empty.setBackground(rounded(WHITE, dp(12), BORDER));

        content.addView(empty, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
    }
    private void showTaskDetails(AgendaTask task) {
        if (task == null) return;

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setPadding(dp(18), dp(12), dp(18), dp(12));

        TextView title = new TextView(context);
        title.setText(task.title);
        title.setTextColor(NAVY);
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);

        layout.addView(title);

        addDetailLine(layout, "التاريخ: " + task.date);

        String time = safe(task.start);
        if (!safe(task.end).isEmpty()) {
            if (!time.isEmpty()) time += " - ";
            time += task.end;
        }

        if (!time.isEmpty()) {
            addDetailLine(layout, "التوقيت: " + time);
        }

        if (!safe(task.school).isEmpty()) {
            addDetailLine(layout, "المؤسسة: " + task.school);
        }

        if (!safe(task.notes).isEmpty()) {
            addDetailLine(layout, "ملاحظات: " + task.notes);
        }

        addDetailLine(
                layout,
                "الحالة: " + (task.completed ? "مكتملة" : "غير مكتملة")
        );

        AlertDialog detailsDialog = new AlertDialog.Builder(context)
                .setView(layout)
                .setPositiveButton(
                        task.completed ? "إلغاء الإنجاز" : "تم الإنجاز",
                        (d, which) -> toggleComplete(task)
                )
                .setNeutralButton("تعديل", null)
                .setNegativeButton("إغلاق", null)
                .create();

        detailsDialog.setOnShowListener(d -> {
            detailsDialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setOnClickListener(v -> {
                        detailsDialog.dismiss();

                        if (task.seriesId > 0) {
                            showRecurringEditChoice(task);
                        } else {
                            showTaskForm(task, false);
                        }
                    });
        });

        detailsDialog.show();
    }

    private void addDetailLine(LinearLayout layout, String text) {
        TextView line = new TextView(context);
        line.setText(text);
        line.setTextColor(DEEP_BLUE);
        line.setTextSize(13);
        line.setGravity(Gravity.RIGHT);
        line.setPadding(dp(4), dp(7), dp(4), dp(7));

        layout.addView(line);
    }

    private AgendaTask getTask(long id) {
        for (AgendaTask task : getTasks()) {
            if (task.id == id) {
                return task;
            }
        }
        return null;
    }

    private void showRecurringEditChoice(AgendaTask task) {
        String[] choices = {
                "تعديل هذه الحصة فقط",
                "تعديل هذه الحصة والحصص القادمة",
                "إيقاف التكرار ابتداءً من هذه الحصة"
        };

        new AlertDialog.Builder(context)
                .setTitle("تعديل المهمة المتكررة")
                .setItems(choices, (d, which) -> {
                    if (which == 0) {
                        showTaskForm(task, false);
                    } else if (which == 1) {
                        showTaskForm(task, true);
                    } else {
                        new AlertDialog.Builder(context)
                                .setTitle("إيقاف التكرار")
                                .setMessage(
                                        "سيتم الاحتفاظ بالحصص السابقة، " +
                                        "وفصل هذه الحصة عن التكرار."
                                )
                                .setPositiveButton("تأكيد", (dialog, value) ->
                                        stopSeriesAt(task))
                                .setNegativeButton("إلغاء", null)
                                .show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void detachRecurringOccurrence(AgendaTask task) {
        if (task == null || task.seriesId <= 0) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.putNull("series_id");

        db.update(
                "agenda_tasks",
                values,
                "id=?",
                new String[]{String.valueOf(task.id)}
        );

        task.seriesId = -1;
    }

    private void stopSeriesAt(AgendaTask task) {
        if (task == null || task.seriesId <= 0) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Calendar date = parseDate(task.date);
        if (date == null) return;

        date.add(Calendar.DAY_OF_YEAR, -1);

        ContentValues values = new ContentValues();
        values.put("end_date", getDateString(date));
        values.put("is_active", 0);

        db.update(
                "agenda_series",
                values,
                "id=?",
                new String[]{String.valueOf(task.seriesId)}
        );

        detachRecurringOccurrence(task);

        renderContent();
        showMessage("تم إيقاف التكرار مع الاحتفاظ بالحصص السابقة");
    }

    private void toggleComplete(AgendaTask task) {
        if (task == null) return;

        boolean completed = !task.completed;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("is_completed", completed ? 1 : 0);

        db.update(
                "agenda_tasks",
                values,
                "id=?",
                new String[]{String.valueOf(task.id)}
        );

        task.completed = completed;

        if (completed) {
            notificationScheduler.cancelTask(task.id);
        } else {
            notificationScheduler.scheduleTask(
                    task.id,
                    task.title,
                    task.date,
                    task.start
            );
        }

        renderContent();
    }

    private void confirmDelete(AgendaTask task) {
        if (task == null) return;

        if (task.seriesId > 0) {
            showMessage(
                    "هذه الحصة مرتبطة بتكرار. " +
                    "لا يمكن حذفها منفردة في النسخة الحالية."
            );
            return;
        }

        new AlertDialog.Builder(context)
                .setTitle("حذف المهمة")
                .setMessage("هل تريد حذف هذه المهمة نهائياً؟")
                .setPositiveButton("حذف", (d, which) -> {
                    SQLiteDatabase db = dbHelper.getWritableDatabase();

                    db.delete(
                            "agenda_tasks",
                            "id=?",
                            new String[]{String.valueOf(task.id)}
                    );

                    notificationScheduler.cancelTask(task.id);

                    renderContent();
                    showMessage("تم حذف المهمة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showTaskForm(
            AgendaTask task,
            boolean futureOccurrences
    ) {
        boolean editing = task != null;

        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        form.setPadding(dp(16), dp(10), dp(16), dp(10));

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(false);

        LinearLayout fields = new LinearLayout(context);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        scroll.addView(fields);

        EditText titleInput = createInput("عنوان المهمة");
        titleInput.setText(editing ? task.title : "");

        EditText dateInput = createInput("التاريخ");
        dateInput.setFocusable(false);
        dateInput.setText(
                editing ? task.date : getTodayString()
        );

        EditText startInput = createInput("وقت البداية (اختياري)");
        startInput.setFocusable(false);
        startInput.setText(editing ? task.start : "");

        EditText endInput = createInput("وقت النهاية (اختياري)");
        endInput.setFocusable(false);
        endInput.setText(editing ? task.end : "");

        EditText notesInput = createInput("ملاحظات (اختياري)");
        notesInput.setMinLines(2);
        notesInput.setGravity(Gravity.TOP | Gravity.RIGHT);
        notesInput.setText(editing ? task.notes : "");

        TextView schoolLabel = new TextView(context);
        schoolLabel.setText("المؤسسة (اختياري)");
        schoolLabel.setTextColor(NAVY);
        schoolLabel.setTextSize(12);
        schoolLabel.setPadding(0, dp(8), 0, dp(4));

        TextView schoolValue = new TextView(context);
        schoolValue.setText(
                editing && !safe(task.school).isEmpty()
                        ? task.school
                        : "بدون مؤسسة"
        );
        schoolValue.setTextColor(DEEP_BLUE);
        schoolValue.setTextSize(13);
        schoolValue.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        schoolValue.setPadding(dp(10), dp(10), dp(10), dp(10));
        schoolValue.setBackground(rounded(WHITE, dp(9), BORDER));

        schoolValue.setOnClickListener(v ->
                showSchoolPicker(schoolValue)
        );

        fields.addView(titleInput);
        fields.addView(dateInput);
        fields.addView(startInput);
        fields.addView(endInput);
        fields.addView(schoolLabel);
        fields.addView(schoolValue);
        fields.addView(notesInput);

        dateInput.setOnClickListener(v -> {
            Calendar calendar = parseDate(dateInput.getText().toString());
            if (calendar == null) calendar = Calendar.getInstance();

            Calendar selected = calendar;

            new DatePickerDialog(
                    context,
                    (view, year, month, day) -> {
                        Calendar result = Calendar.getInstance();
                        result.set(year, month, day);
                        dateInput.setText(getDateString(result));
                    },
                    selected.get(Calendar.YEAR),
                    selected.get(Calendar.MONTH),
                    selected.get(Calendar.DAY_OF_MONTH)
            ).show();
        });

        startInput.setOnClickListener(v ->
                showTimePicker(startInput)
        );

        endInput.setOnClickListener(v ->
                showTimePicker(endInput)
        );

        final long[] schoolId = {
                editing ? task.schoolId : -1
        };

        schoolValue.setTag(schoolId);

        schoolValue.setOnClickListener(v ->
                showSchoolPicker(schoolValue, schoolId)
        );

        Spinner repeatSpinner = null;
        CheckBox[] weekdayChecks = null;
        EditText repeatEndInput = null;

        if (!editing) {
            TextView repeatLabel = new TextView(context);
            repeatLabel.setText("نوع التكرار");
            repeatLabel.setTextColor(NAVY);
            repeatLabel.setTextSize(12);
            repeatLabel.setPadding(0, dp(10), 0, dp(4));

            repeatSpinner = new Spinner(context);

            String[] repeatOptions = {
                    "بدون تكرار",
                    "يومياً",
                    "أسبوعياً"
            };

            ArrayAdapter<String> repeatAdapter =
                    new ArrayAdapter<>(
                            context,
                            android.R.layout.simple_spinner_item,
                            repeatOptions
                    );

            repeatAdapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );

            repeatSpinner.setAdapter(repeatAdapter);

            fields.addView(repeatLabel);
            fields.addView(repeatSpinner);

            TextView daysLabel = new TextView(context);
            daysLabel.setText("أيام التكرار الأسبوعي");
            daysLabel.setTextColor(NAVY);
            daysLabel.setTextSize(12);
            daysLabel.setPadding(0, dp(8), 0, dp(4));

            LinearLayout daysLayout = new LinearLayout(context);
            daysLayout.setOrientation(LinearLayout.VERTICAL);

            String[] dayNames = {
                    "الأحد", "الاثنين", "الثلاثاء", "الأربعاء",
                    "الخميس", "الجمعة", "السبت"
            };

            weekdayChecks = new CheckBox[7];

            for (int i = 0; i < 7; i++) {
                CheckBox check = new CheckBox(context);
                check.setText(dayNames[i]);
                check.setTextColor(DEEP_BLUE);
                check.setButtonTintList(
                        android.content.res.ColorStateList.valueOf(ROYAL_BLUE)
                );

                weekdayChecks[i] = check;
                daysLayout.addView(check);
            }

            fields.addView(daysLabel);
            fields.addView(daysLayout);

            TextView repeatEndLabel = new TextView(context);
            repeatEndLabel.setText("نهاية التكرار (اختياري)");
            repeatEndLabel.setTextColor(NAVY);
            repeatEndLabel.setTextSize(12);
            repeatEndLabel.setPadding(0, dp(8), 0, dp(4));

            repeatEndInput = createInput("مفتوح دون تاريخ نهاية");
            repeatEndInput.setFocusable(false);

            fields.addView(repeatEndLabel);
            fields.addView(repeatEndInput);

            repeatEndInput.setOnClickListener(v -> {
                Calendar calendar = Calendar.getInstance();

                new DatePickerDialog(
                        context,
                        (view, year, month, day) -> {
                            Calendar result = Calendar.getInstance();
                            result.set(year, month, day);
                            repeatEndInput.setText(getDateString(result));
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                ).show();
            });

            Spinner finalRepeatSpinner = repeatSpinner;
            LinearLayout finalDaysLayout = daysLayout;

            finalRepeatSpinner.setOnItemSelectedListener(
                    new AdapterView.OnItemSelectedListener() {
                        @Override
                        public void onItemSelected(
                                AdapterView<?> parent,
                                View view,
                                int position,
                                long id
                        ) {
                            boolean weekly = position == REPEAT_WEEKLY;

                            daysLabel.setVisibility(
                                    weekly ? View.VISIBLE : View.GONE
                            );

                            finalDaysLayout.setVisibility(
                                    weekly ? View.VISIBLE : View.GONE
                            );
                        }

                        @Override
                        public void onNothingSelected(
                                AdapterView<?> parent
                        ) {
                        }
                    }
            );
        }

        form.addView(scroll);

        Spinner finalRepeatSpinner = repeatSpinner;
        CheckBox[] finalWeekdayChecks = weekdayChecks;
        EditText finalRepeatEndInput = repeatEndInput;

        AlertDialog.Builder builder = new AlertDialog.Builder(context)
                .setTitle(editing ? "تعديل المهمة" : "إضافة مهمة")
                .setView(form)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null);

        if (editing) {
            builder.setNeutralButton("حذف", null);
        }

        AlertDialog formDialog = builder.create();

        formDialog.setOnShowListener(d -> {
            formDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {
                        String titleText =
                                titleInput.getText().toString().trim();

                        String dateText =
                                dateInput.getText().toString().trim();

                        String startText =
                                startInput.getText().toString().trim();

                        String endText =
                                endInput.getText().toString().trim();

                        String notesText =
                                notesInput.getText().toString().trim();

                        if (titleText.isEmpty()) {
                            titleInput.setError("أدخل عنوان المهمة");
                            return;
                        }

                        if (parseDate(dateText) == null) {
                            dateInput.setError("التاريخ غير صحيح");
                            return;
                        }

                        if (!validTimeRange(startText, endText)) {
                            showMessage("تحقق من توقيت البداية والنهاية");
                            return;
                        }

                        long selectedSchool = schoolId[0];

                        if (editing) {
                            saveEditedTask(
                                    task,
                                    titleText,
                                    dateText,
                                    startText,
                                    endText,
                                    notesText,
                                    selectedSchool,
                                    futureOccurrences
                            );
                        } else {
                            int repeatType = finalRepeatSpinner
                                    .getSelectedItemPosition();

                            ArrayList<Integer> selectedDays =
                                    new ArrayList<>();

                            if (repeatType == REPEAT_WEEKLY) {
                                for (int i = 0; i < 7; i++) {
                                    if (finalWeekdayChecks[i].isChecked()) {
                                        selectedDays.add(i + 1);
                                    }
                                }

                                if (selectedDays.isEmpty()) {
                                    showMessage("اختر يوماً واحداً على الأقل");
                                    return;
                                }
                            }

                            String repeatEnd = finalRepeatEndInput == null
                                    ? ""
                                    : finalRepeatEndInput.getText()
                                            .toString().trim();

                            saveNewTask(
                                    titleText,
                                    dateText,
                                    startText,
                                    endText,
                                    notesText,
                                    selectedSchool,
                                    repeatType,
                                    selectedDays,
                                    repeatEnd
                            );
                        }

                        formDialog.dismiss();
                    });

            if (editing) {
                formDialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                        .setOnClickListener(v -> {
                            formDialog.dismiss();
                            confirmDelete(task);
                        });
            }
        });

        formDialog.show();
    }
        private void saveNewTask(
            String title,
            String date,
            String start,
            String end,
            String notes,
            long schoolId,
            int repeatType,
            ArrayList<Integer> selectedDays,
            String repeatEnd
    ) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        if (repeatType == REPEAT_NONE) {
            ContentValues values = new ContentValues();

            values.put("title", title);
            values.put("task_date", date);
            values.put("start_time", start);
            values.put("end_time", end);
            values.put("notes", notes);

            if (schoolId > 0) {
                values.put("school_id", schoolId);
            } else {
                values.putNull("school_id");
            }

            values.put("is_completed", 0);

            long id = db.insert("agenda_tasks", null, values);

            if (id > 0) {
                notificationScheduler.scheduleTask(
                        id, title, date, start
                );
            }

            renderContent();
            showMessage("تمت إضافة المهمة");
            return;
        }

        Calendar firstDate = parseDate(date);

        if (firstDate == null) {
            showMessage("التاريخ غير صحيح");
            return;
        }

        String weekDays = "";

        if (repeatType == REPEAT_WEEKLY) {
            boolean found = false;

            for (int i = 0; i < 7; i++) {
                if (selectedDays.contains(
                        firstDate.get(Calendar.DAY_OF_WEEK)
                )) {
                    found = true;
                    break;
                }

                firstDate.add(Calendar.DAY_OF_YEAR, 1);
            }

            if (!found) {
                firstDate = parseDate(date);
                firstDate.add(Calendar.DAY_OF_YEAR, 7);
            }

            StringBuilder builder = new StringBuilder();

            for (Integer day : selectedDays) {
                if (builder.length() > 0) {
                    builder.append(",");
                }
                builder.append(day);
            }

            weekDays = builder.toString();
        }

        String firstDateText = getDateString(firstDate);

        ContentValues seriesValues = new ContentValues();
        seriesValues.put("title", title);
        seriesValues.put("start_date", firstDateText);
        seriesValues.put("repeat_type", repeatType);
        seriesValues.put("week_days", weekDays);

        if (repeatEnd.isEmpty()) {
            seriesValues.putNull("end_date");
        } else {
            Calendar endCalendar = parseDate(repeatEnd);

            if (endCalendar == null
                    || normalizeDate(endCalendar).before(
                            normalizeDate(firstDate)
                    )) {
                showMessage("تاريخ نهاية التكرار غير صحيح");
                return;
            }

            seriesValues.put("end_date", repeatEnd);
        }

        seriesValues.put("start_time", start);
        seriesValues.put("end_time", end);

        if (schoolId > 0) {
            seriesValues.put("school_id", schoolId);
        } else {
            seriesValues.putNull("school_id");
        }

        seriesValues.put("notes", notes);
        seriesValues.put("is_active", 1);

        long seriesId = db.insert(
                "agenda_series",
                null,
                seriesValues
        );

        if (seriesId <= 0) {
            showMessage("تعذرت إضافة المهمة المتكررة");
            return;
        }

        ContentValues taskValues = new ContentValues();
        taskValues.put("series_id", seriesId);
        taskValues.put("title", title);
        taskValues.put("task_date", firstDateText);
        taskValues.put("start_time", start);
        taskValues.put("end_time", end);
        taskValues.put("notes", notes);

        if (schoolId > 0) {
            taskValues.put("school_id", schoolId);
        } else {
            taskValues.putNull("school_id");
        }

        taskValues.put("is_completed", 0);

        long taskId = db.insert(
                "agenda_tasks",
                null,
                taskValues
        );

        if (taskId > 0) {
            notificationScheduler.scheduleTask(
                    taskId, title, firstDateText, start
            );
        }

        renderContent();
        showMessage("تمت إضافة المهمة المتكررة");
    }

    private void ensureOccurrencesThrough(String throughDate) {
        Calendar target = parseDate(throughDate);

        if (target == null) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ArrayList<AgendaSeries> seriesList = new ArrayList<>();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id, title, start_date, repeat_type, " +
                            "week_days, end_date, start_time, end_time, " +
                            "school_id, notes, is_active " +
                            "FROM agenda_series WHERE is_active=1",
                    null
            );

            while (cursor.moveToNext()) {
                AgendaSeries series = new AgendaSeries();

                series.id = cursor.getLong(0);
                series.title = safe(cursor.getString(1));
                series.startDate = safe(cursor.getString(2));
                series.repeatType = cursor.getInt(3);
                series.weekDays = safe(cursor.getString(4));
                series.endDate = safe(cursor.getString(5));
                series.startTime = safe(cursor.getString(6));
                series.endTime = safe(cursor.getString(7));
                series.schoolId = cursor.isNull(8)
                        ? -1 : cursor.getLong(8);
                series.notes = safe(cursor.getString(9));
                series.active = cursor.getInt(10) == 1;

                seriesList.add(series);
            }
        } catch (Exception e) {
            showMessage("تعذر قراءة المهام المتكررة");
            return;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        for (AgendaSeries series : seriesList) {
            Calendar startDate = parseDate(series.startDate);

            if (startDate == null) continue;

            Calendar endLimit = (Calendar) target.clone();

            if (!series.endDate.isEmpty()) {
                Calendar savedEnd = parseDate(series.endDate);

                if (savedEnd != null && savedEnd.before(endLimit)) {
                    endLimit = savedEnd;
                }
            }

            Calendar current = (Calendar) startDate.clone();

            while (!current.after(endLimit)) {
                boolean shouldCreate = false;

                if (series.repeatType == REPEAT_DAILY) {
                    shouldCreate = true;
                } else if (series.repeatType == REPEAT_WEEKLY) {
                    shouldCreate = containsWeekDay(
                            series.weekDays,
                            current.get(Calendar.DAY_OF_WEEK)
                    );
                }

                if (shouldCreate) {
                    String date = getDateString(current);

                    if (!occurrenceExists(series.id, date)) {
                        ContentValues values = new ContentValues();

                        values.put("series_id", series.id);
                        values.put("title", series.title);
                        values.put("task_date", date);
                        values.put("start_time", series.startTime);
                        values.put("end_time", series.endTime);
                        values.put("notes", series.notes);

                        if (series.schoolId > 0) {
                            values.put("school_id", series.schoolId);
                        } else {
                            values.putNull("school_id");
                        }

                        values.put("is_completed", 0);

                        long id = db.insert(
                                "agenda_tasks",
                                null,
                                values
                        );

                        if (id > 0) {
                            notificationScheduler.scheduleTask(
                                    id,
                                    series.title,
                                    date,
                                    series.startTime
                            );
                        }
                    }
                }

                current.add(Calendar.DAY_OF_YEAR, 1);
            }
        }
    }

    private boolean occurrenceExists(long seriesId, String date) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id FROM agenda_tasks " +
                            "WHERE series_id=? AND task_date=? LIMIT 1",
                    new String[]{
                            String.valueOf(seriesId),
                            date
                    }
            );

            return cursor.moveToFirst();

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private boolean containsWeekDay(String days, int day) {
        if (days == null || days.trim().isEmpty()) {
            return false;
        }

        String[] parts = days.split(",");

        for (String part : parts) {
            try {
                if (Integer.parseInt(part.trim()) == day) {
                    return true;
                }
            } catch (NumberFormatException ignored) {
            }
        }

        return false;
    }

    private void saveEditedTask(
            AgendaTask task,
            String title,
            String date,
            String start,
            String end,
            String notes,
            long schoolId,
            boolean futureOccurrences
    ) {
        if (task == null) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        if (task.seriesId > 0 && futureOccurrences) {
            ContentValues seriesValues = new ContentValues();

            seriesValues.put("title", title);
            seriesValues.put("start_date", date);
            seriesValues.put("start_time", start);
            seriesValues.put("end_time", end);
            seriesValues.put("notes", notes);

            if (schoolId > 0) {
                seriesValues.put("school_id", schoolId);
            } else {
                seriesValues.putNull("school_id");
            }

            db.update(
                    "agenda_series",
                    seriesValues,
                    "id=?",
                    new String[]{String.valueOf(task.seriesId)}
            );

            ContentValues taskValues = new ContentValues();

            taskValues.put("title", title);
            taskValues.put("start_time", start);
            taskValues.put("end_time", end);
            taskValues.put("notes", notes);

            if (schoolId > 0) {
                taskValues.put("school_id", schoolId);
            } else {
                taskValues.putNull("school_id");
            }

            db.update(
                    "agenda_tasks",
                    taskValues,
                    "series_id=? AND task_date>=?",
                    new String[]{
                            String.valueOf(task.seriesId),
                            task.date
                    }
            );

            renderContent();
            showMessage("تم تعديل هذه المهمة والحصص القادمة");
            return;
        }

        if (task.seriesId > 0) {
            detachRecurringOccurrence(task);
        }

        ContentValues values = new ContentValues();

        values.put("title", title);
        values.put("task_date", date);
        values.put("start_time", start);
        values.put("end_time", end);
        values.put("notes", notes);

        if (schoolId > 0) {
            values.put("school_id", schoolId);
        } else {
            values.putNull("school_id");
        }

        db.update(
                "agenda_tasks",
                values,
                "id=?",
                new String[]{String.valueOf(task.id)}
        );

        notificationScheduler.cancelTask(task.id);

        notificationScheduler.scheduleTask(
                task.id,
                title,
                date,
                start
        );

        renderContent();
        showMessage("تم تعديل المهمة");
    }

    private void showSchoolPicker(TextView schoolValue) {
        showSchoolPicker(
                schoolValue,
                new long[]{-1}
        );
    }

    private void showSchoolPicker(
            TextView schoolValue,
            long[] schoolId
    ) {
        ArrayList<String> names = new ArrayList<>();
        ArrayList<Long> ids = new ArrayList<>();

        names.add("بدون مؤسسة");
        ids.add(-1L);

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id, name FROM schools ORDER BY name ASC",
                    null
            );

            while (cursor.moveToNext()) {
                ids.add(cursor.getLong(0));
                names.add(safe(cursor.getString(1)));
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        String[] items = names.toArray(new String[0]);

        new AlertDialog.Builder(context)
                .setTitle("اختيار المؤسسة")
                .setItems(items, (d, which) -> {
                    schoolId[0] = ids.get(which);
                    schoolValue.setText(names.get(which));
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showTimePicker(EditText input) {
        Calendar calendar = Calendar.getInstance();

        String current = input.getText().toString().trim();

        if (current.matches("\\d{2}:\\d{2}")) {
            try {
                String[] parts = current.split(":");
                calendar.set(Calendar.HOUR_OF_DAY,
                        Integer.parseInt(parts[0]));
                calendar.set(Calendar.MINUTE,
                        Integer.parseInt(parts[1]));
            } catch (Exception ignored) {
            }
        }

        new TimePickerDialog(
                context,
                (view, hour, minute) ->
                        input.setText(String.format(
                                Locale.US,
                                "%02d:%02d",
                                hour,
                                minute
                        )),
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
        ).show();
    }

    private EditText createInput(String hint) {
        EditText input = new EditText(context);

        input.setHint(hint);
        input.setTextColor(NAVY);
        input.setHintTextColor(MUTED);
        input.setTextSize(13);
        input.setSingleLine(false);
        input.setPadding(dp(10), dp(9), dp(10), dp(9));
        input.setBackground(rounded(WHITE, dp(9), BORDER));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(4), 0, dp(4));

        input.setLayoutParams(params);

        return input;
    }

    private Button button(String text, int background, int foreground) {
        Button button = new Button(context);

        button.setText(text);
        button.setTextColor(foreground);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setBackground(rounded(
                background,
                dp(10),
                BORDER
        ));

        return button;
    }

    private GradientDrawable rounded(
            int color,
            int radius,
            int strokeColor
    ) {
        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        drawable.setStroke(dp(1), strokeColor);

        return drawable;
    }

    private GradientDrawable createRoundedBackground(
            int color,
            int radius,
            int strokeColor
    ) {
        return rounded(color, radius, strokeColor);
    }

    private int dp(float value) {
        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private void setSundayStart(Calendar calendar) {
        calendar.setFirstDayOfWeek(Calendar.SUNDAY);

        int day = calendar.get(Calendar.DAY_OF_WEEK);

        calendar.add(
                Calendar.DAY_OF_YEAR,
                -(day - Calendar.SUNDAY)
        );

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private Calendar normalizeDate(Calendar source) {
        if (source == null) return null;

        Calendar result = (Calendar) source.clone();

        result.set(Calendar.HOUR_OF_DAY, 0);
        result.set(Calendar.MINUTE, 0);
        result.set(Calendar.SECOND, 0);
        result.set(Calendar.MILLISECOND, 0);

        return result;
    }

    private boolean sameDay(Calendar first, Calendar second) {
        if (first == null || second == null) {
            return false;
        }

        Calendar a = normalizeDate(first);
        Calendar b = normalizeDate(second);

        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR)
                == b.get(Calendar.DAY_OF_YEAR);
    }

    private String getTodayString() {
        return getDateString(Calendar.getInstance());
    }

    private String getDateString(Calendar calendar) {
        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }

    private Calendar parseDate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        try {
            SimpleDateFormat format = new SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.US
            );

            format.setLenient(false);

            Date date = format.parse(value.trim());

            if (date == null) return null;

            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);

            return normalizeDate(calendar);

        } catch (Exception e) {
            return null;
        }
    }

    private String formatArabicDate(Calendar calendar) {
        if (calendar == null) return "";

        String[] days = {
                "الأحد",
                "الاثنين",
                "الثلاثاء",
                "الأربعاء",
                "الخميس",
                "الجمعة",
                "السبت"
        };

        String[] months = {
                "يناير",
                "فبراير",
                "مارس",
                "أبريل",
                "مايو",
                "يونيو",
                "يوليو",
                "أغسطس",
                "سبتمبر",
                "أكتوبر",
                "نوفمبر",
                "ديسمبر"
        };

        return days[calendar.get(Calendar.DAY_OF_WEEK) - 1]
                + " "
                + calendar.get(Calendar.DAY_OF_MONTH)
                + " "
                + months[calendar.get(Calendar.MONTH)]
                + " "
                + calendar.get(Calendar.YEAR);
    }

    private boolean validTimeRange(String start, String end) {
        if (start == null || start.isEmpty()
                || end == null || end.isEmpty()) {
            return true;
        }

        if (!start.matches("\\d{2}:\\d{2}")
                || !end.matches("\\d{2}:\\d{2}")) {
            return false;
        }

        try {
            String[] a = start.split(":");
            String[] b = end.split(":");

            int startMinutes =
                    Integer.parseInt(a[0]) * 60
                            + Integer.parseInt(a[1]);

            int endMinutes =
                    Integer.parseInt(b[0]) * 60
                            + Integer.parseInt(b[1]);

            return startMinutes < endMinutes;

        } catch (Exception e) {
            return false;
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private void showMessage(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}

            
    
