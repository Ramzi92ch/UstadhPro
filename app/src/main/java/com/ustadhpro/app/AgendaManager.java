
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AgendaManager {

    private final android.content.Context context;
    private final DatabaseHelper helper;
    private final AgendaNotificationScheduler scheduler;

    private final int navy = Color.rgb(16, 27, 53);
    private final int blue = Color.rgb(50, 108, 229);
    private final int background = Color.rgb(244, 246, 250);
    private final int white = Color.WHITE;
    private final int ink = Color.rgb(32, 45, 69);
    private final int muted = Color.rgb(137, 147, 165);
    private final int green = Color.rgb(39, 155, 131);
    private final int red = Color.rgb(211, 106, 106);
    private final int gold = Color.rgb(217, 185, 120);

    private AlertDialog mainDialog;
    private LinearLayout taskContainer;
    private TextView countView;

    private String currentFilter = "all";

    public AgendaManager(android.content.Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
        scheduler = new AgendaNotificationScheduler(context);
    }

    // الشاشة الرئيسية

    public void showTasks() {

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(14), dp(16), dp(12));
        root.setBackgroundColor(background);

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView title = text("الأجندة اليومية", 21, navy, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));

        TextView settings = button("إعدادات التذكير", gold, navy);
        settings.setTextSize(11);
        settings.setOnClickListener(v -> showReminderSettings());
        header.addView(settings);

        TextView close = button("إغلاق", navy, white);
        close.setOnClickListener(v -> {
            if (mainDialog != null) mainDialog.dismiss();
        });

        LinearLayout.LayoutParams closeParams =
                new LinearLayout.LayoutParams(-2, -2);
        closeParams.setMargins(dp(6), 0, 0, 0);
        header.addView(close, closeParams);

        root.addView(header);

        addSpace(root, 12);

        TextView subtitle = text(
                "نظّم مهامك ومواعيدك اليومية بسهولة",
                13, muted, false
        );
        root.addView(subtitle);

        addSpace(root, 14);

        LinearLayout filters = new LinearLayout(context);
        filters.setOrientation(LinearLayout.HORIZONTAL);

        addFilter(filters, "الكل", "all");
        addFilter(filters, "اليوم", "today");
        addFilter(filters, "هذا الأسبوع", "week");
        addFilter(filters, "هذا الشهر", "month");

        root.addView(filters);

        addSpace(root, 12);

        LinearLayout summary = new LinearLayout(context);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setPadding(dp(12), dp(10), dp(12), dp(10));
        summary.setBackground(shape(white, 12));

        countView = text("", 13, navy, true);
        summary.addView(countView);

        root.addView(summary);

        addSpace(root, 10);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);

        taskContainer = new LinearLayout(context);
        taskContainer.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(taskContainer);

        root.addView(scroll,
                new LinearLayout.LayoutParams(-1, 0, 1));

        addSpace(root, 10);

        TextView add = button("+ إضافة مهمة جديدة", blue, white);
        add.setTextSize(15);
        add.setOnClickListener(v -> showTaskForm(null));

        root.addView(add);

        mainDialog = new AlertDialog.Builder(context)
                .setView(root)
                .create();

        mainDialog.show();

        if (mainDialog.getWindow() != null) {
            mainDialog.getWindow().setBackgroundDrawableResource(
                    android.R.color.transparent
            );
            mainDialog.getWindow().setLayout(
                    (int) (context.getResources()
                            .getDisplayMetrics().widthPixels * 0.96),
                    (int) (context.getResources()
                            .getDisplayMetrics().heightPixels * 0.88)
            );
        }

        refreshTasks();
    }

    private void addFilter(
            LinearLayout parent,
            String title,
            String filter) {

        TextView view = button(
                title,
                currentFilter.equals(filter) ? blue : white,
                currentFilter.equals(filter) ? white : navy
        );

        view.setTextSize(11);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(0, -2, 1);

        params.setMargins(dp(2), 0, dp(2), 0);
        parent.addView(view, params);

        view.setOnClickListener(v -> {
            currentFilter = filter;
            if (mainDialog != null) mainDialog.dismiss();
            showTasks();
        });
    }

    // إعدادات التذكير

    private void showReminderSettings() {

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(15), dp(20), dp(10));
        content.setBackgroundColor(white);

        TextView heading = text(
                "إعدادات التذكير",
                19, navy, true
        );
        heading.setGravity(Gravity.CENTER);
        content.addView(heading);

        addSpace(content, 8);

        TextView description = text(
                "تحكم في مواعيد التنبيهات الخاصة بمهامك",
                12, muted, false
        );
        content.addView(description);

        addSpace(content, 15);

        CheckBox morningCheck = new CheckBox(context);
        morningCheck.setText("تذكير الصباح بمهام اليوم");
        morningCheck.setTextColor(navy);
        morningCheck.setTextSize(14);
        morningCheck.setButtonTintList(
                android.content.res.ColorStateList.valueOf(blue)
        );
        morningCheck.setChecked(scheduler.isMorningEnabled());
        content.addView(morningCheck);

        TextView morningTime = button(
                formatTime(
                        scheduler.getMorningHour(),
                        scheduler.getMorningMinute()
                ),
                background, navy
        );
        content.addView(morningTime);

        addSpace(content, 12);

        CheckBox eveningCheck = new CheckBox(context);
        eveningCheck.setText("تذكير المساء بمهام اليوم التالي");
        eveningCheck.setTextColor(navy);
        eveningCheck.setTextSize(14);
        eveningCheck.setButtonTintList(
                android.content.res.ColorStateList.valueOf(blue)
        );
        eveningCheck.setChecked(scheduler.isEveningEnabled());
        content.addView(eveningCheck);

        TextView eveningTime = button(
                formatTime(
                        scheduler.getEveningHour(),
                        scheduler.getEveningMinute()
                ),
                background, navy
        );
        content.addView(eveningTime);

        addSpace(content, 15);

        content.addView(label("التنبيه قبل بداية المهمة"));

        NumberPicker leadPicker = new NumberPicker(context);
        leadPicker.setMinValue(0);
        leadPicker.setMaxValue(1440);
        leadPicker.setValue(scheduler.getLeadMinutes());
        leadPicker.setWrapSelectorWheel(false);
        leadPicker.setDescendantFocusability(
                NumberPicker.FOCUS_BLOCK_DESCENDANTS
        );

        LinearLayout pickerContainer = new LinearLayout(context);
        pickerContainer.setGravity(Gravity.CENTER);
        pickerContainer.addView(leadPicker);
        content.addView(pickerContainer);

        TextView leadDescription = text(
                "بالدقائق — اختر 0 لتعطيل التنبيه قبل المهمة",
                11, muted, false
        );
        leadDescription.setGravity(Gravity.CENTER);
        content.addView(leadDescription);

        morningTime.setOnClickListener(v -> showSettingsTimePicker(
                morningTime,
                scheduler.getMorningHour(),
                scheduler.getMorningMinute()
        ));

        eveningTime.setOnClickListener(v -> showSettingsTimePicker(
                eveningTime,
                scheduler.getEveningHour(),
                scheduler.getEveningMinute()
        ));

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(content)
                .setPositiveButton("حفظ الإعدادات", null)
                .setNegativeButton("إلغاء", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        int[] morning = parseClock(
                                morningTime.getText().toString()
                        );

                        int[] evening = parseClock(
                                eveningTime.getText().toString()
                        );

                        if (morning == null || evening == null) {
                            Toast.makeText(
                                    context,
                                    "تحقق من أوقات التذكير",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        scheduler.saveReminderSettings(
                                morningCheck.isChecked(),
                                morning[0],
                                morning[1],
                                eveningCheck.isChecked(),
                                evening[0],
                                evening[1],
                                leadPicker.getValue()
                        );

                        dialog.dismiss();

                        Toast.makeText(
                                context,
                                "تم حفظ إعدادات التذكير",
                                Toast.LENGTH_SHORT
                        ).show();
                    });
        });

        dialog.show();
    }

    private void showSettingsTimePicker(
            TextView target,
            int hour,
            int minute) {

        new TimePickerDialog(
                context,
                (view, selectedHour, selectedMinute) ->
                        target.setText(formatTime(
                                selectedHour,
                                selectedMinute
                        )),
                hour,
                minute,
                true
        ).show();
    }

    private String formatTime(int hour, int minute) {
        return String.format(
                Locale.US, "%02d:%02d", hour, minute
        );
    }

    private int[] parseClock(String value) {
        if (value == null || !value.matches("\\d{2}:\\d{2}")) {
            return null;
        }

        try {
            String[] parts = value.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            if (hour < 0 || hour > 23 ||
                    minute < 0 || minute > 59) {
                return null;
            }

            return new int[]{hour, minute};

        } catch (Exception e) {
            return null;
        }
    }

    // عرض المهام

    private void refreshTasks() {

        if (taskContainer == null) return;

        taskContainer.removeAllViews();

        SQLiteDatabase db = helper.getReadableDatabase();

        String selection = null;
        String[] args = null;

        if ("today".equals(currentFilter)) {
            selection = "t.task_date=?";
            args = new String[]{today()};

        } else if ("week".equals(currentFilter)) {
            String[] range = weekRange();
            selection = "t.task_date BETWEEN ? AND ?";
            args = range;

        } else if ("month".equals(currentFilter)) {
            selection = "substr(t.task_date,1,7)=?";
            args = new String[]{today().substring(0, 7)};
        }

        String sql =
                "SELECT t.id,t.title,t.task_date,t.start_time," +
                "t.end_time,t.school_id,t.notes,t.is_completed," +
                "s.name AS school_name " +
                "FROM agenda_tasks t " +
                "LEFT JOIN schools s ON s.id=t.school_id ";

        if (selection != null) {
            sql += "WHERE " + selection + " ";
        }

        sql += "ORDER BY t.task_date ASC, " +
                "CASE WHEN t.start_time IS NULL OR t.start_time='' " +
                "THEN '99:99' ELSE t.start_time END ASC, t.id DESC";

        Cursor cursor = db.rawQuery(sql, args);

        int total = 0;
        int completed = 0;

        try {
            while (cursor.moveToNext()) {

                long id = cursor.getLong(0);
                String title = cursor.getString(1);
                String date = cursor.getString(2);
                String start = cursor.getString(3);
                String end = cursor.getString(4);
                long schoolId = cursor.isNull(5)
                        ? -1 : cursor.getLong(5);
                String notes = cursor.getString(6);
                boolean isCompleted = cursor.getInt(7) == 1;
                String schoolName = cursor.getString(8);

                total++;
                if (isCompleted) completed++;

                addTaskCard(
                        id, title, date, start, end,
                        schoolId, notes, isCompleted, schoolName
                );
            }
        } finally {
            cursor.close();
        }

        countView.setText(
                "عدد المهام: " + total +
                "     |     المكتملة: " + completed
        );

        if (total == 0) {
            TextView empty = text(
                    "لا توجد مهام في هذه الفترة",
                    14, muted, false
            );
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(35), 0, dp(35));
            taskContainer.addView(empty);
        }
    }

    private void addTaskCard(
            long id,
            String title,
            String date,
            String start,
            String end,
            long schoolId,
            String notes,
            boolean completed,
            String schoolName) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(13), dp(12), dp(13), dp(12));
        card.setBackground(shape(white, 14));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.setMargins(0, 0, 0, dp(9));
        taskContainer.addView(card, cardParams);

        LinearLayout top = new LinearLayout(context);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView taskTitle = text(
                title, 15, completed ? muted : navy, true
        );

        if (completed) {
            taskTitle.setText("✓ " + title);
        }

        top.addView(taskTitle,
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView status = text(
                completed ? "مكتملة" : "قيد التنفيذ",
                11, completed ? green : blue, true
        );

        top.addView(status);
        card.addView(top);

        addSpace(card, 8);

        card.addView(text(
                "التاريخ: " + displayDate(date),
                12, ink, false
        ));

        if (notEmpty(start) || notEmpty(end)) {

            String time = "التوقيت: ";

            if (notEmpty(start)) time += start;
            if (notEmpty(end)) {
                time += (notEmpty(start) ? " - " : "") + end;
            }

            TextView timeView = text(time, 12, ink, false);
            timeView.setPadding(0, dp(5), 0, 0);
            card.addView(timeView);
        }

        if (schoolId != -1 && notEmpty(schoolName)) {
            TextView school = text(
                    "المؤسسة: " + schoolName,
                    12, blue, true
            );
            school.setPadding(0, dp(5), 0, 0);
            card.addView(school);
        }

        if (notEmpty(notes)) {
            TextView note = text(
                    "ملاحظات: " + notes,
                    12, muted, false
            );
            note.setPadding(0, dp(5), 0, 0);
            card.addView(note);
        }

        addSpace(card, 10);

        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        TextView done = button(
                completed ? "إلغاء الإنجاز" : "إنجاز",
                completed ? navy : green,
                white
        );

        done.setOnClickListener(v -> toggleComplete(id, completed));

        TextView edit = button("تعديل", blue, white);
        edit.setOnClickListener(v -> showTaskForm(id));

        TextView delete = button("حذف", red, white);
        delete.setOnClickListener(v -> confirmDelete(id));

        addAction(actions, done);
        addAction(actions, edit);
        addAction(actions, delete);

        card.addView(actions);
    }
    
    // إضافة وتعديل المهمة

    private void showTaskForm(Long taskId) {

        String oldTitle = "";
        String oldDate = today();
        String oldStart = "";
        String oldEnd = "";
        String oldNotes = "";
        long oldSchoolId = -1;

        if (taskId != null) {

            Cursor cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT title,task_date,start_time,end_time," +
                    "school_id,notes FROM agenda_tasks WHERE id=?",
                    new String[]{String.valueOf(taskId)}
            );

            try {
                if (cursor.moveToFirst()) {
                    oldTitle = cursor.getString(0);
                    oldDate = cursor.getString(1);
                    oldStart = cursor.getString(2);
                    oldEnd = cursor.getString(3);
                    oldSchoolId = cursor.isNull(4)
                            ? -1 : cursor.getLong(4);
                    oldNotes = cursor.getString(5);
                }
            } finally {
                cursor.close();
            }
        }

        final String initialDate = oldDate;
        final String initialStart = oldStart == null ? "" : oldStart;
        final String initialEnd = oldEnd == null ? "" : oldEnd;

        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(8));
        form.setBackgroundColor(white);

        ScrollView formScroll = new ScrollView(context);
        formScroll.setFillViewport(false);
        formScroll.addView(form);

        TextView heading = text(
                taskId == null ? "إضافة مهمة جديدة" : "تعديل المهمة",
                19, navy, true
        );
        heading.setGravity(Gravity.CENTER);
        form.addView(heading);

        addSpace(form, 12);

        form.addView(label("عنوان المهمة"));
        EditText titleInput = input("اكتب عنوان المهمة");
        titleInput.setText(oldTitle);
        form.addView(titleInput);

        addSpace(form, 9);

        form.addView(label("التاريخ"));

        TextView dateInput = button(
                displayDate(initialDate), background, navy
        );
        form.addView(dateInput);

        addSpace(form, 9);

        form.addView(label("وقت البداية"));

        TextView startInput = button(
                notEmpty(initialStart) ? initialStart : "اختياري",
                background, navy
        );
        form.addView(startInput);

        addSpace(form, 9);

        form.addView(label("وقت النهاية"));

        TextView endInput = button(
                notEmpty(initialEnd) ? initialEnd : "اختياري",
                background, navy
        );
        form.addView(endInput);

        addSpace(form, 9);

        form.addView(label("المؤسسة (اختياري)"));

        Spinner schoolSpinner = new Spinner(context);
        ArrayList<SchoolItem> schools = loadSchools();

        schools.add(0, new SchoolItem(-1, "بدون مؤسسة"));

        ArrayAdapter<SchoolItem> adapter =
                new ArrayAdapter<>(
                        context,
                        android.R.layout.simple_spinner_item,
                        schools
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        schoolSpinner.setAdapter(adapter);

        for (int i = 0; i < schools.size(); i++) {
            if (schools.get(i).id == oldSchoolId) {
                schoolSpinner.setSelection(i);
                break;
            }
        }

        form.addView(schoolSpinner);

        addSpace(form, 9);

        form.addView(label("الملاحظات"));

        EditText notesInput = input("اكتب ملاحظاتك هنا");
        notesInput.setText(oldNotes == null ? "" : oldNotes);
        notesInput.setSingleLine(false);
        notesInput.setMinLines(3);
        notesInput.setMaxLines(5);
        notesInput.setGravity(Gravity.RIGHT | Gravity.TOP);
        form.addView(notesInput);

        dateInput.setOnClickListener(v -> {

            Calendar calendar = parseDate(
                    String.valueOf(dateInput.getTag() == null
                            ? initialDate : dateInput.getTag())
            );

            DatePickerDialog picker = new DatePickerDialog(
                    context,
                    (view, year, month, day) -> {
                        Calendar selected = Calendar.getInstance();
                        selected.set(year, month, day);
                        dateInput.setText(formatDateDisplay(selected));
                        dateInput.setTag(formatDate(selected));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );

            picker.show();
        });

        dateInput.setTag(initialDate);

        startInput.setOnClickListener(v ->
                showTimePicker(startInput)
        );

        endInput.setOnClickListener(v ->
                showTimePicker(endInput)
        );

        AlertDialog formDialog = new AlertDialog.Builder(context)
                .setView(formScroll)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .create();

        formDialog.setOnShowListener(dialog -> {

            formDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String title = titleInput.getText()
                                .toString().trim();

                        String date = String.valueOf(dateInput.getTag());

                        String start = optionalTimeValue(
                                startInput.getText().toString()
                        );

                        String end = optionalTimeValue(
                                endInput.getText().toString()
                        );

                        String notes = notesInput.getText()
                                .toString().trim();

                        if (title.isEmpty()) {
                            titleInput.setError("أدخل عنوان المهمة");
                            return;
                        }

                        if (!validDate(date)) {
                            Toast.makeText(
                                    context,
                                    "التاريخ غير صحيح",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        if (!validTime(start) || !validTime(end)) {
                            Toast.makeText(
                                    context,
                                    "صيغة الوقت غير صحيحة",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        if (!start.isEmpty() && !end.isEmpty()
                                && end.compareTo(start) <= 0) {

                            Toast.makeText(
                                    context,
                                    "وقت النهاية يجب أن يكون بعد وقت البداية",
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }

                        SchoolItem selected =
                                (SchoolItem) schoolSpinner.getSelectedItem();

                        ContentValues values = new ContentValues();
                        values.put("title", title);
                        values.put("task_date", date);
                        values.put("start_time", emptyToNull(start));
                        values.put("end_time", emptyToNull(end));
                        values.put("school_id",
                                selected == null || selected.id == -1
                                        ? null : selected.id);
                        values.put("notes", notes);

                        SQLiteDatabase db =
                                helper.getWritableDatabase();

                        long savedId;

                        if (taskId == null) {
                            values.put("is_completed", 0);
                            savedId = db.insert(
                                    "agenda_tasks", null, values
                            );
                        } else {
                            db.update(
                                    "agenda_tasks",
                                    values,
                                    "id=?",
                                    new String[]{String.valueOf(taskId)}
                            );
                            savedId = taskId;
                        }

                        if (savedId != -1) {
                            scheduleTaskReminder(
                                    savedId, title, date, start
                            );
                        }

                        formDialog.dismiss();

                        if (mainDialog != null) {
                            mainDialog.dismiss();
                        }

                        showTasks();
                    });
        });

        formDialog.show();
    }

    private String optionalTimeValue(String value) {
        if (value == null) return "";
        String result = value.trim();

        if (result.isEmpty() || "اختياري".equals(result)) {
            return "";
        }

        return result;
    }

    private void scheduleTaskReminder(
            long id,
            String title,
            String date,
            String start) {

        scheduler.cancelTask(id);

        if (notEmpty(start)) {
            scheduler.scheduleTask(id, title, date, start);
        }
    }

    // اختيار الوقت

    private void showTimePicker(TextView target) {

        Calendar now = Calendar.getInstance();

        String current = target.getText().toString();

        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);

        if (validTime(current)) {
            try {
                String[] parts = current.split(":");
                hour = Integer.parseInt(parts[0]);
                minute = Integer.parseInt(parts[1]);
            } catch (Exception ignored) {}
        }

        new TimePickerDialog(
                context,
                (view, selectedHour, selectedMinute) -> {
                    target.setText(String.format(
                            Locale.US, "%02d:%02d",
                            selectedHour, selectedMinute
                    ));
                },
                hour,
                minute,
                true
        ).show();
    }

    // المؤسسات

    private ArrayList<SchoolItem> loadSchools() {

        ArrayList<SchoolItem> list = new ArrayList<>();

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT id,name FROM schools ORDER BY name COLLATE NOCASE",
                null
        );

        try {
            while (cursor.moveToNext()) {
                list.add(new SchoolItem(
                        cursor.getLong(0),
                        cursor.getString(1)
                ));
            }
        } finally {
            cursor.close();
        }

        return list;
    }

    private static class SchoolItem {

        final long id;
        final String name;

        SchoolItem(long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    // الإنجاز والحذف

    private void toggleComplete(long id, boolean completed) {

        ContentValues values = new ContentValues();
        values.put("is_completed", completed ? 0 : 1);

        helper.getWritableDatabase().update(
                "agenda_tasks",
                values,
                "id=?",
                new String[]{String.valueOf(id)}
        );

        if (!completed) {
            scheduler.cancelTask(id);
        } else {
            scheduleExistingTask(id);
        }

        if (mainDialog != null) {
            mainDialog.dismiss();
        }

        showTasks();
    }

    private void scheduleExistingTask(long id) {

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT title,task_date,start_time,is_completed " +
                "FROM agenda_tasks WHERE id=?",
                new String[]{String.valueOf(id)}
        );

        try {
            if (cursor.moveToFirst()) {

                String title = cursor.getString(0);
                String date = cursor.getString(1);
                String start = cursor.getString(2);
                boolean completed = cursor.getInt(3) == 1;

                if (!completed && notEmpty(start)) {
                    scheduleTaskReminder(id, title, date, start);
                } else {
                    scheduler.cancelTask(id);
                }
            }
        } finally {
            cursor.close();
        }
    }

    private void confirmDelete(long id) {

        new AlertDialog.Builder(context)
                .setTitle("حذف المهمة")
                .setMessage("هل تريد حذف هذه المهمة نهائياً؟")
                .setPositiveButton("حذف", (dialog, which) -> {

                    scheduler.cancelTask(id);

                    helper.getWritableDatabase().delete(
                            "agenda_tasks",
                            "id=?",
                            new String[]{String.valueOf(id)}
                    );

                    if (mainDialog != null) {
                        mainDialog.dismiss();
                    }

                    showTasks();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // أدوات الواجهة

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold) {

        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.RIGHT);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private TextView label(String value) {
        TextView view = text(value, 13, navy, true);
        view.setPadding(0, 0, 0, dp(5));
        return view;
    }

    private EditText input(String hint) {

        EditText edit = new EditText(context);
        edit.setHint(hint);
        edit.setTextSize(14);
        edit.setTextColor(ink);
        edit.setSingleLine(true);
        edit.setPadding(dp(12), dp(8), dp(12), dp(8));
        edit.setBackground(shape(background, 10));

        return edit;
    }

    private TextView button(
            String value,
            int color,
            int textColor) {

        TextView view = text(value, 13, textColor, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(9), dp(10), dp(9), dp(10));
        view.setBackground(shape(color, 12));

        return view;
    }

    private void addAction(
            LinearLayout parent,
            View view) {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(0, -2, 1);

        params.setMargins(dp(3), 0, dp(3), 0);
        parent.addView(view, params);
    }

    private void addSpace(LinearLayout parent, int height) {
        parent.addView(
                new View(context),
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    private GradientDrawable shape(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(int value) {
        return (int) (value *
                context.getResources().getDisplayMetrics().density);
    }

    // التاريخ والوقت

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.US
        ).format(new Date());
    }

    private String formatDate(Calendar calendar) {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.US
        ).format(calendar.getTime());
    }

    private String formatDateDisplay(Calendar calendar) {
        return new SimpleDateFormat(
                "dd/MM/yyyy", Locale.getDefault()
        ).format(calendar.getTime());
    }

    private String displayDate(String date) {

        try {
            Date parsed = new SimpleDateFormat(
                    "yyyy-MM-dd", Locale.US
            ).parse(date);

            if (parsed == null) return date;

            return new SimpleDateFormat(
                    "dd/MM/yyyy", Locale.getDefault()
            ).format(parsed);

        } catch (Exception e) {
            return date;
        }
    }

    private Calendar parseDate(String value) {

        Calendar calendar = Calendar.getInstance();

        try {
            Date date = new SimpleDateFormat(
                    "yyyy-MM-dd", Locale.US
            ).parse(value);

            if (date != null) {
                calendar.setTime(date);
            }

        } catch (Exception ignored) {}

        return calendar;
    }

    private boolean validDate(String value) {

        if (value == null) return false;

        SimpleDateFormat format =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        format.setLenient(false);

        try {
            Date date = format.parse(value);
            return date != null &&
                    format.format(date).equals(value);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean validTime(String value) {

        if (value == null || value.trim().isEmpty()) {
            return true;
        }

        if (!value.matches("\\d{2}:\\d{2}")) {
            return false;
        }

        try {
            String[] parts = value.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            return hour >= 0 && hour <= 23
                    && minute >= 0 && minute <= 59;

        } catch (Exception e) {
            return false;
        }
    }

    private String[] weekRange() {

        Calendar start = Calendar.getInstance();

        int day = start.get(Calendar.DAY_OF_WEEK);
        int difference = (day == Calendar.SUNDAY)
                ? -6 : Calendar.MONDAY - day;

        start.add(Calendar.DAY_OF_MONTH, difference);

        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_MONTH, 6);

        return new String[]{
                formatDate(start),
                formatDate(end)
        };
    }

    private boolean notEmpty(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private String emptyToNull(String value) {
        return value == null || value.trim().isEmpty()
                ? null : value.trim();
    }
}
