
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

public class IndividualManager {

    private final Context context;
    private final DatabaseHelper helper;
    private long schoolId = -1;
    private String schoolName = "";
    private long studentId = -1;
    private String studentName = "";

    public IndividualManager(Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
    }

    public IndividualManager(Context context, long schoolId, String schoolName) {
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
                .setItems(options, (d, which) -> {
                    if (which == 0) addStudent();
                    else if (which == 1) chooseStudent();
                    else showStudents();
                }).show();
    }

    private EditText field(String hint, boolean number) {
        EditText e = new EditText(context);
        e.setHint(hint);
        if (number) {
            e.setInputType(InputType.TYPE_CLASS_NUMBER |
                    InputType.TYPE_NUMBER_FLAG_DECIMAL);
        }
        return e;
    }

    private void addStudent() {
        EditText name = field("اسم التلميذ", false);

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ")
                .setView(name)
                .setPositiveButton("حفظ", (d, w) -> {
                    String value = name.getText().toString().trim();
                    if (value.isEmpty()) {
                        msg("أدخل اسم التلميذ");
                        return;
                    }

                    SQLiteDatabase db = helper.getWritableDatabase();
                    ContentValues cv = new ContentValues();
                    cv.put("name", value);
                    cv.put("school_id", schoolId);
                    long result = db.insert("students", null, cv);

                    if (result != -1) msg("تمت إضافة التلميذ");
                    else msg("تعذرت الإضافة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void chooseStudent() {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c;

        if (schoolId >= 0) {
            c = db.rawQuery(
                    "SELECT id,name FROM students WHERE school_id=? ORDER BY name",
                    new String[]{String.valueOf(schoolId)});
        } else {
            c = db.rawQuery(
                    "SELECT id,name FROM students ORDER BY name", null);
        }

        if (c.getCount() == 0) {
            c.close();
            msg("لا يوجد تلاميذ");
            return;
        }

        long[] ids = new long[c.getCount()];
        String[] names = new String[c.getCount()];
        int i = 0;

        while (c.moveToNext()) {
            ids[i] = c.getLong(0);
            names[i] = c.getString(1);
            i++;
        }
        c.close();

        new AlertDialog.Builder(context)
                .setTitle("اختر التلميذ")
                .setItems(names, (d, which) -> {
                    studentId = ids[which];
                    studentName = names[which];
                    studentMenu();
                }).show();
    }

    private void showStudents() {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c;

        if (schoolId >= 0) {
            c = db.rawQuery(
                    "SELECT name FROM students WHERE school_id=? ORDER BY name",
                    new String[]{String.valueOf(schoolId)});
        } else {
            c = db.rawQuery(
                    "SELECT name FROM students ORDER BY name", null);
        }

        StringBuilder result = new StringBuilder();
        while (c.moveToNext()) {
            result.append("• ").append(c.getString(0)).append("\n");
        }
        c.close();

        new AlertDialog.Builder(context)
                .setTitle("قائمة التلاميذ")
                .setMessage(result.length() == 0 ?
                        "القائمة فارغة" : result.toString())
                .setPositiveButton("إغلاق", null)
                .show();
    }

    private void studentMenu() {
        String[] options = {
                "تسجيل حصة",
                "تسجيل دفعة",
                "السجل المالي",
                "سجل الحصص",
                "إدارة الحصص",
                "إدارة المدفوعات"
        };

        new AlertDialog.Builder(context)
                .setTitle(studentName)
                .setItems(options, (d, which) -> {
                    if (which == 0) addSession();
                    else if (which == 1) addPayment();
                    else if (which == 2) financialSummary();
                    else if (which == 3) showSessions();
                    else if (which == 4) chooseSessionToManage();
                    else managePayments();
                }).show();
    }

    private void addSession() {
        EditText date = field("التاريخ مثال 2026-12-20", false);
        EditText amount = field("مبلغ الحصة", true);
        EditText notes = field("ملاحظات", false);

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 10, 30, 10);
        layout.addView(date);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل حصة")
                .setView(layout)
                .setPositiveButton("حفظ", (d, w) -> {
                    String a = amount.getText().toString().trim();
                    if (a.isEmpty()) {
                        msg("أدخل المبلغ");
                        return;
                    }

                    ContentValues cv = new ContentValues();
                    cv.put("student_id", studentId);
                    cv.put("session_date", date.getText().toString().trim());
                    cv.put("amount", Double.parseDouble(a));
                    cv.put("notes", notes.getText().toString().trim());

                    long r = helper.getWritableDatabase()
                            .insert("individual_sessions", null, cv);
                    msg(r == -1 ? "تعذر الحفظ" : "تم تسجيل الحصة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void addPayment() {
        EditText date = field("تاريخ الدفع", false);
        EditText amount = field("المبلغ المدفوع", true);
        EditText notes = field("ملاحظات", false);

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 10, 30, 10);
        layout.addView(date);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة")
                .setView(layout)
                .setPositiveButton("حفظ", (d, w) -> {
                    String a = amount.getText().toString().trim();
                    if (a.isEmpty()) {
                        msg("أدخل المبلغ");
                        return;
                    }

                    ContentValues cv = new ContentValues();
                    cv.put("student_id", studentId);
                    cv.put("payment_date", date.getText().toString().trim());
                    cv.put("amount", Double.parseDouble(a));
                    cv.put("notes", notes.getText().toString().trim());

                    long r = helper.getWritableDatabase()
                            .insert("individual_payments", null, cv);
                    msg(r == -1 ? "تعذر الحفظ" : "تم تسجيل الدفعة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void financialSummary() {
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor a = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM individual_sessions WHERE student_id=?",
                new String[]{String.valueOf(studentId)});

        Cursor b = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM individual_payments WHERE student_id=?",
                new String[]{String.valueOf(studentId)});

        double due = 0, paid = 0;
        if (a.moveToFirst()) due = a.getDouble(0);
        if (b.moveToFirst()) paid = b.getDouble(0);
        a.close();
        b.close();

        new AlertDialog.Builder(context)
                .setTitle("السجل المالي - " + studentName)
                .setMessage(
                        "المبلغ المستحق: " + due +
                        "\nالمبلغ المدفوع: " + paid +
                        "\nالمبلغ المتبقي: " + (due - paid))
                .setPositiveButton("إغلاق", null)
                .show();
    }

    private void showSessions() {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id,session_date,amount FROM individual_sessions " +
                "WHERE student_id=? ORDER BY id DESC",
                new String[]{String.valueOf(studentId)});

        StringBuilder s = new StringBuilder();
        while (c.moveToNext()) {
            s.append(c.getString(1))
                    .append(" | ")
                    .append(c.getDouble(2))
                    .append("\n");
        }
        c.close();

        new AlertDialog.Builder(context)
                .setTitle("سجل الحصص")
                .setMessage(s.length() == 0 ? "لا توجد حصص" : s.toString())
                .setPositiveButton("إغلاق", null)
                .show();
    }

    private void chooseSessionToManage() {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id,session_date,amount FROM individual_sessions " +
                "WHERE student_id=? ORDER BY id DESC",
                new String[]{String.valueOf(studentId)});

        if (c.getCount() == 0) {
            c.close();
            msg("لا توجد حصص");
            return;
        }

        long[] ids = new long[c.getCount()];
        String[] labels = new String[c.getCount()];
        int i = 0;

        while (c.moveToNext()) {
            ids[i] = c.getLong(0);
            labels[i] = c.getString(1) + " - " + c.getDouble(2);
            i++;
        }
        c.close();

        new AlertDialog.Builder(context)
                .setTitle("اختر الحصة")
                .setItems(labels, (d, which) ->
                        sessionOptions(ids[which]))
                .show();
    }

    private void sessionOptions(long id) {
        String[] options = {"تعديل الحصة", "حذف الحصة"};

        new AlertDialog.Builder(context)
                .setTitle("إدارة الحصة")
                .setItems(options, (d, which) -> {
                    if (which == 0) editSession(id);
                    else deleteSession(id);
                }).show();
    }

    private void editSession(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT session_date,amount,notes FROM individual_sessions WHERE id=?",
                new String[]{String.valueOf(id)});

        if (!c.moveToFirst()) {
            c.close();
            return;
        }

        EditText date = field("التاريخ", false);
        EditText amount = field("المبلغ", true);
        EditText notes = field("ملاحظات", false);

        date.setText(c.getString(0));
        amount.setText(String.valueOf(c.getDouble(1)));
        notes.setText(c.getString(2));
        c.close();

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 10, 30, 10);
        layout.addView(date);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الحصة")
                .setView(layout)
                .setPositiveButton("حفظ", (d, w) -> {
                    String value = amount.getText().toString().trim();
                    if (value.isEmpty()) {
                        msg("أدخل المبلغ");
                        return;
                    }

                    ContentValues cv = new ContentValues();
                    cv.put("session_date", date.getText().toString().trim());
                    cv.put("amount", Double.parseDouble(value));
                    cv.put("notes", notes.getText().toString().trim());

                    db.update("individual_sessions", cv, "id=?",
                            new String[]{String.valueOf(id)});
                    msg("تم تعديل الحصة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void deleteSession(long id) {
        new AlertDialog.Builder(context)
                .setTitle("تأكيد الحذف")
                .setMessage("هل تريد حذف هذه الحصة؟")
                .setPositiveButton("حذف", (d, w) -> {
                    helper.getWritableDatabase().delete(
                            "individual_sessions", "id=?",
                            new String[]{String.valueOf(id)});
                    msg("تم حذف الحصة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void managePayments() {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id,payment_date,amount FROM individual_payments " +
                "WHERE student_id=? ORDER BY id DESC",
                new String[]{String.valueOf(studentId)});

        if (c.getCount() == 0) {
            c.close();
            msg("لا توجد مدفوعات");
            return;
        }

        long[] ids = new long[c.getCount()];
        String[] labels = new String[c.getCount()];
        int i = 0;

        while (c.moveToNext()) {
            ids[i] = c.getLong(0);
            labels[i] = c.getString(1) + " - " + c.getDouble(2);
            i++;
        }
        c.close();

        new AlertDialog.Builder(context)
                .setTitle("اختر الدفعة")
                .setItems(labels, (d, which) ->
                        paymentOptions(ids[which]))
                .show();
    }

    private void paymentOptions(long id) {
        String[] options = {"تعديل الدفعة", "حذف الدفعة"};

        new AlertDialog.Builder(context)
                .setTitle("إدارة الدفعة")
                .setItems(options, (d, which) -> {
                    if (which == 0) editPayment(id);
                    else deletePayment(id);
                }).show();
    }

    private void editPayment(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT payment_date,amount,notes FROM individual_payments WHERE id=?",
                new String[]{String.valueOf(id)});

        if (!c.moveToFirst()) {
            c.close();
            return;
        }

        EditText date = field("تاريخ الدفع", false);
        EditText amount = field("المبلغ", true);
        EditText notes = field("ملاحظات", false);

        date.setText(c.getString(0));
        amount.setText(String.valueOf(c.getDouble(1)));
        notes.setText(c.getString(2));
        c.close();

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 10, 30, 10);
        layout.addView(date);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الدفعة")
                .setView(layout)
                .setPositiveButton("حفظ", (d, w) -> {
                    String value = amount.getText().toString().trim();
                    if (value.isEmpty()) {
                        msg("أدخل المبلغ");
                        return;
                    }

                    ContentValues cv = new ContentValues();
                    cv.put("payment_date", date.getText().toString().trim());
                    cv.put("amount", Double.parseDouble(value));
                    cv.put("notes", notes.getText().toString().trim());

                    db.update("individual_payments", cv, "id=?",
                            new String[]{String.valueOf(id)});
                    msg("تم تعديل الدفعة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void deletePayment(long id) {
        new AlertDialog.Builder(context)
                .setTitle("تأكيد الحذف")
                .setMessage("هل تريد حذف هذه الدفعة؟")
                .setPositiveButton("حذف", (d, w) -> {
                    helper.getWritableDatabase().delete(
                            "individual_payments", "id=?",
                            new String[]{String.valueOf(id)});
                    msg("تم حذف الدفعة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void msg(String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }
}
