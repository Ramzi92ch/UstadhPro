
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

public class GroupManager {

    private final Context context;
    private final DatabaseHelper helper;
    private long groupId = -1;
    private String groupName = "";

    public GroupManager(Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
    }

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
                null, null, "id", "1"
        );

        if (cursor.moveToFirst()) {
            groupId = cursor.getLong(0);
            groupName = cursor.getString(1);
        }

        cursor.close();

        if (groupId == -1) {
            message("تعذر العثور على الفوج");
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
                "تعديل أو حذف حصة",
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
                            chooseSessionToManage();
                            break;
                        case 3:
                            addPayment();
                            break;
                        case 4:
                            showFinancialSummary();
                            break;
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private EditText field(String hint, boolean number) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setSingleLine(true);

        if (number) {
            input.setInputType(
                    InputType.TYPE_CLASS_NUMBER
                    | InputType.TYPE_NUMBER_FLAG_DECIMAL
            );
        }

        return input;
    }

    private LinearLayout createLayout() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 10, 30, 5);
        return layout;
    }

    private void addSession() {

        LinearLayout layout = createLayout();

        EditText date = field("التاريخ مثال 2026-12-20", false);
        EditText start = field("وقت البداية مثال 08:00", false);
        EditText end = field("وقت النهاية مثال 09:30", false);
        EditText count = field("عدد الحاضرين", true);
        EditText price = field("سعر التلميذ", true);
        EditText notes = field("ملاحظات", false);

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
                            message("تحقق من العدد والسعر");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("session_date", d);
                        values.put("start_time",
                                start.getText().toString().trim());
                        values.put("end_time",
                                end.getText().toString().trim());
                        values.put("present_count", present);
                        values.put("absent_count", 0);
                        values.put("price_per_student", amount);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = helper.getWritableDatabase()
                                .insert("group_sessions", null, values);

                        if (result != -1) {
                            message("تم حفظ الحصة.\nالمداخيل: "
                                    + (present * amount));
                        } else {
                            message("تعذر حفظ الحصة");
                        }

                    } catch (NumberFormatException ex) {
                        message("العدد أو السعر غير صحيح");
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

            int count = cursor.getInt(1);
            double price = cursor.getDouble(2);
            double income = count * price;
            total += income;

            result.append("التاريخ: ").append(cursor.getString(0))
                    .append("\nالوقت: ").append(cursor.getString(3))
                    .append(" - ").append(cursor.getString(4))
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

    private void chooseSessionToManage() {

        Cursor cursor = helper.getReadableDatabase().query(
                "group_sessions",
                new String[]{"id", "session_date", "present_count"},
                "group_id = ?",
                new String[]{String.valueOf(groupId)},
                null, null, "session_date DESC"
        );

        long[] ids = new long[cursor.getCount()];
        String[] names = new String[cursor.getCount()];

        int i = 0;

        while (cursor.moveToNext()) {
            ids[i] = cursor.getLong(0);
            names[i] = cursor.getString(1)
                    + " - الحاضرون: " + cursor.getInt(2);
            i++;
        }

        cursor.close();

        if (names.length == 0) {
            message("لا توجد حصص لتعديلها");
            return;
        }

        new AlertDialog.Builder(context)
                .setTitle("اختر الحصة")
                .setItems(names, (dialog, which) ->
                        showSessionOptions(ids[which]))
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void showSessionOptions(long sessionId) {

        String[] options = {
                "تعديل الحصة",
                "حذف الحصة"
        };

        new AlertDialog.Builder(context)
                .setTitle("إدارة الحصة")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        editSession(sessionId);
                    } else {
                        confirmDelete(sessionId);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void editSession(long sessionId) {

        Cursor cursor = helper.getReadableDatabase().query(
                "group_sessions",
                new String[]{
                        "session_date",
                        "start_time",
                        "end_time",
                        "present_count",
                        "price_per_student",
                        "notes"
                },
                "id = ? AND group_id = ?",
                new String[]{
                        String.valueOf(sessionId),
                        String.valueOf(groupId)
                },
                null, null, null
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            message("الحصة غير موجودة");
            return;
        }

        String oldDate = cursor.getString(0);
        String oldStart = cursor.getString(1);
        String oldEnd = cursor.getString(2);
        String oldCount = String.valueOf(cursor.getInt(3));
        String oldPrice = String.valueOf(cursor.getDouble(4));
        String oldNotes = cursor.getString(5);

        cursor.close();

        LinearLayout layout = createLayout();

        EditText date = field("التاريخ", false);
        EditText start = field("وقت البداية", false);
        EditText end = field("وقت النهاية", false);
        EditText count = field("عدد الحاضرين", true);
        EditText price = field("سعر التلميذ", true);
        EditText notes = field("ملاحظات", false);

        date.setText(oldDate);
        start.setText(oldStart);
        end.setText(oldEnd);
        count.setText(oldCount);
        price.setText(oldPrice);
        notes.setText(oldNotes);

        layout.addView(date);
        layout.addView(start);
        layout.addView(end);
        layout.addView(count);
        layout.addView(price);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الحصة")
                .setView(layout)
                .setPositiveButton("حفظ التعديل", (dialog, which) -> {

                    try {
                        String d = date.getText().toString().trim();
                        int present = Integer.parseInt(
                                count.getText().toString().trim());
                        double amount = Double.parseDouble(
                                price.getText().toString().trim());

                        if (d.isEmpty() || present < 0 || amount < 0) {
                            message("تحقق من البيانات");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("session_date", d);
                        values.put("start_time",
                                start.getText().toString().trim());
                        values.put("end_time",
                                end.getText().toString().trim());
                        values.put("present_count", present);
                        values.put("price_per_student", amount);
                        values.put("notes",
                                notes.getText().toString().trim());

                        int updated = helper.getWritableDatabase().update(
                                "group_sessions",
                                values,
                                "id = ? AND group_id = ?",
                                new String[]{
                                        String.valueOf(sessionId),
                                        String.valueOf(groupId)
                                }
                        );

                        if (updated > 0) {
                            message("تم تعديل الحصة.\nالمداخيل الجديدة: "
                                    + (present * amount));
                        } else {
                            message("لم يتم تعديل الحصة");
                        }

                    } catch (Exception ex) {
                        message("تحقق من العدد والسعر");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDelete(long sessionId) {

        new AlertDialog.Builder(context)
                .setTitle("تأكيد الحذف")
                .setMessage(
                        "هل تريد حذف هذه الحصة؟\n"
                        + "ستختفي مداخيلها من الحساب تلقائياً."
                )
                .setPositiveButton("حذف", (dialog, which) -> {

                    int deleted = helper.getWritableDatabase().delete(
                            "group_sessions",
                            "id = ? AND group_id = ?",
                            new String[]{
                                    String.valueOf(sessionId),
                                    String.valueOf(groupId)
                            }
                    );

                    message(deleted > 0
                            ? "تم حذف الحصة ومداخيلها من الحساب"
                            : "تعذر حذف الحصة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void addPayment() {

        LinearLayout layout = createLayout();

        EditText amount = field("مبلغ الدفعة", true);
        EditText date = field("تاريخ الدفعة", false);
        EditText notes = field("ملاحظات", false);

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

        message(
                "عدد الحصص: " + count
                + "\nمجموع المداخيل: " + due
                + "\nمجموع المدفوعات: " + paid
                + "\nالمتبقي: " + (due - paid)
        );
    }

    private void message(String text) {
        new AlertDialog.Builder(context)
                .setMessage(text)
                .setPositiveButton("حسناً", null)
                .show();
    }
}
