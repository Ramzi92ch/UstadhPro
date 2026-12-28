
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
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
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

    private ScrollView mainScrollView;

    private Button dailyTab;
    private Button weeklyTab;
    private Button addButton;

    private int currentView = 0;
    private int dailyFilter = 0;

    private Calendar selectedWeek;

    private long selectedSchoolId = -1;

    private static final int DAILY = 0;
    private static final int WEEKLY = 1;

    private static final int FILTER_ALL = 0;
    private static final int FILTER_TODAY = 1;
    private static final int FILTER_WEEK = 2;
    private static final int FILTER_MONTH = 3;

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


    // =====================================
    // نموذج المهمة
    // =====================================

    private static class AgendaTask {
        long id;
        String title = "";
        String date = "";
        String start = "";
        String end = "";
        String school = "";
        String notes = "";
        boolean completed;
    }


    // =====================================
    // نموذج المؤسسة
    // =====================================

    private static class SchoolItem {
        long id;
        String name;

        SchoolItem(long id, String name) {
            this.id = id;
            this.name = name;
        }
    }


    // =====================================
    // Constructor
    // =====================================

    public AgendaUnifiedManager(Context context) {
        this.context = context;
        dbHelper = new DatabaseHelper(context);

        notificationScheduler =
                new AgendaNotificationScheduler(context);

        selectedWeek = Calendar.getInstance();
        setSundayStart(selectedWeek);
    }


    // =====================================
    // اتجاه الشاشة
    // =====================================

    private boolean isLandscape() {
        return context.getResources()
                .getConfiguration()
                .orientation == Configuration.ORIENTATION_LANDSCAPE;
    }


    // =====================================
    // فتح الأجندة
    // =====================================

    public void show() {
        buildMainWindow();
    }


    // =====================================
    // إنشاء النافذة الرئيسية
    // =====================================

    private void buildMainWindow() {

        boolean landscape = isLandscape();

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);

        root.setPadding(
                dp(landscape ? 9 : 16),
                dp(landscape ? 5 : 14),
                dp(landscape ? 9 : 16),
                dp(landscape ? 5 : 12)
        );

        TextView header = new TextView(context);
        header.setText("الأجندة اليومية");
        header.setTextColor(NAVY);
        header.setTextSize(landscape ? 16 : 21);
        header.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.setGravity(Gravity.CENTER);

        root.addView(
                header,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(landscape ? 30 : 48)
                )
        );


        // تبويبا العرض

        LinearLayout tabs = new LinearLayout(context);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER);
        tabs.setBackground(rounded(BORDER, dp(12)));

        tabs.setPadding(dp(3), dp(3), dp(3), dp(3));

        dailyTab = button("العرض اليومي", ROYAL_BLUE, WHITE);
        weeklyTab = button("العرض الأسبوعي", WHITE, NAVY);

        LinearLayout.LayoutParams tabParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(landscape ? 32 : 43),
                        1
                );

        tabParams.setMargins(dp(3), 0, dp(3), 0);

        tabs.addView(dailyTab, tabParams);
        tabs.addView(weeklyTab, tabParams);

        LinearLayout.LayoutParams tabsParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(landscape ? 38 : 51)
                );

        tabsParams.topMargin = dp(landscape ? 3 : 12);
        root.addView(tabs, tabsParams);

        dailyTab.setOnClickListener(v -> {
            currentView = DAILY;
            renderContent();
        });

        weeklyTab.setOnClickListener(v -> {
            currentView = WEEKLY;
            renderContent();
        });


        // فلاتر العرض اليومي

        filterBar = new LinearLayout(context);
        filterBar.setOrientation(LinearLayout.HORIZONTAL);
        filterBar.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams filterParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(landscape ? 35 : 44)
                );

        filterParams.topMargin = dp(landscape ? 3 : 10);
        root.addView(filterBar, filterParams);


        // مساحة المحتوى

        mainScrollView = new ScrollView(context);
        mainScrollView.setFillViewport(true);
        mainScrollView.setVerticalScrollBarEnabled(false);
        mainScrollView.setHorizontalScrollBarEnabled(false);

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);

        content.setPadding(
                0,
                dp(landscape ? 2 : 8),
                0,
                dp(landscape ? 2 : 8)
        );

        mainScrollView.addView(content);

        LinearLayout.LayoutParams scrollParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1
                );

        scrollParams.topMargin = dp(landscape ? 2 : 5);
        root.addView(mainScrollView, scrollParams);


        // زر الإضافة الوحيد

        addButton = button("＋  إضافة مهمة", NAVY, WHITE);

        LinearLayout.LayoutParams addParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(landscape ? 38 : 52)
                );

        addParams.topMargin = dp(landscape ? 3 : 10);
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
                    (int) (screenHeight * (landscape ? 0.96 : 0.88))
            );

            mainDialog.getWindow().setBackgroundDrawable(
                    rounded(BACKGROUND, dp(18))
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

        filterBar.setVisibility(
                currentView == DAILY ? View.VISIBLE : View.GONE
        );

        dailyTab.setBackground(
                rounded(
                        currentView == DAILY ? ROYAL_BLUE : WHITE,
                        dp(10)
                )
        );

        dailyTab.setTextColor(
                currentView == DAILY ? WHITE : NAVY
        );

        weeklyTab.setBackground(
                rounded(
                        currentView == WEEKLY ? ROYAL_BLUE : WHITE,
                        dp(10)
                )
        );

        weeklyTab.setTextColor(
                currentView == WEEKLY ? WHITE : NAVY
        );

        if (currentView == DAILY) {
            renderDaily();
        } else {
            renderWeekly();
        }
    }

    // =====================================
    // العرض اليومي
    // =====================================

    private void renderDaily() {

        ArrayList<AgendaTask> tasks = getTasks();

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

        for (AgendaTask task : filtered) {
            content.addView(createTaskCard(task));
        }
    }


    private boolean matchesDailyFilter(AgendaTask task) {

        Calendar today = Calendar.getInstance();

        String todayString = dateString(today);

        if (dailyFilter == FILTER_ALL) {
            return true;
        }

        if (dailyFilter == FILTER_TODAY) {
            return task.date.equals(todayString);
        }

        Calendar taskDate = parseDate(task.date);

        if (taskDate == null) return false;

        if (dailyFilter == FILTER_WEEK) {

            Calendar start = (Calendar) today.clone();
            setSundayStart(start);

            Calendar end = (Calendar) start.clone();
            end.add(Calendar.DAY_OF_MONTH, 6);

            return !taskDate.before(start) && !taskDate.after(end);
        }

        if (dailyFilter == FILTER_MONTH) {

            return taskDate.get(Calendar.YEAR)
                    == today.get(Calendar.YEAR)
                    && taskDate.get(Calendar.MONTH)
                    == today.get(Calendar.MONTH);
        }

        return true;
    }


    private void showDailyFilters() {

        String[] labels = {
                "الكل",
                "اليوم",
                "هذا الأسبوع",
                "هذا الشهر"
        };

        for (int i = 0; i < labels.length; i++) {

            final int index = i;

            Button filter = button(
                    labels[i],
                    dailyFilter == index ? ROYAL_BLUE : WHITE,
                    dailyFilter == index ? WHITE : NAVY
            );

            filter.setTextSize(landscapeTextSize());

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.MATCH_PARENT,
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


    private float landscapeTextSize() {
        return isLandscape() ? 10 : 11;
    }


    // =====================================
    // العرض الأسبوعي
    // =====================================

    private void renderWeekly() {

        Calendar weekStart = (Calendar) selectedWeek.clone();
        setSundayStart(weekStart);

        Calendar weekEnd = (Calendar) weekStart.clone();
        weekEnd.add(Calendar.DAY_OF_MONTH, 6);

        LinearLayout weekHeader = new LinearLayout(context);
        weekHeader.setOrientation(LinearLayout.HORIZONTAL);
        weekHeader.setGravity(Gravity.CENTER_VERTICAL);

        Button previous = button("‹", NAVY, WHITE);
        Button next = button("›", NAVY, WHITE);

        TextView title = new TextView(context);
        title.setText(getWeekTitle(weekStart, weekEnd));
        title.setTextColor(NAVY);
        title.setTextSize(14);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);

        weekHeader.addView(
                previous,
                new LinearLayout.LayoutParams(dp(42), dp(38))
        );

        weekHeader.addView(
                title,
                new LinearLayout.LayoutParams(
                        0,
                        dp(38),
                        1
                )
        );

        weekHeader.addView(
                next,
                new LinearLayout.LayoutParams(dp(42), dp(38))
        );

        content.addView(
                weekHeader,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(42)
                )
        );

        previous.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_MONTH, -7);
            renderContent();
        });

        next.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_MONTH, 7);
            renderContent();
        });


        ArrayList<AgendaTask> tasks = getTasks();

        boolean landscape = isLandscape();

        if (landscape) {

            LinearLayout daysContainer = new LinearLayout(context);
            daysContainer.setOrientation(LinearLayout.HORIZONTAL);
            daysContainer.setGravity(Gravity.TOP);

            LinearLayout.LayoutParams daysParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            0,
                            1
                    );

            content.addView(daysContainer, daysParams);

            for (int i = 0; i < 7; i++) {

                Calendar day = (Calendar) weekStart.clone();
                day.add(Calendar.DAY_OF_MONTH, i);

                LinearLayout column = createDayColumn(
                        day,
                        tasks,
                        true
                );

                LinearLayout.LayoutParams columnParams =
                        new LinearLayout.LayoutParams(
                                0,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                1
                        );

                columnParams.setMargins(
                        dp(2), dp(3), dp(2), dp(3)
                );

                daysContainer.addView(column, columnParams);
            }

        } else {

            HorizontalScrollView horizontal =
                    new HorizontalScrollView(context);

            horizontal.setHorizontalScrollBarEnabled(false);
            horizontal.setFillViewport(false);

            LinearLayout daysContainer =
                    new LinearLayout(context);

            daysContainer.setOrientation(LinearLayout.HORIZONTAL);
            daysContainer.setGravity(Gravity.TOP);

            horizontal.addView(daysContainer);

            content.addView(
                    horizontal,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    )
            );

            for (int i = 0; i < 7; i++) {

                Calendar day = (Calendar) weekStart.clone();
                day.add(Calendar.DAY_OF_MONTH, i);

                LinearLayout column = createDayColumn(
                        day,
                        tasks,
                        false
                );

                LinearLayout.LayoutParams columnParams =
                        new LinearLayout.LayoutParams(
                                dp(158),
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        );

                columnParams.setMargins(
                        dp(3), dp(4), dp(3), dp(4)
                );

                daysContainer.addView(column, columnParams);
            }

            TextView hint = new TextView(context);
            hint.setText("اسحب أفقياً للتنقل بين أيام الأسبوع");
            hint.setTextColor(MUTED);
            hint.setTextSize(10);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(0, dp(5), 0, dp(3));

            content.addView(hint);
        }
    }


    private LinearLayout createDayColumn(
            Calendar day,
            ArrayList<AgendaTask> allTasks,
            boolean landscape
    ) {

        String date = dateString(day);

        String[] dayNames = {
                "الأحد",
                "الإثنين",
                "الثلاثاء",
                "الأربعاء",
                "الخميس",
                "الجمعة",
                "السبت"
        };

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setBackground(rounded(WHITE, BORDER, dp(10)));
        column.setPadding(
                dp(landscape ? 3 : 6),
                dp(5),
                dp(landscape ? 3 : 6),
                dp(5)
        );

        TextView dayTitle = new TextView(context);

        dayTitle.setText(
                dayNames[day.get(Calendar.DAY_OF_WEEK) - 1]
                        + "\n"
                        + day.get(Calendar.DAY_OF_MONTH)
        );

        dayTitle.setTextColor(NAVY);
        dayTitle.setTextSize(landscape ? 10 : 12);
        dayTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        dayTitle.setGravity(Gravity.CENTER);
        dayTitle.setPadding(0, dp(3), 0, dp(7));

        column.addView(
                dayTitle,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        View separator = new View(context);
        separator.setBackgroundColor(BORDER);

        column.addView(
                separator,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(1)
                )
        );

        ArrayList<AgendaTask> dayTasks = new ArrayList<>();

        for (AgendaTask task : allTasks) {
            if (task.date.equals(date)) {
                dayTasks.add(task);
            }
        }

        dayTasks.sort((a, b) -> {

            boolean aHasTime = !safe(a.start).isEmpty();
            boolean bHasTime = !safe(b.start).isEmpty();

            if (aHasTime && !bHasTime) return -1;
            if (!aHasTime && bHasTime) return 1;

            int timeCompare = safe(a.start).compareTo(safe(b.start));

            if (timeCompare != 0) return timeCompare;

            return Long.compare(a.id, b.id);
        });

        if (dayTasks.isEmpty()) {

            TextView empty = new TextView(context);
            empty.setText("لا توجد مهام");
            empty.setTextColor(MUTED);
            empty.setTextSize(10);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(15), 0, dp(15));

            column.addView(empty);

        } else {

            for (AgendaTask task : dayTasks) {
                column.addView(
                        createWeeklyTaskCard(task, landscape)
                );
            }
        }

        return column;
    }


    private View createWeeklyTaskCard(
            AgendaTask task,
            boolean landscape
    ) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(landscape ? 4 : 7),
                dp(landscape ? 4 : 7),
                dp(landscape ? 4 : 7),
                dp(landscape ? 4 : 7)
        );

        card.setBackground(
                rounded(
                        getWeeklyTaskColor(task),
                        dp(7)
                )
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(5);
        card.setLayoutParams(params);

        TextView taskTitle = new TextView(context);
        taskTitle.setText(task.title);
        taskTitle.setTextColor(NAVY);
        taskTitle.setTextSize(landscape ? 9 : 11);
        taskTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        card.addView(taskTitle);

        if (!safe(task.start).isEmpty()) {

            TextView time = new TextView(context);

            String timeText = task.start;

            if (!safe(task.end).isEmpty()) {
                timeText += " - " + task.end;
            }

            time.setText(timeText);
            time.setTextColor(DEEP_BLUE);
            time.setTextSize(landscape ? 8 : 10);

            card.addView(time);
        }

        if (!safe(task.school).isEmpty()) {

            TextView school = new TextView(context);
            school.setText(task.school);
            school.setTextColor(DEEP_BLUE);
            school.setTextSize(landscape ? 8 : 9);

            card.addView(school);
        }

        if (task.completed) {

            TextView completed = new TextView(context);
            completed.setText("✓ مكتملة");
            completed.setTextColor(GREEN);
            completed.setTextSize(landscape ? 8 : 9);

            card.addView(completed);
        }

        card.setOnClickListener(v -> showTaskDetails(task));

        return card;
    }


    private int getWeeklyTaskColor(AgendaTask task) {

        if (task.completed) {
            return COMPLETED_COLOR;
        }

        Calendar taskDate = parseDate(task.date);

        if (taskDate == null) {
            return UPCOMING_COLOR;
        }

        Calendar today = Calendar.getInstance();

        if (taskDate.before(today)) {
            return OVERDUE_COLOR;
        }

        return UPCOMING_COLOR;
    }


    private String getWeekTitle(
            Calendar start,
            Calendar end
    ) {

        SimpleDateFormat format =
                new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        return format.format(start.getTime())
                + " - "
                + format.format(end.getTime());
    }


    // =====================================
    // رسالة عدم وجود مهام
    // =====================================

    private void showEmptyMessage(String message) {

        TextView empty = new TextView(context);
        empty.setText(message);
        empty.setTextColor(MUTED);
        empty.setTextSize(14);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(
                dp(10),
                dp(35),
                dp(10),
                dp(35)
        );

        content.addView(
                empty,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );
    }

    // =====================================
    // بطاقة المهمة في العرض اليومي
    // =====================================

    private View createTaskCard(AgendaTask task) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(13),
                dp(11),
                dp(13),
                dp(11)
        );

        card.setBackground(rounded(WHITE, BORDER, dp(12)));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, dp(5), 0, dp(5));
        card.setLayoutParams(cardParams);

        LinearLayout titleRow = new LinearLayout(context);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(context);
        title.setText(task.title);
        title.setTextColor(NAVY);
        title.setTextSize(15);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        titleRow.addView(
                title,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        if (task.completed) {

            TextView status = new TextView(context);
            status.setText("✓ مكتملة");
            status.setTextColor(GREEN);
            status.setTextSize(11);
            status.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

            titleRow.addView(status);
        }

        card.addView(titleRow);

        addDetail(card, "التاريخ", task.date);

        if (!safe(task.start).isEmpty()) {

            String time = task.start;

            if (!safe(task.end).isEmpty()) {
                time += " - " + task.end;
            }

            addDetail(card, "الوقت", time);
        }

        if (!safe(task.school).isEmpty()) {
            addDetail(card, "المؤسسة", task.school);
        }

        if (!safe(task.notes).isEmpty()) {
            addDetail(card, "ملاحظات", task.notes);
        }

        card.setOnClickListener(v -> showTaskDetails(task));

        return card;
    }


    // =====================================
    // تفاصيل المهمة
    // =====================================

    private void showTaskDetails(AgendaTask task) {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);

        layout.setPadding(
                dp(20),
                dp(12),
                dp(20),
                dp(12)
        );

        TextView title = new TextView(context);
        title.setText(task.title);
        title.setTextColor(NAVY);
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);

        layout.addView(title);

        addDetail(layout, "التاريخ", task.date);

        if (!safe(task.start).isEmpty()) {

            String time = task.start;

            if (!safe(task.end).isEmpty()) {
                time += " - " + task.end;
            }

            addDetail(layout, "الوقت", time);
        }

        if (!safe(task.school).isEmpty()) {
            addDetail(layout, "المؤسسة", task.school);
        }

        if (!safe(task.notes).isEmpty()) {
            addDetail(layout, "ملاحظات", task.notes);
        }

        addDetail(
                layout,
                "الحالة",
                task.completed ? "مكتملة" : "غير مكتملة"
        );

        AlertDialog details = new AlertDialog.Builder(context)
                .setView(layout)
                .setPositiveButton("إغلاق", null)
                .setNeutralButton("تعديل", null)
                .setNegativeButton("حذف", null)
                .create();

        details.setOnShowListener(dialog -> {

            details.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setTextColor(ROYAL_BLUE);

            details.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(RED);

            details.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(NAVY);

            details.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setOnClickListener(v -> {
                        details.dismiss();
                        showTaskForm(task);
                    });

            details.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setOnClickListener(v -> {
                        details.dismiss();
                        confirmDelete(task);
                    });
        });

        details.show();

        details.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> details.dismiss());

        Button completeButton = button(
                task.completed
                        ? "إلغاء الإنجاز"
                        : "تحديد كمكتملة",
                task.completed ? MUTED : GREEN,
                WHITE
        );

        LinearLayout.LayoutParams completeParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(43)
                );

        completeParams.setMargins(
                dp(20),
                dp(5),
                dp(20),
                dp(10)
        );

        layout.addView(completeButton, completeParams);

        completeButton.setOnClickListener(v -> {
            details.dismiss();
            toggleComplete(task);
        });
    }


    // =====================================
    // إضافة تفاصيل نصية
    // =====================================

    private void addDetail(
            LinearLayout layout,
            String label,
            String value
    ) {

        if (safe(value).isEmpty()) return;

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        row.setPadding(
                0,
                dp(5),
                0,
                dp(5)
        );

        TextView labelView = new TextView(context);
        labelView.setText(label + ": ");
        labelView.setTextColor(MUTED);
        labelView.setTextSize(12);
        labelView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        TextView valueView = new TextView(context);
        valueView.setText(value);
        valueView.setTextColor(NAVY);
        valueView.setTextSize(13);

        row.addView(labelView);

        row.addView(
                valueView,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        layout.addView(row);
    }


    // =====================================
    // نموذج إضافة وتعديل المهمة
    // =====================================

    private void showTaskForm(AgendaTask oldTask) {

        boolean editing = oldTask != null;

        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);

        form.setPadding(
                dp(20),
                dp(12),
                dp(20),
                dp(12)
        );

        TextView heading = new TextView(context);
        heading.setText(editing ? "تعديل المهمة" : "إضافة مهمة جديدة");
        heading.setTextColor(NAVY);
        heading.setTextSize(18);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);

        form.addView(heading);

        EditText titleInput = editText(
                editing ? oldTask.title : ""
        );

        titleInput.setHint("عنوان المهمة");
        form.addView(titleInput);

        EditText dateInput = editText(
                editing ? oldTask.date : dateString(Calendar.getInstance())
        );

        dateInput.setHint("تاريخ المهمة");
        dateInput.setFocusable(false);

        form.addView(dateInput);

        dateInput.setOnClickListener(v -> {

            Calendar selected = parseDate(dateInput.getText().toString());

            if (selected == null) {
                selected = Calendar.getInstance();
            }

            Calendar initial = (Calendar) selected.clone();

            new DatePickerDialog(
                    context,
                    (view, year, month, day) -> {

                        Calendar result = Calendar.getInstance();

                        result.set(
                                year,
                                month,
                                day
                        );

                        dateInput.setText(dateString(result));
                    },
                    initial.get(Calendar.YEAR),
                    initial.get(Calendar.MONTH),
                    initial.get(Calendar.DAY_OF_MONTH)
            ).show();
        });


        EditText startInput = editText(
                editing ? oldTask.start : ""
        );

        startInput.setHint("وقت البداية (اختياري)");
        startInput.setFocusable(false);

        form.addView(startInput);

        startInput.setOnClickListener(v ->
                chooseTime(startInput)
        );


        EditText endInput = editText(
                editing ? oldTask.end : ""
        );

        endInput.setHint("وقت النهاية (اختياري)");
        endInput.setFocusable(false);

        form.addView(endInput);

        endInput.setOnClickListener(v ->
                chooseTime(endInput)
        );


        Button schoolButton = button(
                editing && !safe(oldTask.school).isEmpty()
                        ? oldTask.school
                        : "اختيار المؤسسة (اختياري)",
                WHITE,
                NAVY
        );

        schoolButton.setBackground(
                rounded(WHITE, BORDER, dp(9))
        );

        form.addView(
                schoolButton,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(45)
                )
        );

        selectedSchoolId = editing && oldTask.id > 0
                ? getSchoolId(oldTask.id) == null
                    ? -1
                    : getSchoolId(oldTask.id)
                : -1;

        schoolButton.setOnClickListener(v ->
                showSchoolPicker(schoolButton)
        );


        EditText notesInput = editText(
                editing ? oldTask.notes : ""
        );

        notesInput.setHint("ملاحظات (اختياري)");
        notesInput.setMinLines(2);
        notesInput.setGravity(Gravity.TOP | Gravity.RIGHT);

        form.addView(notesInput);


        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(form)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(ROYAL_BLUE);

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(MUTED);

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String titleValue =
                                safe(titleInput.getText().toString());

                        String dateValue =
                                safe(dateInput.getText().toString());

                        String startValue =
                                safe(startInput.getText().toString());

                        String endValue =
                                safe(endInput.getText().toString());

                        String notesValue =
                                safe(notesInput.getText().toString());

                        if (titleValue.isEmpty()) {
                            titleInput.setError("أدخل عنوان المهمة");
                            return;
                        }

                        if (parseDate(dateValue) == null) {
                            dateInput.setError("التاريخ غير صالح");
                            return;
                        }

                        if (!startValue.isEmpty()
                                && !endValue.isEmpty()
                                && endValue.compareTo(startValue) <= 0) {

                            Toast.makeText(
                                    context,
                                    "وقت النهاية يجب أن يكون بعد وقت البداية",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        Long schoolId = selectedSchoolId > 0
                                ? selectedSchoolId
                                : null;

                        Long taskId = editing
                                ? oldTask.id
                                : null;

                        boolean saved = saveTask(
                                taskId,
                                titleValue,
                                dateValue,
                                startValue,
                                endValue,
                                notesValue,
                                schoolId
                        );

                        if (saved) {
                            dialog.dismiss();
                            renderContent();

                            Toast.makeText(
                                    context,
                                    "تم حفظ المهمة بنجاح",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    });
        });

        dialog.show();
    }


    // =====================================
    // اختيار المؤسسة
    // =====================================

    private void showSchoolPicker(Button schoolButton) {

        ArrayList<SchoolItem> schools = getSchools();

        String[] names = new String[schools.size() + 1];

        names[0] = "بدون مؤسسة";

        for (int i = 0; i < schools.size(); i++) {
            names[i + 1] = schools.get(i).name;
        }

        new AlertDialog.Builder(context)
                .setTitle("اختيار المؤسسة")
                .setItems(names, (dialog, which) -> {

                    if (which == 0) {

                        selectedSchoolId = -1;

                        schoolButton.setText(
                                "اختيار المؤسسة (اختياري)"
                        );

                    } else {

                        SchoolItem selected = schools.get(which - 1);

                        selectedSchoolId = selected.id;

                        schoolButton.setText(selected.name);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }


    // =====================================
    // اختيار الوقت
    // =====================================

    private void chooseTime(EditText target) {

        Calendar now = Calendar.getInstance();

        new TimePickerDialog(
                context,
                (view, hour, minute) -> {

                    String time = String.format(
                            Locale.US,
                            "%02d:%02d",
                            hour,
                            minute
                    );

                    target.setText(time);
                },
                now.get(Calendar.HOUR_OF_DAY),
                now.get(Calendar.MINUTE),
                true
        ).show();
    }

    // =====================================
    // قراءة جميع المهام
    // =====================================

    private ArrayList<AgendaTask> getTasks() {

        ArrayList<AgendaTask> tasks = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT a.*, s.name AS school_name " +
                        "FROM agenda_tasks a " +
                        "LEFT JOIN schools s ON a.school_id = s.id " +
                        "ORDER BY a.task_date ASC, " +
                        "CASE WHEN a.start_time IS NULL OR a.start_time = '' " +
                        "THEN 1 ELSE 0 END, " +
                        "a.start_time ASC, a.id ASC",
                null
        );

        try {

            while (cursor.moveToNext()) {
                tasks.add(readTask(cursor));
            }

        } finally {
            cursor.close();
        }

        return tasks;
    }


    // =====================================
    // قراءة مهمة واحدة
    // =====================================

    private AgendaTask getTask(long id) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT a.*, s.name AS school_name " +
                        "FROM agenda_tasks a " +
                        "LEFT JOIN schools s ON a.school_id = s.id " +
                        "WHERE a.id = ?",
                new String[]{String.valueOf(id)}
        );

        try {

            if (cursor.moveToFirst()) {
                return readTask(cursor);
            }

        } finally {
            cursor.close();
        }

        return null;
    }


    // =====================================
    // تحويل Cursor إلى مهمة
    // =====================================

    private AgendaTask readTask(Cursor cursor) {

        AgendaTask task = new AgendaTask();

        task.id = cursor.getLong(
                cursor.getColumnIndexOrThrow("id")
        );

        task.title = safe(cursor.getString(
                cursor.getColumnIndexOrThrow("title")
        ));

        task.date = safe(cursor.getString(
                cursor.getColumnIndexOrThrow("task_date")
        ));

        task.start = safe(cursor.getString(
                cursor.getColumnIndexOrThrow("start_time")
        ));

        task.end = safe(cursor.getString(
                cursor.getColumnIndexOrThrow("end_time")
        ));

        task.school = safe(cursor.getString(
                cursor.getColumnIndexOrThrow("school_name")
        ));

        task.notes = safe(cursor.getString(
                cursor.getColumnIndexOrThrow("notes")
        ));

        int completedIndex =
                cursor.getColumnIndexOrThrow("is_completed");

        task.completed = cursor.getInt(completedIndex) == 1;

        return task;
    }


    // =====================================
    // مهام يوم محدد
    // =====================================

    private ArrayList<AgendaTask> getTasksForDate(String date) {

        ArrayList<AgendaTask> tasks = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT a.*, s.name AS school_name " +
                        "FROM agenda_tasks a " +
                        "LEFT JOIN schools s ON a.school_id = s.id " +
                        "WHERE a.task_date = ? " +
                        "ORDER BY a.start_time ASC, a.id ASC",
                new String[]{date}
        );

        try {

            while (cursor.moveToNext()) {
                tasks.add(readTask(cursor));
            }

        } finally {
            cursor.close();
        }

        return tasks;
    }


    // =====================================
    // قراءة المؤسسات
    // =====================================

    private ArrayList<SchoolItem> getSchools() {

        ArrayList<SchoolItem> schools = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name FROM schools ORDER BY name ASC",
                null
        );

        try {

            while (cursor.moveToNext()) {

                schools.add(
                        new SchoolItem(
                                cursor.getLong(0),
                                safe(cursor.getString(1))
                        )
                );
            }

        } finally {
            cursor.close();
        }

        return schools;
    }


    // =====================================
    // جلب المؤسسة المرتبطة بالمهمة
    // =====================================

    private Long getSchoolId(long taskId) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT school_id FROM agenda_tasks WHERE id = ?",
                new String[]{String.valueOf(taskId)}
        );

        try {

            if (cursor.moveToFirst() && !cursor.isNull(0)) {

                long id = cursor.getLong(0);

                if (id > 0) {
                    return id;
                }
            }

        } finally {
            cursor.close();
        }

        return null;
    }


    // =====================================
    // حفظ المهمة
    // =====================================

    private boolean saveTask(
            Long taskId,
            String title,
            String date,
            String start,
            String end,
            String notes,
            Long schoolId
    ) {

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("title", title);
        values.put("task_date", date);
        values.put("start_time", start);
        values.put("end_time", end);
        values.put("notes", notes);

        if (schoolId != null && schoolId > 0) {
            values.put("school_id", schoolId);
        } else {
            values.putNull("school_id");
        }

        if (taskId == null) {

            values.put("is_completed", 0);
            values.put(
                    "created_at",
                    new SimpleDateFormat(
                            "yyyy-MM-dd HH:mm:ss",
                            Locale.US
                    ).format(new Date())
            );

            long insertedId = db.insert(
                    "agenda_tasks",
                    null,
                    values
            );

            if (insertedId == -1) {

                Toast.makeText(
                        context,
                        "تعذر حفظ المهمة",
                        Toast.LENGTH_SHORT
                ).show();

                return false;
            }

            scheduleTask(
                    insertedId,
                    title,
                    date,
                    start
            );

            return true;
        }


        AgendaTask oldTask = getTask(taskId);

        if (oldTask == null) {
            return false;
        }

        values.put(
                "is_completed",
                oldTask.completed ? 1 : 0
        );

        int updated = db.update(
                "agenda_tasks",
                values,
                "id = ?",
                new String[]{String.valueOf(taskId)}
        );

        if (updated <= 0) {
            return false;
        }

        if (oldTask.completed) {

            notificationScheduler.cancelTask(taskId);

        } else {

            scheduleTask(
                    taskId,
                    title,
                    date,
                    start
            );
        }

        return true;
    }


    // =====================================
    // تغيير حالة الإنجاز
    // =====================================

    private void toggleComplete(AgendaTask task) {

        if (task == null) return;

        boolean newStatus = !task.completed;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put(
                "is_completed",
                newStatus ? 1 : 0
        );

        int updated = db.update(
                "agenda_tasks",
                values,
                "id = ?",
                new String[]{String.valueOf(task.id)}
        );

        if (updated > 0) {

            if (newStatus) {

                notificationScheduler.cancelTask(task.id);

            } else {

                scheduleTask(
                        task.id,
                        task.title,
                        task.date,
                        task.start
                );
            }

            renderContent();
        }
    }


    // =====================================
    // تأكيد الحذف
    // =====================================

    private void confirmDelete(AgendaTask task) {

        new AlertDialog.Builder(context)
                .setTitle("حذف المهمة")
                .setMessage(
                        "هل أنت متأكد من حذف هذه المهمة نهائياً؟"
                )
                .setPositiveButton("حذف", (dialog, which) -> {

                    SQLiteDatabase db =
                            dbHelper.getWritableDatabase();

                    int deleted = db.delete(
                            "agenda_tasks",
                            "id = ?",
                            new String[]{
                                    String.valueOf(task.id)
                            }
                    );

                    if (deleted > 0) {

                        notificationScheduler.cancelTask(task.id);

                        renderContent();

                        Toast.makeText(
                                context,
                                "تم حذف المهمة",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }


    // =====================================
    // جدولة تذكير المهمة
    // =====================================

    private void scheduleTask(
            long id,
            String title,
            String date,
            String start
    ) {

        if (start == null || start.trim().isEmpty()) {

            notificationScheduler.cancelTask(id);
            return;
        }

        notificationScheduler.scheduleTask(
                id,
                title,
                date,
                start
        );
    }


    // =====================================
    // بداية الأسبوع يوم الأحد
    // =====================================

    private void setSundayStart(Calendar calendar) {

        calendar.set(
                Calendar.DAY_OF_WEEK,
                Calendar.SUNDAY
        );

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }


    // =====================================
    // تحويل التاريخ إلى نص
    // =====================================

    private String dateString(Calendar calendar) {

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                );

        return format.format(calendar.getTime());
    }


    // =====================================
    // قراءة التاريخ
    // =====================================

    private Calendar parseDate(String value) {

        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        try {

            SimpleDateFormat format =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.US
                    );

            format.setLenient(false);

            ParsePosition position = new ParsePosition(0);

            Date parsed = format.parse(
                    value.trim(),
                    position
            );

            if (parsed == null
                    || position.getIndex() != value.trim().length()) {
                return null;
            }

            Calendar calendar = Calendar.getInstance();
            calendar.setTime(parsed);

            return calendar;

        } catch (Exception e) {
            return null;
        }
    }


    // =====================================
    // إنشاء حقل إدخال
    // =====================================

    private EditText editText(String value) {

        EditText input = new EditText(context);

        input.setText(value);
        input.setTextColor(NAVY);
        input.setHintTextColor(MUTED);
        input.setTextSize(13);
        input.setSingleLine(false);
        input.setPadding(
                dp(11),
                dp(5),
                dp(11),
                dp(5)
        );

        input.setBackground(
                rounded(WHITE, BORDER, dp(9))
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(5), 0, dp(5));

        input.setLayoutParams(params);

        return input;
    }


    // =====================================
    // إنشاء زر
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
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(
                dp(5),
                0,
                dp(5),
                0
        );

        button.setAllCaps(false);

        button.setBackground(
                rounded(backgroundColor, dp(10))
        );

        return button;
    }


    // =====================================
    // خلفية مستديرة
    // =====================================

    private GradientDrawable rounded(
            int color,
            int radius
    ) {

        return rounded(
                color,
                color,
                radius
        );
    }


    private GradientDrawable rounded(
            int color,
            int strokeColor,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(radius);

        if (strokeColor != color) {
            drawable.setStroke(
                    dp(1),
                    strokeColor
            );
        }

        return drawable;
    }


    // =====================================
    // تحويل dp
    // =====================================

    private int dp(float value) {

        return (int) (
                value * context.getResources()
                        .getDisplayMetrics()
                        .density + 0.5f
        );
    }


    // =====================================
    // معالجة النصوص الفارغة
    // =====================================

    private String safe(String value) {

        return value == null ? "" : value.trim();
    }

}
