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


    /*
     * ScrollView مخصص:
     * يميز اتجاه السحب حتى لا يختلط التمرير العمودي
     * مع التمرير الأفقي في العرض الأسبوعي العمودي.
     */
    private class ReliableVerticalScrollView extends ScrollView {

        private float downX;
        private float downY;
        private boolean verticalGesture;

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
                    verticalGesture = false;

                    break;

                case MotionEvent.ACTION_MOVE:

                    float dx = Math.abs(event.getX() - downX);
                    float dy = Math.abs(event.getY() - downY);

                    if (dy > dx && dy > dp(6)) {
                        verticalGesture = true;
                    } else if (dx > dy && dx > dp(6)) {
                        verticalGesture = false;
                    }

                    if (verticalGesture) {
                        return true;
                    }

                    if (dx > dy && dx > dp(6)) {
                        return false;
                    }

                    break;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:

                    verticalGesture = false;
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


        // مساحة المحتوى القابلة للتمرير

        mainScrollView = new ReliableVerticalScrollView(context);

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        content.setPadding(
                0,
                dp(2),
                0,
                dp(3)
        );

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


        // زر الإضافة ثابت أسفل النافذة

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

        LinearLayout navigation = new LinearLayout(context);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        navigation.setGravity(Gravity.CENTER_VERTICAL);

        navigation.setPadding(
                dp(3),
                dp(2),
                dp(3),
                dp(2)
        );

        Button next = button("‹", DEEP_BLUE, WHITE);
        Button previous = button("›", DEEP_BLUE, WHITE);

        TextView weekTitle = new TextView(context);
        weekTitle.setText(
                formatArabicDate(getDateString(selectedWeek))
                        + "  -  "
                        + formatArabicDate(getDateString(getWeekEnd()))
        );

        weekTitle.setTextColor(NAVY);
        weekTitle.setTextSize(12);
        weekTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        weekTitle.setGravity(Gravity.CENTER);

        navigation.addView(
                next,
                new LinearLayout.LayoutParams(dp(35), dp(29))
        );

        navigation.addView(
                weekTitle,
                new LinearLayout.LayoutParams(
                        0,
                        dp(29),
                        1
                )
        );

        navigation.addView(
                previous,
                new LinearLayout.LayoutParams(dp(35), dp(29))
        );

        LinearLayout.LayoutParams navigationParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(33)
                );

        navigationParams.bottomMargin = dp(2);
        content.addView(navigation, navigationParams);

        next.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_MONTH, 7);
            setSundayStart(selectedWeek);
            renderContent();
        });

        previous.setOnClickListener(v -> {
            selectedWeek.add(Calendar.DAY_OF_MONTH, -7);
            setSundayStart(selectedWeek);
            renderContent();
        });


        // حاوية الأيام باتجاه RTL

        LinearLayout daysContainer = new LinearLayout(context);
        daysContainer.setOrientation(LinearLayout.HORIZONTAL);
        daysContainer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        daysContainer.setGravity(Gravity.TOP | Gravity.RIGHT);

        boolean landscape = isLandscape();

        if (landscape) {

            daysContainer.setWeightSum(7);

            for (int i = 0; i < 7; i++) {

                Calendar day = (Calendar) selectedWeek.clone();
                day.add(Calendar.DAY_OF_MONTH, i);

                LinearLayout column = createDayColumn(day);

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                0,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                1
                        );

                params.setMargins(dp(2), 0, dp(2), 0);
                daysContainer.addView(column, params);
            }

            content.addView(
                    daysContainer,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    )
            );

        } else {

            HorizontalScrollView horizontal =
                    new HorizontalScrollView(context);

            horizontal.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            horizontal.setHorizontalScrollBarEnabled(false);
            horizontal.setFillViewport(false);
            horizontal.setOverScrollMode(
                    View.OVER_SCROLL_IF_CONTENT_SCROLLS
            );

            for (int i = 0; i < 7; i++) {

                Calendar day = (Calendar) selectedWeek.clone();
                day.add(Calendar.DAY_OF_MONTH, i);

                LinearLayout column = createDayColumn(day);

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                dp(158),
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        );

                params.setMargins(dp(3), 0, dp(3), 0);
                daysContainer.addView(column, params);
            }

            horizontal.addView(
                    daysContainer,
                    new HorizontalScrollView.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    )
            );

            content.addView(
                    horizontal,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    )
            );

            TextView hint = new TextView(context);
            hint.setText("اسحب أفقياً للتنقل بين أيام الأسبوع");
            hint.setTextColor(MUTED);
            hint.setTextSize(10);
            hint.setGravity(Gravity.CENTER);

            LinearLayout.LayoutParams hintParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            dp(20)
                    );

            content.addView(hint, hintParams);
        }
    }


    private Calendar getWeekEnd() {

        Calendar end = (Calendar) selectedWeek.clone();
        end.add(Calendar.DAY_OF_MONTH, 6);

        return end;
    }


    // =====================================
    // عمود اليوم
    // =====================================

    private LinearLayout createDayColumn(Calendar day) {

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        column.setGravity(Gravity.TOP);
        column.setBackground(rounded(WHITE, dp(8)));
        column.setPadding(dp(3), dp(3), dp(3), dp(5));

        String date = getDateString(day);

        String dayName = getArabicDayName(
                day.get(Calendar.DAY_OF_WEEK)
        );

        TextView dayHeader = new TextView(context);

        dayHeader.setText(
                dayName + " " + day.get(Calendar.DAY_OF_MONTH)
        );

        dayHeader.setTextColor(NAVY);
        dayHeader.setTextSize(isLandscape() ? 10 : 12);
        dayHeader.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        dayHeader.setGravity(Gravity.CENTER);
        dayHeader.setSingleLine(true);

        dayHeader.setPadding(
                dp(2),
                dp(5),
                dp(2),
                dp(5)
        );

        dayHeader.setBackground(rounded(BORDER, dp(6)));

        column.addView(
                dayHeader,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(isLandscape() ? 27 : 31)
                )
        );


        ArrayList<AgendaTask> tasks = getTasksForDate(date);

        if (tasks.isEmpty()) {

            TextView empty = new TextView(context);
            empty.setText("—");
            empty.setTextColor(MUTED);
            empty.setTextSize(12);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(10), 0, dp(10));

            column.addView(empty);

        } else {

            for (AgendaTask task : tasks) {
                column.addView(createWeeklyTaskCard(task));
            }
        }

        return column;
    }


    // =====================================
    // بطاقة المهمة الأسبوعية
    // =====================================

    private View createWeeklyTaskCard(AgendaTask task) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(6), dp(6), dp(6), dp(6));

        card.setBackground(
                rounded(
                        getTaskStatusColor(task),
                        dp(7)
                )
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(4);
        params.bottomMargin = dp(1);

        card.setLayoutParams(params);

        TextView title = new TextView(context);
        title.setText(task.title);
        title.setTextColor(NAVY);
        title.setTextSize(isLandscape() ? 9 : 11);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.RIGHT);
        title.setMaxLines(3);

        card.addView(title);

        if (!task.start.isEmpty()) {

            TextView time = new TextView(context);

            String timeText = task.start;

            if (!task.end.isEmpty()) {
                timeText += " - " + task.end;
            }

            time.setText(timeText);
            time.setTextColor(DEEP_BLUE);
            time.setTextSize(9);
            time.setGravity(Gravity.RIGHT);

            card.addView(time);
        }

        card.setOnClickListener(v -> showTaskDetails(task));

        return card;
    }


    private int getTaskStatusColor(AgendaTask task) {

        if (task.completed) {
            return COMPLETED_COLOR;
        }

        Calendar taskDay = parseDate(task.date);

        if (taskDay == null) return UPCOMING_COLOR;

        Calendar today = Calendar.getInstance();

        normalizeDate(taskDay);
        normalizeDate(today);

        if (taskDay.before(today)) {
            return OVERDUE_COLOR;
        }

        return UPCOMING_COLOR;
    }


    // =====================================
    // بطاقة المهمة في العرض اليومي
    // =====================================

    private View createTaskCard(AgendaTask task) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(12), dp(9), dp(12), dp(9));
        card.setBackground(rounded(WHITE, dp(10)));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, dp(3), 0, dp(3));
        card.setLayoutParams(cardParams);

        LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(context);
        title.setText(task.title);
        title.setTextColor(task.completed ? MUTED : NAVY);
        title.setTextSize(14);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        title.setMaxLines(2);

        top.addView(
                title,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        TextView status = new TextView(context);
        status.setText(task.completed ? "مكتملة" : "مفتوحة");
        status.setTextColor(task.completed ? GREEN : ROYAL_BLUE);
        status.setTextSize(10);
        status.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        status.setPadding(dp(7), dp(4), dp(7), dp(4));
        status.setBackground(
                rounded(
                        task.completed
                                ? Color.rgb(229, 246, 239)
                                : Color.rgb(233, 240, 255),
                        dp(7)
                )
        );

        top.addView(status);

        card.addView(top);

        String timeText = "";

        if (!task.start.isEmpty()) {
            timeText = "الوقت: " + task.start;

            if (!task.end.isEmpty()) {
                timeText += " - " + task.end;
            }
        }

        if (!timeText.isEmpty()) {
            addCardInfo(card, timeText);
        }

        if (!task.school.isEmpty()) {
            addCardInfo(card, "المؤسسة: " + task.school);
        }

        if (!task.notes.isEmpty()) {
            addCardInfo(card, task.notes);
        }

        card.setOnClickListener(v -> showTaskDetails(task));

        return card;
    }


    private void addCardInfo(LinearLayout parent, String value) {

        TextView text = new TextView(context);
        text.setText(value);
        text.setTextColor(MUTED);
        text.setTextSize(11);
        text.setGravity(Gravity.RIGHT);
        text.setPadding(0, dp(4), 0, 0);

        parent.addView(text);
    }
        // =====================================
    // تفاصيل المهمة
    // =====================================

    private void showTaskDetails(AgendaTask task) {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setPadding(dp(18), dp(12), dp(18), dp(8));
        layout.setBackgroundColor(WHITE);

        TextView title = new TextView(context);
        title.setText(task.title);
        title.setTextColor(NAVY);
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.RIGHT);

        layout.addView(title);

        addDetail(layout, "التاريخ", formatArabicDate(task.date));

        if (!task.start.isEmpty()) {
            String time = task.start;

            if (!task.end.isEmpty()) {
                time += " - " + task.end;
            }

            addDetail(layout, "الوقت", time);
        }

        if (!task.school.isEmpty()) {
            addDetail(layout, "المؤسسة", task.school);
        }

        if (!task.notes.isEmpty()) {
            addDetail(layout, "الملاحظات", task.notes);
        }

        addDetail(
                layout,
                "الحالة",
                task.completed ? "مكتملة" : "غير مكتملة"
        );


        Button completeButton = button(
                task.completed ? "إلغاء الإنجاز" : "تحديد كمكتملة",
                task.completed ? DEEP_BLUE : GREEN,
                WHITE
        );

        LinearLayout.LayoutParams completeParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(42)
                );

        completeParams.topMargin = dp(12);
        layout.addView(completeButton, completeParams);


        AlertDialog details = new AlertDialog.Builder(context)
                .setView(layout)
                .setPositiveButton("تعديل", null)
                .setNegativeButton("حذف", null)
                .setNeutralButton("إغلاق", null)
                .create();

        details.setOnShowListener(dialog -> {

            details.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(ROYAL_BLUE);

            details.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(RED);

            details.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setTextColor(MUTED);

            details.getButton(AlertDialog.BUTTON_POSITIVE)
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

        completeButton.setOnClickListener(v -> {
            details.dismiss();
            toggleComplete(task);
        });

        details.show();
    }


    private void addDetail(
            LinearLayout parent,
            String label,
            String value
    ) {

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(7), 0, dp(7));

        TextView labelView = new TextView(context);
        labelView.setText(label);
        labelView.setTextColor(MUTED);
        labelView.setTextSize(12);
        labelView.setGravity(Gravity.RIGHT);

        row.addView(
                labelView,
                new LinearLayout.LayoutParams(
                        dp(75),
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        TextView valueView = new TextView(context);
        valueView.setText(value);
        valueView.setTextColor(NAVY);
        valueView.setTextSize(12);
        valueView.setGravity(Gravity.RIGHT);
        valueView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        row.addView(
                valueView,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        parent.addView(row);

        View divider = new View(context);
        divider.setBackgroundColor(BORDER);

        parent.addView(
                divider,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(1)
                )
        );
    }


    // =====================================
    // إضافة وتعديل مهمة
    // =====================================

    private void showTaskForm(AgendaTask task) {

        boolean editing = task != null;

        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        form.setPadding(dp(18), dp(12), dp(18), dp(8));
        form.setBackgroundColor(WHITE);

        TextView heading = new TextView(context);
        heading.setText(editing ? "تعديل المهمة" : "إضافة مهمة جديدة");
        heading.setTextColor(NAVY);
        heading.setTextSize(17);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);

        form.addView(
                heading,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(38)
                )
        );

        EditText titleInput = createInput("عنوان المهمة");
        titleInput.setText(editing ? task.title : "");
        form.addView(titleInput);

        EditText dateInput = createInput("التاريخ");
        dateInput.setFocusable(false);
        dateInput.setText(editing ? task.date : getTodayString());
        form.addView(dateInput);

        EditText startInput = createInput("وقت البداية (اختياري)");
        startInput.setFocusable(false);
        startInput.setText(editing ? task.start : "");
        form.addView(startInput);

        EditText endInput = createInput("وقت النهاية (اختياري)");
        endInput.setFocusable(false);
        endInput.setText(editing ? task.end : "");
        form.addView(endInput);

        TextView schoolPicker = new TextView(context);
        schoolPicker.setText(
                editing && !task.school.isEmpty()
                        ? "المؤسسة: " + task.school
                        : "اختيار المؤسسة (اختياري)"
        );

        schoolPicker.setTextColor(NAVY);
        schoolPicker.setTextSize(13);
        schoolPicker.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        schoolPicker.setPadding(dp(12), 0, dp(12), 0);
        schoolPicker.setBackground(rounded(BACKGROUND, dp(8)));

        LinearLayout.LayoutParams schoolParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(44)
                );

        schoolParams.topMargin = dp(7);
        form.addView(schoolPicker, schoolParams);

        selectedSchoolId = editing
                ? getSchoolId(task.school)
                : -1;

        schoolPicker.setOnClickListener(v ->
                showSchoolPicker(schoolPicker)
        );

        EditText notesInput = createInput("الملاحظات (اختياري)");
        notesInput.setText(editing ? task.notes : "");
        notesInput.setMinLines(2);
        notesInput.setGravity(Gravity.TOP | Gravity.RIGHT);
        form.addView(notesInput);


        dateInput.setOnClickListener(v ->
                chooseDate(dateInput)
        );

        startInput.setOnClickListener(v ->
                chooseTime(startInput)
        );

        endInput.setOnClickListener(v ->
                chooseTime(endInput)
        );


        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(form)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .create();

        dialog.setOnShowListener(v -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(ROYAL_BLUE);

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(MUTED);

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(button -> {

                        String titleValue =
                                titleInput.getText().toString().trim();

                        String dateValue =
                                dateInput.getText().toString().trim();

                        String startValue =
                                startInput.getText().toString().trim();

                        String endValue =
                                endInput.getText().toString().trim();

                        String notesValue =
                                notesInput.getText().toString().trim();

                        if (titleValue.isEmpty()) {
                            titleInput.setError("أدخل عنوان المهمة");
                            return;
                        }

                        if (parseDate(dateValue) == null) {
                            dateInput.setError("التاريخ غير صحيح");
                            return;
                        }

                        if (!startValue.isEmpty()
                                && !endValue.isEmpty()
                                && endValue.compareTo(startValue) < 0) {

                            Toast.makeText(
                                    context,
                                    "وقت النهاية يجب أن يكون بعد وقت البداية",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        saveTask(
                                editing ? task.id : -1,
                                titleValue,
                                dateValue,
                                startValue,
                                endValue,
                                selectedSchoolId,
                                notesValue
                        );

                        dialog.dismiss();
                        renderContent();
                    });
        });

        dialog.show();
    }


    private EditText createInput(String hint) {

        EditText input = new EditText(context);
        input.setHint(hint);
        input.setTextColor(NAVY);
        input.setHintTextColor(MUTED);
        input.setTextSize(13);
        input.setSingleLine(false);
        input.setPadding(dp(12), dp(5), dp(12), dp(5));
        input.setBackground(rounded(BACKGROUND, dp(8)));
        input.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(7);
        input.setLayoutParams(params);

        return input;
    }


    // =====================================
    // اختيار المؤسسة
    // =====================================

    private void showSchoolPicker(TextView target) {

        ArrayList<SchoolItem> schools = getSchools();

        ArrayList<String> names = new ArrayList<>();
        names.add("بدون مؤسسة");

        for (SchoolItem school : schools) {
            names.add(school.name);
        }

        String[] items = names.toArray(new String[0]);

        new AlertDialog.Builder(context)
                .setTitle("اختيار المؤسسة")
                .setItems(items, (dialog, which) -> {

                    if (which == 0) {
                        selectedSchoolId = -1;
                        target.setText("اختيار المؤسسة (اختياري)");
                    } else {
                        SchoolItem selected = schools.get(which - 1);
                        selectedSchoolId = selected.id;
                        target.setText("المؤسسة: " + selected.name);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }


    // =====================================
    // اختيار التاريخ والوقت
    // =====================================

    private void chooseDate(EditText target) {

        Calendar calendar = parseDate(target.getText().toString());

        if (calendar == null) {
            calendar = Calendar.getInstance();
        }

        DatePickerDialog picker = new DatePickerDialog(
                context,
                (view, year, month, day) -> {

                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, day);

                    target.setText(getDateString(selected));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }


    private void chooseTime(EditText target) {

        Calendar now = Calendar.getInstance();

        TimePickerDialog picker = new TimePickerDialog(
                context,
                (view, hour, minute) -> {

                    target.setText(
                            String.format(
                                    Locale.US,
                                    "%02d:%02d",
                                    hour,
                                    minute
                            )
                    );
                },
                now.get(Calendar.HOUR_OF_DAY),
                now.get(Calendar.MINUTE),
                true
        );

        picker.show();
    }


    // =====================================
    // قراءة المهام من قاعدة البيانات
    // =====================================

    private ArrayList<AgendaTask> getTasks() {

        ArrayList<AgendaTask> tasks = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT a.id, a.title, a.task_date, " +
                        "a.start_time, a.end_time, " +
                        "a.notes, a.is_completed, " +
                        "COALESCE(s.name, '') AS school_name " +
                        "FROM agenda_tasks a " +
                        "LEFT JOIN schools s ON a.school_id = s.id " +
                        "ORDER BY a.task_date ASC, " +
                        "CASE WHEN a.start_time IS NULL " +
                        "OR a.start_time = '' THEN 1 ELSE 0 END, " +
                        "a.start_time ASC, a.id ASC",
                null
        );

        try {

            while (cursor.moveToNext()) {

                AgendaTask task = new AgendaTask();

                task.id = cursor.getLong(0);
                task.title = cursor.getString(1);
                task.date = cursor.getString(2);

                task.start = cursor.isNull(3)
                        ? ""
                        : cursor.getString(3);

                task.end = cursor.isNull(4)
                        ? ""
                        : cursor.getString(4);

                task.notes = cursor.isNull(5)
                        ? ""
                        : cursor.getString(5);

                task.completed = cursor.getInt(6) == 1;

                task.school = cursor.isNull(7)
                        ? ""
                        : cursor.getString(7);

                tasks.add(task);
            }

        } finally {
            cursor.close();
        }

        return tasks;
    }


    private ArrayList<AgendaTask> getTasksForDate(String date) {

        ArrayList<AgendaTask> result = new ArrayList<>();

        for (AgendaTask task : getTasks()) {

            if (task.date.equals(date)) {
                result.add(task);
            }
        }

        return result;
    }


    private AgendaTask getTask(long id) {

        for (AgendaTask task : getTasks()) {

            if (task.id == id) {
                return task;
            }
        }

        return null;
    }
        // =====================================
    // المؤسسات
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
                                cursor.getString(1)
                        )
                );
            }

        } finally {
            cursor.close();
        }

        return schools;
    }


    private long getSchoolId(String schoolName) {

        if (schoolName == null || schoolName.isEmpty()) {
            return -1;
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id FROM schools WHERE name = ? LIMIT 1",
                new String[]{schoolName}
        );

        try {

            if (cursor.moveToFirst()) {
                return cursor.getLong(0);
            }

        } finally {
            cursor.close();
        }

        return -1;
    }


    // =====================================
    // حفظ المهمة
    // =====================================

    private void saveTask(
            long id,
            String title,
            String date,
            String start,
            String end,
            long schoolId,
            String notes
    ) {

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("title", title);
        values.put("task_date", date);

        values.put(
                "start_time",
                start.isEmpty() ? null : start
        );

        values.put(
                "end_time",
                end.isEmpty() ? null : end
        );

        if (schoolId > 0) {
            values.put("school_id", schoolId);
        } else {
            values.putNull("school_id");
        }

        values.put("notes", notes);

        long taskId;

        if (id > 0) {

            db.update(
                    "agenda_tasks",
                    values,
                    "id = ?",
                    new String[]{String.valueOf(id)}
            );

            taskId = id;

        } else {

            values.put("is_completed", 0);

            taskId = db.insert(
                    "agenda_tasks",
                    null,
                    values
            );
        }

        if (taskId > 0) {

            if (start.isEmpty()) {

                notificationScheduler.cancelTask(taskId);

            } else {

                notificationScheduler.scheduleTask(
                        taskId,
                        title,
                        date,
                        start
                );
            }

            Toast.makeText(
                    context,
                    id > 0 ? "تم تحديث المهمة" : "تمت إضافة المهمة",
                    Toast.LENGTH_SHORT
            ).show();

        } else {

            Toast.makeText(
                    context,
                    "تعذر حفظ المهمة",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }


    // =====================================
    // تغيير حالة الإنجاز
    // =====================================

    private void toggleComplete(AgendaTask task) {

        if (task == null) return;

        boolean completed = !task.completed;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("is_completed", completed ? 1 : 0);

        int updated = db.update(
                "agenda_tasks",
                values,
                "id = ?",
                new String[]{String.valueOf(task.id)}
        );

        if (updated > 0) {

            if (completed) {

                notificationScheduler.cancelTask(task.id);

            } else if (!task.start.isEmpty()) {

                notificationScheduler.scheduleTask(
                        task.id,
                        task.title,
                        task.date,
                        task.start
                );
            }

            Toast.makeText(
                    context,
                    completed
                            ? "تم تحديد المهمة كمكتملة"
                            : "تم إلغاء الإنجاز",
                    Toast.LENGTH_SHORT
            ).show();

            renderContent();
        }
    }


    // =====================================
    // حذف المهمة
    // =====================================

    private void confirmDelete(AgendaTask task) {

        new AlertDialog.Builder(context)
                .setTitle("حذف المهمة")
                .setMessage(
                        "هل تريد حذف هذه المهمة نهائياً؟"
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

                        Toast.makeText(
                                context,
                                "تم حذف المهمة",
                                Toast.LENGTH_SHORT
                        ).show();

                        renderContent();

                    } else {

                        Toast.makeText(
                                context,
                                "تعذر حذف المهمة",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }


    // =====================================
    // التاريخ
    // =====================================

    private String getTodayString() {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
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

        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        );

        format.setLenient(false);

        ParsePosition position = new ParsePosition(0);

        Date date = format.parse(value.trim(), position);

        if (date == null
                || position.getIndex() != value.trim().length()) {
            return null;
        }

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        normalizeDate(calendar);

        return calendar;
    }


    private void normalizeDate(Calendar calendar) {

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }


    private boolean sameDay(Calendar first, Calendar second) {

        return first.get(Calendar.YEAR)
                == second.get(Calendar.YEAR)
                && first.get(Calendar.DAY_OF_YEAR)
                == second.get(Calendar.DAY_OF_YEAR);
    }


    private void setSundayStart(Calendar calendar) {

        int day = calendar.get(Calendar.DAY_OF_WEEK);

        calendar.add(
                Calendar.DAY_OF_MONTH,
                -(day - Calendar.SUNDAY)
        );

        normalizeDate(calendar);
    }


    private String formatArabicDate(String value) {

        Calendar calendar = parseDate(value);

        if (calendar == null) {
            return value;
        }

        SimpleDateFormat format = new SimpleDateFormat(
                "EEEE d MMMM yyyy",
                new Locale("ar", "DZ")
        );

        return format.format(calendar.getTime());
    }


    private String getArabicDayName(int day) {

        switch (day) {

            case Calendar.SUNDAY:
                return "الأحد";

            case Calendar.MONDAY:
                return "الإثنين";

            case Calendar.TUESDAY:
                return "الثلاثاء";

            case Calendar.WEDNESDAY:
                return "الأربعاء";

            case Calendar.THURSDAY:
                return "الخميس";

            case Calendar.FRIDAY:
                return "الجمعة";

            case Calendar.SATURDAY:
                return "السبت";

            default:
                return "";
        }
    }


    // =====================================
    // رسالة عدم وجود مهام
    // =====================================

    private void showEmptyMessage(String message) {

        LinearLayout empty = new LinearLayout(context);
        empty.setOrientation(LinearLayout.VERTICAL);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(15), dp(30), dp(15), dp(30));

        TextView icon = new TextView(context);
        icon.setText("◷");
        icon.setTextColor(GOLD);
        icon.setTextSize(32);
        icon.setGravity(Gravity.CENTER);

        empty.addView(icon);

        TextView text = new TextView(context);
        text.setText(message);
        text.setTextColor(MUTED);
        text.setTextSize(13);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, dp(8), 0, 0);

        empty.addView(text);

        content.addView(
                empty,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );
    }


    // =====================================
    // عناصر الواجهة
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
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(5), 0, dp(5), 0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setBackground(
                rounded(backgroundColor, dp(9))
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


    private int dp(float value) {

        return (int) (
                value * context.getResources()
                        .getDisplayMetrics()
                        .density + 0.5f
        );
    }
}
