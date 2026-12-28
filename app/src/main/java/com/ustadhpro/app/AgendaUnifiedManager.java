
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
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
import java.util.List;
import java.util.Locale;

public class AgendaUnifiedManager {

    private final Context context;
    private final DatabaseHelper dbHelper;
    private final AgendaNotificationScheduler scheduler;

    private AlertDialog mainDialog;

    private LinearLayout root;
    private LinearLayout content;
    private LinearLayout filterBar;

    private boolean weeklyMode = false;
    private int dailyFilter = 0;

    private Calendar weekStart = Calendar.getInstance();

    private static final int NAVY = Color.rgb(16, 27, 53);
    private static final int DEEP_BLUE = Color.rgb(25, 52, 95);
    private static final int BLUE = Color.rgb(50, 108, 229);
    private static final int GOLD = Color.rgb(217, 185, 120);
    private static final int BG = Color.rgb(244, 246, 250);
    private static final int GREEN = Color.rgb(39, 155, 131);
    private static final int RED = Color.rgb(211, 106, 106);
    private static final int MUTED = Color.rgb(137, 147, 165);
    private static final int BORDER = Color.rgb(233, 237, 244);
    private static final int WHITE = Color.WHITE;
    private static final int INK = Color.rgb(32, 45, 69);

    private static final String[] FILTERS = {
            "الكل",
            "اليوم",
            "هذا الأسبوع",
            "هذا الشهر"
    };

    private static class AgendaTask {
        long id;
        String title;
        String date;
        String start;
        String end;
        String school;
        String notes;
        long schoolId;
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

    public AgendaUnifiedManager(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
        this.scheduler = new AgendaNotificationScheduler(context);

        setSundayStart(weekStart);
    }

    public void show() {
        weeklyMode = false;
        dailyFilter = 0;

        buildMainWindow();

        mainDialog = new AlertDialog.Builder(context).create();
        mainDialog.setView(root);
        mainDialog.show();

        if (mainDialog.getWindow() != null) {
            mainDialog.getWindow().setBackgroundDrawable(
                    background(WHITE, 22)
            );

            mainDialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (int) (context.getResources()
                            .getDisplayMetrics().heightPixels * 0.88f)
            );
        }

        renderContent();
    }

    // ----------------------------------------
    // Main window
    // ----------------------------------------

    private void buildMainWindow() {

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(14), dp(12), dp(14), dp(12));

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4), dp(8), dp(4), dp(14));

        TextView title = text(
                "الأجندة اليومية",
                21,
                NAVY,
                true
        );

        header.addView(title, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1
        ));

        TextView close = text("✕", 21, MUTED, true);
        close.setGravity(Gravity.CENTER);
        close.setPadding(dp(12), dp(5), dp(12), dp(5));
        close.setOnClickListener(v -> mainDialog.dismiss());

        header.addView(close);
        root.addView(header);

        LinearLayout switchBar = new LinearLayout(context);
        switchBar.setOrientation(LinearLayout.HORIZONTAL);
        switchBar.setPadding(dp(4), dp(4), dp(4), dp(4));
        switchBar.setBackground(background(
                Color.rgb(232, 236, 244), 14
        ));

        Button daily = button("العرض اليومي", BLUE, WHITE);
        Button weekly = button("الجدول الأسبوعي", DEEP_BLUE, WHITE);

        daily.setOnClickListener(v -> {
            weeklyMode = false;
            renderContent();
        });

        weekly.setOnClickListener(v -> {
            weeklyMode = true;
            renderContent();
        });

        switchBar.addView(daily, new LinearLayout.LayoutParams(
                0, dp(44), 1
        ));

        switchBar.addView(weekly, new LinearLayout.LayoutParams(
                0, dp(44), 1
        ));

        root.addView(switchBar);

        filterBar = new LinearLayout(context);
        filterBar.setOrientation(LinearLayout.HORIZONTAL);
        filterBar.setGravity(Gravity.CENTER_VERTICAL);
        filterBar.setPadding(0, dp(10), 0, dp(8));

        root.addView(filterBar);

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(content);

        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1
        ));

        Button addButton = button(
                "＋   إضافة مهمة",
                NAVY,
                WHITE
        );

        LinearLayout.LayoutParams addParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(52)
                );

        addParams.topMargin = dp(10);
        root.addView(addButton, addParams);

        addButton.setOnClickListener(v -> showTaskForm(null));
    }

    private void renderContent() {

        if (content == null) return;

        content.removeAllViews();
        filterBar.removeAllViews();

        if (weeklyMode) {
            renderWeekly();
        } else {
            renderDaily();
        }
    }

    // ----------------------------------------
    // Daily view
    // ----------------------------------------

    private void renderDaily() {

        for (int i = 0; i < FILTERS.length; i++) {

            final int index = i;

            Button filter = button(
                    FILTERS[i],
                    dailyFilter == i ? BLUE : WHITE,
                    dailyFilter == i ? WHITE : NAVY
            );

            filter.setTextSize(11);
            filter.setPadding(dp(5), 0, dp(5), 0);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, dp(38), 1);

            params.setMargins(dp(2), 0, dp(2), 0);
            filterBar.addView(filter, params);

            filter.setOnClickListener(v -> {
                dailyFilter = index;
                renderContent();
            });
        }

        List<AgendaTask> tasks = getTasks();
        List<AgendaTask> filtered = new ArrayList<>();

        for (AgendaTask task : tasks) {
            if (matchesDailyFilter(task.date)) {
                filtered.add(task);
            }
        }

        TextView count = text(
                "عدد المهام: " + filtered.size(),
                13,
                MUTED,
                true
        );

        count.setPadding(dp(5), dp(8), dp(5), dp(10));
        content.addView(count);

        if (filtered.isEmpty()) {
            addEmptyMessage("لا توجد مهام في هذه الفترة");
            return;
        }

        for (AgendaTask task : filtered) {
            content.addView(createTaskCard(task));
        }
    }

    private boolean matchesDailyFilter(String date) {

        Calendar today = Calendar.getInstance();

        if (dailyFilter == 0) return true;

        if (dailyFilter == 1) {
            return date.equals(formatDate(today));
        }

        if (dailyFilter == 2) {

            Calendar start = (Calendar) today.clone();
            setSundayStart(start);

            Calendar end = (Calendar) start.clone();
            end.add(Calendar.DAY_OF_MONTH, 6);

            return date.compareTo(formatDate(start)) >= 0
                    && date.compareTo(formatDate(end)) <= 0;
        }

        if (dailyFilter == 3) {

            String month = new SimpleDateFormat(
                    "yyyy-MM",
                    Locale.US
            ).format(today.getTime());

            return date.startsWith(month);
        }

        return true;
    }

    // ----------------------------------------
    // Weekly view
    // ----------------------------------------

    private void renderWeekly() {

        LinearLayout navigation = new LinearLayout(context);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        navigation.setPadding(0, dp(5), 0, dp(8));

        TextView previous = text("‹", 27, NAVY, true);
        previous.setGravity(Gravity.CENTER);
        previous.setPadding(dp(12), 0, dp(12), 0);

        TextView next = text("›", 27, NAVY, true);
        next.setGravity(Gravity.CENTER);
        next.setPadding(dp(12), 0, dp(12), 0);

        TextView weekTitle = text(
                getWeekTitle(),
                14,
                NAVY,
                true
        );

        weekTitle.setGravity(Gravity.CENTER);

        navigation.addView(previous);

        navigation.addView(weekTitle, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1
        ));

        navigation.addView(next);
        content.addView(navigation);

        previous.setOnClickListener(v -> {
            weekStart.add(Calendar.DAY_OF_MONTH, -7);
            renderContent();
        });

        next.setOnClickListener(v -> {
            weekStart.add(Calendar.DAY_OF_MONTH, 7);
            renderContent();
        });

        TextView todayButton = text(
                "العودة إلى هذا الأسبوع",
                12,
                BLUE,
                true
        );

        todayButton.setGravity(Gravity.CENTER);
        todayButton.setPadding(0, dp(3), 0, dp(10));
        content.addView(todayButton);

        todayButton.setOnClickListener(v -> {
            weekStart = Calendar.getInstance();
            setSundayStart(weekStart);
            renderContent();
        });

        List<AgendaTask> tasks = getTasks();

        HorizontalScrollView horizontal = new HorizontalScrollView(context);
        horizontal.setHorizontalScrollBarEnabled(false);
        horizontal.setFillViewport(false);

        LinearLayout daysRow = new LinearLayout(context);
        daysRow.setOrientation(LinearLayout.HORIZONTAL);
        daysRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        Calendar day = (Calendar) weekStart.clone();

        for (int i = 0; i < 7; i++) {

            Calendar current = (Calendar) day.clone();

            LinearLayout column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setPadding(dp(5), dp(7), dp(5), dp(7));
            column.setBackground(background(WHITE, 13));

            LinearLayout.LayoutParams columnParams =
                    new LinearLayout.LayoutParams(
                            dp(158),
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            columnParams.setMargins(dp(3), 0, dp(3), dp(8));
            daysRow.addView(column, columnParams);

            TextView dayHeader = text(
                    getDayName(current),
                    13,
                    NAVY,
                    true
            );

            dayHeader.setGravity(Gravity.CENTER);
            column.addView(dayHeader);

            TextView dateHeader = text(
                    new SimpleDateFormat(
                            "dd/MM",
                            Locale.US
                    ).format(current.getTime()),
                    12,
                    MUTED,
                    false
            );

            dateHeader.setGravity(Gravity.CENTER);
            dateHeader.setPadding(0, dp(3), 0, dp(8));
            column.addView(dateHeader);

            String dateString = formatDate(current);
            List<AgendaTask> dayTasks = new ArrayList<>();

            for (AgendaTask task : tasks) {
                if (task.date.equals(dateString)) {
                    dayTasks.add(task);
                }
            }

            if (dayTasks.isEmpty()) {

                TextView empty = text(
                        "لا توجد مهام",
                        11,
                        MUTED,
                        false
                );

                empty.setGravity(Gravity.CENTER);
                empty.setPadding(0, dp(14), 0, dp(14));
                column.addView(empty);

            } else {

                for (AgendaTask task : dayTasks) {

                    TextView taskView = text(
                            task.title
                                    + (task.start.isEmpty()
                                    ? ""
                                    : "\n" + task.start)
                                    + (task.completed
                                    ? "\n✓ مكتملة"
                                    : ""),
                            12,
                            task.completed ? GREEN : INK,
                            true
                    );

                    taskView.setPadding(
                            dp(9), dp(10), dp(9), dp(10)
                    );

                    taskView.setBackground(background(
                            task.completed
                                    ? Color.rgb(232, 246, 241)
                                    : Color.rgb(242, 246, 253),
                            9
                    ));

                    LinearLayout.LayoutParams taskParams =
                            new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                            );

                    taskParams.topMargin = dp(5);
                    column.addView(taskView, taskParams);

                    taskView.setOnClickListener(v ->
                            showTaskDetails(task)
                    );
                }
            }

            day.add(Calendar.DAY_OF_MONTH, 1);
        }

        horizontal.addView(daysRow);
        content.addView(horizontal);

        TextView hint = text(
                "اسحب أفقياً للتنقل بين أيام الأسبوع",
                11,
                MUTED,
                false
        );

        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(8), 0, dp(8));
        content.addView(hint);
    }

    private String getWeekTitle() {

        Calendar end = (Calendar) weekStart.clone();
        end.add(Calendar.DAY_OF_MONTH, 6);

        String first = new SimpleDateFormat(
                "dd/MM/yyyy",
                Locale.US
        ).format(weekStart.getTime());

        String last = new SimpleDateFormat(
                "dd/MM/yyyy",
                Locale.US
        ).format(end.getTime());

        return first + "  -  " + last;
    }

    private String getDayName(Calendar calendar) {

        String[] names = {
                "الأحد",
                "الاثنين",
                "الثلاثاء",
                "الأربعاء",
                "الخميس",
                "الجمعة",
                "السبت"
        };

        return names[calendar.get(Calendar.DAY_OF_WEEK) - 1];
    }

    // ----------------------------------------
    // Task cards
    // ----------------------------------------

    private View createTaskCard(AgendaTask task) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(13), dp(12), dp(13), dp(12));
        card.setBackground(background(WHITE, 14));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = dp(9);

        TextView title = text(
                task.title,
                15,
                NAVY,
                true
        );

        card.addView(title);

        String time = task.start.isEmpty()
                ? "دون تحديد وقت"
                : task.start
                + (task.end.isEmpty() ? "" : " - " + task.end);

        TextView info = text(
                task.date + "   •   " + time,
                12,
                MUTED,
                false
        );

        info.setPadding(0, dp(6), 0, dp(5));
        card.addView(info);

        if (!task.school.isEmpty()) {

            TextView school = text(
                    "المؤسسة: " + task.school,
                    12,
                    DEEP_BLUE,
                    true
            );

            card.addView(school);
        }

        if (!task.notes.isEmpty()) {

            TextView notes = text(
                    task.notes,
                    12,
                    MUTED,
                    false
            );

            notes.setPadding(0, dp(6), 0, 0);
            card.addView(notes);
        }

        TextView status = text(
                task.completed ? "✓ مكتملة" : "قيد الإنجاز",
                11,
                task.completed ? GREEN : BLUE,
                true
        );

        status.setPadding(0, dp(7), 0, 0);
        card.addView(status);

        card.setOnClickListener(v -> showTaskDetails(task));
        card.setLayoutParams(cardParams);

        return card;
    }

    // ----------------------------------------
    // Task details
    // ----------------------------------------

    private void showTaskDetails(AgendaTask task) {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(16), dp(20), dp(8));

        addDetail(layout, "عنوان المهمة", task.title);
        addDetail(layout, "التاريخ", task.date);

        if (!task.start.isEmpty()) {
            addDetail(layout, "وقت البداية", task.start);
        }

        if (!task.end.isEmpty()) {
            addDetail(layout, "وقت النهاية", task.end);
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
                task.completed ? "مكتملة" : "قيد الإنجاز"
        );

        AlertDialog details = new AlertDialog.Builder(context)
                .setTitle("تفاصيل المهمة")
                .setView(layout)
                .setPositiveButton("إغلاق", null)
                .create();

        details.setButton(
                AlertDialog.BUTTON_NEUTRAL,
                "تعديل",
                (dialog, which) -> showTaskForm(task.id)
        );

        details.setButton(
                AlertDialog.BUTTON_NEGATIVE,
                "حذف",
                (dialog, which) -> confirmDelete(task)
        );

        details.setOnShowListener(dialog -> {

            Button editButton = details.getButton(
                    AlertDialog.BUTTON_NEUTRAL
            );

            Button deleteButton = details.getButton(
                    AlertDialog.BUTTON_NEGATIVE
            );

            editButton.setText("تعديل");
            deleteButton.setText("حذف");
        });

        details.show();

        details.getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(v -> {
                    details.dismiss();
                    showTaskForm(task.id);
                });

        details.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setOnClickListener(v -> {
                    details.dismiss();
                    confirmDelete(task);
                });

        // زر تغيير حالة الإنجاز مستقل عن أزرار التعديل والحذف.
        Button completeButton = new Button(context);

        completeButton.setText(
                task.completed ? "إلغاء الإنجاز" : "إنجاز المهمة"
        );

        completeButton.setAllCaps(false);

        completeButton.setOnClickListener(v -> {
            details.dismiss();
            toggleComplete(task.id, !task.completed);
        });

        // يضاف زر الإنجاز إلى محتوى التفاصيل.
        layout.addView(completeButton);
    }

    private void addDetail(
            LinearLayout layout,
            String label,
            String value
    ) {

        TextView view = text(
                label + "\n" + value,
                14,
                INK,
                false
        );

        view.setPadding(0, dp(7), 0, dp(7));
        layout.addView(view);
    }

    // ----------------------------------------
    // Add / Edit task
    // ----------------------------------------

    private void showTaskForm(Long taskId) {

        AgendaTask oldTask = taskId == null
                ? null
                : getTask(taskId);

        if (taskId != null && oldTask == null) {
            toast("تعذر العثور على المهمة");
            return;
        }

        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(8));

        ScrollView scroll = new ScrollView(context);
        scroll.addView(form);

        form.addView(text("عنوان المهمة", 13, NAVY, true));

        android.widget.EditText titleInput = editText(
                oldTask == null ? "" : oldTask.title,
                "اكتب عنوان المهمة"
        );

        form.addView(titleInput);

        TextView dateLabel = text(
                "تاريخ المهمة",
                13,
                NAVY,
                true
        );

        dateLabel.setPadding(0, dp(12), 0, dp(5));
        form.addView(dateLabel);

        Calendar selectedDate = Calendar.getInstance();

        if (oldTask != null) {
            Calendar parsed = parseDate(oldTask.date);
            if (parsed != null) selectedDate = parsed;
        }

        final Calendar taskDate = (Calendar) selectedDate.clone();

        Button dateButton = button(
                formatDate(taskDate),
                DEEP_BLUE,
                WHITE
        );

        form.addView(dateButton);

        dateButton.setOnClickListener(v -> {

            DatePickerDialog picker = new DatePickerDialog(
                    context,
                    (view, year, month, day) -> {
                        taskDate.set(year, month, day);
                        dateButton.setText(formatDate(taskDate));
                    },
                    taskDate.get(Calendar.YEAR),
                    taskDate.get(Calendar.MONTH),
                    taskDate.get(Calendar.DAY_OF_MONTH)
            );

            picker.show();
        });

        TextView startLabel = text(
                "وقت البداية",
                13,
                NAVY,
                true
        );

        startLabel.setPadding(0, dp(12), 0, dp(5));
        form.addView(startLabel);

        final String[] startTime = {
                oldTask == null ? "" : oldTask.start
        };

        Button startButton = button(
                startTime[0].isEmpty()
                        ? "اختيار وقت البداية"
                        : startTime[0],
                WHITE,
                NAVY
        );

        form.addView(startButton);

        startButton.setOnClickListener(v ->
                chooseTime(startTime, startButton)
        );

        TextView endLabel = text(
                "وقت النهاية",
                13,
                NAVY,
                true
        );

        endLabel.setPadding(0, dp(12), 0, dp(5));
        form.addView(endLabel);

        final String[] endTime = {
                oldTask == null ? "" : oldTask.end
        };

        Button endButton = button(
                endTime[0].isEmpty()
                        ? "اختيار وقت النهاية"
                        : endTime[0],
                WHITE,
                NAVY
        );

        form.addView(endButton);

        endButton.setOnClickListener(v ->
                chooseTime(endTime, endButton)
        );

        TextView schoolLabel = text(
                "المؤسسة (اختياري)",
                13,
                NAVY,
                true
        );

        schoolLabel.setPadding(0, dp(12), 0, dp(5));
        form.addView(schoolLabel);

        Spinner schoolSpinner = new Spinner(context);

        List<SchoolItem> schools = getSchools();

        List<String> schoolNames = new ArrayList<>();
        schoolNames.add("مهمة عامة - دون مؤسسة");

        for (SchoolItem school : schools) {
            schoolNames.add(school.name);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                context,
                android.R.layout.simple_spinner_item,
                schoolNames
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        schoolSpinner.setAdapter(adapter);

        int selectedSchool = 0;

        if (oldTask != null && oldTask.schoolId > 0) {
            for (int i = 0; i < schools.size(); i++) {
                if (schools.get(i).id == oldTask.schoolId) {
                    selectedSchool = i + 1;
                    break;
                }
            }
        }

        schoolSpinner.setSelection(selectedSchool);
        form.addView(schoolSpinner);

        TextView notesLabel = text(
                "الملاحظات",
                13,
                NAVY,
                true
        );

        notesLabel.setPadding(0, dp(12), 0, dp(5));
        form.addView(notesLabel);

        android.widget.EditText notesInput = editText(
                oldTask == null ? "" : oldTask.notes,
                "ملاحظات إضافية (اختياري)"
        );

        notesInput.setMinLines(3);
        notesInput.setGravity(Gravity.TOP | Gravity.RIGHT);
        form.addView(notesInput);

        AlertDialog formDialog = new AlertDialog.Builder(context)
                .setTitle(oldTask == null ? "إضافة مهمة" : "تعديل المهمة")
                .setView(scroll)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", null)
                .create();

        formDialog.setOnShowListener(dialog -> {

            formDialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {

                String taskTitle = titleInput.getText()
                        .toString().trim();

                String date = formatDate(taskDate);

                String start = startTime[0];
                String end = endTime[0];

                String notes = notesInput.getText()
                        .toString().trim();

                if (taskTitle.isEmpty()) {
                    titleInput.setError("أدخل عنوان المهمة");
                    return;
                }

                if (!start.isEmpty()
                        && !end.isEmpty()
                        && end.compareTo(start) <= 0) {

                    toast("وقت النهاية يجب أن يكون بعد وقت البداية");
                    return;
                }

                long schoolId = 0;
                int position = schoolSpinner.getSelectedItemPosition();

                if (position > 0 && position <= schools.size()) {
                    schoolId = schools.get(position - 1).id;
                }

                saveTask(
                        oldTask,
                        taskTitle,
                        date,
                        start,
                        end,
                        schoolId,
                        notes
                );

                formDialog.dismiss();
            });
        });

        formDialog.show();
    }

    private void chooseTime(String[] target, Button button) {

        Calendar now = Calendar.getInstance();

        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);

        if (!target[0].isEmpty()) {
            try {
                String[] parts = target[0].split(":");
                hour = Integer.parseInt(parts[0]);
                minute = Integer.parseInt(parts[1]);
            } catch (Exception ignored) {
            }
        }

        TimePickerDialog picker = new TimePickerDialog(
                context,
                (view, selectedHour, selectedMinute) -> {

                    target[0] = String.format(
                            Locale.US,
                            "%02d:%02d",
                            selectedHour,
                            selectedMinute
                    );

                    button.setText(target[0]);
                },
                hour,
                minute,
                true
        );

        picker.show();
    }

    // ----------------------------------------
    // Database
    // ----------------------------------------

    private List<AgendaTask> getTasks() {

        List<AgendaTask> tasks = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT a.id, a.title, a.task_date, " +
                            "a.start_time, a.end_time, a.school_id, " +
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

            while (cursor.moveToNext()) {
                tasks.add(readTask(cursor));
            }

        } catch (Exception e) {
            toast("تعذر تحميل المهام");
        } finally {
            if (cursor != null) cursor.close();
        }

        return tasks;
    }

    private AgendaTask getTask(long id) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT a.id, a.title, a.task_date, " +
                            "a.start_time, a.end_time, a.school_id, " +
                            "a.notes, a.is_completed, " +
                            "COALESCE(s.name, '') AS school_name " +
                            "FROM agenda_tasks a " +
                            "LEFT JOIN schools s ON a.school_id = s.id " +
                            "WHERE a.id = ?",
                    new String[]{String.valueOf(id)}
            );

            if (cursor.moveToFirst()) {
                return readTask(cursor);
            }

        } catch (Exception e) {
            toast("تعذر تحميل المهمة");
        } finally {
            if (cursor != null) cursor.close();
        }

        return null;
    }

    private AgendaTask readTask(Cursor cursor) {

        AgendaTask task = new AgendaTask();

        task.id = cursor.getLong(0);
        task.title = cursor.getString(1);
        task.date = cursor.getString(2);

        task.start = safeString(cursor, 3);
        task.end = safeString(cursor, 4);

        task.schoolId = cursor.isNull(5)
                ? 0
                : cursor.getLong(5);

        task.notes = safeString(cursor, 6);
        task.completed = cursor.getInt(7) == 1;
        task.school = safeString(cursor, 8);

        return task;
    }

    private List<SchoolItem> getSchools() {

        List<SchoolItem> schools = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT id, name FROM schools ORDER BY name ASC",
                    null
            );

            while (cursor.moveToNext()) {
                schools.add(new SchoolItem(
                        cursor.getLong(0),
                        cursor.getString(1)
                ));
            }

        } catch (Exception e) {
            toast("تعذر تحميل المؤسسات");
        } finally {
            if (cursor != null) cursor.close();
        }

        return schools;
    }

    private void saveTask(
            AgendaTask oldTask,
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
        values.put("start_time", start);
        values.put("end_time", end);

        if (schoolId > 0) {
            values.put("school_id", schoolId);
        } else {
            values.putNull("school_id");
        }

        values.put("notes", notes);

        try {

            long id;

            if (oldTask == null) {

                values.put("is_completed", 0);

                id = db.insertOrThrow(
                        "agenda_tasks",
                        null,
                        values
                );

            } else {

                db.update(
                        "agenda_tasks",
                        values,
                        "id = ?",
                        new String[]{String.valueOf(oldTask.id)}
                );

                id = oldTask.id;
            }

            if (id > 0) {

                scheduleTask(id, title, date, start);

                toast(oldTask == null
                        ? "تمت إضافة المهمة"
                        : "تم تعديل المهمة");

                renderContent();

            } else {
                toast("تعذر حفظ المهمة");
            }

        } catch (Exception e) {
            toast("حدث خطأ أثناء حفظ المهمة");
        }
    }

    private void toggleComplete(long id, boolean completed) {

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("is_completed", completed ? 1 : 0);

        try {

            int updated = db.update(
                    "agenda_tasks",
                    values,
                    "id = ?",
                    new String[]{String.valueOf(id)}
            );

            if (updated > 0) {

                if (completed) {
                    scheduler.cancelTask(id);
                } else {

                    AgendaTask task = getTask(id);

                    if (task != null) {
                        scheduleTask(
                                task.id,
                                task.title,
                                task.date,
                                task.start
                        );
                    }
                }

                toast(completed
                        ? "تم إنجاز المهمة"
                        : "تمت إعادة المهمة إلى قيد الإنجاز");

                renderContent();
            }

        } catch (Exception e) {
            toast("تعذر تحديث حالة المهمة");
        }
    }

    private void confirmDelete(AgendaTask task) {

        new AlertDialog.Builder(context)
                .setTitle("حذف المهمة")
                .setMessage("هل تريد حذف هذه المهمة نهائياً؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (dialog, which) -> {

                    SQLiteDatabase db =
                            dbHelper.getWritableDatabase();

                    try {

                        int deleted = db.delete(
                                "agenda_tasks",
                                "id = ?",
                                new String[]{
                                        String.valueOf(task.id)
                                }
                        );

                        if (deleted > 0) {
                            scheduler.cancelTask(task.id);
                            toast("تم حذف المهمة");
                            renderContent();
                        }

                    } catch (Exception e) {
                        toast("تعذر حذف المهمة");
                    }
                })
                .show();
    }

    private void scheduleTask(
            long id,
            String title,
            String date,
            String start
    ) {

        try {
            scheduler.scheduleTask(id, title, date, start);
        } catch (Exception e) {
            toast("تم حفظ المهمة، لكن تعذرت جدولة تذكيرها");
        }
    }

    // ----------------------------------------
    // Helpers
    // ----------------------------------------

    private void addEmptyMessage(String message) {

        TextView empty = text(
                message,
                14,
                MUTED,
                false
        );

        empty.setGravity(Gravity.CENTER);
        empty.setPadding(0, dp(45), 0, dp(45));

        content.addView(empty);
    }

    private android.widget.EditText editText(
            String value,
            String hint
    ) {

        android.widget.EditText edit =
                new android.widget.EditText(context);

        edit.setText(value);
        edit.setHint(hint);
        edit.setTextSize(14);
        edit.setSingleLine(false);
        edit.setTextColor(INK);
        edit.setHintTextColor(MUTED);
        edit.setPadding(dp(12), dp(9), dp(12), dp(9));
        edit.setBackground(background(WHITE, 10));

        return edit;
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView view = new TextView(context);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);

        view.setTypeface(
                Typeface.DEFAULT,
                bold ? Typeface.BOLD : Typeface.NORMAL
        );

        return view;
    }

    private Button button(
            String value,
            int backgroundColor,
            int textColor
    ) {

        Button button = new Button(context);

        button.setText(value);
        button.setTextSize(13);
        button.setTextColor(textColor);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(background(backgroundColor, 11));
        button.setPadding(dp(8), 0, dp(8), 0);

        return button;
    }

    private GradientDrawable background(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(float value) {

        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density
        );
    }

    private String safeString(Cursor cursor, int index) {

        if (cursor.isNull(index)) return "";

        String value = cursor.getString(index);

        return value == null ? "" : value;
    }

    private String formatDate(Calendar calendar) {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }

    private Calendar parseDate(String value) {

        try {

            Date date = new SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.US
            ).parse(value);

            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);

            return calendar;

        } catch (Exception e) {
            return null;
        }
    }

    private void setSundayStart(Calendar calendar) {

        calendar.setFirstDayOfWeek(Calendar.SUNDAY);

        int difference = calendar.get(Calendar.DAY_OF_WEEK)
                - Calendar.SUNDAY;

        calendar.add(Calendar.DAY_OF_MONTH, -difference);

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private void toast(String message) {

        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
