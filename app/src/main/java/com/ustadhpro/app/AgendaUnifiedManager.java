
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
import java.util.Locale;

public class AgendaUnifiedManager {

    private final Context context;
    private final DatabaseHelper dbHelper;
    private final AgendaNotificationScheduler notificationScheduler;

    private AlertDialog mainDialog;

    private LinearLayout root;
    private LinearLayout content;
    private LinearLayout filterBar;

    private ReliableVerticalScrollView mainScrollView;

    private Button dailyTab;
    private Button weeklyTab;
    private Button addButton;

    private int currentView = DAILY;
    private int dailyFilter = FILTER_TODAY;

    private Calendar selectedWeek;

    private long selectedSchoolId = -1;

    private static final int DAILY = 0;
    private static final int WEEKLY = 1;

    private static final int FILTER_ALL = 0;
    private static final int FILTER_TODAY = 1;
    private static final int FILTER_WEEK = 2;
    private static final int FILTER_MONTH = 3;

    private static final int REPEAT_NONE = 0;
    private static final int REPEAT_DAILY = 1;
    private static final int REPEAT_WEEKLY = 2;

    private static final int NAVY = Color.rgb(16, 27, 53);
    private static final int DEEP_BLUE = Color.rgb(25, 52, 95);
    private static final int ROYAL_BLUE = Color.rgb(50, 108, 229);
    private static final int GOLD = Color.rgb(217, 185, 120);
    private static final int BACKGROUND = Color.rgb(244, 246, 250);
    private static final int WHITE = Color.WHITE;
    private static final int GREEN = Color.rgb(39, 155, 131);
    private static final int RED = Color.rgb(211, 106, 106);
    private static final int MUTED = Color.rgb(137, 147, 165);
    private static final int BORDER = Color.rgb(233, 237, 244);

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

    private static class SchoolItem {
        long id;
        String name;

        SchoolItem(long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private class ReliableVerticalScrollView extends ScrollView {

        private float downX;
        private float downY;

        public ReliableVerticalScrollView(Context context) {
            super(context);

            setFillViewport(true);
            setVerticalScrollBarEnabled(false);
            setHorizontalScrollBarEnabled(false);
            setSmoothScrollingEnabled(true);
            setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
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

                    if (dy > dx && dy > dp(6)) {
                        return true;
                    }

                    if (dx > dy && dx > dp(6)) {
                        return false;
                    }
                    break;
            }

            return super.onInterceptTouchEvent(event);
        }
    }

    public AgendaUnifiedManager(Context context) {
        this.context = context;
        dbHelper = new DatabaseHelper(context);
        notificationScheduler = new AgendaNotificationScheduler(context);

        selectedWeek = Calendar.getInstance();
        setSundayStart(selectedWeek);
    }

    private boolean isLandscape() {
        return context.getResources().getConfiguration()
                .orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    public void show() {
        buildMainWindow();
    }

    // =====================================
    // النافذة الرئيسية
    // =====================================

    private void buildMainWindow() {
        boolean landscape = isLandscape();

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(BACKGROUND);

        root.setPadding(
                dp(landscape ? 7 : 10),
                dp(landscape ? 3 : 5),
                dp(landscape ? 7 : 10),
                dp(landscape ? 4 : 6)
        );

        TextView header = new TextView(context);
        header.setText("الأجندة اليومية");
        header.setTextColor(NAVY);
        header.setTextSize(landscape ? 14 : 18);
        header.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.setGravity(Gravity.CENTER);

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(landscape ? 25 : 32)
        ));

        LinearLayout tabs = new LinearLayout(context);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        tabs.setGravity(Gravity.CENTER);
        tabs.setBackground(rounded(BORDER, dp(9)));
        tabs.setPadding(dp(2), dp(2), dp(2), dp(2));

        dailyTab = button("العرض اليومي", ROYAL_BLUE, WHITE);
        weeklyTab = button("العرض الأسبوعي", WHITE, NAVY);

        LinearLayout.LayoutParams tabParams =
                new LinearLayout.LayoutParams(0, dp(landscape ? 29 : 35), 1);

        tabParams.setMargins(dp(2), 0, dp(2), 0);

        tabs.addView(dailyTab, tabParams);
        tabs.addView(weeklyTab, tabParams);

        LinearLayout.LayoutParams tabsParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(landscape ? 33 : 39)
                );

        tabsParams.topMargin = dp(2);
        root.addView(tabs, tabsParams);

        dailyTab.setOnClickListener(v -> {
            currentView = DAILY;
            renderContent();
        });

        weeklyTab.setOnClickListener(v -> {
            currentView = WEEKLY;
            renderContent();
        });

        filterBar = new LinearLayout(context);
        filterBar.setOrientation(LinearLayout.HORIZONTAL);
        filterBar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        filterBar.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams filterParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(landscape ? 30 : 35)
                );

        filterParams.topMargin = dp(2);
        root.addView(filterBar, filterParams);

        mainScrollView = new ReliableVerticalScrollView(context);

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        content.setPadding(0, dp(2), 0, dp(3));

        mainScrollView.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout.LayoutParams scrollParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1
                );

        scrollParams.topMargin = dp(1);
        root.addView(mainScrollView, scrollParams);

        addButton = button("＋  إضافة مهمة", NAVY, WHITE);

        LinearLayout.LayoutParams addParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(landscape ? 34 : 43)
                );

        addParams.topMargin = dp(3);
        root.addView(addButton, addParams);

        addButton.setOnClickListener(v -> showTaskForm(null));

        mainDialog = new AlertDialog.Builder(context)
                .setView(root)
                .create();

        mainDialog.show();

        if (mainDialog.getWindow() != null) {
            int screenHeight = context.getResources()
                    .getDisplayMetrics().heightPixels;

            mainDialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (int) (screenHeight * (landscape ? 0.97 : 0.91))
            );

            mainDialog.getWindow().setBackgroundDrawable(
                    rounded(BACKGROUND, dp(16))
            );
        }

        renderContent();
    }

    // =====================================
    // تحديث المحتوى
    // =====================================

    private void renderContent() {
        if (content == null || filterBar == null) return;

        content.removeAllViews();
        filterBar.removeAllViews();

        if (mainScrollView != null) {
            mainScrollView.scrollTo(0, 0);
        }

        filterBar.setVisibility(
                currentView == DAILY ? View.VISIBLE : View.GONE
        );

        dailyTab.setBackground(rounded(
                currentView == DAILY ? ROYAL_BLUE : WHITE,
                dp(8)
        ));

        dailyTab.setTextColor(
                currentView == DAILY ? WHITE : NAVY
        );

        weeklyTab.setBackground(rounded(
                currentView == WEEKLY ? ROYAL_BLUE : WHITE,
                dp(8)
        ));

        weeklyTab.setTextColor(
                currentView == WEEKLY ? WHITE : NAVY
        );

        if (currentView == DAILY) {
            showDailyFilters();
            renderDaily();
        } else {
            renderWeekly();
        }
    }

    // =====================================
    // فلاتر العرض اليومي
    // =====================================

    private void showDailyFilters() {
        String[] names = {
                "الكل",
                "اليوم",
                "الأسبوع",
                "الشهر"
        };

        for (int i = 0; i < names.length; i++) {
            final int index = i;

            Button filter = button(
                    names[i],
                    dailyFilter == i ? ROYAL_BLUE : WHITE,
                    dailyFilter == i ? WHITE : NAVY
            );

            filter.setTextSize(11);
            filter.setPadding(dp(5), 0, dp(5), 0);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            0,
                            dp(isLandscape() ? 27 : 31),
                            1
                    );

            params.setMargins(dp(2), 0, dp(2), 0);
            filterBar.addView(filter, params);

            filter.setOnClickListener(v -> {
                dailyFilter = index;
                renderContent();
            });
        }
    }

    // =====================================
    // العرض اليومي
    // =====================================

    private void renderDaily() {
        Calendar today = Calendar.getInstance();
        normalizeDate(today);

        Calendar through = (Calendar) today.clone();
        through.add(Calendar.DAY_OF_MONTH, 365);

        ensureOccurrencesThrough(getDateString(through));

        ArrayList<AgendaTask> tasks = getTasks();

        if (tasks.isEmpty()) {
            showEmptyMessage("لا توجد مهام مسجلة حالياً");
            return;
        }

        ArrayList<AgendaTask> filtered = new ArrayList<>();

        for (AgendaTask task : tasks) {
            if (matchesDailyFilter(task)) {
                filtered.add(task);
            }
        }

        if (filtered.isEmpty()) {
            showEmptyMessage("لا توجد مهام في هذه الفترة");
            return;
        }

        if (dailyFilter == FILTER_ALL) {
            String lastDate = "";

            for (AgendaTask task : filtered) {
                if (!task.date.equals(lastDate)) {
                    addDateSection(task.date);
                    lastDate = task.date;
                }

                content.addView(createTaskCard(task));
            }
        } else {
            for (AgendaTask task : filtered) {
                content.addView(createTaskCard(task));
            }
        }
    }

    private boolean matchesDailyFilter(AgendaTask task) {
        Calendar taskCalendar = parseDate(task.date);
        if (taskCalendar == null) return false;

        Calendar today = Calendar.getInstance();
        normalizeDate(today);
        normalizeDate(taskCalendar);

        switch (dailyFilter) {
            case FILTER_TODAY:
                return sameDay(taskCalendar, today);

            case FILTER_WEEK:
                Calendar start = Calendar.getInstance();
                setSundayStart(start);
                normalizeDate(start);

                Calendar end = (Calendar) start.clone();
                end.add(Calendar.DAY_OF_MONTH, 6);

                return !taskCalendar.before(start)
                        && !taskCalendar.after(end);

            case FILTER_MONTH:
                return taskCalendar.get(Calendar.YEAR)
                        == today.get(Calendar.YEAR)
                        && taskCalendar.get(Calendar.MONTH)
                        == today.get(Calendar.MONTH);

            case FILTER_ALL:
            default:
                return true;
        }
    }

    // =====================================
    // عنوان فاصل لكل تاريخ
    // =====================================

    private void addDateSection(String date) {
        LinearLayout section = new LinearLayout(context);
        section.setOrientation(LinearLayout.HORIZONTAL);
        section.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        section.setGravity(Gravity.CENTER_VERTICAL);
        section.setPadding(dp(12), dp(9), dp(12), dp(9));
        section.setBackground(rounded(DEEP_BLUE, dp(9)));

        TextView marker = new TextView(context);
        marker.setText("●");
        marker.setTextColor(GOLD);
        marker.setTextSize(15);
        marker.setGravity(Gravity.CENTER);

        section.addView(marker, new LinearLayout.LayoutParams(
                dp(25),
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView title = new TextView(context);
        title.setText(formatArabicDate(date));
        title.setTextColor(WHITE);
        title.setTextSize(13);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);

        section.addView(title, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1
        ));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(9);
        params.bottomMargin = dp(5);
        content.addView(section, params);
    }

    // =====================================
    // العرض الأسبوعي
    // =====================================

    private void renderWeekly() {
        Calendar weekStart = (Calendar) selectedWeek.clone();
        setSundayStart(weekStart);

        Calendar weekEnd = (Calendar) weekStart.clone();
        weekEnd.add(Calendar.DAY_OF_MONTH, 6);

        ensureOccurrencesThrough(getDateString(weekEnd));

        LinearLayout weekHeader = new LinearLayout(context);
        weekHeader.setOrientation(LinearLayout.HORIZONTAL);
        weekHeader.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        weekHeader.setGravity(Gravity.CENTER_VERTICAL);

        Button previous = button("‹", DEEP_BLUE, WHITE);
        Button next = button("›", DEEP_BLUE, WHITE);

        TextView weekTitle = new TextView(context);
        weekTitle.setText(
                formatArabicDate(getDateString(weekStart))
                        + "  —  "
                        + formatArabicDate(getDateString(weekEnd))
        );
        weekTitle.setTextColor(NAVY);
        weekTitle.setTextSize(12);
        weekTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        weekTitle.setGravity(Gravity.CENTER);

        weekHeader.addView(previous,
                new LinearLayout.LayoutParams(dp(38), dp(32)));

        weekHeader.addView(weekTitle,
                new LinearLayout.LayoutParams(0, dp(32), 1));

        weekHeader.addView(next,
                new LinearLayout.LayoutParams(dp(38), dp(32)));

        LinearLayout.LayoutParams headerParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(36)
                );

        headerParams.bottomMargin = dp(4);
        content.addView(weekHeader, headerParams);

        previous.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_MONTH, -7);
            setSundayStart(selectedWeek);
            renderContent();
        });

        next.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_MONTH, 7);
            setSundayStart(selectedWeek);
            renderContent();
        });

        HorizontalScrollView horizontal = new HorizontalScrollView(context);
        horizontal.setHorizontalScrollBarEnabled(true);
        horizontal.setFillViewport(false);
        horizontal.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout daysContainer = new LinearLayout(context);
        daysContainer.setOrientation(LinearLayout.HORIZONTAL);
        daysContainer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        String[] dayNames = {
                "الأحد", "الاثنين", "الثلاثاء",
                "الأربعاء", "الخميس", "الجمعة", "السبت"
        };

        ArrayList<AgendaTask> allTasks = getTasks();

        for (int i = 0; i < 7; i++) {
            Calendar day = (Calendar) weekStart.clone();
            day.add(Calendar.DAY_OF_MONTH, i);

            String date = getDateString(day);

            LinearLayout dayColumn = new LinearLayout(context);
            dayColumn.setOrientation(LinearLayout.VERTICAL);
            dayColumn.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            dayColumn.setPadding(dp(4), dp(5), dp(4), dp(5));
            dayColumn.setBackground(rounded(WHITE, dp(9)));

            LinearLayout.LayoutParams columnParams =
                    new LinearLayout.LayoutParams(
                            dp(isLandscape() ? 158 : 145),
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            columnParams.setMargins(dp(3), dp(2), dp(3), dp(4));

            TextView dayTitle = new TextView(context);
            dayTitle.setText(dayNames[i] + " " + day.get(Calendar.DAY_OF_MONTH));
            dayTitle.setTextColor(NAVY);
            dayTitle.setTextSize(12);
            dayTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            dayTitle.setGravity(Gravity.CENTER);
            dayTitle.setSingleLine(true);

            dayColumn.addView(dayTitle, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(29)
            ));

            View line = new View(context);
            line.setBackgroundColor(BORDER);

            dayColumn.addView(line, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(1)
            ));

            int count = 0;

            for (AgendaTask task : allTasks) {
                if (!date.equals(task.date)) continue;

                dayColumn.addView(createTaskCard(task));
                count++;
            }

            if (count == 0) {
                TextView empty = new TextView(context);
                empty.setText("لا توجد مهام");
                empty.setTextColor(MUTED);
                empty.setTextSize(10);
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(dp(2), dp(15), dp(2), dp(15));

                dayColumn.addView(empty);
            }

            daysContainer.addView(dayColumn, columnParams);
        }

        horizontal.addView(daysContainer,
                new HorizontalScrollView.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));

        content.addView(horizontal, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
    }

    // =====================================
    // بطاقة المهمة
    // =====================================

    private View createTaskCard(AgendaTask task) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(8), dp(7), dp(8), dp(7));
        card.setBackground(rounded(
                task.completed ? Color.rgb(239, 247, 244) : BACKGROUND,
                dp(8)
        ));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.topMargin = dp(4);
        cardParams.bottomMargin = dp(3);

        TextView title = new TextView(context);
        title.setText(task.title);
        title.setTextColor(task.completed ? GREEN : NAVY);
        title.setTextSize(12);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.RIGHT);

        card.addView(title);

        if (!task.start.isEmpty() || !task.end.isEmpty()) {
            TextView time = new TextView(context);

            String timeText = "";
            if (!task.start.isEmpty()) timeText += task.start;
            if (!task.end.isEmpty()) {
                if (!timeText.isEmpty()) timeText += "  —  ";
                timeText += task.end;
            }

            time.setText("◷  " + timeText);
            time.setTextColor(MUTED);
            time.setTextSize(10);

            card.addView(time);
        }

        if (!task.school.isEmpty()) {
            TextView school = new TextView(context);
            school.setText("المؤسسة: " + task.school);
            school.setTextColor(DEEP_BLUE);
            school.setTextSize(10);

            card.addView(school);
        }

        if (task.seriesId > 0) {
            TextView repeat = new TextView(context);
            repeat.setText("↻  مهمة متكررة");
            repeat.setTextColor(ROYAL_BLUE);
            repeat.setTextSize(9);

            card.addView(repeat);
        }

        TextView status = new TextView(context);
        status.setText(task.completed ? "✓ مكتملة" : "قيد الإنجاز");
        status.setTextColor(task.completed ? GREEN : MUTED);
        status.setTextSize(9);

        card.addView(status);

        card.setOnClickListener(v -> showTaskDetails(task));

        card.setOnLongClickListener(v -> {
            showTaskDetails(task);
            return true;
        });

        card.setLayoutParams(cardParams);

        return card;
    }

    // =====================================
    // قراءة المهام من قاعدة البيانات
    // =====================================

    private ArrayList<AgendaTask> getTasks() {
        ArrayList<AgendaTask> tasks = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT a.id, a.series_id, a.school_id, " +
                            "a.title, a.task_date, a.start_time, " +
                            "a.end_time, a.notes, a.is_completed, " +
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

                task.seriesId = cursor.isNull(1)
                        ? -1 : cursor.getLong(1);

                task.schoolId = cursor.isNull(2)
                        ? -1 : cursor.getLong(2);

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
            Toast.makeText(
                    context,
                    "تعذر تحميل المهام: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

        } finally {
            if (cursor != null) cursor.close();
        }

        return tasks;
    }

    private ArrayList<AgendaTask> getTasksForDate(String date) {
        ensureOccurrencesThrough(date);

        ArrayList<AgendaTask> result = new ArrayList<>();

        for (AgendaTask task : getTasks()) {
            if (date.equals(task.date)) {
                result.add(task);
            }
        }

        return result;
    }

    // =====================================
    // إنشاء نسخ المهام المتكررة
    // =====================================

    private void ensureOccurrencesThrough(String throughDate) {
        Calendar through = parseDate(throughDate);
        if (through == null) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id, title, start_date, repeat_type, " +
                            "week_days, end_date, start_time, end_time, " +
                            "school_id, notes " +
                            "FROM agenda_series WHERE is_active = 1",
                    null
            );

            while (cursor.moveToNext()) {
                long seriesId = cursor.getLong(0);

                String title = safe(cursor.getString(1));
                String startDate = safe(cursor.getString(2));
                int repeatType = cursor.getInt(3);
                String weekDays = safe(cursor.getString(4));
                String endDate = safe(cursor.getString(5));
                String startTime = safe(cursor.getString(6));
                String endTime = safe(cursor.getString(7));

                long schoolId = cursor.isNull(8)
                        ? -1 : cursor.getLong(8);

                String notes = safe(cursor.getString(9));

                Calendar start = parseDate(startDate);
                if (start == null) continue;

                Calendar limit = (Calendar) through.clone();

                if (!endDate.isEmpty()) {
                    Calendar seriesEnd = parseDate(endDate);

                    if (seriesEnd != null && seriesEnd.before(limit)) {
                        limit = seriesEnd;
                    }
                }

                if (start.after(limit)) continue;

                Calendar current = (Calendar) start.clone();

                while (!current.after(limit)) {
                    boolean shouldCreate = false;

                    if (repeatType == REPEAT_DAILY) {
                        shouldCreate = true;

                    } else if (repeatType == REPEAT_WEEKLY) {
                        int day = current.get(Calendar.DAY_OF_WEEK);
                        shouldCreate = containsWeekDay(weekDays, day);
                    }

                    if (shouldCreate) {
                        String date = getDateString(current);

                        if (!occurrenceExists(db, seriesId, date)) {
                            ContentValues values = new ContentValues();

                            values.put("series_id", seriesId);
                            values.put("title", title);
                            values.put("task_date", date);
                            values.put("start_time", startTime);
                            values.put("end_time", endTime);

                            if (schoolId > 0) {
                                values.put("school_id", schoolId);
                            } else {
                                values.putNull("school_id");
                            }

                            values.put("notes", notes);
                            values.put("is_completed", 0);

                            db.insert("agenda_tasks", null, values);
                        }
                    }

                    current.add(Calendar.DAY_OF_MONTH, 1);
                }
            }

        } catch (Exception e) {
            Toast.makeText(
                    context,
                    "تعذر تجهيز المهام المتكررة",
                    Toast.LENGTH_SHORT
            ).show();

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private boolean occurrenceExists(
            SQLiteDatabase db,
            long seriesId,
            String date
    ) {
        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id FROM agenda_tasks " +
                            "WHERE series_id = ? AND task_date = ? LIMIT 1",
                    new String[]{
                            String.valueOf(seriesId),
                            date
                    }
            );

            return cursor.moveToFirst();

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private boolean containsWeekDay(String days, int day) {
        if (days == null || days.trim().isEmpty()) return false;

        String[] values = days.split(",");

        for (String value : values) {
            try {
                if (Integer.parseInt(value.trim()) == day) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }

        return false;
    }

    private void showEmptyMessage(String message) {
        TextView empty = new TextView(context);
        empty.setText(message);
        empty.setTextColor(MUTED);
        empty.setTextSize(13);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(12), dp(35), dp(12), dp(35));

        content.addView(empty, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
    }
    // =====================================
    // تفاصيل المهمة
    // =====================================

    private void showTaskDetails(AgendaTask task) {
        if (task == null) return;

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(12), dp(18), dp(8));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = new TextView(context);
        title.setText(task.title);
        title.setTextColor(NAVY);
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        box.addView(title);

        addDetailLine(box, "التاريخ", formatArabicDate(task.date));

        if (!task.start.isEmpty() || !task.end.isEmpty()) {
            addDetailLine(box, "التوقيت",
                    task.start + (task.end.isEmpty() ? "" : "  —  " + task.end));
        }

        if (!task.school.isEmpty()) {
            addDetailLine(box, "المؤسسة", task.school);
        }

        if (!task.notes.isEmpty()) {
            addDetailLine(box, "ملاحظات", task.notes);
        }

        addDetailLine(box, "الحالة",
                task.completed ? "مكتملة" : "غير مكتملة");

        if (task.seriesId > 0) {
            addDetailLine(box, "التكرار", "مهمة متكررة");
        }

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("تفاصيل المهمة")
                .setView(box)
                .setPositiveButton(
                        task.completed ? "إلغاء الإنجاز" : "تحديد كمكتملة",
                        (d, which) -> toggleComplete(task)
                )
                .setNeutralButton("تعديل", null)
                .setNegativeButton("إغلاق", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setOnClickListener(v -> {
                        dialog.dismiss();

                        if (task.seriesId > 0) {
                            showRecurringEditChoice(task);
                        } else {
                            showTaskForm(task, false);
                        }
                    });
        });

        dialog.show();
    }

    private void addDetailLine(
            LinearLayout parent,
            String label,
            String value
    ) {
        TextView line = new TextView(context);
        line.setText(label + ": " + value);
        line.setTextColor(NAVY);
        line.setTextSize(13);
        line.setPadding(0, dp(7), 0, dp(7));
        parent.addView(line);
    }

    // =====================================
    // جلب مهمة واحدة
    // =====================================

    private AgendaTask getTask(long taskId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT a.id, a.series_id, a.school_id, " +
                            "a.title, a.task_date, a.start_time, " +
                            "a.end_time, a.notes, a.is_completed, " +
                            "COALESCE(s.name, '') " +
                            "FROM agenda_tasks a " +
                            "LEFT JOIN schools s ON s.id = a.school_id " +
                            "WHERE a.id = ? LIMIT 1",
                    new String[]{String.valueOf(taskId)}
            );

            if (!cursor.moveToFirst()) return null;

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

            return task;

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    // =====================================
    // خيارات تعديل المهمة المتكررة
    // =====================================

    private void showRecurringEditChoice(AgendaTask task) {
        String[] choices = {
                "تعديل هذه الحصة فقط",
                "تعديل هذه الحصة والحصص المستقبلية",
                "إيقاف التكرار ابتداءً من هذه الحصة"
        };

        new AlertDialog.Builder(context)
                .setTitle("تعديل حصة متكررة")
                .setItems(choices, (dialog, which) -> {
                    if (which == 0) {
                        showTaskForm(task, false);

                    } else if (which == 1) {
                        showTaskForm(task, true);

                    } else {
                        new AlertDialog.Builder(context)
                                .setTitle("إيقاف التكرار")
                                .setMessage(
                                        "ستبقى الحصص السابقة محفوظة، " +
                                        "ولن يتم إنشاء حصص جديدة بعد هذه الحصة."
                                )
                                .setNegativeButton("إلغاء", null)
                                .setPositiveButton("تأكيد", (d, w) -> {
                                    stopSeriesAt(task);
                                })
                                .show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void detachRecurringOccurrence(AgendaTask task) {
        if (task == null) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.putNull("series_id");

        db.update(
                "agenda_tasks",
                values,
                "id = ?",
                new String[]{String.valueOf(task.id)}
        );
    }

    private void stopSeriesAt(AgendaTask task) {
        if (task == null || task.seriesId <= 0) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Calendar current = parseDate(task.date);
        if (current == null) return;

        current.add(Calendar.DAY_OF_MONTH, -1);
        String previousDate = getDateString(current);

        ContentValues values = new ContentValues();
        values.put("end_date", previousDate);
        values.put("is_active", 0);

        db.update(
                "agenda_series",
                values,
                "id = ?",
                new String[]{String.valueOf(task.seriesId)}
        );

        detachRecurringOccurrence(task);

        showMessage("تم إيقاف التكرار مع الاحتفاظ بالحصص السابقة.");
        renderContent();
    }

    // =====================================
    // تغيير حالة الإنجاز
    // =====================================

    private void toggleComplete(AgendaTask task) {
        if (task == null) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        boolean completed = !task.completed;

        ContentValues values = new ContentValues();
        values.put("is_completed", completed ? 1 : 0);

        db.update(
                "agenda_tasks",
                values,
                "id = ?",
                new String[]{String.valueOf(task.id)}
        );

        if (notificationScheduler != null) {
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
        }

        showMessage(completed ? "تم إنجاز المهمة." : "تم إلغاء الإنجاز.");
        renderContent();
    }

    // =====================================
    // حذف المهمة
    // =====================================

    private void confirmDelete(AgendaTask task) {
        if (task == null) return;

        if (task.seriesId > 0) {
            new AlertDialog.Builder(context)
                    .setTitle("حصة متكررة")
                    .setMessage(
                            "هذه الحصة مرتبطة بسلسلة متكررة. " +
                            "حذف حصة واحدة يتطلب تسجيل استثناء حتى لا " +
                            "تظهر مجدداً عند تحديث الجدول. " +
                            "لم يتم حذفها حفاظاً على بياناتك."
                    )
                    .setPositiveButton("حسناً", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(context)
                .setTitle("حذف المهمة")
                .setMessage("هل تريد حذف هذه المهمة نهائياً؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (dialog, which) -> {
                    dbHelper.getWritableDatabase().delete(
                            "agenda_tasks",
                            "id = ?",
                            new String[]{String.valueOf(task.id)}
                    );

                    if (notificationScheduler != null) {
                        notificationScheduler.cancelTask(task.id);
                    }

                    showMessage("تم حذف المهمة.");
                    renderContent();
                })
                .show();
    }

    // =====================================
    // نموذج إضافة أو تعديل المهمة
    // =====================================

    private void showTaskForm(
            AgendaTask task,
            boolean futureOccurrences
    ) {
        boolean editing = task != null;

        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(16), dp(8), dp(16), dp(8));
        form.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView formScroll = new ScrollView(context);
        formScroll.setFillViewport(false);
        formScroll.addView(form);

        EditText titleInput = createEditText("عنوان المهمة");
        titleInput.setText(editing ? task.title : "");
        form.addView(createFormLabel("عنوان المهمة"));
        form.addView(titleInput);

        final String[] selectedDate = {
                editing ? task.date : getTodayString()
        };

        Button dateButton = createPickerButton(
                formatArabicDate(selectedDate[0])
        );

        form.addView(createFormLabel("التاريخ"));
        form.addView(dateButton);

        dateButton.setOnClickListener(v -> {
            Calendar selected = parseDate(selectedDate[0]);
            if (selected == null) selected = Calendar.getInstance();

            DatePickerDialog picker = new DatePickerDialog(
                    context,
                    (view, year, month, day) -> {
                        Calendar chosen = Calendar.getInstance();
                        chosen.set(year, month, day);
                        selectedDate[0] = getDateString(chosen);
                        dateButton.setText(
                                formatArabicDate(selectedDate[0])
                        );
                    },
                    selected.get(Calendar.YEAR),
                    selected.get(Calendar.MONTH),
                    selected.get(Calendar.DAY_OF_MONTH)
            );

            picker.show();
        });

        final String[] startTime = {
                editing ? task.start : ""
        };

        final String[] endTime = {
                editing ? task.end : ""
        };

        Button startButton = createPickerButton(
                startTime[0].isEmpty() ? "اختيار وقت البداية" : startTime[0]
        );

        Button endButton = createPickerButton(
                endTime[0].isEmpty() ? "اختيار وقت النهاية" : endTime[0]
        );

        form.addView(createFormLabel("وقت البداية"));
        form.addView(startButton);

        form.addView(createFormLabel("وقت النهاية"));
        form.addView(endButton);

        startButton.setOnClickListener(v ->
                showTimePicker(startTime, startButton, "اختيار وقت البداية")
        );

        endButton.setOnClickListener(v ->
                showTimePicker(endTime, endButton, "اختيار وقت النهاية")
        );

        // اختيار المؤسسة
        final long[] schoolId = {
                editing ? task.schoolId : -1
        };

        final String[] schoolName = {
                editing ? task.school : ""
        };

        Button schoolButton = createPickerButton(
                schoolName[0].isEmpty()
                        ? "بدون مؤسسة"
                        : schoolName[0]
        );

        form.addView(createFormLabel("المؤسسة (اختياري)"));
        form.addView(schoolButton);

        schoolButton.setOnClickListener(v ->
                showSchoolPicker(schoolId, schoolName, schoolButton)
        );

        EditText notesInput = createEditText("ملاحظات إضافية");
        notesInput.setMinLines(2);
        notesInput.setGravity(Gravity.TOP | Gravity.RIGHT);
        notesInput.setText(editing ? task.notes : "");

        form.addView(createFormLabel("الملاحظات"));
        form.addView(notesInput);

        // إعدادات التكرار تظهر عند إنشاء مهمة جديدة فقط
        Spinner repeatSpinner = null;
        CheckBox[] weekDayChecks = null;
        Spinner repeatEndSpinner = null;
        final String[] repeatEndDate = {""};

        if (!editing) {
            form.addView(createFormLabel("نوع التكرار"));

            repeatSpinner = new Spinner(context);

            ArrayAdapter<String> repeatAdapter =
                    new ArrayAdapter<>(
                            context,
                            android.R.layout.simple_spinner_item,
                            new String[]{
                                    "دون تكرار",
                                    "يومي",
                                    "أسبوعي"
                            }
                    );

            repeatAdapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );

            repeatSpinner.setAdapter(repeatAdapter);
            form.addView(repeatSpinner);

            form.addView(createFormLabel("أيام التكرار الأسبوعي"));

            LinearLayout daysBox = new LinearLayout(context);
            daysBox.setOrientation(LinearLayout.VERTICAL);
            daysBox.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

            String[] dayNames = {
                    "الأحد", "الاثنين", "الثلاثاء",
                    "الأربعاء", "الخميس", "الجمعة", "السبت"
            };

            weekDayChecks = new CheckBox[7];

            for (int i = 0; i < 7; i++) {
                CheckBox check = new CheckBox(context);
                check.setText(dayNames[i]);
                check.setTextColor(NAVY);
                check.setChecked(false);

                weekDayChecks[i] = check;
                daysBox.addView(check);
            }

            form.addView(daysBox);

            form.addView(createFormLabel("مدة التكرار"));

            repeatEndSpinner = new Spinner(context);

            ArrayAdapter<String> endAdapter =
                    new ArrayAdapter<>(
                            context,
                            android.R.layout.simple_spinner_item,
                            new String[]{
                                    "مستمر دون تاريخ نهاية",
                                    "إلى تاريخ محدد"
                            }
                    );

            endAdapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );

            repeatEndSpinner.setAdapter(endAdapter);
            form.addView(repeatEndSpinner);

            Button endDateButton = createPickerButton(
                    "اختيار تاريخ نهاية التكرار"
            );

            endDateButton.setVisibility(View.GONE);
            form.addView(endDateButton);

            repeatEndSpinner.setOnItemSelectedListener(
                    new android.widget.AdapterView.OnItemSelectedListener() {
                        @Override
                        public void onItemSelected(
                                android.widget.AdapterView<?> parent,
                                View view,
                                int position,
                                long id
                        ) {
                            endDateButton.setVisibility(
                                    position == 1 ? View.VISIBLE : View.GONE
                            );
                        }

                        @Override
                        public void onNothingSelected(
                                android.widget.AdapterView<?> parent
                        ) {
                        }
                    }
            );

            endDateButton.setOnClickListener(v -> {
                Calendar selected = parseDate(selectedDate[0]);
                if (selected == null) selected = Calendar.getInstance();

                DatePickerDialog picker = new DatePickerDialog(
                        context,
                        (view, year, month, day) -> {
                            Calendar chosen = Calendar.getInstance();
                            chosen.set(year, month, day);

                            repeatEndDate[0] = getDateString(chosen);

                            endDateButton.setText(
                                    formatArabicDate(repeatEndDate[0])
                            );
                        },
                        selected.get(Calendar.YEAR),
                        selected.get(Calendar.MONTH),
                        selected.get(Calendar.DAY_OF_MONTH)
                );

                picker.show();
            });
        }

        final Spinner finalRepeatSpinner = repeatSpinner;
        final CheckBox[] finalWeekDayChecks = weekDayChecks;
        final Spinner finalRepeatEndSpinner = repeatEndSpinner;

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(editing ? "تعديل المهمة" : "إضافة مهمة")
                .setView(formScroll)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", null)
                .setNeutralButton(
                        editing ? "حذف" : "إغلاق",
                        editing ? (d, w) -> confirmDelete(task) : null
                )
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {
                        String titleValue =
                                titleInput.getText().toString().trim();

                        String notesValue =
                                notesInput.getText().toString().trim();

                        if (titleValue.isEmpty()) {
                            titleInput.setError("أدخل عنوان المهمة");
                            return;
                        }

                        if (!validTimeRange(
                                startTime[0],
                                endTime[0]
                        )) {
                            showMessage(
                                    "وقت النهاية يجب أن يكون بعد وقت البداية."
                            );
                            return;
                        }

                        if (editing) {
                            saveEditedTask(
                                    task,
                                    titleValue,
                                    selectedDate[0],
                                    startTime[0],
                                    endTime[0],
                                    schoolId[0],
                                    notesValue,
                                    futureOccurrences
                            );

                            dialog.dismiss();
                            return;
                        }

                        int repeatType = finalRepeatSpinner.getSelectedItemPosition();

                        String days = "";

                        if (repeatType == REPEAT_WEEKLY) {
                            StringBuilder selectedDays = new StringBuilder();

                            for (int i = 0; i < finalWeekDayChecks.length; i++) {
                                if (finalWeekDayChecks[i].isChecked()) {
                                    if (selectedDays.length() > 0) {
                                        selectedDays.append(",");
                                    }

                                    selectedDays.append(i + 1);
                                }
                            }

                            days = selectedDays.toString();

                            if (days.isEmpty()) {
                                showMessage("اختر يوماً واحداً على الأقل.");
                                return;
                            }
                        }

                        String endDate = "";

                        if (repeatType != REPEAT_NONE
                                && finalRepeatEndSpinner.getSelectedItemPosition() == 1) {
                            endDate = repeatEndDate[0];

                            if (endDate.isEmpty()) {
                                showMessage("حدد تاريخ نهاية التكرار.");
                                return;
                            }

                            Calendar start = parseDate(selectedDate[0]);
                            Calendar end = parseDate(endDate);

                            if (start == null || end == null || end.before(start)) {
                                showMessage("تاريخ النهاية غير صحيح.");
                                return;
                            }
                        }

                        saveNewTask(
                                titleValue,
                                selectedDate[0],
                                startTime[0],
                                endTime[0],
                                schoolId[0],
                                notesValue,
                                repeatType,
                                days,
                                endDate
                        );

                        dialog.dismiss();
                    });
        });

        dialog.show();
    }

    // =====================================
    // حفظ مهمة جديدة
    // =====================================

    private void saveNewTask(
            String title,
            String date,
            String start,
            String end,
            long schoolId,
            String notes,
            int repeatType,
            String weekDays,
            String endDate
    ) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        if (repeatType == REPEAT_NONE) {
            ContentValues values = new ContentValues();

            values.put("title", title);
            values.put("task_date", date);
            values.put("start_time", start);
            values.put("end_time", end);

            if (schoolId > 0) {
                values.put("school_id", schoolId);
            } else {
                values.putNull("school_id");
            }

            values.put("notes", notes);
            values.put("is_completed", 0);

            long id = db.insert("agenda_tasks", null, values);

            if (id > 0 && notificationScheduler != null) {
                notificationScheduler.scheduleTask(
                        id, title, date, start
                );
            }

            showMessage("تمت إضافة المهمة.");
            renderContent();
            return;
        }

        String firstDate = date;

        if (repeatType == REPEAT_WEEKLY) {
            Calendar current = parseDate(date);

            if (current == null) {
                showMessage("التاريخ غير صحيح.");
                return;
            }

            int guard = 0;

            while (!containsWeekDay(
                    weekDays,
                    current.get(Calendar.DAY_OF_WEEK)
            ) && guard < 7) {
                current.add(Calendar.DAY_OF_MONTH, 1);
                guard++;
            }

            firstDate = getDateString(current);
        }

        ContentValues seriesValues = new ContentValues();

        seriesValues.put("title", title);
        seriesValues.put("start_date", firstDate);
        seriesValues.put("repeat_type", repeatType);
        seriesValues.put("week_days", weekDays);

        if (endDate == null || endDate.isEmpty()) {
            seriesValues.putNull("end_date");
        } else {
            seriesValues.put("end_date", endDate);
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
            showMessage("تعذر إنشاء التكرار.");
            return;
        }

        ContentValues taskValues = new ContentValues();

        taskValues.put("series_id", seriesId);
        taskValues.put("title", title);
        taskValues.put("task_date", firstDate);
        taskValues.put("start_time", start);
        taskValues.put("end_time", end);

        if (schoolId > 0) {
            taskValues.put("school_id", schoolId);
        } else {
            taskValues.putNull("school_id");
        }

        taskValues.put("notes", notes);
        taskValues.put("is_completed", 0);

        long taskId = db.insert(
                "agenda_tasks",
                null,
                taskValues
        );

        if (taskId > 0 && notificationScheduler != null) {
            notificationScheduler.scheduleTask(
                    taskId,
                    title,
                    firstDate,
                    start
            );
        }

        showMessage("تمت إضافة المهمة المتكررة.");
        renderContent();
    }

    // =====================================
    // حفظ تعديل المهمة
    // =====================================

    private void saveEditedTask(
            AgendaTask task,
            String title,
            String date,
            String start,
            String end,
            long schoolId,
            String notes,
            boolean futureOccurrences
    ) {
        if (task == null) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("title", title);
        values.put("task_date", date);
        values.put("start_time", start);
        values.put("end_time", end);

        if (schoolId > 0) {
            values.put("school_id", schoolId);
        } else {
            values.putNull("school_id");
        }

        values.put("notes", notes);

        if (task.seriesId <= 0 || !futureOccurrences) {
            if (task.seriesId > 0) {
                detachRecurringOccurrence(task);
            }

            db.update(
                    "agenda_tasks",
                    values,
                    "id = ?",
                    new String[]{String.valueOf(task.id)}
            );

            if (notificationScheduler != null) {
                notificationScheduler.cancelTask(task.id);

                if (!task.completed) {
                    notificationScheduler.scheduleTask(
                            task.id,
                            title,
                            date,
                            start
                    );
                }
            }

            showMessage("تم حفظ تعديل هذه المهمة فقط.");
            renderContent();
            return;
        }

        // تعديل السلسلة الحالية والحصص المستقبلية فقط.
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
                "id = ?",
                new String[]{String.valueOf(task.seriesId)}
        );

        db.update(
                "agenda_tasks",
                values,
                "series_id = ? AND task_date >= ?",
                new String[]{
                        String.valueOf(task.seriesId),
                        task.date
                }
        );

        // تحديث إشعار الحصة التي تم تعديلها.
        if (notificationScheduler != null) {
            notificationScheduler.cancelTask(task.id);

            if (!task.completed) {
                notificationScheduler.scheduleTask(
                        task.id,
                        title,
                        date,
                        start
                );
            }
        }

        showMessage("تم تعديل هذه الحصة والحصص المستقبلية.");
        renderContent();
    }

    // =====================================
    // اختيار المؤسسة
    // =====================================

    private void showSchoolPicker(
            long[] selectedId,
            String[] selectedName,
            Button targetButton
    ) {
        ArrayList<Long> ids = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();

        ids.add(-1L);
        names.add("بدون مؤسسة");

        Cursor cursor = null;

        try {
            cursor = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id, name FROM schools ORDER BY name ASC",
                    null
            );

            while (cursor.moveToNext()) {
                ids.add(cursor.getLong(0));
                names.add(safe(cursor.getString(1)));
            }

        } catch (Exception e) {
            showMessage("تعذر تحميل المؤسسات.");
            return;

        } finally {
            if (cursor != null) cursor.close();
        }

        String[] options = names.toArray(new String[0]);

        int checked = 0;

        for (int i = 0; i < ids.size(); i++) {
            if (ids.get(i) == selectedId[0]) {
                checked = i;
                break;
            }
        }

        new AlertDialog.Builder(context)
                .setTitle("اختيار المؤسسة")
                .setSingleChoiceItems(
                        options,
                        checked,
                        (dialog, which) -> {
                            selectedId[0] = ids.get(which);
                            selectedName[0] = names.get(which);

                            targetButton.setText(
                                    names.get(which)
                            );

                            dialog.dismiss();
                        }
                )
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =====================================
    // اختيار الوقت
    // =====================================

    private void showTimePicker(
            String[] selectedTime,
            Button targetButton,
            String emptyText
    ) {
        Calendar now = Calendar.getInstance();

        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);

        if (!selectedTime[0].isEmpty()) {
            try {
                String[] parts = selectedTime[0].split(":");
                hour = Integer.parseInt(parts[0]);
                minute = Integer.parseInt(parts[1]);
            } catch (Exception ignored) {
            }
        }

        TimePickerDialog picker = new TimePickerDialog(
                context,
                (view, selectedHour, selectedMinute) -> {
                    selectedTime[0] = String.format(
                            Locale.US,
                            "%02d:%02d",
                            selectedHour,
                            selectedMinute
                    );

                    targetButton.setText(selectedTime[0]);
                },
                hour,
                minute,
                true
        );

        picker.setButton(
                TimePickerDialog.BUTTON_NEUTRAL,
                "مسح",
                (dialog, which) -> {
                    selectedTime[0] = "";
                    targetButton.setText(emptyText);
                }
        );

        picker.show();
    }

    // =====================================
    // أدوات إنشاء عناصر النموذج
    // =====================================

    private EditText createEditText(String hint) {
        EditText input = new EditText(context);

        input.setHint(hint);
        input.setTextColor(NAVY);
        input.setHintTextColor(MUTED);
        input.setTextSize(14);
        input.setSingleLine(false);
        input.setPadding(
                dp(12),
                dp(8),
                dp(12),
                dp(8)
        );

        input.setBackground(rounded(WHITE, dp(9)));
        input.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.bottomMargin = dp(8);
        input.setLayoutParams(params);

        return input;
    }

    private TextView createFormLabel(String text) {
        TextView label = new TextView(context);

        label.setText(text);
        label.setTextColor(NAVY);
        label.setTextSize(12);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setGravity(Gravity.RIGHT);

        label.setPadding(
                dp(2),
                dp(7),
                dp(2),
                dp(4)
        );

        return label;
    }

    private Button createPickerButton(String text) {
        Button button = new Button(context);

        button.setText(text);
        button.setTextSize(12);
        button.setTextColor(NAVY);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);

        button.setBackground(rounded(WHITE, dp(9)));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(44)
                );

        params.bottomMargin = dp(6);
        button.setLayoutParams(params);

        return button;
    }

    // =====================================
    // أدوات عامة
    // =====================================

    private Button button(
            String text,
            int backgroundColor,
            int textColor
    ) {
        Button button = new Button(context);

        button.setText(text);
        button.setTextColor(textColor);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(3), 0, dp(3), 0);
        button.setBackground(
                rounded(backgroundColor, dp(8))
        );

        return button;
    }

    private GradientDrawable rounded(
            int color,
            int radius
    ) {
        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(radius);

        return drawable;
    }

    private GradientDrawable createRoundedBackground(
            int color,
            int radius,
            int strokeColor,
            int strokeWidth
    ) {
        GradientDrawable drawable = rounded(color, radius);

        if (strokeWidth > 0) {
            drawable.setStroke(
                    dp(strokeWidth),
                    strokeColor
            );
        }

        return drawable;
    }

    private int dp(int value) {
        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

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

            Date date = format.parse(value);

            if (date == null) return null;

            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);

            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            return calendar;

        } catch (Exception e) {
            return null;
        }
    }

    private String formatArabicDate(String value) {
        Calendar calendar = parseDate(value);

        if (calendar == null) return safe(value);

        String[] days = {
                "",
                "الأحد",
                "الاثنين",
                "الثلاثاء",
                "الأربعاء",
                "الخميس",
                "الجمعة",
                "السبت"
        };

        return days[calendar.get(Calendar.DAY_OF_WEEK)]
                + " "
                + calendar.get(Calendar.DAY_OF_MONTH);
    }

    private boolean validTimeRange(
            String start,
            String end
    ) {
        if (start == null || start.isEmpty()
                || end == null || end.isEmpty()) {
            return true;
        }

        try {
            return start.compareTo(end) < 0;
        } catch (Exception e) {
            return false;
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private boolean isLandscape() {
        return context.getResources()
                .getConfiguration()
                .orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    private void showMessage(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}

