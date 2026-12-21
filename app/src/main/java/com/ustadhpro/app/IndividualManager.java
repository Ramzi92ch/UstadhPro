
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

    private final int navy = Color.rgb(18, 35, 65);
    private final int blue = Color.rgb(43, 91, 160);
    private final int gold = Color.rgb(218, 180, 95);
    private final int background = Color.rgb(245, 247, 251);
    private final int dark = Color.rgb(38, 48, 65);
    private final int gray = Color.rgb(115, 125, 140);

    private long studentId = -1;
    private String studentName = "";

    public IndividualManager(Context context, long schoolId,
                             String schoolName) {
        this.activity = (Activity) context;
        this.helper = new DatabaseHelper(context);
        this.schoolId = schoolId;
        this.schoolName = schoolName;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView text(String value, int size, int color,
                          boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private Button button(String value, int color,
                          View.OnClickListener listener) {
        Button btn = new Button(activity);
        btn.setText(value);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(14);
        btn.setAllCaps(false);
        btn.setBackground(shape(color, 22));
        btn.setPadding(18, 10, 18, 10);
        btn.setOnClickListener(listener);
        return btn;
    }

    private LinearLayout card() {
        LinearLayout layout = vertical();
        layout.setPadding(18, 16, 18, 16);
        layout.setBackground(shape(Color.WHITE, 22));

        return layout;
    }

    private TextView header(String title) {
        TextView view = text(title, 23, Color.WHITE, true);
        view.setPadding(20, 24, 20, 24);
        view.setBackground(shape(navy, 20));
        return view;
    }

    private EditText field(String hint, int inputType) {
        EditText edit = new EditText(activity);
        edit.setHint(hint);
        edit.setTextSize(15);
        edit.setSingleLine(true);
        edit.setInputType(inputType);
        edit.setPadding(15, 10, 15, 10);
        edit.setBackground(shape(background, 14));
        return edit;
    }

    private void space(LinearLayout layout, int height) {
        View view = new View(activity);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                1, height));
        layout.addView(view);
    }

    private void page(String title, View content) {
        LinearLayout root = vertical();
        root.setPadding(16, 18, 16, 18);
        root.setBackgroundColor(background);

        root.addView(header(title));

        space(root, 15);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(content);

        root.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1));

        activity.setContentView(root);
    }

    private void message(String value) {
        Toast.makeText(activity, value,
                Toast.LENGTH_SHORT).show();
    }

    private String money(double amount) {
        return String.format(Locale.US, "%.2f دج", amount);
    }

    private void addSpace(LinearLayout layout) {
        space(layout, 12);
    }

    public void showMenu() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        TextView subtitle = text(
                "إدارة التلاميذ والحصص الفردية",
                16, dark, true);
        layout.addView(subtitle);

        addSpace(layout);

        addMenuCard(layout, "إضافة تلميذ",
                "تسجيل تلميذ جديد",
                this::addStudent);

        addMenuCard(layout, "قائمة التلاميذ",
                "عرض وإدارة التلاميذ",
                this::showStudents);

        addMenuCard(layout, "الملخص المالي",
                "متابعة المداخيل والمدفوعات",
                this::showSummary);

        addSpace(layout);

        layout.addView(button("العودة إلى المؤسسات",
                navy,
                () -> new SchoolManager(activity).showSchools()));

        page("الحصص الفردية", layout);
    }

    private void addMenuCard(LinearLayout parent,
                             String title, String description,
                             Runnable action) {
        LinearLayout item = card();

        item.addView(text(title, 18, navy, true));
        space(item, 5);
        item.addView(text(description, 13, gray, false));

        item.setOnClickListener(v -> action.run());

        parent.addView(item);
        addSpace(parent);
    }

    public void addStudent() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        EditText name = field("اسم التلميذ",
                InputType.TYPE_CLASS_TEXT);

        EditText phone = field("رقم الهاتف",
                InputType.TYPE_CLASS_PHONE);

        EditText notes = field("ملاحظات",
                InputType.TYPE_CLASS_TEXT);

        layout.addView(name);
        addSpace(layout);
        layout.addView(phone);
        addSpace(layout);
        layout.addView(notes);
        addSpace(layout);

        layout.addView(button("حفظ التلميذ", blue, v -> {
            String student = name.getText().toString().trim();

            if (student.isEmpty()) {
                message("أدخل اسم التلميذ");
                return;
            }

            ContentValues values = new ContentValues();
            values.put("school_id", schoolId);
            values.put("name", student);
            values.put("phone",
                    phone.getText().toString().trim());
            values.put("notes",
                    notes.getText().toString().trim());

            long result = helper.getWritableDatabase().insert(
                    "students", null, values);

            if (result != -1) {
                message("تمت إضافة التلميذ بنجاح");
                showStudents();
            } else {
                message("تعذرت إضافة التلميذ");
            }
        }));

        page("إضافة تلميذ", layout);
    }

    public void showStudents() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.query(
                "students",
                new String[]{"id", "name", "phone"},
                "school_id=?",
                new String[]{String.valueOf(schoolId)},
                null, null, "name ASC");

        try {
            if (cursor.getCount() == 0) {
                layout.addView(text(
                        "لا يوجد تلاميذ مسجلون حالياً",
                        15, gray, false));
            }

            while (cursor.moveToNext()) {
                final long id = cursor.getLong(0);
                final String name = cursor.getString(1);
                final String phone = cursor.getString(2);

                LinearLayout item = card();

                item.addView(text(name, 18, navy, true));

                if (phone != null && !phone.isEmpty()) {
                    space(item, 5);
                    item.addView(text(phone, 13, gray, false));
                }

                space(item, 10);

                item.addView(button("فتح ملف التلميذ",
                        blue,
                        v -> {
                            studentId = id;
                            studentName = name;
                            showStudentMenu();
                        }));

                layout.addView(item);
                addSpace(layout);
            }
        } finally {
            cursor.close();
        }

        layout.addView(button("إضافة تلميذ جديد",
                blue, v -> addStudent()));

        addSpace(layout);

        layout.addView(button("رجوع",
                navy, v -> showMenu()));

        page("قائمة التلاميذ", layout);
    }

    private void showStudentMenu() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        layout.addView(text(
                "التلميذ: " + studentName,
                19, navy, true));

        addSpace(layout);

        addMenuCard(layout, "إضافة حصة",
                "تسجيل حصة فردية جديدة",
                this::addSession);

        addMenuCard(layout, "سجل الحصص",
                "عرض الحصص المسجلة",
                this::showSessions);

        addMenuCard(layout, "إضافة دفعة",
                "تسجيل المبلغ المدفوع",
                this::addPayment);

        addMenuCard(layout, "سجل المدفوعات",
                "عرض الدفعات السابقة",
                this::showPayments);

        addMenuCard(layout, "الملخص المالي",
                "حساب المستحقات والمدفوعات",
                this::showSummary);

        addMenuCard(layout, "تعديل بيانات التلميذ",
                "تغيير الاسم أو الهاتف أو الملاحظات",
                this::editStudent);

        addMenuCard(layout, "حذف التلميذ",
                "حذف ملف التلميذ وبياناته المرتبطة",
                this::confirmDeleteStudent);

        layout.addView(button("العودة إلى القائمة",
                navy, v -> showStudents()));

        page("ملف التلميذ", layout);
    }

    private void addSession() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        EditText date = field("التاريخ مثال 2026-12-21",
                InputType.TYPE_CLASS_DATETIME);

        EditText start = field("وقت البداية مثال 14:00",
                InputType.TYPE_CLASS_DATETIME);

        EditText end = field("وقت النهاية مثال 15:30",
                InputType.TYPE_CLASS_DATETIME);

        EditText amount = field("مبلغ الحصة بالدينار",
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        EditText notes = field("ملاحظات",
                InputType.TYPE_CLASS_TEXT);

        layout.addView(date);
        addSpace(layout);
        layout.addView(start);
        addSpace(layout);
        layout.addView(end);
        addSpace(layout);
        layout.addView(amount);
        addSpace(layout);
        layout.addView(notes);
        addSpace(layout);

        layout.addView(button("حفظ الحصة", blue, v -> {
            String sessionDate =
                    date.getText().toString().trim();
            String value =
                    amount.getText().toString().trim();

            if (sessionDate.isEmpty() || value.isEmpty()) {
                message("أدخل التاريخ ومبلغ الحصة");
                return;
            }

            double total;

            try {
                total = Double.parseDouble(value);
                if (total < 0) {
                    message("المبلغ غير صحيح");
                    return;
                }
            } catch (NumberFormatException e) {
                message("أدخل مبلغاً صحيحاً");
                return;
            }

            ContentValues values = new ContentValues();
            values.put("student_id", studentId);
            values.put("session_date", sessionDate);
            values.put("start_time",
                    start.getText().toString().trim());
            values.put("end_time",
                    end.getText().toString().trim());
            values.put("amount", total);
            values.put("notes",
                    notes.getText().toString().trim());

            long result = helper.getWritableDatabase().insert(
                    "individual_sessions", null, values);

            if (result != -1) {
                message("تم تسجيل الحصة بنجاح");
                showStudentMenu();
            } else {
                message("تعذر تسجيل الحصة");
            }
        }));

        page("إضافة حصة فردية", layout);
    }

    private void showSessions() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        Cursor cursor = helper.getReadableDatabase().query(
                "individual_sessions",
                new String[]{"id", "session_date",
                        "start_time", "end_time",
                        "amount", "notes"},
                "student_id=?",
                new String[]{String.valueOf(studentId)},
                null, null, "id DESC");

        double total = 0;

        try {
            if (cursor.getCount() == 0) {
                layout.addView(text(
                        "لا توجد حصص مسجلة",
                        15, gray, false));
            }

            while (cursor.moveToNext()) {
                String date = cursor.getString(1);
                String start = cursor.getString(2);
                String end = cursor.getString(3);
                double amount = cursor.getDouble(4);
                String notes = cursor.getString(5);

                total += amount;

                LinearLayout item = card();

                item.addView(text(date, 17, navy, true));
                space(item, 5);

                item.addView(text(
                        "الوقت: " + safe(start) + " - "
                                + safe(end),
                        13, gray, false));

                item.addView(text(
                        "المبلغ: " + money(amount),
                        15, blue, true));

                if (notes != null && !notes.isEmpty()) {
                    item.addView(text(notes, 13, gray, false));
                }

                layout.addView(item);
                addSpace(layout);
            }
        } finally {
            cursor.close();
        }

        LinearLayout summary = card();
        summary.addView(text(
                "مجموع الحصص: " + money(total),
                18, navy, true));

        layout.addView(summary);
        addSpace(layout);

        layout.addView(button("رجوع",
                navy, v -> showStudentMenu()));

        page("سجل الحصص", layout);
    }

    private void addPayment() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        EditText amount = field("المبلغ المدفوع",
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        EditText date = field("تاريخ الدفع مثال 2026-12-21",
                InputType.TYPE_CLASS_DATETIME);

        EditText notes = field("ملاحظات",
                InputType.TYPE_CLASS_TEXT);

        layout.addView(amount);
        addSpace(layout);
        layout.addView(date);
        addSpace(layout);
        layout.addView(notes);
        addSpace(layout);

        layout.addView(button("حفظ الدفعة", blue, v -> {
            String value = amount.getText().toString().trim();

            if (value.isEmpty()) {
                message("أدخل مبلغ الدفع");
                return;
            }

            double total;

            try {
                total = Double.parseDouble(value);

                if (total <= 0) {
                    message("يجب أن يكون المبلغ أكبر من صفر");
                    return;
                }
            } catch (NumberFormatException e) {
                message("المبلغ غير صحيح");
                return;
            }

            String paymentDate =
                    date.getText().toString().trim();

            if (paymentDate.isEmpty()) {
                message("أدخل تاريخ الدفع");
                return;
            }

            ContentValues values = new ContentValues();
            values.put("student_id", studentId);
            values.put("amount", total);
            values.put("payment_date", paymentDate);
            values.put("notes",
                    notes.getText().toString().trim());

            long result = helper.getWritableDatabase().insert(
                    "individual_payments", null, values);

            if (result != -1) {
                message("تم تسجيل الدفعة بنجاح");
                showStudentMenu();
            } else {
                message("تعذر تسجيل الدفعة");
            }
        }));

        page("إضافة دفعة", layout);
    }

    private void showPayments() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        Cursor cursor = helper.getReadableDatabase().query(
                "individual_payments",
                new String[]{"id", "amount",
                        "payment_date", "notes"},
                "student_id=?",
                new String[]{String.valueOf(studentId)},
                null, null, "id DESC");

        double total = 0;

        try {
            if (cursor.getCount() == 0) {
                layout.addView(text(
                        "لا توجد مدفوعات مسجلة",
                        15, gray, false));
            }

            while (cursor.moveToNext()) {
                final long paymentId = cursor.getLong(0);
                double amount = cursor.getDouble(1);
                String date = cursor.getString(2);
                String notes = cursor.getString(3);

                total += amount;

                LinearLayout item = card();

                item.addView(text(
                        money(amount), 18, blue, true));

                item.addView(text(
                        "التاريخ: " + safe(date),
                        13, gray, false));

                if (notes != null && !notes.isEmpty()) {
                    item.addView(text(notes, 13, gray, false));
                }

                space(item, 8);

                item.addView(button("حذف الدفعة",
                        Color.rgb(180, 55, 55),
                        v -> confirmDeletePayment(paymentId)));

                layout.addView(item);
                addSpace(layout);
            }
        } finally {
            cursor.close();
        }

        LinearLayout summary = card();
        summary.addView(text(
                "مجموع المدفوعات: " + money(total),
                17, navy, true));

        layout.addView(summary);
        addSpace(layout);

        layout.addView(button("رجوع",
                navy, v -> showStudentMenu()));

        page("سجل المدفوعات", layout);
    }

    private void confirmDeletePayment(long paymentId) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف الدفعة")
                .setMessage("هل تريد حذف هذه الدفعة؟")
                .setPositiveButton("حذف", (dialog, which) -> {
                    int deleted = helper.getWritableDatabase()
                            .delete(
                                    "individual_payments",
                                    "id=? AND student_id=?",
                                    new String[]{
                                            String.valueOf(paymentId),
                                            String.valueOf(studentId)
                                    });

                    if (deleted > 0) {
                        message("تم حذف الدفعة");
                    }

                    showPayments();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSummary() {
        double sessions = getSessionTotal();
        double payments = getPaymentTotal();
        double remaining = sessions - payments;

        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        addFinancialCard(layout, "مجموع الحصص",
                sessions, blue);

        addFinancialCard(layout, "مجموع المدفوعات",
                payments, Color.rgb(35, 135, 95));

        addFinancialCard(layout, "المبلغ المتبقي",
                remaining,
                remaining > 0
                        ? Color.rgb(190, 100, 45)
                        : Color.rgb(35, 135, 95));

        addSpace(layout);

        layout.addView(button("رجوع",
                navy, v -> showStudentMenu()));

        page("الملخص المالي", layout);
    }

    private void addFinancialCard(LinearLayout parent,
                                  String title,
                                  double amount,
                                  int color) {
        LinearLayout item = card();

        item.addView(text(title, 15, gray, true));
        space(item, 8);

        item.addView(text(
                money(amount), 23, color, true));

        parent.addView(item);
        addSpace(parent);
    }

    private double getSessionTotal() {
        return getTotal(
                "individual_sessions", "amount");
    }

    private double getPaymentTotal() {
        return getTotal(
                "individual_payments", "amount");
    }

    private double getTotal(String table, String column) {
        double total = 0;

        Cursor cursor = helper.getReadableDatabase().query(
                table,
                new String[]{"SUM(" + column + ")"},
                "student_id=?",
                new String[]{String.valueOf(studentId)},
                null, null, null);

        try {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                total = cursor.getDouble(0);
            }
        } finally {
            cursor.close();
        }

        return total;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private void editStudent() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 4, 4, 4);

        String oldName = "";
        String oldPhone = "";
        String oldNotes = "";

        Cursor cursor = helper.getReadableDatabase().query(
                "students",
                new String[]{"name", "phone", "notes"},
                "id=? AND school_id=?",
                new String[]{
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                },
                null, null, null);

        try {
            if (cursor.moveToFirst()) {
                oldName = safe(cursor.getString(0));
                oldPhone = safe(cursor.getString(1));
                oldNotes = safe(cursor.getString(2));
            }
        } finally {
            cursor.close();
        }

        EditText name = field("اسم التلميذ",
                InputType.TYPE_CLASS_TEXT);

        EditText phone = field("رقم الهاتف",
                InputType.TYPE_CLASS_PHONE);

        EditText notes = field("ملاحظات",
                InputType.TYPE_CLASS_TEXT);

        name.setText(oldName);
        phone.setText(oldPhone);
        notes.setText(oldNotes);

        layout.addView(name);
        addSpace(layout);
        layout.addView(phone);
        addSpace(layout);
        layout.addView(notes);
        addSpace(layout);

        layout.addView(button("حفظ التعديلات", blue, v -> {
            String newName =
                    name.getText().toString().trim();

            if (newName.isEmpty()) {
                message("اسم التلميذ مطلوب");
                return;
            }

            ContentValues values = new ContentValues();
            values.put("name", newName);
            values.put("phone",
                    phone.getText().toString().trim());
            values.put("notes",
                    notes.getText().toString().trim());

            int updated = helper.getWritableDatabase().update(
                    "students",
                    values,
                    "id=? AND school_id=?",
                    new String[]{
                            String.valueOf(studentId),
                            String.valueOf(schoolId)
                    });

            if (updated > 0) {
                studentName = newName;
                message("تم تحديث بيانات التلميذ");
                showStudentMenu();
            } else {
                message("لم يتم العثور على التلميذ");
            }
        }));

        page("تعديل بيانات التلميذ", layout);
    }

    private void confirmDeleteStudent() {
        new AlertDialog.Builder(activity)
                .setTitle("حذف التلميذ")
                .setMessage(
                        "سيتم حذف التلميذ والحصص والمدفوعات المرتبطة به. هل تريد المتابعة؟")
                .setPositiveButton("حذف", (dialog, which) -> {
                    int deleted = helper.getWritableDatabase()
                            .delete(
                                    "students",
                                    "id=? AND school_id=?",
                                    new String[]{
                                            String.valueOf(studentId),
                                            String.valueOf(schoolId)
                                    });

                    if (deleted > 0) {
                        message("تم حذف التلميذ");
                        studentId = -1;
                        studentName = "";
                        showStudents();
                    } else {
                        message("تعذر حذف التلميذ");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
