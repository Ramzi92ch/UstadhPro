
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
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.text.InputType;

public class GroupManager {

    private final Context context;
    private final DatabaseHelper helper;
    private final long schoolId;
    private final String level;

    private long groupId;
    private String groupName;

    private final int navy = Color.rgb(16, 31, 60);
    private final int gold = Color.rgb(210, 173, 101);

    public GroupManager(Context context, long schoolId, String level) {
        this.context = context;
        this.schoolId = schoolId;
        this.level = level;
        helper = new DatabaseHelper(context);
    }

    public void showGroups() {

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(1);
        root.setPadding(25, 25, 25, 25);
        root.setBackgroundColor(Color.rgb(245, 247, 251));

        TextView title = new TextView(context);
        title.setText(level);
        title.setTextSize(24);
        title.setTextColor(navy);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        Cursor c = helper.getReadableDatabase().query(
                "groups_table",
                new String[]{"id", "group_name"},
                "school_id=? AND level=?",
                new String[]{
                        String.valueOf(schoolId),
                        level
                },
                null, null, "id DESC"
        );

        while (c.moveToNext()) {

            long id = c.getLong(0);
            String name = c.getString(1);

            Button button = new Button(context);
            button.setText(name);
            button.setTextSize(18);
            button.setTextColor(navy);
            button.setOnClickListener(v -> {
                groupId = id;
                groupName = name;
                showGroupMenu();
            });

            root.addView(button);
        }

        c.close();

        Button add = new Button(context);
        add.setText("＋ إضافة فوج");
        add.setTextColor(Color.WHITE);
        add.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(navy)
        );
        add.setOnClickListener(v -> addGroup());
        root.addView(add);

        android.widget.ScrollView scroll =
                new android.widget.ScrollView(context);
        scroll.addView(root);

        ((android.app.Activity) context).setContentView(scroll);
    }

    private void addGroup() {

        EditText input = new EditText(context);
        input.setHint("اسم الفوج");

        new AlertDialog.Builder(context)
                .setTitle("إضافة فوج جديد")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {

                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        msg("أدخل اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", level);
                    values.put("group_name", name);

                    long result = helper.getWritableDatabase()
                            .insert("groups_table", null, values);

                    msg(result != -1
                            ? "تمت إضافة الفوج"
                            : "تعذر إضافة الفوج");

                    showGroups();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showGroupMenu() {

        String[] options = {
                "لوحة الفوج",
                "تسجيل حصة جديدة",
                "سجل الحصص",
                "الملخص المالي"
        };

        new AlertDialog.Builder(context)
                .setTitle(groupName)
                .setItems(options, (d, w) -> {

                    if (w == 0) showDashboard();
                    if (w == 1) addSession();
                    if (w == 2) showSessions();
                    if (w == 3) showSummary();

                })
                .setNegativeButton("رجوع", (d, w) -> showGroups())
                .show();
    }

    private void showDashboard() {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT COUNT(*), " +
                "COALESCE(SUM(present_count),0), " +
                "COALESCE(SUM(present_count*price_per_student),0) " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        int sessions = 0;
        int students = 0;
        double income = 0;

        if (c.moveToFirst()) {
            sessions = c.getInt(0);
            students = c.getInt(1);
            income = c.getDouble(2);
        }
        c.close();

        TextView view = new TextView(context);
        view.setText(
                "المؤسسة: " + schoolId +
                "\nالمستوى: " + level +
                "\nالفوج: " + groupName +
                "\n\nعدد الحصص: " + sessions +
                "\nمجموع الحضور: " + students +
                "\nمجموع المداخيل: " + income + " دج"
        );
        view.setTextSize(19);
        view.setTextColor(navy);
        view.setPadding(30, 30, 30, 30);

        new AlertDialog.Builder(context)
                .setTitle("لوحة الفوج")
                .setView(view)
                .setPositiveButton("رجوع", (d, w) -> showGroupMenu())
                .show();
    }

    private void addSession() {

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(1);
        box.setPadding(25, 10, 25, 10);

        EditText date = field("التاريخ yyyy-MM-dd", false);
        EditText start = field("وقت البداية", false);
        EditText end = field("وقت النهاية", false);
        EditText present = field("عدد الحاضرين", true);
        EditText price = field("سعر التلميذ الواحد", true);
        EditText notes = field("ملاحظات", false);

        box.addView(date);
        box.addView(start);
        box.addView(end);
        box.addView(present);
        box.addView(price);
        box.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل حصة جديدة")
                .setView(box)
                .setPositiveButton("حفظ", (d, w) -> {

                    try {
                        String day = date.getText().toString().trim();
                        String countText = present.getText().toString().trim();
                        String priceText = price.getText().toString().trim();

                        if (day.isEmpty() || countText.isEmpty()
                                || priceText.isEmpty()) {
                            msg("أكمل البيانات المطلوبة");
                            return;
                        }

                        int count = Integer.parseInt(countText);
                        double amount = Double.parseDouble(priceText);

                        if (count < 0 || amount < 0) {
                            msg("تحقق من العدد والسعر");
                            return;
                        }

                        SQLiteDatabase db = helper.getWritableDatabase();

                        Cursor c = db.rawQuery(
                                "SELECT COALESCE(MAX(session_number),0)+1 " +
                                "FROM group_sessions WHERE group_id=?",
                                new String[]{String.valueOf(groupId)}
                        );

                        int number = 1;
                        if (c.moveToFirst()) number = c.getInt(0);
                        c.close();

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("session_number", number);
                        values.put("session_date", day);
                        values.put("start_time", start.getText().toString());
                        values.put("end_time", end.getText().toString());
                        values.put("present_count", count);
                        values.put("absent_count", 0);
                        values.put("price_per_student", amount);
                        values.put("notes", notes.getText().toString());

                        long result = db.insert(
                                "group_sessions", null, values
                        );

                        msg(result != -1
                                ? "تم تسجيل الحصة رقم " + number +
                                  "\nالمداخيل: " + (count * amount) + " دج"
                                : "تعذر حفظ الحصة");

                    } catch (Exception e) {
                        msg("تحقق من العدد والسعر");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSessions() {

        Cursor c = helper.getReadableDatabase().query(
                "group_sessions",
                new String[]{
                        "session_number",
                        "session_date",
                        "present_count",
                        "price_per_student",
                        "start_time",
                        "end_time"
                },
                "group_id=?",
                new String[]{String.valueOf(groupId)},
                null, null, "session_number DESC"
        );

        StringBuilder result = new StringBuilder();
        double total = 0;

        while (c.moveToNext()) {

            int number = c.getInt(0);
            String date = c.getString(1);
            int count = c.getInt(2);
            double price = c.getDouble(3);
            double income = count * price;

            total += income;

            result.append("الحصة رقم: ").append(number)
                    .append("\nالتاريخ: ").append(date)
                    .append("\nالوقت: ").append(c.getString(4))
                    .append(" - ").append(c.getString(5))
                    .append("\nالحضور: ").append(count)
                    .append("\nسعر التلميذ: ").append(price)
                    .append("\nالمداخيل: ").append(income)
                    .append(" دج\n--------------------\n");
        }

        c.close();

        if (result.length() == 0) {
            result.append("لا توجد حصص مسجلة");
        } else {
            result.append("\nإجمالي المداخيل: ").append(total).append(" دج");
        }

        TextView view = new TextView(context);
        view.setText(result.toString());
        view.setTextSize(17);
        view.setTextColor(navy);
        view.setPadding(25, 20, 25, 20);

        new AlertDialog.Builder(context)
                .setTitle("سجل الحصص")
                .setView(view)
                .setPositiveButton("رجوع", (d, w) -> showGroupMenu())
                .show();
    }

    private void showSummary() {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(present_count*price_per_student),0) " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        double due = 0;
        if (c.moveToFirst()) due = c.getDouble(0);
        c.close();

        Cursor p = db.rawQuery(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM group_payments WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        double paid = 0;
        if (p.moveToFirst()) paid = p.getDouble(0);
        p.close();

        new AlertDialog.Builder(context)
                .setTitle("الملخص المالي")
                .setMessage(
                        "مجموع المداخيل: " + due + " دج\n" +
                        "المدفوعات: " + paid + " دج\n" +
                        "المتبقي: " + (due - paid) + " دج"
                )
                .setPositiveButton("رجوع", (d, w) -> showGroupMenu())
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

    private void msg(String text) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show();
    }
}
