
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
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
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

    private static final int UPCOMING_COLOR =
            Color.rgb(155, 215, 245);

    private static final int COMPLETED_COLOR =
            Color.rgb(125, 215, 155);

    private static final int OVERDUE_COLOR =
            Color.rgb(245, 145, 145);

    private static class AgendaTask {
        long id;
        long seriesId = -1;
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

        notificationScheduler =
                new AgendaNotificationScheduler(context);

        selectedWeek = Calendar.getInstance();

        setSundayStart(selectedWeek);
    }

    private boolean isLandscape() {

        return context.getResources()
                .getConfiguration()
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

        root.addView(
                header,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(landscape ? 25 : 32)
                )
        );

        LinearLayout tabs = new LinearLayout(context);

        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        tabs.setGravity(Gravity.CENTER);
        tabs.setBackground(rounded(BORDER, dp(9)));
        tabs.setPadding(dp(2), dp(2), dp(2), dp(2));

        dailyTab = button("العرض اليومي", ROYAL_BLUE, WHITE);
        weeklyTab = button("العرض الأسبوعي", WHITE, NAVY);

        LinearLayout.LayoutParams tabParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(landscape ? 29 : 35),
                        1
                );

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

        mainScrollView.addView(
                content,
                new ScrollView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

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
                    .getDisplayMetrics()
                    .heightPixels;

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

        dailyTab.setBackground(
                rounded(
                        currentView == DAILY ? ROYAL_BLUE : WHITE,
                        dp(8)
                )
        );

        dailyTab.setTextColor(
                currentView == DAILY ? WHITE : NAVY
        );

        weeklyTab.setBackground(
                rounded(
                        currentView == WEEKLY ? ROYAL_BLUE : WHITE,
                        dp(8)
                )
        );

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

        section.setPadding(
                dp(12),
                dp(9),
                dp(12),
                dp(9)
        );

        section.setBackground(rounded(DEEP_BLUE, dp(9)));

        TextView marker = new TextView(context);

        marker.setText("●");
        marker.setTextColor(GOLD);
        marker.setTextSize(15);
        marker.setGravity(Gravity.CENTER);

        section.addView(
                marker,
                new LinearLayout.LayoutParams(
                        dp(25),
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        TextView title = new TextView(context);

        title.setText(formatArabicDate(date));
        title.setTextColor(WHITE);
        title.setTextSize(13);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);

        section.addView(
                title,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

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
        content.removeAllViews();

        Calendar start = (Calendar) selectedWeek.clone();
        setSundayStart(start);

        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_MONTH, 6);

        ensureOccurrencesThrough(getDateString(end));

        TextView title = new TextView(context);
        title.setText("الجدول الأسبوعي");
        title.setTextColor(navy);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(dp(8), dp(12), dp(8), dp(12));
        content.addView(title);

        LinearLayout weekInfo = new LinearLayout(context);
        weekInfo.setOrientation(LinearLayout.HORIZONTAL);
        weekInfo.setGravity(Gravity.CENTER);
        weekInfo.setPadding(dp(8), dp(5), dp(8), dp(12));

        TextView dateRange = new TextView(context);
        dateRange.setText(
                getDateString(start) + "  -  " + getDateString(end)
        );
        dateRange.setTextColor(muted);
        dateRange.setTextSize(13);
        dateRange.setGravity(Gravity.CENTER);

        weekInfo.addView(dateRange,
                new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1
                ));

        content.addView(weekInfo);

        LinearLayout navigation = new LinearLayout(context);
        navigation.setGravity(Gravity.CENTER);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setPadding(dp(5), dp(4), dp(5), dp(10));

        TextView previous = createNavigationButton("الأسبوع السابق");
        previous.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_MONTH, -7);
            renderContent();
        });

        TextView next = createNavigationButton("الأسبوع التالي");
        next.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_MONTH, 7);
            renderContent();
        });

        TextView today = createNavigationButton("هذا الأسبوع");
        today.setOnClickListener(v -> {
            selectedWeek = Calendar.getInstance();
            setSundayStart(selectedWeek);
            renderContent();
        });

        navigation.addView(previous,
                new LinearLayout.LayoutParams(
                        0, dp(38), 1
                ));

        navigation.addView(today,
                new LinearLayout.LayoutParams(
                        0, dp(38), 1
                ));

        navigation.addView(next,
                new LinearLayout.LayoutParams(
                        0, dp(38), 1
                ));

        content.addView(navigation);

        HorizontalScrollView horizontal = new HorizontalScrollView(context);
        horizontal.setHorizontalScrollBarEnabled(true);
        horizontal.setFillViewport(false);

        LinearLayout daysContainer = new LinearLayout(context);
        daysContainer.setOrientation(LinearLayout.HORIZONTAL);
        daysContainer.setLayoutDirection(View.LAYOUT_DIRECTION.RTL);

        String[] dayNames = {
                "الأحد", "الاثنين", "الثلاثاء", "الأربعاء",
                "الخميس", "الجمعة", "السبت"
        };

        for (int i = 0; i < 7; i++) {
            Calendar day = (Calendar) start.clone();
            day.add(Calendar.DAY_OF_MONTH, i);

            String date = getDateString(day);

            LinearLayout dayColumn = new LinearLayout(context);
            dayColumn.setOrientation(LinearLayout.VERTICAL);
            dayColumn.setPadding(dp(5), dp(6), dp(5), dp(8));
            dayColumn.setBackground(createRoundedBackground(
                    white, border, 1, 10
            ));

            LinearLayout.LayoutParams columnParams =
                    new LinearLayout.LayoutParams(
                            dp(158),
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            columnParams.setMargins(dp(4), dp(3), dp(4), dp(8));
            daysContainer.addView(dayColumn, columnParams);

            TextView dayHeader = new TextView(context);
            dayHeader.setText(dayNames[i] + " " + day.get(Calendar.DAY_OF_MONTH));
            dayHeader.setTextColor(Color.WHITE);
            dayHeader.setTextSize(13);
            dayHeader.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            dayHeader.setGravity(Gravity.CENTER);
            dayHeader.setPadding(dp(5), dp(11), dp(5), dp(11));
            dayHeader.setBackground(createRoundedBackground(
                    navy, navy, 1, 8
            ));

            dayColumn.addView(dayHeader,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    ));

            addWeeklyDayTasks(dayColumn, date);
        }

        horizontal.addView(daysContainer);
        content.addView(horizontal,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));
    }

    private void addWeeklyDayTasks(
            LinearLayout dayColumn,
            String date
    ) {
        ArrayList<AgendaTask> tasks = getTasksForDate(date);

        if (tasks == null || tasks.isEmpty()) {
            TextView empty = new TextView(context);
            empty.setText("لا توجد مهام");
            empty.setTextColor(muted);
            empty.setTextSize(11);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(4), dp(18), dp(4), dp(18));

            dayColumn.addView(empty);
            return;
        }

        for (AgendaTask task : tasks) {
            addWeeklyTaskCard(dayColumn, task);
        }
    }

    private void addWeeklyTaskCard(
            LinearLayout parent,
            AgendaTask task
    ) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(9), dp(9), dp(9), dp(9));
        card.setBackground(createRoundedBackground(
                task.completed ? background : Color.WHITE,
                task.completed ? green : border,
                1,
                8
        ));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(7), 0, dp(2));
        parent.addView(card, params);

        TextView taskTitle = new TextView(context);
        taskTitle.setText(task.title == null ? "" : task.title);
        taskTitle.setTextColor(task.completed ? muted : navy);
        taskTitle.setTextSize(12);
        taskTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        taskTitle.setMaxLines(3);

        if (task.completed) {
            taskTitle.setPaintFlags(
                    taskTitle.getPaintFlags()
                            | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            );
        }

        card.addView(taskTitle);

        if (task.start != null && !task.start.trim().isEmpty()) {
            TextView time = new TextView(context);
            String timeText = task.start;

            if (task.end != null && !task.end.trim().isEmpty()) {
                timeText += " - " + task.end;
            }

            time.setText(timeText);
            time.setTextColor(royalBlue);
            time.setTextSize(11);
            time.setPadding(0, dp(5), 0, 0);
            card.addView(time);
        }

        if (task.school != null && !task.school.trim().isEmpty()) {
            TextView school = new TextView(context);
            school.setText(task.school);
            school.setTextColor(muted);
            school.setTextSize(10);
            school.setPadding(0, dp(4), 0, 0);
            card.addView(school);
        }

        card.setOnClickListener(v -> showTaskDetails(task));
    }

    private TextView createNavigationButton(String text) {
        TextView button = new TextView(context);
        button.setText(text);
        button.setTextColor(navy);
        button.setTextSize(11);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(3), dp(5), dp(3), dp(5));
        button.setBackground(createRoundedBackground(
                white, border, 1, 8
        ));
        return button;
    }

    private AgendaTask getTask(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT a.id, a.title, a.task_date, a.start_time, " +
                        "a.end_time, a.school_id, a.notes, " +
                        "a.is_completed, a.series_id, s.name " +
                        "FROM agenda_tasks a " +
                        "LEFT JOIN schools s ON a.school_id = s.id " +
                        "WHERE a.id = ? LIMIT 1",
                new String[]{String.valueOf(id)}
        );

        AgendaTask task = null;

        try {
            if (cursor.moveToFirst()) {
                task = new AgendaTask();

                task.id = cursor.getLong(0);
                task.title = cursor.getString(1);
                task.date = cursor.getString(2);
                task.start = cursor.getString(3);
                task.end = cursor.getString(4);

                task.school = cursor.isNull(9)
                        ? ""
                        : cursor.getString(9);

                task.notes = cursor.getString(6);
                task.completed = cursor.getInt(7) == 1;
                task.seriesId = cursor.isNull(8)
                        ? -1
                        : cursor.getLong(8);
            }
        } finally {
            cursor.close();
        }

        return task;
    }

    // =====================================
    // تفاصيل المهمة
    // =====================================

    private void showTaskDetails(AgendaTask task) {
        if (task == null) return;

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(15), dp(20), dp(10));

        TextView title = new TextView(context);
        title.setText(task.title == null ? "" : task.title);
        title.setTextColor(navy);
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        layout.addView(title);

        addDetailLine(layout, "التاريخ", task.date);
        addDetailLine(layout, "وقت البداية", task.start);
        addDetailLine(layout, "وقت النهاية", task.end);
        addDetailLine(layout, "المؤسسة", task.school);
        addDetailLine(layout, "الملاحظات", task.notes);

        addDetailLine(
                layout,
                "الحالة",
                task.completed ? "مكتملة" : "غير مكتملة"
        );

        if (task.seriesId > 0) {
            addDetailLine(layout, "التكرار", "مهمة متكررة");
        }

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(layout)
                .setPositiveButton("إغلاق", null)
                .setNeutralButton(
                        task.completed ? "إلغاء الإنجاز" : "إنجاز",
                        (d, which) -> toggleComplete(task)
                )
                .setNegativeButton("تعديل", (d, which) -> {
                    if (task.seriesId > 0) {
                        showRecurringEditChoice(task);
                    } else {
                        showTaskForm(task);
                    }
                })
                .create();

        dialog.setOnShowListener(v -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(navy);
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setTextColor(green);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(royalBlue);
        });

        dialog.show();
    }

    private void addDetailLine(
            LinearLayout parent,
            String label,
            String value
    ) {
        if (value == null || value.trim().isEmpty()) return;

        TextView line = new TextView(context);
        line.setText(label + ": " + value);
        line.setTextColor(navy);
        line.setTextSize(13);
        line.setPadding(0, dp(7), 0, dp(7));
        parent.addView(line);
    }

    // =====================================
    // خيارات تعديل المهمة المتكررة
    // =====================================

    private void showRecurringEditChoice(AgendaTask task) {
        String[] options = {
                "تعديل هذه الحصة فقط",
                "تعديل هذه الحصة والحصص المستقبلية",
                "إيقاف التكرار ابتداءً من هذه الحصة"
        };

        new AlertDialog.Builder(context)
                .setTitle("تعديل الحصة المتكررة")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        detachRecurringOccurrence(task);
                        showTaskForm(task);
                    } else if (which == 1) {
                        showTaskForm(task, true);
                    } else {
                        confirmStopRecurring(task);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void detachRecurringOccurrence(AgendaTask task) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.putNull("series_id");

        db.update(
                "agenda_tasks",
                values,
                "id = ?",
                new String[]{String.valueOf(task.id)}
        );

        task.seriesId = -1;
    }

    private void confirmStopRecurring(AgendaTask task) {
        new AlertDialog.Builder(context)
                .setTitle("إيقاف التكرار")
                .setMessage(
                        "سيتم الاحتفاظ بهذه الحصة والحصص الماضية، " +
                        "وسيتوقف إنشاء الحصص ابتداءً من هذه الحصة."
                )
                .setPositiveButton("إيقاف التكرار", (d, w) -> {
                    stopSeriesAt(task);
                    renderContent();
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void stopSeriesAt(AgendaTask task) {
        if (task.seriesId <= 0) return;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Calendar date = parseDate(task.date);
        date.add(Calendar.DAY_OF_MONTH, -1);

        ContentValues seriesValues = new ContentValues();
        seriesValues.put("end_date", getDateString(date));
        seriesValues.put("is_active", 0);

        db.update(
                "agenda_series",
                seriesValues,
                "id = ?",
                new String[]{String.valueOf(task.seriesId)}
        );

        ContentValues taskValues = new ContentValues();
        taskValues.putNull("series_id");

        db.update(
                "agenda_tasks",
                taskValues,
                "id = ?",
                new String[]{String.valueOf(task.id)}
        );

        task.seriesId = -1;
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

        renderContent();
    }

    // =====================================
    // حذف المهمة
    // =====================================

    private void confirmDelete(AgendaTask task) {
        if (task == null) return;

        new AlertDialog.Builder(context)
                .setTitle("حذف المهمة")
                .setMessage(
                        task.seriesId > 0
                                ? "هذه حصة متكررة. حذفها من السلسلة يحتاج إلى تسجيل استثناء حتى لا تعود للظهور."
                                : "هل تريد حذف هذه المهمة؟"
                )
                .setPositiveButton(
                        task.seriesId > 0 ? "إلغاء" : "حذف",
                        (dialog, which) -> {
                            if (task.seriesId > 0) return;

                            SQLiteDatabase db =
                                    dbHelper.getWritableDatabase();

                            db.delete(
                                    "agenda_tasks",
                                    "id = ?",
                                    new String[]{
                                            String.valueOf(task.id)
                                    }
                            );

                            if (notificationScheduler != null) {
                                notificationScheduler.cancelTask(task.id);
                            }

                            renderContent();
                        }
                )
                .setNegativeButton("رجوع", null)
                .show();
    }

    // =====================================
    // نموذج إضافة وتعديل المهمة
    // =====================================

    private void showTaskForm(AgendaTask task) {
        showTaskForm(task, false);
    }

    private void showTaskForm(
            AgendaTask task,
            boolean futureOccurrences
    ) {
        boolean editing = task != null;

        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(8));

        EditText titleInput = createEditText("عنوان المهمة");
        titleInput.setText(editing ? task.title : "");
        form.addView(titleInput);

        TextView dateLabel = createFormLabel("تاريخ المهمة");
        form.addView(dateLabel);

        TextView dateButton = createPickerButton(
                editing ? task.date : getTodayString()
        );
        form.addView(dateButton);

        dateButton.setOnClickListener(v -> {
            Calendar current = parseDate(dateButton.getText().toString());

            DatePickerDialog picker = new DatePickerDialog(
                    context,
                    (view, year, month, day) -> {
                        Calendar selected = Calendar.getInstance();
                        selected.set(year, month, day);
                        dateButton.setText(getDateString(selected));
                    },
                    current.get(Calendar.YEAR),
                    current.get(Calendar.MONTH),
                    current.get(Calendar.DAY_OF_MONTH)
            );

            picker.show();
        });

        EditText startInput = createEditText("وقت البداية (مثال 08:00)");
        startInput.setInputType(android.text.InputType.TYPE_CLASS_DATETIME);
        startInput.setText(editing ? task.start : "");
        form.addView(startInput);

        EditText endInput = createEditText("وقت النهاية (مثال 10:00)");
        endInput.setInputType(android.text.InputType.TYPE_CLASS_DATETIME);
        endInput.setText(editing ? task.end : "");
        form.addView(endInput);

        EditText notesInput = createEditText("ملاحظات");
        notesInput.setMinLines(2);
        notesInput.setGravity(Gravity.TOP | Gravity.RIGHT);
        notesInput.setText(editing ? task.notes : "");
        form.addView(notesInput);

        // اختيار التكرار يظهر عند إنشاء مهمة جديدة فقط.
        TextView repeatLabel = createFormLabel("التكرار");
        form.addView(repeatLabel);

        Spinner repeatSpinner = new Spinner(context);
        String[] repeatOptions = {
                "بدون تكرار",
                "يومي",
                "أسبوعي"
        };

        repeatSpinner.setAdapter(new ArrayAdapter<>(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                repeatOptions
        ));

        form.addView(repeatSpinner);

        LinearLayout weekdaysLayout = new LinearLayout(context);
        weekdaysLayout.setOrientation(LinearLayout.VERTICAL);
        weekdaysLayout.setPadding(0, dp(8), 0, dp(4));
        form.addView(weekdaysLayout);

        CheckBox[] weekdayChecks = new CheckBox[7];

        String[] weekdays = {
                "الأحد", "الاثنين", "الثلاثاء", "الأربعاء",
                "الخميس", "الجمعة", "السبت"
        };

        for (int i = 0; i < 7; i++) {
            CheckBox check = new CheckBox(context);
            check.setText(weekdays[i]);
            check.setTextColor(navy);
            check.setTextSize(13);
            weekdayChecks[i] = check;
            weekdaysLayout.addView(check);
        }

        TextView repeatEndLabel = createFormLabel("مدة التكرار");
        form.addView(repeatEndLabel);

        Spinner repeatEndSpinner = new Spinner(context);
        repeatEndSpinner.setAdapter(new ArrayAdapter<>(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{
                        "مستمر دون تاريخ نهاية",
                        "إلى تاريخ محدد"
                }
        ));

        form.addView(repeatEndSpinner);

        TextView repeatEndDate = createPickerButton("اختر تاريخ النهاية");
        form.addView(repeatEndDate);

        repeatEndDate.setVisibility(View.GONE);

        repeatEndDate.setOnClickListener(v -> {
            Calendar current = Calendar.getInstance();

            DatePickerDialog picker = new DatePickerDialog(
                    context,
                    (view, year, month, day) -> {
                        Calendar selected = Calendar.getInstance();
                        selected.set(year, month, day);
                        repeatEndDate.setText(getDateString(selected));
                    },
                    current.get(Calendar.YEAR),
                    current.get(Calendar.MONTH),
                    current.get(Calendar.DAY_OF_MONTH)
            );

            picker.show();
        });

        repeatSpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        weekdaysLayout.setVisibility(
                                position == 2 ? View.VISIBLE : View.GONE
                        );

                        repeatEndLabel.setVisibility(
                                position == 0 ? View.GONE : View.VISIBLE
                        );

                        repeatEndSpinner.setVisibility(
                                position == 0 ? View.GONE : View.VISIBLE
                        );

                        if (position == 0) {
                            repeatEndDate.setVisibility(View.GONE);
                        } else {
                            repeatEndDate.setVisibility(
                                    repeatEndSpinner.getSelectedItemPosition() == 1
                                            ? View.VISIBLE
                                            : View.GONE
                            );
                        }
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent
                    ) {
                    }
                }
        );

        repeatEndSpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        repeatEndDate.setVisibility(
                                repeatSpinner.getSelectedItemPosition() != 0
                                        && position == 1
                                        ? View.VISIBLE
                                        : View.GONE
                        );
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent
                    ) {
                    }
                }
        );

        // في وضع التعديل لا نعرض خيارات إنشاء سلسلة جديدة.
        if (editing) {
            repeatLabel.setVisibility(View.GONE);
            repeatSpinner.setVisibility(View.GONE);
            weekdaysLayout.setVisibility(View.GONE);
            repeatEndLabel.setVisibility(View.GONE);
            repeatEndSpinner.setVisibility(View.GONE);
            repeatEndDate.setVisibility(View.GONE);
        }

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(false);
        scroll.addView(form);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(editing ? "تعديل المهمة" : "إضافة مهمة")
                .setView(scroll)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .setNeutralButton(
                        editing ? "حذف" : null,
                        editing ? (d, w) -> confirmDelete(task) : null
                )
                .create();

        dialog.setOnShowListener(v -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(royalBlue);

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(navy);

            if (editing) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                        .setTextColor(red);
            }

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(button -> {
                        String taskTitle =
                                titleInput.getText().toString().trim();

                        if (taskTitle.isEmpty()) {
                            titleInput.setError("أدخل عنوان المهمة");
                            return;
                        }

                        String selectedDate =
                                dateButton.getText().toString().trim();

                        String start =
                                startInput.getText().toString().trim();

                        String end =
                                endInput.getText().toString().trim();

                        String notes =
                                notesInput.getText().toString().trim();

                        if (!validTimeRange(start, end)) {
                            endInput.setError(
                                    "تحقق من وقت البداية والنهاية"
                            );
                            return;
                        }

                        if (editing) {
                            saveEditedTask(
                                    task,
                                    taskTitle,
                                    selectedDate,
                                    start,
                                    end,
                                    notes,
                                    futureOccurrences
                            );
                        } else {
                            int repeatType =
                                    repeatSpinner.getSelectedItemPosition();

                            String endDate = null;

                            if (repeatType != 0
                                    && repeatEndSpinner
                                    .getSelectedItemPosition() == 1) {
                                endDate = repeatEndDate
                                        .getText().toString().trim();

                                if ("اختر تاريخ النهاية".equals(endDate)) {
                                    endDate = null;
                                }

                                if (endDate == null
                                        || endDate.compareTo(selectedDate) < 0) {
                                    repeatEndDate.setError(
                                            "اختر تاريخ نهاية صحيحاً"
                                    );
                                    return;
                                }
                            }

                            ArrayList<Integer> selectedDays =
                                    new ArrayList<>();

                            if (repeatType == 2) {
                                for (int i = 0; i < 7; i++) {
                                    if (weekdayChecks[i].isChecked()) {
                                        selectedDays.add(i + 1);
                                    }
                                }

                                if (selectedDays.isEmpty()) {
                                    new AlertDialog.Builder(context)
                                            .setMessage(
                                                    "اختر يوماً واحداً على الأقل للتكرار الأسبوعي."
                                            )
                                            .setPositiveButton("حسناً", null)
                                            .show();
                                    return;
                                }
                            }

                            saveNewTask(
                                    taskTitle,
                                    selectedDate,
                                    start,
                                    end,
                                    notes,
                                    repeatType,
                                    selectedDays,
                                    endDate
                            );
                        }

                        dialog.dismiss();
                    });
        });

        dialog.show();
    }

    // =====================================
    // إنشاء مهمة جديدة
    // =====================================

    private void saveNewTask(
            String title,
            String date,
            String start,
            String end,
            String notes,
            int repeatType,
            ArrayList<Integer> selectedDays,
            String endDate
    ) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        if (repeatType == REPEAT_NONE) {
            ContentValues values = new ContentValues();
            values.put("title", title);
            values.put("task_date", date);
            values.put("start_time", start);
            values.put("end_time", end);
            values.put("notes", notes);
            values.put("is_completed", 0);

            long id = db.insert("agenda_tasks", null, values);

            if (id > 0 && notificationScheduler != null) {
                notificationScheduler.scheduleTask(
                        id, title, date, start
                );
            }

            renderContent();
            return;
        }

        String firstDate = date;

        if (repeatType == REPEAT_WEEKLY) {
            Calendar first = parseDate(date);

            while (!selectedDays.contains(
                    first.get(Calendar.DAY_OF_WEEK))) {
                first.add(Calendar.DAY_OF_MONTH, 1);
            }

            firstDate = getDateString(first);
        }

        ContentValues series = new ContentValues();
        series.put("title", title);
        series.put("start_date", firstDate);
        series.put(
                "repeat_type",
                repeatType == REPEAT_DAILY ? "DAILY" : "WEEKLY"
        );

        if (repeatType == REPEAT_WEEKLY) {
            StringBuilder days = new StringBuilder();

            for (Integer day : selectedDays) {
                if (days.length() > 0) days.append(",");
                days.append(day);
            }

            series.put("week_days", days.toString());
        } else {
            series.put("week_days", "");
        }

        if (endDate == null || endDate.trim().isEmpty()) {
            series.putNull("end_date");
        } else {
            series.put("end_date", endDate);
        }

        series.put("start_time", start);
        series.put("end_time", end);
        series.put("notes", notes);
        series.put("is_active", 1);

        long seriesId = db.insert("agenda_series", null, series);

        if (seriesId <= 0) {
            showMessage("تعذر إنشاء التكرار.");
            return;
        }

        ContentValues occurrence = new ContentValues();
        occurrence.put("title", title);
        occurrence.put("task_date", firstDate);
        occurrence.put("start_time", start);
        occurrence.put("end_time", end);
        occurrence.put("notes", notes);
        occurrence.put("is_completed", 0);
        occurrence.put("series_id", seriesId);

        long id = db.insert("agenda_tasks", null, occurrence);

        if (id > 0 && notificationScheduler != null) {
            notificationScheduler.scheduleTask(
                    id, title, firstDate, start
            );
        }

        renderContent();
    }

    // =====================================
    // توليد الحصص المتكررة حتى تاريخ معين
    // =====================================

    private void ensureOccurrencesThrough(String targetDate) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, title, start_date, repeat_type, " +
                        "week_days, end_date, start_time, end_time, notes " +
                        "FROM agenda_series WHERE is_active = 1",
                null
        );

        try {
            while (cursor.moveToNext()) {
                long seriesId = cursor.getLong(0);
                String title = cursor.getString(1);
                String startDate = cursor.getString(2);
                String repeatType = cursor.getString(3);
                String weekDays = cursor.getString(4);
                String endDate = cursor.isNull(5)
                        ? null : cursor.getString(5);
                String startTime = cursor.getString(6);
                String endTime = cursor.getString(7);
                String notes = cursor.getString(8);

                Calendar current = parseDate(startDate);
                Calendar target = parseDate(targetDate);

                while (!current.after(target)) {
                    String currentDate = getDateString(current);

                    if (endDate != null
                            && currentDate.compareTo(endDate) > 0) {
                        break;
                    }

                    boolean shouldCreate = false;

                    if ("DAILY".equalsIgnoreCase(repeatType)) {
                        shouldCreate = true;
                    } else if ("WEEKLY".equalsIgnoreCase(repeatType)) {
                        String day = String.valueOf(
                                current.get(Calendar.DAY_OF_WEEK)
                        );

                        shouldCreate = containsWeekday(weekDays, day);
                    }

                    if (shouldCreate
                            && !occurrenceExists(seriesId, currentDate)) {

                        ContentValues values = new ContentValues();
                        values.put("title", title);
                        values.put("task_date", currentDate);
                        values.put("start_time", startTime);
                        values.put("end_time", endTime);
                        values.put("notes", notes);
                        values.put("is_completed", 0);
                        values.put("series_id", seriesId);

                        long id = db.insert(
                                "agenda_tasks",
                                null,
                                values
                        );

                        if (id > 0 && notificationScheduler != null) {
                            notificationScheduler.scheduleTask(
                                    id,
                                    title,
                                    currentDate,
                                    startTime
                            );
                        }
                    }

                    current.add(Calendar.DAY_OF_MONTH, 1);
                }
            }
        } finally {
            cursor.close();
        }
    }

    private boolean containsWeekday(String days, String day) {
        if (days == null || days.trim().isEmpty()) return false;

        String[] values = days.split(",");

        for (String value : values) {
            if (value.trim().equals(day)) return true;
        }

        return false;
    }

    private boolean occurrenceExists(
            long seriesId,
            String date
    ) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id FROM agenda_tasks " +
                        "WHERE series_id = ? AND task_date = ? LIMIT 1",
                new String[]{
                        String.valueOf(seriesId),
                        date
                }
        );

        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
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
            String notes,
            boolean futureOccurrences
    ) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        if (!futureOccurrences || task.seriesId <= 0) {
            ContentValues values = new ContentValues();
            values.put("title", title);
            values.put("task_date", date);
            values.put("start_time", start);
            values.put("end_time", end);
            values.put("notes", notes);

            db.update(
                    "agenda_tasks",
                    values,
                    "id = ?",
                    new String[]{String.valueOf(task.id)}
            );

            if (notificationScheduler != null) {
                if (!task.completed) {
                    notificationScheduler.scheduleTask(
                            task.id, title, date, start
                    );
                } else {
                    notificationScheduler.cancelTask(task.id);
                }
            }

            renderContent();
            return;
        }

        // تعديل السلسلة من تاريخ هذه الحصة فصاعداً.
        ContentValues seriesValues = new ContentValues();
        seriesValues.put("title", title);
        seriesValues.put("start_date", date);
        seriesValues.put("start_time", start);
        seriesValues.put("end_time", end);
        seriesValues.put("notes", notes);

        db.update(
                "agenda_series",
                seriesValues,
                "id = ?",
                new String[]{String.valueOf(task.seriesId)}
        );

        ContentValues occurrenceValues = new ContentValues();
        occurrenceValues.put("title", title);
        occurrenceValues.put("start_time", start);
        occurrenceValues.put("end_time", end);
        occurrenceValues.put("notes", notes);

        db.update(
                "agenda_tasks",
                occurrenceValues,
                "series_id = ? AND task_date >= ?",
                new String[]{
                        String.valueOf(task.seriesId),
                        task.date
                }
        );

        // تحديث إشعارات الحصص المستقبلية غير المكتملة.
        Cursor cursor = db.rawQuery(
                "SELECT id, task_date, is_completed " +
                        "FROM agenda_tasks " +
                        "WHERE series_id = ? AND task_date >= ?",
                new String[]{
                        String.valueOf(task.seriesId),
                        task.date
                }
        );

        try {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                String occurrenceDate = cursor.getString(1);
                boolean completed = cursor.getInt(2) == 1;

                if (notificationScheduler != null) {
                    if (completed) {
                        notificationScheduler.cancelTask(id);
                    } else {
                        notificationScheduler.scheduleTask(
                                id,
                                title,
                                occurrenceDate,
                                start
                        );
                    }
                }
            }
        } finally {
            cursor.close();
        }

        renderContent();
    }

    // =====================================
    // أدوات مساعدة للنموذج
    // =====================================

    private EditText createEditText(String hint) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setTextColor(navy);
        input.setHintTextColor(muted);
        input.setTextSize(14);
        input.setSingleLine(false);
        input.setPadding(dp(10), dp(7), dp(10), dp(7));
        input.setBackground(createRoundedBackground(
                white, border, 1, 8
        ));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(5), 0, dp(5));
        input.setLayoutParams(params);

        return input;
    }

    private TextView createFormLabel(String text) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextColor(navy);
        label.setTextSize(13);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setPadding(0, dp(10), 0, dp(4));
        return label;
    }

    private TextView createPickerButton(String text) {
        TextView button = new TextView(context);
        button.setText(text);
        button.setTextColor(navy);
        button.setTextSize(13);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(dp(12), dp(11), dp(12), dp(11));
        button.setBackground(createRoundedBackground(
                white, border, 1, 8
        ));

        return button;
    }

    private boolean validTimeRange(String start, String end) {
        if (start == null || start.trim().isEmpty()
                || end == null || end.trim().isEmpty()) {
            return true;
        }

        try {
            return start.compareTo(end) < 0;
        } catch (Exception e) {
            return true;
        }
    }

    private String getTodayString() {
        return getDateString(Calendar.getInstance());
    }

    private Calendar parseDate(String value) {
        Calendar calendar = Calendar.getInstance();

        try {
            String[] parts = value.split("-");
            calendar.set(
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]) - 1,
                    Integer.parseInt(parts[2])
            );

            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
        } catch (Exception ignored) {
        }

        return calendar;
    }

    private void showMessage(String message) {
        new AlertDialog.Builder(context)
                .setMessage(message)
                .setPositiveButton("حسناً", null)
                .show();
    }
}
