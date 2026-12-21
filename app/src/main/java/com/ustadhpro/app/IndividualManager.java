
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
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class IndividualManager {

    private final Activity activity;
    private final DatabaseHelper helper;
    private final long schoolId;
    private final String schoolName;

    private final int navy = Color.rgb(20, 39, 68);
    private final int blue = Color.rgb(49, 91, 145);
    private final int gold = Color.rgb(211, 177, 105);
    private final int background = Color.rgb(244, 246, 250);
    private final int dark = Color.rgb(38, 48, 65);
    private final int green = Color.rgb(38, 125, 91);
    private final int red = Color.rgb(190, 65, 65);

    private long studentId = -1;
    private String studentName = "";

    public IndividualManager(Context context,
                             long schoolId,
                             String schoolName) {
        this.activity = (Activity) context;
        this.helper = new DatabaseHelper(context);
        this.schoolId = schoolId;
        this.schoolName = schoolName;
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
        c.setBackground(shape(Color.WHITE, 20));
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

    private String money(double amount) {
        return String.format(Locale.US, "%.2f دج", amount);
    }

    public void showMenu() {
        LinearLayout root = vertical();
        header(root, schoolName + " • التلاميذ الفرديون");

        LinearLayout body = vertical();
        body.setPadding(18, 22, 18, 25);

        TextView title = text(
                "إدارة الدروس الفردية", 22, navy);
        title.setTypeface(null, Typeface.BOLD);

        body.addView(title);
        body.addView(text(
                "متابعة التلاميذ والحصص والمدفوعات",
                13, Color.GRAY));

        space(body, 20);

        addMenuCard(body,
                "قائمة التلاميذ",
                "عرض وإدارة التلاميذ المسجلين",
                "فتح القائمة",
                blue,
                this::showStudents);

        addMenuCard(body,
                "إضافة تلميذ",
                "تسجيل تلميذ فردي جديد",
                "إضافة الآن",
                navy,
                this::addStudent);

        Button back = button("العودة إلى المؤسسات", navy);
        body.addView(back);
        back.setOnClickListener(v ->
                new SchoolManager(activity).showSchools());

        root.addView(body);
        page(root);
    }

    private void addMenuCard(LinearLayout body,
                             String title,
                             String description,
                             String action,
                             int color,
                             Runnable callback) {

        LinearLayout c = card();

        TextView t = text(title, 19, navy);
        t.setTypeface(null, Typeface.BOLD);

        c.addView(t);
        c.addView(text(description, 13, Color.GRAY));

        space(c, 10);

        Button b = button(action, color);
        c.addView(b);
        b.setOnClickListener(v -> callback.run());

        body.addView(c);
        space(body, 14);
    }

    private void addStudent() {
        EditText name = field("اسم التلميذ");
        EditText phone = field("رقم الهاتف");
        EditText notes = field("ملاحظات");

        phone.setInputType(InputType.TYPE_CLASS_PHONE);

        LinearLayout box = vertical();
        box.setPadding(20, 8, 20, 5);

        box.addView(name);
        box.addView(phone);
        box.addView(notes);

        new AlertDialog.Builder(activity)
                .setTitle("إضافة تلميذ فردي")
                .setView(box)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String value =
                            name.getText().toString().trim();

                    if (value.isEmpty()) {
                        message("أدخل اسم التلميذ");
                        return;
                    }

                    ContentValues cv = new ContentValues();
                    cv.put("school_id", schoolId);
                    cv.put("name", value);
                    cv.put("phone",
                            phone.getText().toString().trim());
                    cv.put("notes",
                            notes.getText().toString().trim());

                    SQLiteDatabase db =
                            helper.getWritableDatabase();

                    long result = db.insert(
                            "students", null, cv);

                    db.close();

                    if (result == -1) {
                        message("تعذر إضافة التلميذ");
                        return;
                    }

                    showStudents();
                    message("تمت إضافة التلميذ بنجاح");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showStudents() {
        LinearLayout root = vertical();
        header(root, schoolName + " • قائمة التلاميذ");

        LinearLayout body = vertical();
        body.setPadding(18, 20, 18, 25);

        TextView title = text("التلاميذ الفرديون", 22, navy);
        title.setTypeface(null, Typeface.BOLD);
        body.addView(title);

        space(body, 15);

        Button add = button("+ إضافة تلميذ", blue);
        body.addView(add);
        add.setOnClickListener(v -> addStudent());

        space(body, 18);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT id,name,phone FROM students " +
                "WHERE school_id=? ORDER BY name COLLATE NOCASE",
                new String[]{String.valueOf(schoolId)});

        if (c.getCount() == 0) {
            TextView empty = text(
                    "لا يوجد تلاميذ مسجلون بعد.",
                    15, Color.GRAY);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(5, 35, 5, 35);
            body.addView(empty);
        }

        while (c.moveToNext()) {
            long id = c.getLong(0);
            String name = c.getString(1);
            String phone = c.getString(2);

            LinearLayout item = card();

            TextView student = text(name, 19, navy);
            student.setTypeface(null, Typeface.BOLD);

            item.addView(student);

            if (phone != null && !phone.trim().isEmpty()) {
                item.addView(text(
                        "الهاتف: " + phone, 13, Color.GRAY));
            }

            space(item, 12);

            Button open = button("إدارة التلميذ", navy);
            item.addView(open);

            open.setOnClickListener(v -> {
                studentId = id;
                studentName = name;
                showStudentMenu();
            });

            body.addView(item);
            space(body, 12);
        }

        c.close();
        db.close();

        Button back = button("العودة إلى القائمة", navy);
        body.addView(back);
        back.setOnClickListener(v -> showMenu());

        root.addView(body);
        page(root);
    }

    private void showStudentMenu() {
        LinearLayout root = vertical();
        header(root, schoolName + " • " + studentName);

        LinearLayout body = vertical();
        body.setPadding(18, 20, 18, 25);

        TextView title = text(studentName, 23, navy);
        title.setTypeface(null, Typeface.BOLD);

        body.addView(title);
        body.addView(text("إدارة الملف الفردي", 13, Color.GRAY));

        space(body, 20);

        addMenuCard(body,
                "تسجيل حصة جديدة",
                "تسجيل تاريخ الحصة ومبلغها",
                "تسجيل حصة",
                blue,
                this::addSession);

        addMenuCard(body,
                "سجل الحصص",
                "عرض جميع الحصص المسجلة",
                "عرض السجل",
                navy,
                this::showSessions);

        addMenuCard(body,
                "تسجيل دفعة",
                "تسجيل المبالغ المدفوعة",
                "إضافة دفعة",
                blue,
                this::addPayment);

        addMenuCard(body,
                "سجل المدفوعات",
                "متابعة جميع الدفعات",
                "عرض المدفوعات",
                navy,
                this::showPayments);

        addMenuCard(body,
                "الملخص المالي",
                "مجموع الحصص والمدفوعات والرصيد",
                "عرض الملخص",
                green,
                this::showSummary);

        addMenuCard(body,
                "تعديل بيانات التلميذ",
                "تحديث الاسم والهاتف والملاحظات",
                "تعديل البيانات",
                blue,
                this::editStudent);

        LinearLayout actions = vertical();

        Button delete = button("حذف التلميذ", red);
        actions.addView(delete);
        delete.setOnClickListener(v -> confirmDeleteStudent());

        body.addView(actions);
        space(body, 12);

        Button back = button("العودة إلى التلاميذ", navy);
        body.addView(back);
        back.setOnClickListener(v -> showStudents());

        root.addView(body);
        page(root);
    }

    private void addSession() {
        EditText date = field("التاريخ YYYY-MM-DD");
        EditText start = field("وقت البداية");
        EditText end = field("وقت النهاية");
        EditText amount = field("مبلغ الحصة بالدينار");
        EditText notes = field("ملاحظات");

        amount.setInputType(InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_FLAG_DECIMAL);

        LinearLayout box = vertical();
        box.setPadding(20, 8, 20, 5);

        box.addView(date);
        box.addView(start);
        box.addView(end);
        box.addView(amount);
        box.addView(notes);

        new AlertDialog.Builder(activity)
                .setTitle("تسجيل حصة فردية")
                .setView(box)
                .setPositiveButton("حفظ الحصة", (dialog, which) -> {
                    try {
                        String day =
                                date.getText().toString().trim();

                        String amountText =
                                amount.getText().toString().trim();

                        double value =
                                Double.parseDouble(amountText);

                        if (!day.matches("\\d{4}-\\d{2}-\\d{2}")
                                || value < 0) {
                            message("تحقق من التاريخ والمبلغ");
                            return;
                        }

                        ContentValues cv = new ContentValues();
                        cv.put("student_id", studentId);
                        cv.put("session_date", day);
                        cv.put("start_time",
                                start.getText().toString().trim());
                        cv.put("end_time",
                                end.getText().toString().trim());
                        cv.put("amount", value);
                        cv.put("notes",
                                notes.getText().toString().trim());

                        SQLiteDatabase db =
                                helper.getWritableDatabase();

                        long result = db.insert(
                                "individual_sessions", null, cv);

                        db.close();

                        if (result == -1) {
                            message("تعذر حفظ الحصة");
                            return;
                        }

                        showStudentMenu();
                        message("تم حفظ الحصة بنجاح");

                    } catch (Exception e) {
                        message("أدخل المبلغ بشكل صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSessions() {
        LinearLayout root = vertical();
        header(root, "سجل حصص " + studentName);

        LinearLayout body = vertical();
        body.setPadding(18, 20, 18, 25);

        double total = getSessionTotal();

        LinearLayout summary = card();
        summary.addView(text("إجمالي قيمة الحصص", 14, Color.GRAY));

        TextView totalText = text(
                money(total), 23, blue);
        totalText.setTypeface(null, Typeface.BOLD);

        summary.addView(totalText);
        body.addView(summary);

        space(body, 18);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT id,session_date,start_time,end_time," +
                "amount,notes FROM individual_sessions " +
                "WHERE student_id=? ORDER BY session_date DESC,id DESC",
                new String[]{String.valueOf(studentId)});

        if (c.getCount() == 0) {
            TextView empty = text(
                    "لا توجد حصص مسجلة لهذا التلميذ.",
                    15, Color.GRAY);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(5, 30, 5, 30);
            body.addView(empty);
        }

        while (c.moveToNext()) {
            String date = c.getString(1);
            String start = c.getString(2);
            String end = c.getString(3);
            double amount = c.getDouble(4);
            String notes = c.getString(5);

            LinearLayout item = card();

            TextView value = text(
                    money(amount), 19, blue);
            value.setTypeface(null, Typeface.BOLD);

            item.addView(value);
            item.addView(text("التاريخ: " + date, 14, dark));

            if (start != null && !start.isEmpty()) {
                item.addView(text("البداية: " + start, 13, dark));
            }

            if (end != null && !end.isEmpty()) {
                item.addView(text("النهاية: " + end, 13, dark));
            }

            if (notes != null && !notes.trim().isEmpty()) {
                item.addView(text(
                        "ملاحظات: " + notes, 13, Color.GRAY));
            }

            body.addView(item);
            space(body, 12);
        }

        c.close();
        db.close();

        Button back = button("العودة إلى التلميذ", navy);
        body.addView(back);
        back.setOnClickListener(v -> showStudentMenu());

        root.addView(body);
        page(root);
    }

    private void addPayment() {
        EditText amount = field("مبلغ الدفعة بالدينار");
        EditText date = field("تاريخ الدفع YYYY-MM-DD");
        EditText notes = field("ملاحظات");

        amount.setInputType(InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_FLAG_DECIMAL);

        LinearLayout box = vertical();
        box.setPadding(20, 8, 20, 5);

        box.addView(amount);
        box.addView(date);
        box.addView(notes);

        new AlertDialog.Builder(activity)
                .setTitle("تسجيل دفعة فردية")
                .setView(box)
                .setPositiveButton("حفظ الدفعة", (dialog, which) -> {
                    try {
                        double value = Double.parseDouble(
                                amount.getText().toString().trim());

                        String day =
                                date.getText().toString().trim();

                        if (value <= 0 ||
                                !day.matches("\\d{4}-\\d{2}-\\d{2}")) {
                            message("تحقق من المبلغ والتاريخ");
                            return;
                        }

                        ContentValues cv = new ContentValues();
                        cv.put("student_id", studentId);
                        cv.put("amount", value);
                        cv.put("payment_date", day);
                        cv.put("notes",
                                notes.getText().toString().trim());

                        SQLiteDatabase db =
                                helper.getWritableDatabase();

                        long result = db.insert(
                                "individual_payments", null, cv);

                        db.close();

                        if (result == -1) {
                            message("تعذر حفظ الدفعة");
                            return;
                        }

                        showStudentMenu();
                        message("تم تسجيل الدفعة بنجاح");

                    } catch (Exception e) {
                        message("أدخل المبلغ بشكل صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showPayments() {
        LinearLayout root = vertical();
        header(root, "مدفوعات " + studentName);

        LinearLayout body = vertical();
        body.setPadding(18, 20, 18, 25);

        LinearLayout summary = card();
        summary.addView(text("إجمالي المدفوعات", 14, Color.GRAY));

        TextView total = text(
                money(getPaymentTotal()), 23, green);
        total.setTypeface(null, Typeface.BOLD);

        summary.addView(total);
        body.addView(summary);

        space(body, 18);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT id,amount,payment_date,notes " +
                "FROM individual_payments WHERE student_id=? " +
                "ORDER BY payment_date DESC,id DESC",
                new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            });

                    db.close();

                    if (result > 0) {
                        message("تم حذف التلميذ");
                        showStudents();
                    } else {
                        message("تعذر حذف التلميذ");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}

