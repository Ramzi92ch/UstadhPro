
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
import android.widget.EditText;
import android.widget.LinearLayout;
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
    private final int gold = Color.rgb(190, 150, 65);

    public IndividualManager(Context context, long schoolId,
                             String schoolName) {
        this.context = context;
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.databaseHelper = new DatabaseHelper(context);
    }

    public void showMenu() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 15, 20, 15);

        TextView title = new TextView(context);
        title.setText("الحصص الفردية");
        title.setTextColor(blue);
        title.setTextSize(22);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        TextView subtitle = new TextView(context);
        subtitle.setText(schoolName);
        subtitle.setTextSize(14);
        subtitle.setTextColor(Color.GRAY);
        subtitle.setGravity(Gravity.CENTER);
        layout.addView(subtitle);

        addMenuCard(layout, "➕  إضافة تلميذ جديد",
                "تسجيل تلميذ وبياناته", this::addStudent);

        addMenuCard(layout, "👨‍🎓  قائمة التلاميذ",
                "عرض ملفات التلاميذ وإدارتها", this::showStudents);

        addMenuCard(layout, "📚  تسجيل حصة فردية",
                "اختيار التلميذ وتسجيل حصة", () -> chooseStudent(0));

        addMenuCard(layout, "💰  تسجيل دفعة مالية",
                "تسجيل دفعة من أحد التلاميذ", () -> chooseStudent(1));

        addMenuCard(layout, "📊  السجل المالي",
                "متابعة المستحقات والمدفوعات", () -> chooseStudent(2));

        new AlertDialog.Builder(context)
                .setView(layout)
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void addMenuCard(LinearLayout parent, String title,
                             String description, Runnable action) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 14, 18, 14);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(22);
        bg.setStroke(2, Color.rgb(225, 230, 240));
        card.setBackground(bg);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 10, 0, 5);
        card.setLayoutParams(params);

        TextView heading = new TextView(context);
        heading.setText(title);
        heading.setTextSize(17);
        heading.setTextColor(blue);
        heading.setTypeface(null, Typeface.BOLD);

        TextView detail = new TextView(context);
        detail.setText(description);
        detail.setTextSize(13);
        detail.setTextColor(Color.GRAY);
        detail.setPadding(0, 5, 0, 0);

        card.addView(heading);
        card.addView(detail);

        card.setOnClickListener(v -> action.run());
        parent.addView(card);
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
        layout.setPadding(25, 10, 25, 10);
        return layout;
    }

    private void addStudent() {
        LinearLayout layout = form();

        EditText name = input("اسم التلميذ");
        EditText level = input("المستوى الدراسي");
        EditText price = input("سعر الحصة");
        EditText guardianPhone = input("رقم هاتف ولي الأمر");
        EditText notes = input("ملاحظات");

        layout.addView(name);
        layout.addView(level);
        layout.addView(price);
        layout.addView(guardianPhone);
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
                            guardianPhone.getText().toString().trim());
                    values.put("phone",
                            guardianPhone.getText().toString().trim());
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

    private void showStudents() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name, level, guardian_phone " +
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

            names[index] = name;

            if (level != null && !level.isEmpty()) {
                names[index] += " - " + level;
            }

            if (phone != null && !phone.isEmpty()) {
                names[index] += "\n" + phone;
            }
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

    private void showStudentDetails() {
        Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT name, level, session_price, guardian_phone " +
                "FROM students WHERE id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            return;
        }

        String details =
                "الاسم: " + cursor.getString(0) +
                "\nالمستوى: " + cursor.getString(1) +
                "\nسعر الحصة: " + cursor.getDouble(2) +
                "\nهاتف ولي الأمر: " + cursor.getString(3);

        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("بيانات التلميذ")
                .setMessage(details)
                .setPositiveButton("عودة", (d, w) -> showStudentMenu())
                .show();
    }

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

    private void deleteStudent() {
        new AlertDialog.Builder(context)
                .setTitle("حذف التلميذ")
                .setMessage("هل تريد حذف " + studentName +
                        "؟ سيتم حذف سجلات حصصه ومدفوعاته أيضاً.")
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
                        double value = Double.parseDouble(
                                amount.getText().toString().trim());

                        if (value < 0) {
                            toast("المبلغ غير صحيح");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("session_date",
                                date.getText().toString().trim());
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
                        double value = Double.parseDouble(
                                amount.getText().toString().trim());

                        if (value <= 0) {
                            toast("أدخل مبلغاً صحيحاً");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("amount", value);
                        values.put("payment_date",
                                date.getText().toString().trim());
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

    private void showSessions() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT session_date, start_time, end_time, amount, notes " +
                "FROM individual_sessions WHERE student_id=? " +
                "ORDER BY id DESC",
                new String[]{String.valueOf(studentId)}
        );

        StringBuilder result = new StringBuilder();

        while (cursor.moveToNext()) {
            result.append("التاريخ: ")
                    .append(cursor.getString(0))
                    .append("\nالوقت: ")
                    .append(cursor.getString(1))
                    .append(" - ")
                    .append(cursor.getString(2))
                    .append("\nالمبلغ: ")
                    .append(cursor.getDouble(3))
                    .append("\nملاحظات: ")
                    .append(cursor.getString(4))
                    .append("\n--------------------\n");
        }

        cursor.close();

        if (result.length() == 0) {
            result.append("لا توجد حصص مسجلة");
        }

      new AlertDialog.Builder(context)
                .setTitle("سجل حصص " + studentName)
                .setMessage(result.toString())
                .setPositiveButton("عودة", (d, w) -> showStudentMenu())
                .show();
    }

    private void showFinancialSummary() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        double totalSessions = 0;
        double totalPayments = 0;

        Cursor sessions = db.rawQuery(
                "SELECT SUM(amount) FROM individual_sessions " +
                "WHERE student_id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (sessions.moveToFirst() && !sessions.isNull(0)) {
            totalSessions = sessions.getDouble(0);
        }
        sessions.close();
        Cursor payments = db.rawQuery(
                "SELECT SUM(amount) FROM individual_payments " +
                "WHERE student_id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (payments.moveToFirst() && !payments.isNull(0)) {
            totalPayments = payments.getDouble(0);
        }
        payments.close();

        double remaining = totalSessions - totalPayments;

        String summary =
                "التلميذ: " + studentName +
                "\n\nإجمالي الحصص: " + totalSessions +
                "\nإجمالي المدفوعات: " + totalPayments +
                "\n\nالمبلغ المتبقي: " + remaining;

        new AlertDialog.Builder(context)
                .setTitle("السجل المالي")
                .setMessage(summary)
                .setPositiveButton("عودة", (d, w) -> showStudentMenu())
                .show();
    }

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date());
    }

    private void toast(String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }
}
