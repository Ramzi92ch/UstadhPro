

package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class IndividualManager {

    private final Context context;
    private final DatabaseHelper helper;
    private final long schoolId;
    private final String schoolName;
    private long studentId = -1;

    private final int navy = Color.rgb(22, 38, 65);
    private final int gold = Color.rgb(205, 165, 75);

    public IndividualManager(Context context, long schoolId,
                             String schoolName) {
        this.context = context;
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        helper = new DatabaseHelper(context);
    }

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date());
    }

    private LinearLayout layout() {
        LinearLayout l = new LinearLayout(context);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(24, 20, 24, 20);
        l.setBackgroundColor(Color.rgb(245, 247, 250));
        return l;
    }

    private TextView title(String text) {
        TextView t = new TextView(context);
        t.setText(text);
        t.setTextSize(22);
        t.setTextColor(navy);
        t.setGravity(Gravity.CENTER);
        t.setPadding(5, 20, 5, 20);
        t.setTypeface(null, 1);
        return t;
    }

    private Button button(String text, LinearLayout box,
                          Runnable action) {
        Button b = new Button(context);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(navy)
        );
        box.addView(b);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private EditText field(String hint) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setSingleLine(true);
        return e;
    }

    private void screen(String heading, LinearLayout box) {
        box.addView(title(heading));
        ScrollView scroll = new ScrollView(context);
        scroll.addView(box);
        ((Activity) context).setContentView(scroll);
    }

    private void message(String text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }

    public void showMenu() {
        LinearLayout box = layout();

        button("إضافة تلميذ فردي", box, this::addStudent);
        button("قائمة التلاميذ", box, this::showStudents);

        screen("الدروس الفردية\n" + schoolName, box);
    }

    private void addStudent() {
        EditText name = field("اسم التلميذ");
        EditText phone = field("رقم الهاتف");
        EditText notes = field("ملاحظات");

        LinearLayout form = layout();
        form.addView(name);
        form.addView(phone);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ")
                .setView(form)
                .setPositiveButton("حفظ", (d, w) -> {
                    String n = name.getText().toString().trim();

                    if (n.isEmpty()) {
                        message("أدخل اسم التلميذ");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", n);
                    values.put("phone", phone.getText().toString());
                    values.put("notes", notes.getText().toString());
                    values.put("created_at", today());

                    long result = helper.getWritableDatabase()
                            .insert("students", null, values);

                    if (result != -1) {
                        message("تمت إضافة التلميذ");
                        showStudents();
                    } else {
                        message("تعذرت الإضافة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showStudents() {
        LinearLayout box = layout();

        button("إضافة تلميذ جديد", box, this::addStudent);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,name,phone FROM students " +
                "WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        if (c.getCount() == 0) {
            box.addView(title("لا يوجد تلاميذ حالياً"));
        }

        while (c.moveToNext()) {
            long id = c.getLong(0);
            String name = c.getString(1);
            String phone = c.getString(2);

            Button b = new Button(context);
            b.setText(name + "\n" +
                    (phone == null ? "" : phone));
            box.addView(b);

            b.setOnClickListener(v -> {
                studentId = id;
                showStudentMenu(name);
            });
        }

        c.close();

        button("رجوع", box, this::showMenu);
        screen("قائمة التلاميذ", box);
    }

    private void showStudentMenu(String name) {
        LinearLayout box = layout();

        box.addView(title(name));

        button("إضافة حصة", box, this::addSession);
        button("سجل الحصص", box, this::showSessions);
        button("تسجيل دفعة", box, this::addPayment);
        button("الملخص المالي", box, this::showSummary);
        button("تعديل اسم التلميذ", box,
                () -> editStudent(name));
        button("حذف التلميذ", box,
                () -> deleteStudent(name));
        button("رجوع", box, this::showStudents);

        screen("إدارة التلميذ", box);
    }

    private void addSession() {
        EditText date = field("التاريخ YYYY-MM-DD");
        EditText start = field("وقت البداية");
        EditText end = field("وقت النهاية");
        EditText amount = field("مبلغ الحصة");
        EditText notes = field("ملاحظات");

        date.setText(today());

        LinearLayout form = layout();
        form.addView(date);
        form.addView(start);
        form.addView(end);
        form.addView(amount);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("إضافة حصة فردية")
                .setView(form)
                .setPositiveButton("حفظ", (d, w) -> {
                    try {
                        double value = Double.parseDouble(
                                amount.getText().toString().trim()
                        );

                        if (value < 0 || date.getText().toString().trim().isEmpty()) {
                            message("تحقق من التاريخ والمبلغ");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("session_date",
                                date.getText().toString().trim());
                        values.put("start_time",
                                start.getText().toString().trim());
                        values.put("end_time",
                                end.getText().toString().trim());
                        values.put("amount", value);
                        values.put("notes",
                                notes.getText().toString().trim());
                        values.put("created_at", today());

                        helper.getWritableDatabase().insert(
                                "individual_sessions", null, values
                        );

                        message("تم تسجيل الحصة");
                    } catch (Exception e) {
                        message("أدخل مبلغاً صحيحاً");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSessions() {
        LinearLayout box = layout();

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,session_date,start_time,end_time,amount " +
                "FROM individual_sessions WHERE student_id=? " +
                "ORDER BY id DESC",
                new String[]{String.valueOf(studentId)}
        );

        double total = 0;

        while (c.moveToNext()) {
            long id = c.getLong(0);
            String date = c.getString(1);
            String start = c.getString(2);
            String end = c.getString(3);
            double amount = c.getDouble(4);

            total += amount;

            Button b = new Button(context);
            b.setText(date + "\n" + start + " - " + end +
                    "\nالمبلغ: " + amount);
            box.addView(b);

            b.setOnClickListener(v -> {
                new AlertDialog.Builder(context)
                        .setTitle("حذف الحصة؟")
                        .setMessage("هل تريد حذف هذه الحصة؟")
                        .setPositiveButton("حذف", (a, w) -> {
                            helper.getWritableDatabase().delete(
                                    "individual_sessions", "id=?",
                                    new String[]{String.valueOf(id)}
                            );
                            showSessions();
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            });
        }

        c.close();

        box.addView(title("مجموع الحصص: " + total));
        button("رجوع", box,
                () -> showStudentMenu("التلميذ"));

        screen("سجل الحصص", box);
    }

    private void addPayment() {
        EditText amount = field("مبلغ الدفعة");
        EditText date = field("تاريخ الدفعة");
        EditText notes = field("ملاحظات");
        date.setText(today());

        LinearLayout form = layout();
        form.addView(amount);
        form.addView(date);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة")
                .setView(form)
                .setPositiveButton("حفظ", (d, w) -> {
                    try {
                        double value = Double.parseDouble(
                                amount.getText().toString().trim()
                        );

                        if (value <= 0) {
                            message("يجب أن يكون المبلغ أكبر من صفر");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("amount", value);
                        values.put("payment_date",
                                date.getText().toString().trim());
                        values.put("notes",
                                notes.getText().toString().trim());
                        values.put("created_at", today());

                        helper.getWritableDatabase().insert(
                                "individual_payments", null, values
                        );

                        message("تم تسجيل الدفعة");
                        showSummary();
                    } catch (Exception e) {
                        message("أدخل مبلغاً صحيحاً");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSummary() {
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor sessions = db.rawQuery(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM individual_sessions WHERE student_id=?",
                new String[]{String.valueOf(studentId)}
        );

        double earned = 0;
        if (sessions.moveToFirst()) earned = sessions.getDouble(0);
        sessions.close();

        Cursor payments = db.rawQuery(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM individual_payments WHERE student_id=?",
                new String[]{String.valueOf(studentId)}
        );

        double paid = 0;
        if (payments.moveToFirst()) paid = payments.getDouble(0);
        payments.close();

        LinearLayout box = layout();
        box.addView(title("مجموع الحصص: " + earned));
        box.addView(title("مجموع المدفوعات: " + paid));
        box.addView(title("الرصيد المتبقي: " + (earned - paid)));

        button("رجوع", box,
                () -> showStudentMenu("التلميذ"));

        screen("الملخص المالي", box);
    }

    private void editStudent(String oldName) {
        EditText name = field("الاسم الجديد");
        name.setText(oldName);

        new AlertDialog.Builder(context)
                .setTitle("تعديل التلميذ")
                .setView(name)
                .setPositiveButton("حفظ", (d, w) -> {
                    String n = name.getText().toString().trim();

                    if (n.isEmpty()) return;

                    ContentValues values = new ContentValues();
                    values.put("name", n);

                    helper.getWritableDatabase().update(
                            "students", values, "id=?",
                            new String[]{String.valueOf(studentId)}
                    );

                    message("تم التعديل");
                    showStudentMenu(n);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void deleteStudent(String name) {
        new AlertDialog.Builder(context)
                .setTitle("حذف التلميذ")
                .setMessage("سيتم حذف حصصه ومدفوعاته أيضاً. هل أنت متأكد؟")
                .setPositiveButton("حذف", (d, w) -> {
                    helper.getWritableDatabase().delete(
                            "students", "id=?",
                            new String[]{String.valueOf(studentId)}
                    );

                    message("تم حذف التلميذ");
                    showStudents();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
