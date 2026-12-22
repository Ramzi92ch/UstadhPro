package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class IndividualManager {

    private final Context context;
    private final DatabaseHelper databaseHelper;
    private final long schoolId;
    private final String schoolName;

    private long studentId = -1;
    private String studentName = "";

    private final int blue = Color.rgb(30, 64, 140);
    private final int darkBlue = Color.rgb(18, 35, 75);
    private final int gold = Color.rgb(210, 165, 65);
    private final int green = Color.rgb(35, 145, 95);
    private final int red = Color.rgb(190, 65, 65);
    private final int background = Color.rgb(245, 247, 252);
    private final int textColor = Color.rgb(45, 52, 65);

    public IndividualManager(Context context, long schoolId,
                             String schoolName) {
        this.context = context;
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.databaseHelper = new DatabaseHelper(context);
    }

    // =========================================
    // القائمة الرئيسية
    // =========================================

    public void showMenu() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(18), dp(16), dp(18), dp(16));
        layout.setBackgroundColor(background);

        TextView title = createText(
                "الحصص الفردية", 23, darkBlue, true);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        TextView subtitle = createText(
                schoolName, 14, Color.GRAY, false);
        subtitle.setGravity(Gravity.CENTER);
        layout.addView(subtitle);

        addGap(layout, 12);

        addMenuCard(layout, "➕ إضافة تلميذ جديد",
                "تسجيل تلميذ وبياناته", this::addStudent);

        addMenuCard(layout, "👨‍🎓 قائمة التلاميذ",
                "عرض ملفات التلاميذ وإدارتها", this::showStudents);

        addMenuCard(layout, "📚 تسجيل حصة فردية",
                "اختيار التلميذ وتسجيل حصة", () -> chooseStudent(0));

        addMenuCard(layout, "💰 تسجيل دفعة مالية",
                "تسجيل دفعة من أحد التلاميذ", () -> chooseStudent(1));

        addMenuCard(layout, "📊 السجل المالي",
                "متابعة المستحقات والمدفوعات", () -> chooseStudent(2));

        ScrollView scroll = new ScrollView(context);
        scroll.addView(layout);

        new AlertDialog.Builder(context)
                .setView(scroll)
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void addMenuCard(LinearLayout parent, String title,
                             String description, Runnable action) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(14), dp(17), dp(14));
        card.setBackground(cardBackground(Color.WHITE));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(6), 0, dp(6));
        card.setLayoutParams(params);

        TextView heading = createText(title, 17, blue, true);
        TextView detail = createText(description, 13, Color.GRAY, false);

        detail.setPadding(0, dp(5), 0, 0);

        card.addView(heading);
        card.addView(detail);

        card.setOnClickListener(v -> action.run());
        parent.addView(card);
    }

    // =========================================
    // أدوات التصميم
    // =========================================

    private GradientDrawable cardBackground(int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), Color.rgb(225, 230, 240));
        return bg;
    }

    private TextView createText(String value, int size,
                                int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }
        return view;
    }

    private TextView createButton(String value, int color) {
        TextView button = createText(value, 15, Color.WHITE, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14), dp(12), dp(14), dp(12));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(12));
        button.setBackground(bg);

        return button;
    }

    private EditText input(String hint) {
        EditText editText = new EditText(context);
        editText.setHint(hint);
        editText.setSingleLine(true);
        editText.setTextSize(15);
        return editText;
    }

    private LinearLayout form() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(22), dp(10), dp(22), dp(10));
        return layout;
    }

    private void addGap(LinearLayout layout, int height) {
        View gap = new View(context);
        layout.addView(gap, new LinearLayout.LayoutParams(
                1, dp(height)));
    }

    private int dp(float value) {
        return (int) (value * context.getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    // =========================================
    // إضافة تلميذ
    // =========================================

    private void addStudent() {
        LinearLayout layout = form();

        EditText name = input("اسم التلميذ");
        EditText level = input("المستوى الدراسي");
        EditText price = input("سعر الحصة");
        EditText phone = input("رقم هاتف ولي الأمر");
        EditText notes = input("ملاحظات");

        layout.addView(name);
        layout.addView(level);
        layout.addView(price);
        layout.addView(phone);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ جديد")
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String student = name.getText().toString().trim();

                    if (student.isEmpty()) {
                        toast("أدخل اسم التلميذ");
                        return;
                    }

                    double sessionPrice;
                    try {
                        String p = price.getText().toString().trim();
                        sessionPrice = p.isEmpty() ? 0 :
                                Double.parseDouble(p);

                        if (sessionPrice < 0) {
                            toast("سعر الحصة غير صحيح");
                            return;
                        }
                    } catch (Exception e) {
                        toast("تحقق من سعر الحصة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", student);
                    values.put("level",
                            level.getText().toString().trim());
                    values.put("session_price", sessionPrice);
                    values.put("guardian_phone",
                            phone.getText().toString().trim());
                    values.put("phone",
                            phone.getText().toString().trim());
                    values.put("notes",
                            notes.getText().toString().trim());

                    long result = databaseHelper.getWritableDatabase()
                            .insert("students", null, values);

                    toast(result != -1
                            ? "تمت إضافة التلميذ بنجاح"
                            : "تعذرت إضافة التلميذ");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // قائمة التلاميذ
    // =========================================

    private void showStudents() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name, level, guardian_phone, session_price " +
                "FROM students WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        if (cursor.getCount() == 0) {
            cursor.close();
            toast("لا يوجد تلاميذ مسجلون");
            return;
        }

        String[] names = new String[cursor.getCount()];
        long[] ids = new long[cursor.getCount()];

        int index = 0;
        while (cursor.moveToNext()) {
            ids[index] = cursor.getLong(0);

            String name = cursor.getString(1);
            String level = cursor.getString(2);
            String phone = cursor.getString(3);
            double price = cursor.getDouble(4);

            StringBuilder label = new StringBuilder(name);

            if (level != null && !level.isEmpty()) {
                label.append("\nالمستوى: ").append(level);
            }

            label.append("\nسعر الحصة: ").append(formatMoney(price));

            if (phone != null && !phone.isEmpty()) {
                label.append("\nالهاتف: ").append(phone);
            }

            names[index] = label.toString();
            index++;
        }
        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("قائمة التلاميذ")
                .setItems(names, (dialog, which) -> {
                    studentId = ids[which];
                    loadStudentName();
                    showStudentMenu();
                })
                .setNegativeButton("عودة", (d, w) -> showMenu())
                .show();
    }

    private void loadStudentName() {
        Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT name FROM students WHERE id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (cursor.moveToFirst()) {
            studentName = cursor.getString(0);
        }
        cursor.close();
    }

    // =========================================
    // قائمة عمليات التلميذ
    // =========================================

    private void showStudentMenu() {
        String[] options = {
                "بيانات التلميذ",
                "تعديل بيانات التلميذ",
                "تسجيل حصة",
                "تسجيل دفعة",
                "سجل الحصص",
                "السجل المالي",
                "حذف التلميذ",
                "العودة"
        };

        new AlertDialog.Builder(context)
                .setTitle(studentName)
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            showStudentDetails();
                            break;
                        case 1:
                            editStudent();
                            break;
                        case 2:
                            addSession();
                            break;
                        case 3:
                            addPayment();
                            break;
                        case 4:
                            showSessions();
                            break;
                        case 5:
                            showFinancialSummary();
                            break;
                        case 6:
                            deleteStudent();
                            break;
                        case 7:
                            showStudents();
                            break;
                    }
                })
                .show();
    }

    // =========================================
    // بيانات التلميذ
    // =========================================

    private void showStudentDetails() {
        Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT name, level, session_price, guardian_phone, notes " +
                "FROM students WHERE id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            toast("التلميذ غير موجود");
            return;
        }

        String details =
                "الاسم: " + cursor.getString(0) +
                "\nالمستوى: " + cursor.getString(1) +
                "\nسعر الحصة: " + formatMoney(cursor.getDouble(2)) +
                "\nهاتف ولي الأمر: " + cursor.getString(3) +
                "\nملاحظات: " + cursor.getString(4);

        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("بيانات التلميذ")
                .setMessage(details)
                .setPositiveButton("عودة",
                        (d, w) -> showStudentMenu())
                .show();
    }

    // =========================================
    // تعديل بيانات التلميذ
    // =========================================

    private void editStudent() {
        Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT name, level, session_price, guardian_phone, notes " +
                "FROM students WHERE id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            toast("التلميذ غير موجود");
            return;
        }

        String oldName = cursor.getString(0);
        String oldLevel = cursor.getString(1);
        double oldPrice = cursor.getDouble(2);
        String oldPhone = cursor.getString(3);
        String oldNotes = cursor.getString(4);
        cursor.close();

        LinearLayout layout = form();

        EditText name = input("اسم التلميذ");
        EditText level = input("المستوى الدراسي");
        EditText price = input("سعر الحصة");
        EditText phone = input("رقم هاتف ولي الأمر");
        EditText notes = input("ملاحظات");

        name.setText(oldName);
        level.setText(oldLevel);
        price.setText(String.valueOf(oldPrice));
        phone.setText(oldPhone);
        notes.setText(oldNotes);

        layout.addView(name);
        layout.addView(level);
        layout.addView(price);
        layout.addView(phone);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل بيانات التلميذ")
                .setView(layout)
                .setPositiveButton("حفظ التعديلات", (d, w) -> {
                    String newName = name.getText().toString().trim();

                    if (newName.isEmpty()) {
                        toast("أدخل اسم التلميذ");
                        return;
                    }

                    try {
                        String p = price.getText().toString().trim();
                        double newPrice = p.isEmpty() ? 0 :
                                Double.parseDouble(p);

                        if (newPrice < 0) {
                            toast("سعر الحصة غير صحيح");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("name", newName);
                        values.put("level",
                                level.getText().toString().trim());
                        values.put("session_price", newPrice);
                        values.put("guardian_phone",
                                phone.getText().toString().trim());
                        values.put("phone",
                                phone.getText().toString().trim());
                        values.put("notes",
                                notes.getText().toString().trim());

                        int updated = databaseHelper.getWritableDatabase()
                                .update("students", values, "id=?",
                                        new String[]{
                                                String.valueOf(studentId)
                                        });

                        if (updated > 0) {
                            studentName = newName;
                            toast("تم تعديل بيانات التلميذ");
                            showStudentMenu();
                        } else {
                            toast("تعذر تعديل البيانات");
                        }

                    } catch (Exception e) {
                        toast("تحقق من سعر الحصة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
        // =========================================
    // حذف التلميذ
    // =========================================

    private void deleteStudent() {
        new AlertDialog.Builder(context)
                .setTitle("حذف التلميذ")
                .setMessage("هل تريد حذف " + studentName +
                        "؟ قد يؤدي ذلك إلى حذف سجلاته المرتبطة.")
                .setPositiveButton("حذف", (d, w) -> {
                    int deleted = databaseHelper.getWritableDatabase()
                            .delete("students", "id=?",
                                    new String[]{
                                            String.valueOf(studentId)
                                    });

                    toast(deleted > 0
                            ? "تم حذف التلميذ"
                            : "تعذر حذف التلميذ");

                    if (deleted > 0) {
                        showStudents();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // اختيار تلميذ
    // =========================================

    private void chooseStudent(int action) {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name FROM students " +
                "WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        if (cursor.getCount() == 0) {
            cursor.close();
            toast("أضف تلميذاً أولاً");
            return;
        }

        String[] names = new String[cursor.getCount()];
        long[] ids = new long[cursor.getCount()];

        int index = 0;
        while (cursor.moveToNext()) {
            ids[index] = cursor.getLong(0);
            names[index] = cursor.getString(1);
            index++;
        }
        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("اختر التلميذ")
                .setItems(names, (dialog, which) -> {
                    studentId = ids[which];
                    studentName = names[which];

                    if (action == 0) {
                        addSession();
                    } else if (action == 1) {
                        addPayment();
                    } else {
                        showFinancialSummary();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // تسجيل حصة فردية
    // =========================================

    private void addSession() {
        LinearLayout layout = form();

        EditText date = input("تاريخ الحصة");
        EditText start = input("وقت البداية");
        EditText end = input("وقت النهاية");
        EditText amount = input("مبلغ الحصة");
        EditText notes = input("ملاحظات");

        date.setText(today());

        Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT session_price FROM students WHERE id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (cursor.moveToFirst()) {
            amount.setText(String.valueOf(cursor.getDouble(0)));
        }
        cursor.close();

        layout.addView(date);
        layout.addView(start);
        layout.addView(end);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("حصة فردية: " + studentName)
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    try {
                        String amountText =
                                amount.getText().toString().trim();

                        if (amountText.isEmpty()) {
                            toast("أدخل مبلغ الحصة");
                            return;
                        }

                        double value = Double.parseDouble(amountText);

                        if (value < 0) {
                            toast("المبلغ غير صحيح");
                            return;
                        }

                        String sessionDate =
                                date.getText().toString().trim();

                        if (sessionDate.isEmpty()) {
                            sessionDate = today();
                        }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("session_date", sessionDate);
                        values.put("start_time",
                                start.getText().toString().trim());
                        values.put("end_time",
                                end.getText().toString().trim());
                        values.put("amount", value);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = databaseHelper.getWritableDatabase()
                                .insert("individual_sessions", null, values);

                        toast(result != -1
                                ? "تم تسجيل الحصة بنجاح"
                                : "تعذر تسجيل الحصة");

                    } catch (Exception e) {
                        toast("تحقق من المبلغ المدخل");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // تسجيل دفعة مالية
    // =========================================

    private void addPayment() {
        LinearLayout layout = form();

        EditText amount = input("مبلغ الدفعة");
        EditText date = input("تاريخ الدفع");
        EditText notes = input("ملاحظات");

        date.setText(today());

        layout.addView(amount);
        layout.addView(date);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("دفعة مالية: " + studentName)
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    try {
                        String amountText =
                                amount.getText().toString().trim();

                        if (amountText.isEmpty()) {
                            toast("أدخل مبلغ الدفعة");
                            return;
                        }

                        double value = Double.parseDouble(amountText);

                        if (value <= 0) {
                            toast("أدخل مبلغاً صحيحاً");
                            return;
                        }

                        String paymentDate =
                                date.getText().toString().trim();

                        if (paymentDate.isEmpty()) {
                            paymentDate = today();
                        }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("amount", value);
                        values.put("payment_date", paymentDate);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = databaseHelper.getWritableDatabase()
                                .insert("individual_payments", null, values);

                        toast(result != -1
                                ? "تم تسجيل الدفعة بنجاح"
                                : "تعذر تسجيل الدفعة");

                    } catch (Exception e) {
                        toast("تحقق من المبلغ المدخل");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // سجل الحصص - جدول منظم
    // =========================================

    private void showSessions() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT session_date, start_time, end_time, amount, notes " +
                "FROM individual_sessions WHERE student_id=? " +
                "ORDER BY id DESC",
                new String[]{String.valueOf(studentId)}
        );

        LinearLayout main = new LinearLayout(context);
        main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(dp(12), dp(12), dp(12), dp(12));
        main.setBackgroundColor(background);

        TextView title = createText(
                "سجل حصص " + studentName, 19, darkBlue, true);
        title.setGravity(Gravity.CENTER);
        main.addView(title);

        addGap(main, 12);

        LinearLayout table = new LinearLayout(context);
        table.setOrientation(LinearLayout.VERTICAL);
        table.setBackground(cardBackground(Color.WHITE));

        LinearLayout header = createTableRow(darkBlue);
        addTableCell(header, "التاريخ", 13, Color.WHITE, true, 2);
        addTableCell(header, "الوقت", 13, Color.WHITE, true, 2);
        addTableCell(header, "المبلغ", 13, Color.WHITE, true, 1);

        table.addView(header);

        double total = 0;
        int count = 0;

        while (cursor.moveToNext()) {
            String date = safe(cursor.getString(0));
            String start = safe(cursor.getString(1));
            String end = safe(cursor.getString(2));
            double amount = cursor.getDouble(3);
            String notes = safe(cursor.getString(4));

            total += amount;
            count++;

            LinearLayout row = createTableRow(Color.WHITE);

            addTableCell(row, date, 12, textColor, false, 2);
            addTableCell(row,
                    start + "\n" + end, 11, textColor, false, 2);
            addTableCell(row,
                    formatMoney(amount), 12, green, true, 1);

            table.addView(row);

            if (!notes.isEmpty()) {
                TextView note = createText(
                        "ملاحظة: " + notes, 12, Color.GRAY, false);
                note.setPadding(dp(10), dp(7), dp(10), dp(7));
                table.addView(note);
            }

            View divider = new View(context);
            divider.setBackgroundColor(
                    Color.rgb(230, 233, 240));
            table.addView(divider,
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(1)));
        }

        cursor.close();

        if (count == 0) {
            TextView empty = createText(
                    "لا توجد حصص مسجلة", 15, Color.GRAY, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(10), dp(20), dp(10), dp(20));
            table.addView(empty);
        }

        main.addView(table);

        addGap(main, 12);

        LinearLayout summary = new LinearLayout(context);
        summary.setOrientation(LinearLayout.VERTICAL);
        summary.setPadding(dp(15), dp(13), dp(15), dp(13));
        summary.setBackground(cardBackground(Color.WHITE));

        TextView countText = createText(
                "عدد الحصص: " + count, 15, blue, true);

        TextView totalText = createText(
                "إجمالي مبالغ الحصص: " + formatMoney(total),
                17, green, true);

        summary.addView(countText);
        addGap(summary, 5);
        summary.addView(totalText);

        main.addView(summary);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(main);

        new AlertDialog.Builder(context)
                .setView(scroll)
                .setPositiveButton("عودة",
                        (d, w) -> showStudentMenu())
                .show();
    }

    private LinearLayout createTableRow(int color) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(color);
        return row;
    }

    private void addTableCell(LinearLayout row, String value,
                              int size, int color, boolean bold,
                              float weight) {
        TextView cell = createText(value, size, color, bold);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(dp(3), dp(12), dp(3), dp(12));

        row.addView(cell, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, weight));
    }

    // =========================================
    // السجل المالي
    // =========================================

    private void showFinancialSummary() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        double totalSessions = 0;
        double totalPayments = 0;
        int sessionsCount = 0;
        int paymentsCount = 0;

        Cursor sessions = db.rawQuery(
                "SELECT SUM(amount), COUNT(*) " +
                "FROM individual_sessions WHERE student_id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (sessions.moveToFirst()) {
            if (!sessions.isNull(0)) {
                totalSessions = sessions.getDouble(0);
            }
            sessionsCount = sessions.getInt(1);
        }
        sessions.close();

        Cursor payments = db.rawQuery(
                "SELECT SUM(amount), COUNT(*) " +
                "FROM individual_payments WHERE student_id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (payments.moveToFirst()) {
            if (!payments.isNull(0)) {
                totalPayments = payments.getDouble(0);
            }
            paymentsCount = payments.getInt(1);
        }
        payments.close();

        double remaining = totalSessions - totalPayments;

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(18), dp(15), dp(18), dp(15));
        layout.setBackgroundColor(background);

        TextView heading = createText(
                studentName, 20, darkBlue, true);
        heading.setGravity(Gravity.CENTER);
        layout.addView(heading);

        addGap(layout, 15);

        addFinancialCard(layout,
                "إجمالي الحصص",
                formatMoney(totalSessions),
                blue);

        addFinancialCard(layout,
                "إجمالي المدفوعات",
                formatMoney(totalPayments),
                green);

        addFinancialCard(layout,
                "المبلغ المتبقي",
                formatMoney(remaining),
                remaining > 0 ? red : green);

        addGap(layout, 8);

        TextView countInfo = createText(
                "عدد الحصص: " + sessionsCount +
                "\nعدد الدفعات: " + paymentsCount,
                14, textColor, true);

        countInfo.setGravity(Gravity.CENTER);
        layout.addView(countInfo);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(layout);

        new AlertDialog.Builder(context)
                .setTitle("السجل المالي")
                .setView(scroll)
                .setPositiveButton("عودة",
                        (d, w) -> showStudentMenu())
                .show();
    }

    private void addFinancialCard(LinearLayout parent,
                                  String label, String value,
                                  int valueColor) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(15), dp(14), dp(15), dp(14));
        card.setBackground(cardBackground(Color.WHITE));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        params.setMargins(0, dp(5), 0, dp(5));
        card.setLayoutParams(params);

        TextView title = createText(label, 14, Color.GRAY, false);
        title.setGravity(Gravity.CENTER);

        TextView amount = createText(value, 21, valueColor, true);
        amount.setGravity(Gravity.CENTER);

        card.addView(title);
        addGap(card, 5);
        card.addView(amount);

        parent.addView(card);
    }

    // =========================================
    // أدوات مساعدة
    // =========================================

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String formatMoney(double value) {
        return String.format(
                Locale.getDefault(), "%.2f دج", value);
    }

    private void toast(String message) {
        Toast.makeText(
                context, message, Toast.LENGTH_SHORT).show();
    }
}
