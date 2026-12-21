
package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class GroupManager {

    private final Activity activity;
    private final DatabaseHelper helper;
    private final long schoolId;
    private final String schoolName;
    private final String level;

    private final int navy = Color.rgb(20, 39, 68);
    private final int blue = Color.rgb(49, 91, 145);
    private final int gold = Color.rgb(211, 177, 105);
    private final int background = Color.rgb(244, 246, 250);
    private final int dark = Color.rgb(38, 48, 65);

    private long groupId = -1;
    private String groupName = "";

    public GroupManager(Context context, long schoolId,
                        String schoolName, String level) {
        this.activity = (Activity) context;
        this.helper = new DatabaseHelper(context);
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.level = level;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private Button button(String value, int color) {
        Button b = new Button(activity);
        b.setText(value);
        b.setTextColor(Color.WHITE);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setBackground(shape(color, 18));
        return b;
    }

    private LinearLayout card() {
        LinearLayout c = vertical();
        c.setPadding(18, 16, 18, 16);
        c.setBackground(shape(Color.WHITE, 22));
        c.setElevation(3);
        return c;
    }

    private void header(LinearLayout root, String subtitle) {
        LinearLayout h = vertical();
        h.setPadding(22, 24, 22, 24);
        h.setBackground(shape(navy, 0));

        TextView title = text("UstadhPro", 26, gold);
        title.setTypeface(null, Typeface.BOLD);

        h.addView(title);
        h.addView(text(subtitle, 14, Color.WHITE));
        root.addView(h);
    }

    private void page(LinearLayout root) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);
        scroll.addView(root);
        activity.setContentView(scroll);
    }

    private void space(LinearLayout l, int height) {
        View v = new View(activity);
        l.addView(v, new LinearLayout.LayoutParams(-1, height));
    }

    private EditText field(String hint) {
        EditText e = new EditText(activity);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(15);
        return e;
    }

    private void message(String value) {
        Toast.makeText(activity, value, Toast.LENGTH_SHORT).show();
    }

    public void showGroups() {
        LinearLayout root = vertical();
        header(root, schoolName + " • " + level);

        LinearLayout body = vertical();
        body.setPadding(18, 20, 18, 25);

        TextView title = text("الأفواج التعليمية", 22, navy);
        title.setTypeface(null, Typeface.BOLD);
        body.addView(title);

        body.addView(text("إدارة وتنظيم الأفواج", 13, Color.GRAY));
        space(body, 18);

        Button add = button("+ إضافة فوج جديد", blue);
        body.addView(add);
        add.setOnClickListener(v -> addGroup());

        space(body, 18);

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id,group_name FROM groups_table " +
                "WHERE school_id=? AND level=? ORDER BY id DESC",
                new String[]{
                        String.valueOf(schoolId), level
                });

        if (c.getCount() == 0) {
            TextView empty = text(
                    "لا توجد أفواج في هذا المستوى بعد.",
                    15, Color.GRAY);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(5, 35, 5, 35);
            body.addView(empty);
        }

        while (c.moveToNext()) {
            long id = c.getLong(0);
            String name = c.getString(1);

            LinearLayout item = card();

            TextView group = text(name, 20, navy);
            group.setTypeface(null, Typeface.BOLD);

            item.addView(group);
            item.addView(text(level, 13, Color.GRAY));

            space(item, 12);

            Button open = button("إدارة الفوج", navy);
            item.addView(open);
            open.setOnClickListener(v -> {
                groupId = id;
                groupName = name;
                showGroupMenu();
            });

            body.addView(item);
            space(body, 13);
        }

        c.close();
        db.close();

        Button back = button("العودة إلى المستويات", navy);
        body.addView(back);
        back.setOnClickListener(v ->
                new SchoolManager(activity).showSchools());

        root.addView(body);
        page(root);
    }

    private void addGroup() {
        EditText name = field("اسم الفوج");

        new AlertDialog.Builder(activity)
                .setTitle("إضافة فوج جديد")
                .setView(name)
                .setPositiveButton("حفظ", (d, w) -> {
                    String value = name.getText().toString().trim();

                    if (value.isEmpty()) {
                        message("أدخل اسم الفوج");
                        return;
                    }

                    ContentValues cv = new ContentValues();
                    cv.put("school_id", schoolId);
                    cv.put("level", level);
                    cv.put("group_name", value);

                    SQLiteDatabase db = helper.getWritableDatabase();
                    db.insert("groups_table", null, cv);
                    db.close();

                    showGroups();
                    message("تمت إضافة الفوج");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showGroupMenu() {
        LinearLayout root = vertical();
        header(root, schoolName + " • " + groupName);

        LinearLayout body = vertical();
        body.setPadding(18, 20, 18, 25);

        TextView title = text(groupName, 23, navy);
        title.setTypeface(null, Typeface.BOLD);
        body.addView(title);

        body.addView(text(level, 14, Color.GRAY));
        space(body, 20);

        addMenuCard(body, "تسجيل حصة جديدة",
                "تسجيل الحضور والغياب والمداخيل",
                "فتح تسجيل الحصة", blue,
                this::addSession);

        addMenuCard(body, "سجل الحصص",
                "عرض جميع الحصص المسجلة",
                "عرض السجل", navy,
                this::showSessions);

        addMenuCard(body, "الملخص المالي",
                "مداخيل الحصص والمدفوعات والرصيد",
                "عرض الملخص", blue,
                this::showSummary);

        Button back = button("العودة إلى الأفواج", navy);
        body.addView(back);
        back.setOnClickListener(v -> showGroups());

        root.addView(body);
        page(root);
    }

    private void addMenuCard(LinearLayout body, String title,
                             String desc, String action, int color,
                             Runnable callback) {
        LinearLayout c = card();

        TextView t = text(title, 19, navy);
        t.setTypeface(null, Typeface.BOLD);

        c.addView(t);
        c.addView(text(desc, 13, Color.GRAY));
        space(c, 10);

        Button b = button(action, color);
        c.addView(b);
        b.setOnClickListener(v -> callback.run());

        body.addView(c);
        space(body, 14);
    }

    private void addSession() {
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(MAX(session_number),0)+1 " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)});

        int number = 1;
        if (cursor.moveToFirst()) {
            number = cursor.getInt(0);
        }

        cursor.close();
        db.close();

        final int sessionNumber = number;

        EditText date = field("التاريخ YYYY-MM-DD");
        EditText start = field("وقت البداية");
        EditText end = field("وقت النهاية");
        EditText present = field("عدد الحاضرين");
        EditText absent = field("عدد الغائبين");
        EditText price = field("سعر التلميذ");
        EditText notes = field("ملاحظات");

        present.setInputType(2);
        absent.setInputType(2);
        price.setInputType(8194);

        LinearLayout box = vertical();
        box.setPadding(20, 8, 20, 5);

        TextView numberTitle = text(
                "الحصة رقم " + sessionNumber, 18, navy);
        numberTitle.setTypeface(null, Typeface.BOLD);

        box.addView(numberTitle);
        box.addView(date);
        box.addView(start);
        box.addView(end);
        box.addView(present);
        box.addView(absent);
        box.addView(price);
        box.addView(notes);

        new AlertDialog.Builder(activity)
                .setTitle("تسجيل حصة جماعية")
                .setView(box)
                .setPositiveButton("حفظ الحصة", (d, w) -> {
                    try {
                        String day = date.getText().toString().trim();

                        int p = Integer.parseInt(
                                present.getText().toString().trim());

                        int a = Integer.parseInt(
                                absent.getText().toString().trim());

                        double cost = Double.parseDouble(
                                price.getText().toString().trim());

                        if (!day.matches("\\d{4}-\\d{2}-\\d{2}")
                                || p < 0 || a < 0 || cost < 0) {
                            message("تحقق من التاريخ والأرقام");
                            return;
                        }

                        ContentValues cv = new ContentValues();
                        cv.put("group_id", groupId);
                        cv.put("session_number", sessionNumber);
                        cv.put("session_date", day);
                        cv.put("start_time",
                                start.getText().toString().trim());
                        cv.put("end_time",
                                end.getText().toString().trim());
                        cv.put("present_count", p);
                        cv.put("absent_count", a);
                        cv.put("price_per_student", cost);
                        cv.put("notes",
                                notes.getText().toString().trim());

                        SQLiteDatabase writable =
                                helper.getWritableDatabase();

                        long result = writable.insert(
                                "group_sessions", null, cv);

                        writable.close();

                        if (result == -1) {
                            message("تعذر حفظ الحصة");
                            return;
                        }

                        showGroupMenu();
                        message("تم حفظ الحصة بنجاح");

                    } catch (Exception e) {
                        message("أدخل الأعداد والسعر بشكل صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSessions() {
        LinearLayout root = vertical();
        header(root, "سجل حصص " + groupName);

        LinearLayout body = vertical();
        body.setPadding(18, 20, 18, 25);

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT session_number,session_date," +
                "present_count,absent_count,price_per_student " +
                "FROM group_sessions WHERE group_id=? " +
                "ORDER BY session_number DESC",
                new String[]{String.valueOf(groupId)});

        while (c.moveToNext()) {
            int number = c.getInt(0);
            String date = c.getString(1);
            int p = c.getInt(2);
            int a = c.getInt(3);
            double price = c.getDouble(4);

            LinearLayout item = card();

            TextView title = text(
                    "الحصة رقم " + number, 18, navy);
            title.setTypeface(null, Typeface.BOLD);

            item.addView(title);
            item.addView(text("التاريخ: " + date, 14, dark));
            item.addView(text("الحاضرون: " + p, 14, dark));
            item.addView(text("الغائبون: " + a, 14, dark));
            item.addView(text(
                    "مداخيل الحصة: " + (p * price),
                    15, blue));

            body.addView(item);
            space(body, 12);
        }

        c.close();
        db.close();

        Button back = button("العودة إلى الفوج", navy);
        body.addView(back);
        back.setOnClickListener(v -> showGroupMenu());

        root.addView(body);
        page(root);
    }

    private void showSummary() {
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(present_count * " +
                "price_per_student),0) FROM group_sessions " +
                "WHERE group_id=?",
                new String[]{String.valueOf(groupId)});

        double income = 0;
        if (c.moveToFirst()) {
            income = c.getDouble(0);
        }
        c.close();

        Cursor payments = db.rawQuery(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM group_payments WHERE group_id=?",
                new String[]{String.valueOf(groupId)});

        double paid = 0;
        if (payments.moveToFirst()) {
            paid = payments.getDouble(0);
        }

        payments.close();
        db.close();

        LinearLayout root = vertical();
        header(root, "الملخص المالي • " + groupName);

        LinearLayout body = vertical();
        body.setPadding(18, 25, 18, 25);

        TextView title = text("الوضعية المالية", 22, navy);
        title.setTypeface(null, Typeface.BOLD);
        body.addView(title);

        space(body, 18);

        addFinancialCard(body, "إجمالي مداخيل الحصص",
                income, blue);

        addFinancialCard(body, "المدفوعات المسجلة",
                paid, navy);

        addFinancialCard(body, "الرصيد المتبقي",
                income - paid, gold);

        Button back = button("العودة إلى الفوج", navy);
        body.addView(back);
        back.setOnClickListener(v -> showGroupMenu());

        root.addView(body);
        page(root);
    }

    private void addFinancialCard(LinearLayout body,
                                  String title,
                                  double amount,
                                  int color) {
        LinearLayout c = card();

        c.addView(text(title, 15, Color.GRAY));

        TextView value = text(
                String.format(java.util.Locale.US,
                        "%.2f دج", amount),
                23, color);
        value.setTypeface(null, Typeface.BOLD);

        c.addView(value);
        body.addView(c);
        space(body, 13);
    }
}
