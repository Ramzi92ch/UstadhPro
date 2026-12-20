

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
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.InputType;

public class GroupManager {

    private final Context context;
    private final DatabaseHelper helper;
    private final long schoolId;
    private final String schoolName;
    private final String level;

    private long groupId;
    private String groupName;

    private final int navy = Color.rgb(16, 31, 60);
    private final int gold = Color.rgb(210, 173, 101);
    private final int background = Color.rgb(245, 247, 251);

    public GroupManager(Context context, long schoolId,
                        String schoolName, String level) {
        this.context = context;
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.level = level;
        helper = new DatabaseHelper(context);
    }

    public void showGroups() {

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        root.setBackgroundColor(background);

        TextView title = new TextView(context);
        title.setText(schoolName + "\n" + level);
        title.setTextSize(23);
        title.setTextColor(navy);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 15, 0, 25);
        root.addView(title);

        Cursor c = helper.getReadableDatabase().query(
                "groups_table",
                new String[]{"id", "group_name"},
                "school_id=? AND level=?",
                new String[]{String.valueOf(schoolId), level},
                null, null, "id DESC"
        );

        while (c.moveToNext()) {

            long id = c.getLong(0);
            String name = c.getString(1);

            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(18, 15, 18, 15);

            GradientDrawable shape = new GradientDrawable();
            shape.setColor(Color.WHITE);
            shape.setCornerRadius(22);
            shape.setStroke(2, Color.rgb(225, 229, 237));
            card.setBackground(shape);

            TextView label = new TextView(context);
            label.setText(name);
            label.setTextSize(20);
            label.setTextColor(navy);
            label.setTypeface(null, Typeface.BOLD);
            card.addView(label);

            Button open = new Button(context);
            open.setText("فتح لوحة الفوج");
            open.setOnClickListener(v -> {
                groupId = id;
                groupName = name;
                showGroupMenu();
            });
            card.addView(open);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
            params.bottomMargin = 15;
            root.addView(card, params);
        }
        c.close();

        Button add = new Button(context);
        add.setText("+ إنشاء فوج جديد");
        add.setTextColor(Color.WHITE);
        add.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(navy)
        );
        add.setOnClickListener(v -> addGroup());
        root.addView(add);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(root);
        ((android.app.Activity) context).setContentView(scroll);
    }

    private void addGroup() {

        EditText input = new EditText(context);
        input.setHint("اسم الفوج");

        new AlertDialog.Builder(context)
                .setTitle("إنشاء فوج جديد")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {

                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        message("أدخل اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", level);
                    values.put("group_name", name);

                    long result = helper.getWritableDatabase()
                            .insert("groups_table", null, values);

                    message(result != -1
                            ? "تم إنشاء الفوج"
                            : "تعذر إنشاء الفوج");

                    showGroups();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showGroupMenu() {

        String[] options = {
                "لوحة المعلومات",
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

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*), COALESCE(SUM(present_count),0), " +
                "COALESCE(SUM(present_count*price_per_student),0) " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        int sessions = 0;
        int attendance = 0;
        double income = 0;

        if (c.moveToFirst()) {
            sessions = c.getInt(0);
            attendance = c.getInt(1);
            income = c.getDouble(2);
        }
        c.close();

        String result =
                "المؤسسة: " + schoolName +
                "\nالمستوى: " + level +
                "\nالفوج: " + groupName +
                "\n\nعدد الحصص: " + sessions +
                "\nمجموع الحضور: " + attendance +
                "\nمجموع المداخيل: " + income + " دج";

        new AlertDialog.Builder(context)
                .setTitle("لوحة المعلومات")
                .setMessage(result)
                .setPositiveButton("رجوع", (d, w) -> showGroupMenu())
                .show();
    }

    private void addSession() {

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(20, 10, 20, 10);

        EditText date = field("التاريخ yyyy-MM-dd", false);
        EditText start = field("وقت البداية", false);
        EditText end = field("وقت النهاية", false);
        EditText present = field("عدد الحاضرين", true);
        EditText absent = field("عدد الغائبين", true);
        EditText price = field("سعر التلميذ الواحد", true);
        EditText notes = field("ملاحظات", false);

        box.addView(date);
        box.addView(start);
        box.addView(end);
        box.addView(present);
        box.addView(absent);
        box.addView(price);
        box.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل حصة جديدة")
                .setView(box)
                .setPositiveButton("حفظ", (d, w) -> {

                    try {
                        String day = date.getText().toString().trim();
                        if (day.isEmpty()) {
                            message("أدخل تاريخ الحصة");
                            return;
                        }

                        int p = Integer.parseInt(
                                present.getText().toString().trim());
                        int a = Integer.parseInt(
                                absent.getText().toString().trim());
                        double amount = Double.parseDouble(
                                price.getText().toString().trim());

                        if (p < 0 || a < 0 || amount < 0) {
                            message("تحقق من الأرقام");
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
                        values.put("present_count", p);
                        values.put("absent_count", a);
                        values.put("price_per_student", amount);
                        values.put("notes", notes.getText().toString());

                        long result = db.insert(
                                "group_sessions", null, values);

                        if (result != -1) {
                            message("تم حفظ الحصة رقم " + number +
                                    "\nالمداخيل: " + (p * amount) + " دج");
                        } else {
                            message("تعذر حفظ الحصة");
                        }

                    } catch (Exception e) {
                        message("تحقق من العدد والسعر والتاريخ");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSessions() {

        Cursor c = helper.getReadableDatabase().query(
                "group_sessions",
                new String[]{"id", "session_number", "session_date",
                        "present_count", "absent_count",
                        "price_per_student", "start_time", "end_time"},
                "group_id=?",
                new String[]{String.valueOf(groupId)},
                null, null, "session_number DESC"
        );

        StringBuilder result = new StringBuilder();
        double total = 0;

        while (c.moveToNext()) {

            long id = c.getLong(0);
            int number = c.getInt(1);
            String date = c.getString(2);
            int present = c.getInt(3);
            int absent = c.getInt(4);
            double price = c.getDouble(5);
            double income = present * price;

            total += income;

            result.append("الحصة رقم: ").append(number)
                    .append("\nالتاريخ: ").append(date)
                    .append("\nالوقت: ").append(c.getString(6))
                    .append(" - ").append(c.getString(7))
                    .append("\nالحضور: ").append(present)
                    .append(" | الغياب: ").append(absent)
                    .append("\nالمداخيل: ").append(income)
                    .append(" دج\n\n");

        }
        c.close();

        if (result.length() == 0) {
            result.append("لا توجد حصص مسجلة.");
        } else {
            result.append("إجمالي المداخيل: ")
                    .append(total).append(" دج");
        }

        TextView view = new TextView(context);
        view.setText(result.toString());
        view.setTextSize(17);
        view.setTextColor(navy);
        view.setPadding(20, 20, 20, 20);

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

        double income = 0;
        if (c.moveToFirst()) income = c.getDouble(0);
        c.close();

        Cursor p = db.rawQuery(
                "SELECT COALESCE(SUM(amount),0) FROM group_payments " +
                "WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        double paid = 0;
        if (p.moveToFirst()) paid = p.getDouble(0);
        p.close();

        new AlertDialog.Builder(context)
                .setTitle("الملخص المالي")
                .setMessage(
                        "إجمالي المداخيل: " + income + " دج\n" +
                        "المدفوعات: " + paid + " دج\n" +
                        "المتبقي: " + (income - paid) + " دج"
                )
                .setPositiveButton("رجوع", (d, w) -> showGroupMenu())
                .show();
    }

    private EditText field(String hint, boolean number) {

        EditText input = new EditText(context);
        input.setHint(hint);
        input.setSingleLine(true);

        if (number) {
            input.setInputType(
                    InputType.TYPE_CLASS_NUMBER |
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
            );
        }

        return input;
    }

    private void message(String text) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show();
    }
}
