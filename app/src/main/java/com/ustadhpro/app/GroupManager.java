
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

public class GroupManager {

    private final Context context;
    private final DatabaseHelper databaseHelper;

    private long schoolId = -1;
    private long groupId = -1;

    private String schoolName = "";
    private String level = "";
    private String groupName = "";

    public GroupManager(Context context) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
    }

    public GroupManager(Context context, long schoolId,
                        String schoolName, String level) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.level = level;
    }

    public void showGroupMenu(long id, String name) {
        this.groupId = id;
        this.groupName = name;
        showMenu();
    }

    public void showGroups() {
        showMenu();
    }

    private void showMenu() {
        if (groupId <= 0) {
            toast("يرجى اختيار فوج أولاً");
            return;
        }

        String[] options = {
                "تسجيل حصة جديدة",
                "سجل الحصص",
                "تسجيل دفعة مالية",
                "سجل المدفوعات",
                "الملخص المالي"
        };

        new AlertDialog.Builder(context)
                .setTitle("إدارة الفوج: " + groupName)
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            showAddSession();
                            break;
                        case 1:
                            showSessions();
                            break;
                        case 2:
                            showAddPayment();
                            break;
                        case 3:
                            showPayments();
                            break;
                        case 4:
                            showFinancialSummary();
                            break;
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private EditText createInput(String hint) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setPadding(24, 12, 24, 12);
        return input;
    }

    private LinearLayout createForm() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 12, 24, 12);
        return layout;
    }

    private int getNextSessionNumber(SQLiteDatabase db) {
        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(MAX(session_number), 0) + 1 " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        int nextNumber = 1;

        if (cursor.moveToFirst()) {
            nextNumber = cursor.getInt(0);
        }

        cursor.close();
        return nextNumber;
    }

    private void showAddSession() {
        LinearLayout form = createForm();

        EditText date = createInput("تاريخ الحصة (yyyy-MM-dd)");
        EditText start = createInput("وقت البداية");
        EditText end = createInput("وقت النهاية");
        EditText present = createInput("عدد الحاضرين");
        EditText absent = createInput("عدد الغائبين");
        EditText price = createInput("سعر الحصة لكل تلميذ");
        EditText notes = createInput("ملاحظات");

        date.setText(new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()).format(new Date()));

        form.addView(date);
        form.addView(start);
        form.addView(end);
        form.addView(present);
        form.addView(absent);
        form.addView(price);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل حصة جماعية")
                .setView(form)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    try {
                        String sessionDate =
                                date.getText().toString().trim();

                        if (sessionDate.isEmpty()) {
                            toast("أدخل تاريخ الحصة");
                            return;
                        }

                        int p = Integer.parseInt(
                                present.getText().toString().trim());

                        int a = Integer.parseInt(
                                absent.getText().toString().trim());

                        double amount = Double.parseDouble(
                                price.getText().toString().trim());

                        if (p < 0 || a < 0 || amount < 0) {
                            toast("القيم يجب أن تكون موجبة");
                            return;
                        }

                        SQLiteDatabase db =
                                databaseHelper.getWritableDatabase();

                        db.beginTransaction();

                        try {
                            int sessionNumber =
                                    getNextSessionNumber(db);

                            ContentValues values = new ContentValues();
                            values.put("group_id", groupId);
                            values.put("session_number", sessionNumber);
                            values.put("session_date", sessionDate);
                            values.put("start_time",
                                    start.getText().toString().trim());
                            values.put("end_time",
                                    end.getText().toString().trim());
                            values.put("present_count", p);
                            values.put("absent_count", a);
                            values.put("price_per_student", amount);
                            values.put("notes",
                                    notes.getText().toString().trim());

                            long result = db.insert(
                                    "group_sessions", null, values);

                            if (result != -1) {
                                db.setTransactionSuccessful();
                                toast("تم تسجيل الحصة رقم " +
                                        sessionNumber + " بنجاح");
                            } else {
                                toast("تعذر تسجيل الحصة");
                            }

                        } finally {
                            db.endTransaction();
                        }

                    } catch (NumberFormatException e) {
                        toast("تحقق من إدخال الأعداد والسعر");
                    } catch (Exception e) {
                        toast("حدث خطأ أثناء تسجيل الحصة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSessions() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, session_number, session_date, " +
                "start_time, end_time, present_count, absent_count, " +
                "price_per_student, notes " +
                "FROM group_sessions WHERE group_id=? " +
                "ORDER BY session_number DESC",
                new String[]{String.valueOf(groupId)}
        );

        if (cursor.getCount() == 0) {
            cursor.close();
            toast("لا توجد حصص مسجلة");
            return;
        }

        String[] items = new String[cursor.getCount()];
        long[] ids = new long[cursor.getCount()];

        int index = 0;

        while (cursor.moveToNext()) {
            ids[index] = cursor.getLong(0);

            items[index] =
                    "الحصة رقم: " + cursor.getInt(1) +
                    "\nالتاريخ: " + cursor.getString(2) +
                    "\nالوقت: " + cursor.getString(3) +
                    " - " + cursor.getString(4) +
                    "\nالحاضرون: " + cursor.getInt(5) +
                    " | الغائبون: " + cursor.getInt(6) +
                    "\nالسعر للتلميذ: " + cursor.getDouble(7);

            index++;
        }

        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("سجل حصص " + groupName)
                .setItems(items, (dialog, which) ->
                        showSessionDetails(ids[which]))
                .setNegativeButton("عودة", (d, w) -> showMenu())
                .show();
    }

    private void showSessionDetails(long sessionId) {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT session_number, session_date, start_time, " +
                "end_time, present_count, absent_count, " +
                "price_per_student, notes " +
                "FROM group_sessions WHERE id=? AND group_id=?",
                new String[]{
                        String.valueOf(sessionId),
                        String.valueOf(groupId)
                }
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            toast("الحصة غير موجودة");
            return;
        }

        String details =
                "رقم الحصة: " + cursor.getInt(0) +
                "\nالتاريخ: " + cursor.getString(1) +
                "\nالبداية: " + cursor.getString(2) +
                "\nالنهاية: " + cursor.getString(3) +
                "\nالحاضرون: " + cursor.getInt(4) +
                "\nالغائبون: " + cursor.getInt(5) +
                "\nسعر التلميذ: " + cursor.getDouble(6) +
                "\nالملاحظات: " + cursor.getString(7);

        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("تفاصيل الحصة")
                .setMessage(details)
                .setPositiveButton("حذف الحصة", (d, w) ->
                        confirmDeleteSession(sessionId))
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void confirmDeleteSession(long sessionId) {
        new AlertDialog.Builder(context)
                .setTitle("حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة؟")
                .setPositiveButton("حذف", (d, w) -> {
                    SQLiteDatabase db =
                            databaseHelper.getWritableDatabase();

                    int deleted = db.delete(
                            "group_sessions",
                            "id=? AND group_id=?",
                            new String[]{
                                    String.valueOf(sessionId),
                                    String.valueOf(groupId)
                            }
                    );

                    toast(deleted > 0
                            ? "تم حذف الحصة"
                            : "تعذر حذف الحصة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showAddPayment() {
        LinearLayout form = createForm();

        EditText amount = createInput("مبلغ الدفعة");
        EditText date = createInput("تاريخ الدفع");
        EditText notes = createInput("ملاحظات");

        date.setText(new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()).format(new Date()));

        form.addView(amount);
        form.addView(date);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة مالية")
                .setView(form)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    try {
                        double value = Double.parseDouble(
                                amount.getText().toString().trim());

                        String paymentDate =
                                date.getText().toString().trim();

                        if (value <= 0 || paymentDate.isEmpty()) {
                            toast("أدخل مبلغاً وتاريخاً صحيحين");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("amount", value);
                        values.put("payment_date", paymentDate);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = databaseHelper
                                .getWritableDatabase()
                                .insert("group_payments", null, values);

                        toast(result != -1
                                ? "تم تسجيل الدفعة"
                                : "تعذر تسجيل الدفعة");

                    } catch (Exception e) {
                        toast("تحقق من المبلغ المدخل");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showPayments() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT payment_date, amount, notes " +
                "FROM group_payments WHERE group_id=? " +
                "ORDER BY id DESC",
                new String[]{String.valueOf(groupId)}
        );

        StringBuilder result = new StringBuilder();

        while (cursor.moveToNext()) {
            result.append("التاريخ: ")
                    .append(cursor.getString(0))
                    .append("\nالمبلغ: ")
                    .append(cursor.getDouble(1))
                    .append("\nملاحظات: ")
                    .append(cursor.getString(2))
                    .append("\n--------------------\n");
        }

        cursor.close();

        if (result.length() == 0) {
            result.append("لا توجد مدفوعات مسجلة");
        }

        new AlertDialog.Builder(context)
                .setTitle("سجل المدفوعات")
                .setMessage(result.toString())
                .setPositiveButton("عودة", (d, w) -> showMenu())
                .show();
    }

    private void showFinancialSummary() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        double income = 0;
        double payments = 0;

        Cursor sessions = db.rawQuery(
                "SELECT SUM(present_count * price_per_student) " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        if (sessions.moveToFirst() && !sessions.isNull(0)) {
            income = sessions.getDouble(0);
        }
        sessions.close();

        Cursor paid = db.rawQuery(
                "SELECT SUM(amount) FROM group_payments WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        if (paid.moveToFirst() && !paid.isNull(0)) {
            payments = paid.getDouble(0);
        }
        paid.close();

        String summary =
                "الفوج: " + groupName +
                "\n\nإجمالي مستحقات الحصص: " + income +
                "\nإجمالي الدفعات المسجلة: " + payments +
                "\n\nالفرق: " + (income - payments);

        new AlertDialog.Builder(context)
                .setTitle("الملخص المالي")
                .setMessage(summary)
                .setPositiveButton("عودة", (d, w) -> showMenu())
                .show();
    }

    private void toast(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
