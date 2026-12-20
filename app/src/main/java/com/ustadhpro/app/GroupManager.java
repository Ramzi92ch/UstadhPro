
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class GroupManager {

    private final Context context;
    private final DatabaseHelper helper;
    private long groupId = -1;
    private String groupName = "";

    public GroupManager(Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
    }

    // متوافق مع الاستدعاء الموجود في SchoolManager
    public void showGroupMenu(String label, String level) {

        String name = label;
        int separator = label.lastIndexOf(" - ");

        if (separator >= 0) {
            name = label.substring(separator + 3);
        }

        Cursor cursor = helper.getReadableDatabase().query(
                "groups_table",
                new String[]{"id", "group_name"},
                "group_name = ? AND level = ?",
                new String[]{name, level},
                null, null, "id",
                "1"
        );

        if (cursor.moveToFirst()) {
            groupId = cursor.getLong(0);
            groupName = cursor.getString(1);
        }

        cursor.close();

        if (groupId == -1) {
            Toast.makeText(context,
                    "تعذر العثور على الفوج",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        showMenu();
    }

    public void showGroupMenu(long id, String name) {
        groupId = id;
        groupName = name;
        showMenu();
    }

    private void showMenu() {

        String[] options = {
                "تسجيل حصة جماعية",
                "سجل الحصص والمداخيل",
                "تسجيل دفعة",
                "الملخص المالي"
        };

        new AlertDialog.Builder(context)
                .setTitle("الفوج: " + groupName)
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            addSession();
                            break;
                        case 1:
                            showSessions();
                            break;
                        case 2:
                            addPayment();
                            break;
                        case 3:
                            showFinancialSummary();
                            break;
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private EditText field(String hint) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setSingleLine(true);
        return input;
    }

    private void addSession() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 10, 35, 5);

        EditText date = field("التاريخ مثال 2026-12-20");
        EditText start = field("وقت البداية مثال 08:00");
        EditText end = field("وقت النهاية مثال 09:30");
        EditText count = field("عدد الحاضرين");
        EditText price = field("سعر التلميذ");
        EditText notes = field("ملاحظات");

        count.setInputType(2);
        price.setInputType(2);

        layout.addView(date);
        layout.addView(start);
        layout.addView(end);
        layout.addView(count);
        layout.addView(price);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل حصة جماعية")
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String d = date.getText().toString().trim();
                    String s = start.getText().toString().trim();
                    String e = end.getText().toString().trim();
                    String c = count.getText().toString().trim();
                    String p = price.getText().toString().trim();

                    if (d.isEmpty() || c.isEmpty() || p.isEmpty()) {
                        message("أدخل التاريخ وعدد الحاضرين والسعر");
                        return;
                    }

                    try {
                        int present = Integer.parseInt(c);
                        double amount = Double.parseDouble(p);

                        if (present < 0 || amount < 0) {
                            message("القيم يجب أن تكون موجبة");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("session_date", d);
                        values.put("start_time", s);
                        values.put("end_time", e);
                        values.put("present_count", present);
                        values.put("absent_count", 0);
                        values.put("price_per_student", amount);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = helper.getWritableDatabase()
                                .insert("group_sessions", null, values);

                        if (result != -1) {
                            message("تم حفظ الحصة بنجاح\nالمداخيل: "
                                    + (present * amount));
                        } else {
                            message("تعذر حفظ الحصة");
                        }

                    } catch (NumberFormatException ex) {
                        message("تحقق من العدد والسعر");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSessions() {

        Cursor cursor = helper.getReadableDatabase().query(
                "group_sessions",
                new String[]{
                        "session_date",
                        "present_count",
                        "price_per_student",
                        "start_time",
                        "end_time"
                },
                "group_id = ?",
                new String[]{String.valueOf(groupId)},
                null, null, "session_date DESC"
        );

        StringBuilder result = new StringBuilder();
        double total = 0;

        while (cursor.moveToNext()) {

            String date = cursor.getString(0);
            int count = cursor.getInt(1);
            double price = cursor.getDouble(2);
            String start = cursor.getString(3);
            String end = cursor.getString(4);

            double income = count * price;
            total += income;

            result.append("التاريخ: ").append(date)
                    .append("\nالوقت: ").append(start)
                    .append(" - ").append(end)
                    .append("\nالحاضرون: ").append(count)
                    .append("\nسعر التلميذ: ").append(price)
                    .append("\nالمداخيل: ").append(income)
                    .append("\n--------------------\n");
        }

        cursor.close();

        if (result.length() == 0) {
            result.append("لا توجد حصص مسجلة");
        } else {
            result.append("\nمجموع المداخيل: ").append(total);
        }

        TextView view = new TextView(context);
        view.setText(result.toString());
        view.setTextSize(16);
        view.setPadding(30, 20, 30, 20);

        new AlertDialog.Builder(context)
                .setTitle("سجل الحصص")
                .setView(view)
                .setPositiveButton("إغلاق", null)
                .show();
    }

    private void addPayment() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 10, 35, 5);

        EditText amount = field("مبلغ الدفعة");
        EditText date = field("تاريخ الدفعة مثال 2026-12-20");
        EditText notes = field("ملاحظات");

        amount.setInputType(2);

        layout.addView(amount);
        layout.addView(date);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة")
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    try {
                        String a = amount.getText().toString().trim();
                        String d = date.getText().toString().trim();

                        if (a.isEmpty() || d.isEmpty()) {
                            message("أدخل المبلغ والتاريخ");
                            return;
                        }

                        double value = Double.parseDouble(a);

                        if (value <= 0) {
                            message("المبلغ يجب أن يكون أكبر من صفر");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("amount", value);
                        values.put("payment_date", d);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = helper.getWritableDatabase()
                                .insert("group_payments", null, values);

                        message(result != -1
                                ? "تم تسجيل الدفعة"
                                : "تعذر تسجيل الدفعة");

                    } catch (NumberFormatException ex) {
                        message("المبلغ غير صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showFinancialSummary() {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor sessions = db.rawQuery(
                "SELECT SUM(present_count * price_per_student), COUNT(*) "
                + "FROM group_sessions WHERE group_id = ?",
                new String[]{String.valueOf(groupId)}
        );

        double due = 0;
        int count = 0;

        if (sessions.moveToFirst()) {
            due = sessions.isNull(0) ? 0 : sessions.getDouble(0);
            count = sessions.getInt(1);
        }
        sessions.close();

        Cursor payments = db.rawQuery(
                "SELECT SUM(amount) FROM group_payments WHERE group_id = ?",
                new String[]{String.valueOf(groupId)}
        );

        double paid = 0;

        if (payments.moveToFirst()) {
            paid = payments.isNull(0) ? 0 : payments.getDouble(0);
        }
        payments.close();

        double remaining = due - paid;

        String result =
                "عدد الحصص: " + count
                + "\nمجموع المداخيل: " + due
                + "\nمجموع المدفوعات: " + paid
                + "\nالمتبقي: " + remaining;

        message(result);
    }

    private void message(String text) {
        new AlertDialog.Builder(context)
                .setMessage(text)
                .setPositiveButton("حسناً", null)
                .show();
    }
}
