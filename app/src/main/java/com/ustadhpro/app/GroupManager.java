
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

        if (separator >= 0)
            name = label.substring(separator + 3);

        Cursor c = helper.getReadableDatabase().query(
            "groups_table",
            new String[]{"id", "group_name"},
            "group_name=? AND level=?",
            new String[]{name, level},
            null, null, "id", "1"
        );

        if (c.moveToFirst()) {
            groupId = c.getLong(0);
            groupName = c.getString(1);
        }
        c.close();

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
            "تعديل أو حذف دفعة",
            "الملخص المالي"
        };

        new AlertDialog.Builder(context)
            .setTitle("الفوج: " + groupName)
            .setItems(options, (d, w) -> {
                switch (w) {
                    case 0: addSession(); break;
                    case 1: showSessions(); break;
                    case 2: chooseSessionToManage(); break;
                    case 3: addPayment(); break;
                    case 4:
                        new GroupPaymentManager(context, groupId)
                            .showMenu();
                        break;
                    case 5: showFinancialSummary(); break;
                }
            })
            .setNegativeButton("رجوع", null)
            .show();
    }

    private EditText field(String hint, boolean number) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setSingleLine(true);
        if (number) {
            e.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_FLAG_DECIMAL
            );
        }
        return e;
    }

    private LinearLayout createLayout() {
        LinearLayout l = new LinearLayout(context);
        l.setOrientation(1);
        l.setPadding(30, 10, 30, 5);
        return l;
    }

    private void addSession() {
        LinearLayout l = createLayout();

        EditText date = field("التاريخ مثال 2026-12-20", false);
        EditText start = field("وقت البداية", false);
        EditText end = field("وقت النهاية", false);
        EditText count = field("عدد الحاضرين", true);
        EditText price = field("سعر التلميذ", true);
        EditText notes = field("ملاحظات", false);

        l.addView(date);
        l.addView(start);
        l.addView(end);
        l.addView(count);
        l.addView(price);
        l.addView(notes);

        new AlertDialog.Builder(context)
            .setTitle("تسجيل حصة جماعية")
            .setView(l)
            .setPositiveButton("حفظ", (d, w) -> {
                try {
                    String day = date.getText().toString().trim();
                    String n = count.getText().toString().trim();
                    String p = price.getText().toString().trim();

                    if (day.isEmpty() || n.isEmpty() || p.isEmpty()) {
                        message("أدخل البيانات المطلوبة");
                        return;
                    }

                    int present = Integer.parseInt(n);
                    double amount = Double.parseDouble(p);

                    if (present < 0 || amount < 0) {
                        message("تحقق من العدد والسعر");
                        return;
                    }

                    ContentValues v = new ContentValues();
                    v.put("group_id", groupId);
                    v.put("session_date", day);
                    v.put("start_time", start.getText().toString().trim());
                    v.put("end_time", end.getText().toString().trim());
                    v.put("present_count", present);
                    v.put("absent_count", 0);
                    v.put("price_per_student", amount);
                    v.put("notes", notes.getText().toString().trim());

                    long result = helper.getWritableDatabase().insert(
                        "group_sessions", null, v
                    );

                    message(result != -1
                        ? "تم حفظ الحصة. المداخيل: " + (present * amount)
                        : "تعذر حفظ الحصة");

                } catch (Exception e) {
                    message("تحقق من العدد والسعر");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void showSessions() {
        Cursor c = helper.getReadableDatabase().query(
            "group_sessions",
            new String[]{"session_date", "present_count",
                "price_per_student", "start_time", "end_time"},
            "group_id=?",
            new String[]{String.valueOf(groupId)},
            null, null, "session_date DESC"
        );

        StringBuilder result = new StringBuilder();
        double total = 0;

        while (c.moveToNext()) {
            int count = c.getInt(1);
            double price = c.getDouble(2);
            double income = count * price;
            total += income;

            result.append("التاريخ: ").append(c.getString(0))
                .append("\nالوقت: ").append(c.getString(3))
                .append(" - ").append(c.getString(4))
                .append("\nالحاضرون: ").append(count)
                .append("\nسعر التلميذ: ").append(price)
                .append("\nالمداخيل: ").append(income)
                .append("\n--------------------\n");
        }
        c.close();

        if (result.length() == 0)
            result.append("لا توجد حصص مسجلة");
        else
            result.append("\nمجموع المداخيل: ").append(total);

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
        Cursor c = helper.getReadableDatabase().query(
            "group_sessions",
            new String[]{"id", "session_date", "present_count"},
            "group_id=?",
            new String[]{String.valueOf(groupId)},
            null, null, "session_date DESC"
        );

        long[] ids = new long[c.getCount()];
        String[] names = new String[c.getCount()];
        int i = 0;

        while (c.moveToNext()) {
            ids[i] = c.getLong(0);
            names[i] = c.getString(1) +
                " - الحاضرون: " + c.getInt(2);
            i++;
        }
        c.close();

        if (names.length == 0) {
            message("لا توجد حصص لتعديلها");
            return;
        }

        new AlertDialog.Builder(context)
            .setTitle("اختر الحصة")
            .setItems(names, (d, w) ->
                showSessionOptions(ids[w]))
            .setNegativeButton("رجوع", null)
            .show();
    }

    private void showSessionOptions(long id) {
        String[] options = {"تعديل الحصة", "حذف الحصة"};

        new AlertDialog.Builder(context)
            .setTitle("إدارة الحصة")
            .setItems(options, (d, w) -> {
                if (w == 0) editSession(id);
                else confirmDelete(id);
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void editSession(long id) {
        Cursor c = helper.getReadableDatabase().query(
            "group_sessions",
            new String[]{"session_date", "start_time", "end_time",
                "present_count", "price_per_student", "notes"},
            "id=? AND group_id=?",
            new String[]{String.valueOf(id), String.valueOf(groupId)},
            null, null, null
        );

        if (!c.moveToFirst()) {
            c.close();
            message("الحصة غير موجودة");
            return;
        }

        String oldDate = c.getString(0);
        String oldStart = c.getString(1);
        String oldEnd = c.getString(2);
        String oldCount = String.valueOf(c.getInt(3));
        String oldPrice = String.valueOf(c.getDouble(4));
        String oldNotes = c.getString(5);
        c.close();

        LinearLayout l = createLayout();
        EditText date = field("التاريخ", false);
        EditText start = field("البداية", false);
        EditText end = field("النهاية", false);
        EditText count = field("عدد الحاضرين", true);
        EditText price = field("سعر التلميذ", true);
        EditText notes = field("ملاحظات", false);

        date.setText(oldDate);
        start.setText(oldStart);
        end.setText(oldEnd);
        count.setText(oldCount);
        price.setText(oldPrice);
        notes.setText(oldNotes);

        l.addView(date);
        l.addView(start);
        l.addView(end);
        l.addView(count);
        l.addView(price);
        l.addView(notes);

        new AlertDialog.Builder(context)
            .setTitle("تعديل الحصة")
            .setView(l)
            .setPositiveButton("حفظ التعديل", (d, w) -> {
                try {
                    String day = date.getText().toString().trim();
                    int present = Integer.parseInt(
                        count.getText().toString().trim());
                    double amount = Double.parseDouble(
                        price.getText().toString().trim());

                    if (day.isEmpty() || present < 0 || amount < 0) {
                        message("تحقق من البيانات");
                        return;
                    }

                    ContentValues v = new ContentValues();
                    v.put("session_date", day);
                    v.put("start_time", start.getText().toString().trim());
                    v.put("end_time", end.getText().toString().trim());
                    v.put("present_count", present);
                    v.put("price_per_student", amount);
                    v.put("notes", notes.getText().toString().trim());

                    int result = helper.getWritableDatabase().update(
                        "group_sessions", v,
                        "id=? AND group_id=?",
                        new String[]{String.valueOf(id),
                            String.valueOf(groupId)}
                    );

                    message(result > 0
                        ? "تم تعديل الحصة. المداخيل الجديدة: "
                            + (present * amount)
                        : "لم يتم تعديل الحصة");

                } catch (Exception e) {
                    message("تحقق من العدد والسعر");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void confirmDelete(long id) {
        new AlertDialog.Builder(context)
            .setTitle("تأكيد الحذف")
            .setMessage("هل تريد حذف الحصة؟ ستختفي مداخيلها من الحساب تلقائياً.")
            .setPositiveButton("حذف", (d, w) -> {
                int result = helper.getWritableDatabase().delete(
                    "group_sessions",
                    "id=? AND group_id=?",
                    new String[]{String.valueOf(id),
                        String.valueOf(groupId)}
                );
                message(result > 0
                    ? "تم حذف الحصة ومداخيلها من الحساب"
                    : "تعذر حذف الحصة");
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void addPayment() {
        LinearLayout l = createLayout();
        EditText amount = field("مبلغ الدفعة", true);
        EditText date = field("تاريخ الدفعة", false);
        EditText notes = field("ملاحظات", false);

        l.addView(amount);
        l.addView(date);
        l.addView(notes);

        new AlertDialog.Builder(context)
            .setTitle("تسجيل دفعة")
            .setView(l)
            .setPositiveButton("حفظ", (d, w) -> {
                try {
                    String a = amount.getText().toString().trim();
                    String day = date.getText().toString().trim();

                    if (a.isEmpty() || day.isEmpty()) {
                        message("أدخل المبلغ والتاريخ");
                        return;
                    }

                    double value = Double.parseDouble(a);
                    if (value <= 0) {
                        message("المبلغ يجب أن يكون أكبر من صفر");
                        return;
                    }

                    ContentValues v = new ContentValues();
                    v.put("group_id", groupId);
                    v.put("amount", value);
                    v.put("payment_date", day);
                    v.put("notes", notes.getText().toString().trim());

                    long result = helper.getWritableDatabase().insert(
                        "group_payments", null, v
                    );

                    message(result != -1
                        ? "تم تسجيل الدفعة"
                        : "تعذر تسجيل الدفعة");

                } catch (Exception e) {
                    message("المبلغ غير صحيح");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void showFinancialSummary() {
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor s = db.rawQuery(
            "SELECT SUM(present_count * price_per_student), COUNT(*) " +
            "FROM group_sessions WHERE group_id=?",
            new String[]{String.valueOf(groupId)}
        );

        double due = 0;
        int count = 0;
        if (s.moveToFirst()) {
            due = s.isNull(0) ? 0 : s.getDouble(0);
            count = s.getInt(1);
        }
        s.close();

        Cursor p = db.rawQuery(
            "SELECT SUM(amount) FROM group_payments WHERE group_id=?",
            new String[]{String.valueOf(groupId)}
        );

        double paid = 0;
        if (p.moveToFirst())
            paid = p.isNull(0) ? 0 : p.getDouble(0);
        p.close();

        message("عدد الحصص: " + count
            + "\nمجموع المداخيل: " + due
            + "\nمجموع المدفوعات: " + paid
            + "\nالمتبقي: " + (due - paid));
    }

    private void message(String text) {
        new AlertDialog.Builder(context)
            .setMessage(text)
            .setPositiveButton("حسناً", null)
            .show();
    }
}
