
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class IndividualManager {

    private final Context context;
    private final DatabaseHelper helper;
    private long schoolId = -1;
    private String schoolName = "";

    public IndividualManager(Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
    }

    public IndividualManager(
            Context context,
            long schoolId,
            String schoolName) {

        this.context = context;
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        helper = new DatabaseHelper(context);
    }

    public void showMenu() {

        String[] options = {
                "إضافة تلميذ",
                "اختيار تلميذ",
                "قائمة التلاميذ"
        };

        new AlertDialog.Builder(context)
                .setTitle("الحصص الفردية")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        if (schoolId == -1) {
                            chooseSchoolForStudent();
                        } else {
                            addStudent();
                        }
                    } else if (which == 1) {
                        chooseStudent(false);
                    } else {
                        showStudents();
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void chooseSchoolForStudent() {

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT id, name FROM schools ORDER BY id",
                null
        );

        long[] ids = new long[cursor.getCount()];
        String[] names = new String[cursor.getCount()];

        int i = 0;
        while (cursor.moveToNext()) {
            ids[i] = cursor.getLong(0);
            names[i] = cursor.getString(1);
            i++;
        }
        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("اختر المدرسة")
                .setItems(names, (dialog, which) -> {
                    schoolId = ids[which];
                    schoolName = names[which];
                    addStudent();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void addStudent() {

        EditText input = new EditText(context);
        input.setHint("اسم التلميذ");

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ")
                .setMessage(schoolName)
                .setView(input)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String name = input.getText()
                            .toString().trim();

                    if (name.isEmpty()) {
                        message("أدخل اسم التلميذ");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", name);

                    long result = helper.getWritableDatabase()
                            .insert("students", null, values);

                    message(result != -1
                            ? "تم حفظ التلميذ بنجاح"
                            : "تعذر حفظ التلميذ");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showStudents() {

        String selection = schoolId == -1
                ? null : "school_id = ?";

        String[] args = schoolId == -1
                ? null : new String[]{String.valueOf(schoolId)};

        Cursor cursor = helper.getReadableDatabase().query(
                "students",
                new String[]{"name"},
                selection,
                args,
                null,
                null,
                "name"
        );

        StringBuilder result = new StringBuilder();

        while (cursor.moveToNext()) {
            result.append("• ")
                    .append(cursor.getString(0))
                    .append("\n");
        }
        cursor.close();

        if (result.length() == 0) {
            result.append("لا يوجد تلاميذ مسجلون");
        }

        TextView view = new TextView(context);
        view.setText(result.toString());
        view.setTextSize(17);
        view.setPadding(30, 20, 30, 20);

        new AlertDialog.Builder(context)
                .setTitle("قائمة التلاميذ")
                .setView(view)
                .setPositiveButton("حسناً", null)
                .show();
    }

    private void chooseStudent(boolean unused) {

        String selection = schoolId == -1
                ? null : "school_id = ?";

        String[] args = schoolId == -1
                ? null : new String[]{String.valueOf(schoolId)};

        Cursor cursor = helper.getReadableDatabase().query(
                "students",
                new String[]{"id", "name"},
                selection,
                args,
                null,
                null,
                "name"
        );

        long[] ids = new long[cursor.getCount()];
        String[] names = new String[cursor.getCount()];

        int i = 0;
        while (cursor.moveToNext()) {
            ids[i] = cursor.getLong(0);
            names[i] = cursor.getString(1);
            i++;
        }
        cursor.close();

        if (names.length == 0) {
            message("لا يوجد تلاميذ. أضف تلميذاً أولاً.");
            return;
        }

        new AlertDialog.Builder(context)
                .setTitle("اختر التلميذ")
                .setItems(names, (dialog, which) -> {
                    showStudentMenu(ids[which], names[which]);
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void showStudentMenu(long studentId, String name) {

        String[] options = {
                "تسجيل حصة فردية",
                "تسجيل دفعة",
                "السجل المالي",
                "سجل الحصص"
        };

        new AlertDialog.Builder(context)
                .setTitle(name)
                .setItems(options, (dialog, which) -> {

                    switch (which) {
                        case 0:
                            addSession(studentId, name);
                            break;
                        case 1:
                            addPayment(studentId, name);
                            break;
                        case 2:
                            showFinancialSummary(studentId, name);
                            break;
                        case 3:
                            showSessions(studentId, name);
                            break;
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private EditText field(String hint, boolean decimal) {

        EditText input = new EditText(context);
        input.setHint(hint);

        input.setInputType(
                decimal
                ? InputType.TYPE_CLASS_NUMBER
                    | InputType.TYPE_NUMBER_FLAG_DECIMAL
                : InputType.TYPE_CLASS_TEXT
        );

        return input;
    }

    private LinearLayout createLayout() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 10, 30, 5);
        return layout;
    }

    private void addSession(long studentId, String name) {

        LinearLayout layout = createLayout();

        EditText date = field("التاريخ مثال 2026-12-20", false);
        EditText amount = field("مبلغ الحصة", true);
        EditText notes = field("ملاحظات", false);

        layout.addView(date);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("حصة فردية: " + name)
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String d = date.getText().toString().trim();
                    String a = amount.getText().toString().trim();

                    if (d.isEmpty() || a.isEmpty()) {
                        message("أدخل التاريخ والمبلغ");
                        return;
                    }

                    try {
                        double value = Double.parseDouble(a);

                        if (value <= 0) {
                            message("المبلغ يجب أن يكون أكبر من صفر");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("session_date", d);
                        values.put("amount", value);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = helper.getWritableDatabase()
                                .insert("individual_sessions", null, values);

                        message(result != -1
                                ? "تم تسجيل الحصة بنجاح"
                                : "تعذر حفظ الحصة");

                    } catch (NumberFormatException ex) {
                        message("المبلغ غير صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void addPayment(long studentId, String name) {

        LinearLayout layout = createLayout();

        EditText date = field("تاريخ الدفعة", false);
        EditText amount = field("مبلغ الدفعة", true);
        EditText notes = field("ملاحظات", false);

        layout.addView(date);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("دفعة: " + name)
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String d = date.getText().toString().trim();
                    String a = amount.getText().toString().trim();

                    if (d.isEmpty() || a.isEmpty()) {
                        message("أدخل التاريخ والمبلغ");
                        return;
                    }

                    try {
                        double value = Double.parseDouble(a);

                        if (value <= 0) {
                            message("المبلغ يجب أن يكون أكبر من صفر");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("payment_date", d);
                        values.put("amount", value);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = helper.getWritableDatabase()
                                .insert("individual_payments", null, values);

                        message(result != -1
                                ? "تم تسجيل الدفعة"
                                : "تعذر حفظ الدفعة");

                    } catch (NumberFormatException ex) {
                        message("المبلغ غير صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showFinancialSummary(long studentId, String name) {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor sessions = db.rawQuery(
                "SELECT SUM(amount), COUNT(*) FROM individual_sessions "
                + "WHERE student_id = ?",
                new String[]{String.valueOf(studentId)}
        );

        double due = 0;
        int count = 0;

        if (sessions.moveToFirst()) {
            due = sessions.isNull(0) ? 0 : sessions.getDouble(0);
            count = sessions.getInt(1);
        }
        sessions.close();

        Cursor payments = db.rawQuery(
                "SELECT SUM(amount) FROM individual_payments "
                + "WHERE student_id = ?",
                new String[]{String.valueOf(studentId)}
        );

        double paid = 0;

        if (payments.moveToFirst()) {
            paid = payments.isNull(0) ? 0 : payments.getDouble(0);
        }
        payments.close();

        String result =
                "التلميذ: " + name
                + "\nعدد الحصص: " + count
                + "\nالمستحق: " + due
                + "\nالمدفوع: " + paid
                + "\nالمتبقي: " + (due - paid);

        message(result);
    }

    private void showSessions(long studentId, String name) {

        Cursor cursor = helper.getReadableDatabase().query(
                "individual_sessions",
                new String[]{"session_date", "amount"},
                "student_id = ?",
                new String[]{String.valueOf(studentId)},
                null,
                null,
                "session_date DESC"
        );

        StringBuilder result = new StringBuilder();

        while (cursor.moveToNext()) {
            result.append("التاريخ: ")
                    .append(cursor.getString(0))
                    .append("\nالمبلغ: ")
                    .append(cursor.getDouble(1))
                    .append("\n------------------\n");
        }
        cursor.close();

        if (result.length() == 0) {
            result.append("لا توجد حصص مسجلة");
        }

        TextView view = new TextView(context);
        view.setText(result.toString());
        view.setTextSize(16);
        view.setPadding(30, 20, 30, 20);

        new AlertDialog.Builder(context)
                .setTitle("حصص " + name)
                .setView(view)
                .setPositiveButton("إغلاق", null)
                .show();
    }

    private void message(String text) {

        new AlertDialog.Builder(context)
                .setMessage(text)
                .setPositiveButton("حسناً", null)
                .show();
    }
}
