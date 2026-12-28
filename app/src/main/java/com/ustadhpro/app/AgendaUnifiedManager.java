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
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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

    private AlertDialog mainDialog;

    private LinearLayout root;
    private LinearLayout content;
    private LinearLayout filterBar;

    private Button dailyTab;
    private Button weeklyTab;
    private Button addButton;

    private int currentView = 0;
    private int dailyFilter = 0;

    private Calendar selectedWeek;

    private static final int DAILY = 0;
    private static final int WEEKLY = 1;

    private static final int FILTER_ALL = 0;
    private static final int FILTER_TODAY = 1;
    private static final int FILTER_WEEK = 2;
    private static final int FILTER_MONTH = 3;

    private static final int NAVY =
            Color.rgb(16, 27, 53);

    private static final int DEEP_BLUE =
            Color.rgb(25, 52, 95);

    private static final int ROYAL_BLUE =
            Color.rgb(50, 108, 229);

    private static final int GOLD =
            Color.rgb(217, 185, 120);

    private static final int BACKGROUND =
            Color.rgb(244, 246, 250);

    private static final int WHITE =
            Color.WHITE;

    private static final int GREEN =
            Color.rgb(39, 155, 131);

    private static final int RED =
            Color.rgb(211, 106, 106);

    private static final int MUTED =
            Color.rgb(137, 147, 165);

    private static final int BORDER =
            Color.rgb(233, 237, 244);


    // ==============================
    // نموذج المهمة
    // ==============================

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


    // ==============================
    // نموذج المؤسسة
    // ==============================

    private static class SchoolItem {

        long id;
        String name;

        SchoolItem(long id, String name) {
            this.id = id;
            this.name = name;
        }
    }


    // ==============================
    // Constructor
    // ==============================

    public AgendaUnifiedManager(Context context) {

        this.context = context;

        dbHelper = new DatabaseHelper(context);

        notificationScheduler =
                new AgendaNotificationScheduler(context);

        selectedWeek = Calendar.getInstance();

        setSundayStart(selectedWeek);
    }


    // ==============================
    // فتح الأجندة الموحدة
    // ==============================

    public void show() {

        buildMainWindow();
    }


    // ==============================
    // إنشاء النافذة الرئيسية
    // ==============================

    private void buildMainWindow() {

        root = new LinearLayout(context);

        root.setOrientation(LinearLayout.VERTICAL);

        root.setBackgroundColor(BACKGROUND);

        root.setPadding(
                dp(16),
                dp(14),
                dp(16),
                dp(12)
        );


        // رأس النافذة

        TextView header = new TextView(context);

        header.setText("الأجندة اليومية");

        header.setTextColor(NAVY);

        header.setTextSize(21);

        header.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
        );

        header.setGravity(Gravity.CENTER);

        root.addView(
                header,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(48)
                )
        );


        // شريط التبديل بين اليومي والأسبوعي

        LinearLayout tabs = new LinearLayout(context);

        tabs.setOrientation(LinearLayout.HORIZONTAL);

        tabs.setGravity(Gravity.CENTER);

        tabs.setBackground(
                rounded(BORDER, dp(12))
        );

        tabs.setPadding(
                dp(4),
                dp(4),
                dp(4),
                dp(4)
        );

        dailyTab = button("العرض اليومي", ROYAL_BLUE, WHITE);

        weeklyTab = button("العرض الأسبوعي", WHITE, NAVY);

        LinearLayout.LayoutParams tabParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(43),
                        1
                );

        tabParams.setMargins(
                dp(3),
                0,
                dp(3),
                0
        );

        tabs.addView(dailyTab, tabParams);

        tabs.addView(weeklyTab, tabParams);

        LinearLayout.LayoutParams tabsParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(51)
                );

        tabsParams.topMargin = dp(12);

        root.addView(tabs, tabsParams);


        dailyTab.setOnClickListener(v -> {

            currentView = DAILY;

            renderContent();
        });


        weeklyTab.setOnClickListener(v -> {

            currentView = WEEKLY;

            renderContent();
        });


        // شريط الفلاتر اليومية

        filterBar = new LinearLayout(context);

        filterBar.setOrientation(LinearLayout.HORIZONTAL);

        filterBar.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams filterParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(44)
                );

        filterParams.topMargin = dp(10);

        root.addView(filterBar, filterParams);


        // مساحة المحتوى

        ScrollView scrollView = new ScrollView(context);

        scrollView.setFillViewport(true);

        content = new LinearLayout(context);

        content.setOrientation(LinearLayout.VERTICAL);

        content.setPadding(
                0,
                dp(8),
                0,
                dp(8)
        );

        scrollView.addView(content);

        LinearLayout.LayoutParams scrollParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1
                );

        scrollParams.topMargin = dp(5);

        root.addView(scrollView, scrollParams);


        // زر الإضافة الوحيد

        addButton = button(
                "＋  إضافة مهمة",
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


        mainDialog = new AlertDialog.Builder(context)
                .setView(root)
                .create();

        mainDialog.show();

        if (mainDialog.getWindow() != null) {

            mainDialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (int) (context.getResources()
                            .getDisplayMetrics().heightPixels * 0.88)
            );

            mainDialog.getWindow().setBackgroundDrawable(
                    rounded(BACKGROUND, dp(18))
            );
        }

        renderContent();
    }


    // ==============================
    // تحديث محتوى النافذة
    // ==============================

    private void renderContent() {

        if (content == null) return;

        content.removeAllViews();

        filterBar.removeAllViews();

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


    // ==============================
    // العرض اليومي
    // ==============================

    private void renderDaily() {

        String[] filters = {
                "الكل",
                "اليوم",
                "هذا الأسبوع",
                "هذا الشهر"
        };

        for (int i = 0; i < filters.length; i++) {

            final int index = i;

            Button filterButton = button(
                    filters[i],
                    dailyFilter == i ? ROYAL_BLUE : WHITE,
                    dailyFilter == i ? WHITE : NAVY
            );

            filterButton.setTextSize(11);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            0,
                            dp(38),
                            1
                    );

            params.setMargins(
                    dp(2),
                    0,
                    dp(2),
                    0
            );

            filterBar.addView(filterButton, params);

            filterButton.setOnClickListener(v -> {

                dailyFilter = index;

                renderContent();
            });
        }


        ArrayList<AgendaTask> tasks = getTasks();

        int count = 0;

        for (AgendaTask task : tasks) {

            if (matchesDailyFilter(task)) {

                count++;
            }
        }


        TextView summary = new TextView(context);

        summary.setText(
                "عدد المهام: " + count
        );

        summary.setTextColor(DEEP_BLUE);

        summary.setTextSize(14);

        summary.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
        );

        summary.setGravity(Gravity.RIGHT);

        summary.setPadding(
                dp(5),
                dp(8),
                dp(5),
                dp(12)
        );

        content.addView(summary);


        if (count == 0) {

            TextView empty = new TextView(context);

            empty.setText("لا توجد مهام في هذه الفترة");

            empty.setTextColor(MUTED);

            empty.setTextSize(15);

            empty.setGravity(Gravity.CENTER);

            empty.setPadding(
                    dp(10),
                    dp(35),
                    dp(10),
                    dp(35)
            );

            content.addView(empty);

            return;
        }


        for (AgendaTask task : tasks) {

            if (matchesDailyFilter(task)) {

                content.addView(
                        createTaskCard(task)
                );
            }
        }
    }


    // ==============================
    // مطابقة فلتر العرض اليومي
    // ==============================

    private boolean matchesDailyFilter(AgendaTask task) {

        if (dailyFilter == FILTER_ALL) {

            return true;
        }

        String today = dateString(Calendar.getInstance());

        if (dailyFilter == FILTER_TODAY) {

            return task.date.equals(today);
        }

        Calendar taskCalendar = parseDate(task.date);

        if (taskCalendar == null) return false;

        Calendar now = Calendar.getInstance();

        if (dailyFilter == FILTER_WEEK) {

            Calendar start = (Calendar) now.clone();

            setSundayStart(start);

            Calendar end = (Calendar) start.clone();

            end.add(Calendar.DAY_OF_MONTH, 6);

            return !taskCalendar.before(start)
                    && !taskCalendar.after(end);
        }

        if (dailyFilter == FILTER_MONTH) {

            return taskCalendar.get(Calendar.YEAR)
                    == now.get(Calendar.YEAR)
                    && taskCalendar.get(Calendar.MONTH)
                    == now.get(Calendar.MONTH);
        }

        return true;
    }
        // ==============================
    // العرض الأسبوعي
    // ==============================

    private void renderWeekly() {

        LinearLayout navigation = new LinearLayout(context);

        navigation.setOrientation(LinearLayout.HORIZONTAL);

        navigation.setGravity(Gravity.CENTER);

        Button previous = button("‹", DEEP_BLUE, WHITE);

        Button today = button("اليوم", ROYAL_BLUE, WHITE);

        Button next = button("›", DEEP_BLUE, WHITE);

        LinearLayout.LayoutParams navParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(40),
                        1
                );

        navigation.addView(previous, navParams);

        navigation.addView(today, navParams);

        navigation.addView(next, navParams);

        content.addView(navigation);


        TextView weekTitle = new TextView(context);

        weekTitle.setText(getWeekTitle());

        weekTitle.setTextColor(NAVY);

        weekTitle.setTextSize(15);

        weekTitle.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
        );

        weekTitle.setGravity(Gravity.CENTER);

        weekTitle.setPadding(
                0,
                dp(12),
                0,
                dp(12)
        );

        content.addView(weekTitle);


        previous.setOnClickListener(v -> {

            selectedWeek.add(
                    Calendar.DAY_OF_MONTH,
                    -7
            );

            renderContent();
        });


        next.setOnClickListener(v -> {

            selectedWeek.add(
                    Calendar.DAY_OF_MONTH,
                    7
            );

            renderContent();
        });


        today.setOnClickListener(v -> {

            selectedWeek = Calendar.getInstance();

            setSundayStart(selectedWeek);

            renderContent();
        });


        HorizontalScrollView horizontal =
                new HorizontalScrollView(context);

        horizontal.setHorizontalScrollBarEnabled(false);

        LinearLayout daysContainer =
                new LinearLayout(context);

        daysContainer.setOrientation(
                LinearLayout.HORIZONTAL
        );

        daysContainer.setLayoutDirection(
                View.LAYOUT_DIRECTION_RTL
        );


        String[] dayNames = {
                "الأحد",
                "الإثنين",
                "الثلاثاء",
                "الأربعاء",
                "الخميس",
                "الجمعة",
                "السبت"
        };


        for (int i = 0; i < 7; i++) {

            Calendar day = (Calendar) selectedWeek.clone();

            day.add(Calendar.DAY_OF_MONTH, i);

            String date = dateString(day);

            LinearLayout dayColumn =
                    new LinearLayout(context);

            dayColumn.setOrientation(
                    LinearLayout.VERTICAL
            );

            dayColumn.setPadding(
                    dp(5),
                    dp(8),
                    dp(5),
                    dp(8)
            );

            dayColumn.setBackground(
                    rounded(WHITE, dp(12))
            );

            LinearLayout.LayoutParams columnParams =
                    new LinearLayout.LayoutParams(
                            dp(158),
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            columnParams.setMargins(
                    dp(4),
                    dp(4),
                    dp(4),
                    dp(8)
            );

            daysContainer.addView(
                    dayColumn,
                    columnParams
            );


            TextView dayHeader = new TextView(context);

            dayHeader.setText(
                    dayNames[i] + "\n" + date
            );

            dayHeader.setTextColor(NAVY);

            dayHeader.setTextSize(13);

            dayHeader.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );

            dayHeader.setGravity(Gravity.CENTER);

            dayHeader.setPadding(
                    0,
                    dp(5),
                    0,
                    dp(10)
            );

            dayColumn.addView(dayHeader);


            ArrayList<AgendaTask> tasks = getTasksForDate(date);

            if (tasks.isEmpty()) {

                TextView empty = new TextView(context);

                empty.setText("لا توجد مهام");

                empty.setTextColor(MUTED);

                empty.setTextSize(12);

                empty.setGravity(Gravity.CENTER);

                empty.setPadding(
                        dp(3),
                        dp(15),
                        dp(3),
                        dp(15)
                );

                dayColumn.addView(empty);

            } else {

                for (AgendaTask task : tasks) {

                    dayColumn.addView(
                            createTaskCard(task)
                    );
                }
            }
        }


        horizontal.addView(daysContainer);

        content.addView(horizontal);

        TextView hint = new TextView(context);

        hint.setText(
                "اسحب أفقياً للتنقل بين أيام الأسبوع"
        );

        hint.setTextColor(MUTED);

        hint.setTextSize(11);

        hint.setGravity(Gravity.CENTER);

        hint.setPadding(0, dp(5), 0, dp(5));

        content.addView(hint);
    }


    // ==============================
    // عنوان الأسبوع
    // ==============================

    private String getWeekTitle() {

        Calendar start = (Calendar) selectedWeek.clone();

        Calendar end = (Calendar) start.clone();

        end.add(Calendar.DAY_OF_MONTH, 6);

        return dateString(start) + "  —  " + dateString(end);
    }


    // ==============================
    // بطاقة المهمة
    // ==============================

    private View createTaskCard(AgendaTask task) {

        LinearLayout card = new LinearLayout(context);

        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(10),
                dp(10),
                dp(10),
                dp(10)
        );

        card.setBackground(
                rounded(
                        task.completed
                                ? Color.rgb(235, 247, 243)
                                : WHITE,
                        dp(10)
                )
        );

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(
                0,
                dp(4),
                0,
                dp(6)
        );

        card.setElevation(dp(2));


        TextView title = new TextView(context);

        title.setText(task.title);

        title.setTextColor(NAVY);

        title.setTextSize(14);

        title.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
        );

        card.addView(title);


        if (!task.start.isEmpty()) {

            TextView time = new TextView(context);

            String value = task.start;

            if (!task.end.isEmpty()) {

                value += " - " + task.end;
            }

            time.setText("الوقت: " + value);

            time.setTextColor(DEEP_BLUE);

            time.setTextSize(12);

            time.setPadding(0, dp(5), 0, 0);

            card.addView(time);
        }


        if (!task.school.isEmpty()) {

            TextView school = new TextView(context);

            school.setText("المؤسسة: " + task.school);

            school.setTextColor(MUTED);

            school.setTextSize(11);

            school.setPadding(0, dp(4), 0, 0);

            card.addView(school);
        }


        TextView status = new TextView(context);

        status.setText(
                task.completed
                        ? "مكتملة"
                        : "قيد الإنجاز"
        );

        status.setTextColor(
                task.completed ? GREEN : ROYAL_BLUE
        );

        status.setTextSize(11);

        status.setPadding(0, dp(5), 0, 0);

        card.addView(status);


        card.setOnClickListener(v -> {

            showTaskDetails(task);
        });

        card.setLayoutParams(cardParams);

        return card;
    }


    // ==============================
    // تفاصيل المهمة
    // ==============================

    private void showTaskDetails(AgendaTask task) {

        LinearLayout layout = new LinearLayout(context);

        layout.setOrientation(LinearLayout.VERTICAL);

        layout.setPadding(
                dp(20),
                dp(16),
                dp(20),
                dp(8)
        );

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


        Button completeButton = button(
                task.completed
                        ? "إلغاء الإنجاز"
                        : "إنجاز المهمة",
                task.completed ? DEEP_BLUE : GREEN,
                WHITE
        );

        LinearLayout.LayoutParams completeParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(45)
                );

        completeParams.topMargin = dp(10);

        layout.addView(
                completeButton,
                completeParams
        );


        AlertDialog details = new AlertDialog.Builder(context)
                .setTitle("تفاصيل المهمة")
                .setView(layout)
                .setPositiveButton("إغلاق", null)
                .setNeutralButton("تعديل", null)
                .setNegativeButton("حذف", null)
                .create();


        details.setOnShowListener(dialog -> {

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


            completeButton.setOnClickListener(v -> {

                details.dismiss();

                toggleComplete(
                        task.id,
                        !task.completed
                );
            });
        });

        details.show();
    }


    // ==============================
    // إضافة سطر تفاصيل
    // ==============================

    private void addDetail(
            LinearLayout layout,
            String label,
            String value
    ) {

        TextView text = new TextView(context);

        text.setText(label + ": " + value);

        text.setTextColor(NAVY);

        text.setTextSize(14);

        text.setPadding(
                dp(4),
                dp(7),
                dp(4),
                dp(7)
        );

        layout.addView(text);
    }
        // ==============================
    // نموذج إضافة وتعديل المهمة
    // ==============================

    private long selectedSchoolId = -1;

    private void showTaskForm(Long taskId) {

        AgendaTask oldTask = taskId == null
                ? null
                : getTask(taskId);

        selectedSchoolId = -1;

        if (oldTask != null) {

            selectedSchoolId = getSchoolId(taskId);
        }


        LinearLayout layout = new LinearLayout(context);

        layout.setOrientation(LinearLayout.VERTICAL);

        layout.setPadding(
                dp(20),
                dp(12),
                dp(20),
                dp(8)
        );


        EditText titleInput = editText("عنوان المهمة");

        EditText dateInput = editText("التاريخ");

        EditText startInput = editText("وقت البداية");

        EditText endInput = editText("وقت النهاية");

        EditText schoolInput = editText("المؤسسة (اختياري)");

        EditText notesInput = editText("الملاحظات");


        dateInput.setFocusable(false);

        startInput.setFocusable(false);

        endInput.setFocusable(false);

        schoolInput.setFocusable(false);


        if (oldTask != null) {

            titleInput.setText(oldTask.title);

            dateInput.setText(oldTask.date);

            startInput.setText(oldTask.start);

            endInput.setText(oldTask.end);

            schoolInput.setText(oldTask.school);

            notesInput.setText(oldTask.notes);

        } else {

            dateInput.setText(
                    dateString(Calendar.getInstance())
            );
        }


        dateInput.setOnClickListener(v -> {

            Calendar calendar = parseDate(
                    dateInput.getText().toString()
            );

            if (calendar == null) {

                calendar = Calendar.getInstance();
            }

            Calendar selected = calendar;

            new DatePickerDialog(
                    context,
                    (view, year, month, day) -> {

                        Calendar result = Calendar.getInstance();

                        result.set(year, month, day);

                        dateInput.setText(
                                dateString(result)
                        );
                    },
                    selected.get(Calendar.YEAR),
                    selected.get(Calendar.MONTH),
                    selected.get(Calendar.DAY_OF_MONTH)
            ).show();
        });


        startInput.setOnClickListener(v -> {

            chooseTime(startInput);
        });


        endInput.setOnClickListener(v -> {

            chooseTime(endInput);
        });


        schoolInput.setOnClickListener(v -> {

            showSchoolPicker(schoolInput);
        });


        layout.addView(titleInput);

        layout.addView(dateInput);

        layout.addView(startInput);

        layout.addView(endInput);

        layout.addView(schoolInput);

        layout.addView(notesInput);


        ScrollView scroll = new ScrollView(context);

        scroll.addView(layout);


        AlertDialog form = new AlertDialog.Builder(context)
                .setTitle(
                        taskId == null
                                ? "إضافة مهمة جديدة"
                                : "تعديل المهمة"
                )
                .setView(scroll)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .create();


        form.setOnShowListener(dialog -> {

            form.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String title =
                                titleInput.getText().toString().trim();

                        String date =
                                dateInput.getText().toString().trim();

                        String start =
                                startInput.getText().toString().trim();

                        String end =
                                endInput.getText().toString().trim();

                        String notes =
                                notesInput.getText().toString().trim();


                        if (title.isEmpty()) {

                            titleInput.setError(
                                    "أدخل عنوان المهمة"
                            );

                            return;
                        }

                        if (date.isEmpty()
                                || parseDate(date) == null) {

                            Toast.makeText(
                                    context,
                                    "اختر تاريخاً صحيحاً",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        if (!start.isEmpty()
                                && !end.isEmpty()
                                && end.compareTo(start) < 0) {

                            Toast.makeText(
                                    context,
                                    "وقت النهاية يجب أن يكون بعد وقت البداية",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }


                        boolean saved = saveTask(
                                taskId,
                                title,
                                date,
                                start,
                                end,
                                notes,
                                selectedSchoolId
                        );

                        if (saved) {

                            form.dismiss();

                            renderContent();
                        }
                    });
        });

        form.show();
    }


    // ==============================
    // اختيار المؤسسة
    // ==============================

    private void showSchoolPicker(EditText schoolInput) {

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

                        schoolInput.setText("");

                    } else {

                        SchoolItem item = schools.get(which - 1);

                        selectedSchoolId = item.id;

                        schoolInput.setText(item.name);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }


    // ==============================
    // اختيار الوقت
    // ==============================

    private void chooseTime(EditText input) {

        Calendar calendar = Calendar.getInstance();

        String current = input.getText().toString().trim();

        if (current.matches("\\d{2}:\\d{2}")) {

            try {

                int hour = Integer.parseInt(
                        current.substring(0, 2)
                );

                int minute = Integer.parseInt(
                        current.substring(3, 5)
                );

                calendar.set(Calendar.HOUR_OF_DAY, hour);

                calendar.set(Calendar.MINUTE, minute);

            } catch (Exception ignored) {
            }
        }


        new TimePickerDialog(
                context,
                (view, hour, minute) -> {

                    input.setText(
                            String.format(
                                    Locale.getDefault(),
                                    "%02d:%02d",
                                    hour,
                                    minute
                            )
                    );
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
        ).show();
    }


    // ==============================
    // قراءة جميع المهام
    // ==============================

    private ArrayList<AgendaTask> getTasks() {

        ArrayList<AgendaTask> tasks = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT a.id, a.title, a.task_date, " +
                            "a.start_time, a.end_time, " +
                            "a.notes, a.is_completed, " +
                            "COALESCE(s.name, '') " +
                            "FROM agenda_tasks a " +
                            "LEFT JOIN schools s " +
                            "ON a.school_id = s.id " +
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

            Toast.makeText(
                    context,
                    "تعذر قراءة المهام: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

        } finally {

            if (cursor != null) cursor.close();
        }

        return tasks;
    }


    // ==============================
    // قراءة مهمة واحدة
    // ==============================

    private AgendaTask getTask(long id) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT a.id, a.title, a.task_date, " +
                            "a.start_time, a.end_time, " +
                            "a.notes, a.is_completed, " +
                            "COALESCE(s.name, '') " +
                            "FROM agenda_tasks a " +
                            "LEFT JOIN schools s " +
                            "ON a.school_id = s.id " +
                            "WHERE a.id = ?",
                    new String[]{String.valueOf(id)}
            );

            if (cursor.moveToFirst()) {

                return readTask(cursor);
            }

        } catch (Exception e) {

            e.printStackTrace();

        } finally {

            if (cursor != null) cursor.close();
        }

        return null;
    }


    // ==============================
    // استخراج بيانات المهمة
    // ==============================

    private AgendaTask readTask(Cursor cursor) {

        AgendaTask task = new AgendaTask();

        task.id = cursor.getLong(0);

        task.title = cursor.getString(1);

        task.date = safe(cursor.getString(2));

        task.start = safe(cursor.getString(3));

        task.end = safe(cursor.getString(4));

        task.notes = safe(cursor.getString(5));

        task.completed = cursor.getInt(6) == 1;

        task.school = safe(cursor.getString(7));

        return task;
    }


    // ==============================
    // قراءة مهام يوم معين
    // ==============================

    private ArrayList<AgendaTask> getTasksForDate(String date) {

        ArrayList<AgendaTask> result = new ArrayList<>();

        for (AgendaTask task : getTasks()) {

            if (task.date.equals(date)) {

                result.add(task);
            }
        }

        return result;
    }


    // ==============================
    // قراءة المؤسسات
    // ==============================

    private ArrayList<SchoolItem> getSchools() {

        ArrayList<SchoolItem> schools = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT id, name FROM schools ORDER BY name ASC",
                    null
            );

            while (cursor.moveToNext()) {

                schools.add(
                        new SchoolItem(
                                cursor.getLong(0),
                                cursor.getString(1)
                        )
                );
            }

        } catch (Exception e) {

            e.printStackTrace();

        } finally {

            if (cursor != null) cursor.close();
        }

        return schools;
    }


    // ==============================
    // الحصول على معرف المؤسسة للمهمة
    // ==============================

    private long getSchoolId(long taskId) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT school_id FROM agenda_tasks WHERE id = ?",
                    new String[]{String.valueOf(taskId)}
            );

            if (cursor.moveToFirst() && !cursor.isNull(0)) {

                return cursor.getLong(0);
            }

        } catch (Exception e) {

            e.printStackTrace();

        } finally {

            if (cursor != null) cursor.close();
        }

        return -1;
    }


    // ==============================
    // حفظ المهمة
    // ==============================

    private boolean saveTask(
            Long taskId,
            String title,
            String date,
            String start,
            String end,
            String notes,
            long schoolId
    ) {

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        AgendaTask oldTask = taskId == null
                ? null
                : getTask(taskId);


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


        long id;

        try {

            if (taskId == null) {

                values.put("is_completed", 0);

                id = db.insertOrThrow(
                        "agenda_tasks",
                        null,
                        values
                );

            } else {

                int updated = db.update(
                        "agenda_tasks",
                        values,
                        "id = ?",
                        new String[]{String.valueOf(taskId)}
                );

                if (updated <= 0) {

                    Toast.makeText(
                            context,
                            "تعذر تحديث المهمة",
                            Toast.LENGTH_SHORT
                    ).show();

                    return false;
                }

                id = taskId;
            }


            if (id <= 0) {

                return false;
            }


            if (oldTask != null && oldTask.completed) {

                notificationScheduler.cancelTask(id);

            } else {

                scheduleTask(id, title, date, start);
            }


            Toast.makeText(
                    context,
                    taskId == null
                            ? "تمت إضافة المهمة"
                            : "تم تعديل المهمة",
                    Toast.LENGTH_SHORT
            ).show();

            return true;

        } catch (Exception e) {

            Toast.makeText(
                    context,
                    "حدث خطأ أثناء الحفظ: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            return false;
        }
    }


    // ==============================
    // تغيير حالة الإنجاز
    // ==============================

    private void toggleComplete(long id, boolean completed) {

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        try {

            ContentValues values = new ContentValues();

            values.put(
                    "is_completed",
                    completed ? 1 : 0
            );

            int updated = db.update(
                    "agenda_tasks",
                    values,
                    "id = ?",
                    new String[]{String.valueOf(id)}
            );

            if (updated > 0) {

                if (completed) {

                    notificationScheduler.cancelTask(id);

                } else {

                    AgendaTask task = getTask(id);

                    if (task != null) {

                        scheduleTask(
                                id,
                                task.title,
                                task.date,
                                task.start
                        );
                    }
                }

                renderContent();

                Toast.makeText(
                        context,
                        completed
                                ? "تم إنجاز المهمة"
                                : "تمت إعادة المهمة إلى قيد الإنجاز",
                        Toast.LENGTH_SHORT
                ).show();
            }

        } catch (Exception e) {

            Toast.makeText(
                    context,
                    "تعذر تحديث حالة المهمة",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }


    // ==============================
    // تأكيد حذف المهمة
    // ==============================

    private void confirmDelete(AgendaTask task) {

        new AlertDialog.Builder(context)
                .setTitle("حذف المهمة")
                .setMessage(
                        "هل تريد حذف المهمة \"" +
                                task.title +
                                "\" نهائياً؟"
                )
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

                            notificationScheduler.cancelTask(
                                    task.id
                            );

                            renderContent();

                            Toast.makeText(
                                    context,
                                    "تم حذف المهمة",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }

                    } catch (Exception e) {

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


    // ==============================
    // جدولة تذكير المهمة
    // ==============================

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
start
        );
    }


    // ==============================
    // تحديد بداية الأسبوع: الأحد
    // ==============================

    private void setSundayStart(Calendar calendar) {

        int day = calendar.get(Calendar.DAY_OF_WEEK);

        int difference =
                day - Calendar.SUNDAY;

        calendar.add(
                Calendar.DAY_OF_MONTH,
                -difference
        );

        calendar.set(
                Calendar.HOUR_OF_DAY,
                0
        );

        calendar.set(
                Calendar.MINUTE,
                0
        );

        calendar.set(
                Calendar.SECOND,
                0
        );

        calendar.set(
                Calendar.MILLISECOND,
                0
        );
    }


    // ==============================
    // تحويل التاريخ إلى نص
    // ==============================

    private String dateString(Calendar calendar) {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }


    // ==============================
    // قراءة التاريخ
    // ==============================

    private Calendar parseDate(String value) {

        try {

            SimpleDateFormat format =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.US
                    );

            format.setLenient(false);

            Date date = format.parse(value);

            if (date == null) return null;

            Calendar calendar = Calendar.getInstance();

            calendar.setTime(date);

            return calendar;

        } catch (Exception e) {

            return null;
        }
    }


    // ==============================
    // إنشاء حقل إدخال
    // ==============================

    private EditText editText(String hint) {

        EditText input = new EditText(context);

        input.setHint(hint);

        input.setTextColor(NAVY);

        input.setHintTextColor(MUTED);

        input.setTextSize(14);

        input.setSingleLine(
                hint.equals("عنوان المهمة")
                        || hint.equals("التاريخ")
                        || hint.equals("وقت البداية")
                        || hint.equals("وقت النهاية")
                        || hint.equals("المؤسسة (اختياري)")
        );

        input.setGravity(Gravity.RIGHT);

        input.setPadding(
                dp(12),
                dp(5),
                dp(12),
                dp(5)
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(
                0,
                dp(4),
                0,
                dp(4)
        );

        input.setLayoutParams(params);

        return input;
    }


    // ==============================
    // إنشاء زر
    // ==============================

    private Button button(
            String text,
            int backgroundColor,
            int textColor
    ) {

        Button button = new Button(context);

        button.setText(text);

        button.setTextColor(textColor);

        button.setTextSize(13);

        button.setAllCaps(false);

        button.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
        );

        button.setBackground(
                rounded(backgroundColor, dp(10))
        );

        return button;
    }


    // ==============================
    // خلفية مستديرة
    // ==============================

    private GradientDrawable rounded(
            int color,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);

        drawable.setCornerRadius(radius);

        return drawable;
    }


    // ==============================
    // تحويل dp
    // ==============================

    private int dp(float value) {

        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density
        );
    }


    // ==============================
    // معالجة النصوص الفارغة
    // ==============================

    private String safe(String value) {

        return value == null ? "" : value;
    }

}
