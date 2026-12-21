
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.widget.EditText;
import android.widget.LinearLayout;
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

    public IndividualManager(Context context, long schoolId,
                             String schoolName) {
        this.context = context;
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.databaseHelper = new DatabaseHelper(context);
    }

    public void showMenu() {
        String[] options = {
                "إضافة تلميذ جديد",
                "قائمة التلاميذ",
                "تسجيل حصة فردية",
                "تسجيل دفعة مالية",
                "السجل المالي"
        };

        new AlertDialog.Builder(context)
                .setTitle("الحصص الفردية - " + schoolName)
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            addStudent();
                            break;
                        case 1:
                            showStudents();
                            break;
                        case 2:
                            chooseStudent(0);
                            break;
                        case 3:
                            chooseStudent(1);
                            break;
                        case 4:
                            chooseStudent(2);
                            break;
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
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
        EditText phone = input("رقم الهاتف");
        EditText notes = input("ملاحظات");

        layout.addView(name);
        layout.addView(phone);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ")
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String student = name.getText().toString().trim();

                    if (student.isEmpty()) {
                        toast("أدخل اسم التلميذ");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", student);
                    values.put("phone",
                            phone.getText().toString().trim());
                    values.put("notes",
                            notes.getText().toString().trim());

                    long result = databaseHelper
                            .getWritableDatabase()
                            .insert("students", null, values);

                    if (result != -1) {
                        toast("تمت إضافة التلميذ بنجاح");
                    } else {
                        toast("تعذرت إضافة التلميذ");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showStudents() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name, phone FROM students " +
                "WHERE school_id=? ORDER BY name",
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
            names[index] = cursor.getString(1);

            String phone = cursor.getString(2);
            if (phone != null && !phone.isEmpty()) {
                names[index] += " - " + phone;
            }
            index++;
        }

        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("قائمة التلاميذ")
                .setItems(names, (dialog, which) -> {
                    studentId = ids[which];
                    studentName = names[which];
                    showStudentMenu();
                })
                .setNegativeButton("عودة", (d, w) -> showMenu())
                .show();
    }

    private void showStudentMenu() {
        String[] options = {
                "تسجيل حصة",
                "تسجيل دفعة",
                "سجل الحصص",
                "السجل المالي",
                "العودة"
        };

        new AlertDialog.Builder(context)
                .setTitle(studentName)
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            addSession();
                            break;
                        case 1:
                            addPayment();
                            break;
                        case 2:
                            showSessions();
                            break;
                        case 3:
                            showFinancialSummary();
                            break;
                        case 4:
                            showMenu();
                            break;
                    }
                })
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

                        long result = databaseHelper
                                .getWritableDatabase()
                                .insert("individual_sessions",
                                        null, values);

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

                        long result = databaseHelper
                                .getWritableDatabase()
                                .insert("individual_payments",
                                        null, values);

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
                .setPositiveButton("عودة", (d, w) ->
                        showStudentMenu())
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

        String summary =
                "التلميذ: " + studentName +
                "\n\nإجمالي الحصص: " + totalSessions +
                "\nإجمالي المدفوعات: " + totalPayments +
                "\n\nالمبلغ المتبقي: " +
                (totalSessions - totalPayments);

        new AlertDialog.Builder(context)
                .setTitle("السجل المالي")
                .setMessage(summary)
                .setPositiveButton("عودة", (d, w) ->
                        showStudentMenu())
                .show();
    }

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date());
    }

    private void toast(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
