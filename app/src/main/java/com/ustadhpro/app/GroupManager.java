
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
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class GroupManager {

    private final Context context;
    private final DatabaseHelper helper;
    private final long schoolId;
    private final String schoolName;
    private final String level;

    private final int navy = Color.rgb(20, 35, 65);
    private final int blue = Color.rgb(45, 95, 175);
    private final int gold = Color.rgb(205, 165, 75);
    private final int background = Color.rgb(245, 247, 251);
    private final int dark = Color.rgb(40, 48, 62);

    public GroupManager(Context context, long schoolId,
                        String schoolName, String level) {
        this.context = context;
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.level = level;
        helper = new DatabaseHelper(context);
    }

    private void page(String title, LinearLayout content) {
        if (!(context instanceof Activity)) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(background);

        TextView header = text(title, 21, Color.WHITE, true);
        header.setGravity(Gravity.CENTER);
        header.setBackgroundColor(navy);
        header.setPadding(16, 22, 16, 22);
        root.addView(header);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1));

        ((Activity) context).setContentView(root);
    }

    private LinearLayout layout() {
        LinearLayout l = new LinearLayout(context);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(16), dp(16), dp(24));
        return l;
    }

    private TextView text(String value, int size,
                          int color, boolean bold) {
        TextView t = new TextView(context);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        t.setPadding(dp(4), dp(5), dp(4), dp(5));
        return t;
    }

    private TextView button(String value, Runnable action) {
        TextView b = text(value, 16, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), dp(14), dp(14), dp(14));

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(blue);
        shape.setCornerRadius(dp(12));
        b.setBackground(shape);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(p);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void card(LinearLayout parent, String title,
                      String description, Runnable action) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setBackground(shape(Color.WHITE));

        TextView t = text(title, 18, navy, true);
        TextView d = text(description, 14, dark, false);
        box.addView(t);
        box.addView(d);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        parent.addView(box, p);

        box.setOnClickListener(v -> action.run());
    }

    private GradientDrawable shape(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(14));
        d.setStroke(dp(1), Color.rgb(225, 230, 238));
        return d;
    }

    private EditText field(String hint, int inputType) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setInputType(inputType);
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        e.setBackground(shape(Color.WHITE));

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(5), 0, dp(5));
        e.setLayoutParams(p);
        return e;
    }

    private int dp(int value) {
        return (int) (value * context.getResources()
                .getDisplayMetrics().density);
    }

    private void message(String value) {
        Toast.makeText(context, value, Toast.LENGTH_SHORT).show();
    }

    public void showGroups() {
        LinearLayout l = layout();

        l.addView(text(schoolName + " | " + level,
                16, navy, true));

        l.addView(button("＋ إضافة فوج جديد", this::addGroup));

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id, group_name FROM groups_table " +
                "WHERE school_id=? AND level=? ORDER BY id DESC",
                new String[]{String.valueOf(schoolId), level});

        if (c.getCount() == 0) {
            l.addView(text("لا توجد أفواج مسجلة حالياً.",
                    15, dark, false));
        }

        while (c.moveToNext()) {
            long id = c.getLong(0);
            String name = c.getString(1);

            card(l, name, "اضغط لفتح إدارة الفوج",
                    () -> showGroupMenu(id, name));
        }
        c.close();

        l.addView(button("العودة إلى المستويات",
                () -> new SchoolManager(context).showLevels(
                        schoolId, schoolName)));

        page("إدارة الأفواج", l);
    }

    private void addGroup() {
        EditText name = field("اسم الفوج",
                InputType.TYPE_CLASS_TEXT);

        LinearLayout box = layout();
        box.addView(name);

        new AlertDialog.Builder(context)
                .setTitle("إضافة فوج")
                .setView(box)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String value = name.getText().toString().trim();

                    if (value.isEmpty()) {
                        message("أدخل اسم الفوج");
                        return;
                    }

                    ContentValues cv = new ContentValues();
                    cv.put("school_id", schoolId);
                    cv.put("level", level);
                    cv.put("group_name", value);
                    cv.put("created_at", now());

                    long result = helper.getWritableDatabase()
                            .insert("groups_table", null, cv);

                    if (result == -1) {
                        message("تعذرت إضافة الفوج");
                    } else {
                        message("تمت إضافة الفوج");
                        showGroups();
                    }
                }).show();
    }

    private void showGroupMenu(long groupId, String groupName) {
        LinearLayout l = layout();

        l.addView(text(groupName, 22, navy, true));

        card(l, "الحصص",
                "عرض سجل الحصص المسجلة",
                () -> showSessions(groupId, groupName));

        card(l, "إضافة حصة",
                "تسجيل حصة جديدة وحساب دخلها",
                () -> addSession(groupId, groupName));

        card(l, "الملخص المالي",
                "إجمالي الحصص والمدفوعات",
                () -> showSummary(groupId, groupName));

        card(l, "مدفوعات الفوج",
                "إضافة وعرض المبالغ المدفوعة",
                () -> new GroupPaymentManager(
                        context, groupId, groupName).showPayments());

        l.addView(button("العودة إلى الأفواج", this::showGroups));

        page("إدارة الفوج", l);
    }

    private void addSession(long groupId, String groupName) {
        LinearLayout l = layout();

        EditText date = field("التاريخ: 2026-12-21",
                InputType.TYPE_CLASS_DATETIME);
        EditText start = field("وقت البداية: 08:00",
                InputType.TYPE_CLASS_DATETIME);
        EditText end = field("وقت النهاية: 09:30",
                InputType.TYPE_CLASS_DATETIME);
        EditText present = field("عدد الحاضرين",
                InputType.TYPE_CLASS_NUMBER);
        EditText absent = field("عدد الغائبين",
                InputType.TYPE_CLASS_NUMBER);
        EditText price = field("سعر التلميذ",
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText notes = field("ملاحظات",
                InputType.TYPE_CLASS_TEXT);

        date.setText(new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()).format(new Date()));

        l.addView(date);
        l.addView(start);
        l.addView(end);
        l.addView(present);
        l.addView(absent);
        l.addView(price);
        l.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل حصة - " + groupName)
                .setView(l)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    try {
                        int p = Integer.parseInt(
                                present.getText().toString().trim());
                        int a = Integer.parseInt(
                                absent.getText().toString().trim());
                        double cost = Double.parseDouble(
                                price.getText().toString().trim());

                        if (p < 0 || a < 0 || cost < 0) {
                            message("القيم يجب أن تكون موجبة");
                            return;
                        }

                        String d = date.getText().toString().trim();
                        String s = start.getText().toString().trim();
                        String e = end.getText().toString().trim();

                        if (d.isEmpty() || s.isEmpty() || e.isEmpty()) {
                            message("أكمل التاريخ والتوقيت");
                            return;
                        }

                        SQLiteDatabase db = helper.getWritableDatabase();

                        Cursor c = db.rawQuery(
                                "SELECT COALESCE(MAX(session_number),0)+1 " +
                                "FROM group_sessions WHERE group_id=?",
                                new String[]{String.valueOf(groupId)});

                        int number = 1;
                        if (c.moveToFirst()) number = c.getInt(0);
                        c.close();

                        ContentValues cv = new ContentValues();
                        cv.put("group_id", groupId);
                        cv.put("session_number", number);
                        cv.put("session_date", d);
                        cv.put("start_time", s);
                        cv.put("end_time", e);
                        cv.put("present_count", p);
                        cv.put("absent_count", a);
                        cv.put("price_per_student", cost);
                        cv.put("notes", notes.getText().toString().trim());
                        cv.put("created_at", now());

                        long result = db.insert(
                                "group_sessions", null, cv);

                        if (result == -1) {
                            message("تعذرت إضافة الحصة");
                        } else {
                            message("تم تسجيل الحصة بنجاح");
                            showSessions(groupId, groupName);
                        }

                    } catch (Exception ex) {
                        message("تحقق من الأعداد والسعر المدخل");
                    }
                }).show();
    }

    private void showSessions(long groupId, String groupName) {
        LinearLayout l = layout();

        l.addView(button("＋ إضافة حصة",
                () -> addSession(groupId, groupName)));

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT session_number, session_date, start_time, " +
                "end_time, present_count, absent_count, " +
                "price_per_student, notes " +
                "FROM group_sessions WHERE group_id=? " +
                "ORDER BY session_number DESC",
                new String[]{String.valueOf(groupId)});

        double total = 0;

        while (c.moveToNext()) {
            int number = c.getInt(0);
            String date = c.getString(1);
            String start = c.getString(2);
            String end = c.getString(3);
            int present = c.getInt(4);
            int absent = c.getInt(5);
            double price = c.getDouble(6);
            String note = c.getString(7);

            double income = present * price;
            total += income;

            String details =
                    "التاريخ: " + date +
                    "\nالتوقيت: " + start + " - " + end +
                    "\nالحاضرون: " + present +
                    "\nالغائبون: " + absent +
                    "\nسعر التلميذ: " + money(price) +
                    "\nدخل الحصة: " + money(income);

            if (note != null && !note.isEmpty()) {
                details += "\nملاحظات: " + note;
            }

            card(l, "الحصة رقم " + number, details, () -> {});
        }
        c.close();

        l.addView(text("مجموع مداخيل الحصص: " + money(total),
                18, navy, true));

        l.addView(button("العودة إلى الفوج",
                () -> showGroupMenu(groupId, groupName)));

        page("سجل الحصص", l);
    }

    private void showSummary(long groupId, String groupName) {
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT COUNT(*), " +
                "COALESCE(SUM(present_count * price_per_student),0), " +
                "COALESCE(SUM(present_count),0), " +
                "COALESCE(SUM(absent_count),0) " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)});

        int sessions = 0;
        double income = 0;
        int present = 0;
        int absent = 0;

        if (c.moveToFirst()) {
            sessions = c.getInt(0);
            income = c.getDouble(1);
            present = c.getInt(2);
            absent = c.getInt(3);
        }
        c.close();

        Cursor payments = db.rawQuery(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM group_payments WHERE group_id=?",
                new String[]{String.valueOf(groupId)});

        double paid = 0;
        if (payments.moveToFirst()) paid = payments.getDouble(0);
        payments.close();

        LinearLayout l = layout();

        card(l, "عدد الحصص", String.valueOf(sessions), () -> {});
        card(l, "مجموع الحاضرين", String.valueOf(present), () -> {});
        card(l, "مجموع الغائبين", String.valueOf(absent), () -> {});
        card(l, "دخل الحصص", money(income), () -> {});
        card(l, "المدفوعات المسجلة", money(paid), () -> {});

        l.addView(text(
                "ملاحظة: المدفوعات المسجلة لا تُطرح تلقائياً " +
                "من دخل الحصص حتى لا نفترض أنها مرتبطة به.",
                13, dark, false));

        l.addView(button("العودة إلى الفوج",
                () -> showGroupMenu(groupId, groupName)));

        page("الملخص المالي", l);
    }

    private String now() {
        return new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.getDefault()).format(new Date());
    }

    private String money(double value) {
        return String.format(Locale.getDefault(),
                "%,.2f دج", value);
    }
}
