
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.InputFilter;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.content.ContentValues;

public class MainActivity extends AppCompatActivity {

    private DatabaseHelper helper;
    private PinManager pinManager;
    private LinearLayout layout;

    private int schoolId = -1;
    private int groupId = -1;
    private int studentId = -1;

    private String schoolName = "";
    private String groupName = "";

    private boolean authenticated = false;
    private boolean lockOnReturn = false;
    private boolean pinDialogShowing = false;

    private final String[] levels = {
            "ثانية متوسط",
            "ثالثة متوسط",
            "رابعة متوسط"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        helper = new DatabaseHelper(this);
        pinManager = new PinManager(this);

        showPinGate();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (lockOnReturn && authenticated) {
            authenticated = false;
            lockOnReturn = false;
            showPinGate();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();

        if (authenticated) {
            lockOnReturn = true;
        }
    }

    // =========================
    // حماية التطبيق PIN
    // =========================

    private void showPinGate() {

        if (pinDialogShowing || authenticated) {
            return;
        }

        pinDialogShowing = true;

        if (!pinManager.hasPin()) {
            createFirstPin();
        } else {
            enterPin();
        }
    }

    private EditText pinField(String hint) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );
        input.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(6)
        });
        return input;
    }

    private void createFirstPin() {

        EditText first = pinField("أدخل رمز PIN الجديد");
        EditText second = pinField("أعد إدخال الرمز للتأكيد");

        LinearLayout box = dialogBox(first, second);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("إنشاء رمز الحماية")
                .setMessage("أنشئ رمزاً سرياً مكوناً من 6 أرقام")
                .setView(box)
                .setPositiveButton("حفظ", null)
                .setCancelable(false)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String pin1 = first.getText().toString();
                        String pin2 = second.getText().toString();

                        if (!pin1.matches("[0-9]{6}")) {
                            toast("يجب أن يتكون الرمز من 6 أرقام");
                            return;
                        }

                        if (!pin1.equals(pin2)) {
                            toast("الرمزان غير متطابقين");
                            return;
                        }

                        if (pinManager.setPin(pin1)) {
                            authenticated = true;
                            pinDialogShowing = false;
                            dialog.dismiss();
                            toast("تم إنشاء رمز الحماية");
                            showSchools();
                        } else {
                            toast("تعذر إنشاء الرمز");
                        }
                    });
        });

        dialog.show();
    }

    private void enterPin() {

        EditText input = pinField("أدخل رمز PIN");

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Ustadh Pro")
                .setMessage("أدخل رمز الحماية للدخول")
                .setView(dialogBox(input))
                .setPositiveButton("دخول", null)
                .setCancelable(false)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String pin = input.getText().toString();

                        if (pinManager.verifyPin(pin)) {
                            authenticated = true;
                            pinDialogShowing = false;
                            dialog.dismiss();
                            showSchools();
                        } else {
                            input.setText("");
                            toast("رمز PIN غير صحيح");
                        }
                    });
        });

        dialog.show();
    }

    private void changePin() {

        EditText oldPin = pinField("رمز PIN الحالي");
        EditText newPin = pinField("رمز PIN الجديد");
        EditText confirmPin = pinField("تأكيد الرمز الجديد");

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("تغيير رمز الحماية")
                .setView(dialogBox(oldPin, newPin, confirmPin))
                .setPositiveButton("تغيير", null)
                .setNegativeButton("إلغاء", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String oldValue = oldPin.getText().toString();
                        String newValue = newPin.getText().toString();
                        String confirmValue = confirmPin.getText().toString();

                        if (!newValue.matches("[0-9]{6}")) {
                            toast("الرمز الجديد يجب أن يتكون من 6 أرقام");
                            return;
                        }

                        if (!newValue.equals(confirmValue)) {
                            toast("تأكيد الرمز غير مطابق");
                            return;
                        }

                        if (pinManager.changePin(oldValue, newValue)) {
                            toast("تم تغيير رمز الحماية");
                            dialog.dismiss();
                        } else {
                            toast("رمز PIN الحالي غير صحيح");
                        }
                    });
        });

        dialog.show();
    }

    // =========================
    // الواجهة العامة
    // =========================

    private void setupScreen(String title) {

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 24, 24, 24);

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(23);
        heading.setPadding(0, 10, 0, 25);

        layout.addView(heading);
        setContentView(layout);
    }

    private void addButton(String text, Runnable action) {

        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(v -> action.run());

        layout.addView(button);
    }

    private void addText(String text) {

        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(17);
        view.setPadding(5, 12, 5, 12);

        layout.addView(view);
    }

    private void showSchools() {

        setupScreen("Ustadh Pro\nالأستاذ شرفاوي رمزي للرياضيات");

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT id,name FROM schools",
                null
        );

        while (c.moveToNext()) {

            int id = c.getInt(0);
            String name = c.getString(1);

            addButton(name, () -> {
                schoolId = id;
                schoolName = name;
                showLevels();
            });
        }

        c.close();

        addButton("تغيير رمز الحماية PIN", this::changePin);
    }

    private void showLevels() {

        setupScreen(schoolName);

        for (String level : levels) {
            addButton(level, () -> showGroups(level));
        }

        addButton("الحصص الفردية", this::showIndividualStudents);
        addButton("رجوع", this::showSchools);
    }

    // =========================
    // الأفواج الجماعية
    // =========================

    private void showGroups(String level) {

        setupScreen(level);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,group_name FROM groups_table " +
                "WHERE school_id=? AND level=?",
                new String[]{
                        String.valueOf(schoolId),
                        level
                }
        );

        while (c.moveToNext()) {

            int id = c.getInt(0);
            String name = c.getString(1);

            addButton(name, () -> {
                groupId = id;
                groupName = name;
                showGroupDetails();
            });
        }

        c.close();

        addButton("إنشاء فوج جديد", () -> createGroup(level));
        addButton("رجوع", this::showLevels);
    }

    private void createGroup(String level) {

        EditText input = field("اسم الفوج", InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("إنشاء فوج جديد")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {

                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("أدخل اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", level);
                    values.put("group_name", name);

                    long result = helper.getWritableDatabase()
                            .insert("groups_table", null, values);

                    if (result != -1) {
                        toast("تم إنشاء الفوج");
                        showGroups(level);
                    } else {
                        toast("تعذر إنشاء الفوج");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showGroupDetails() {

        setupScreen(groupName);

        addButton("تسجيل حصة جماعية", this::addGroupSession);
        addButton("إضافة تلميذ", this::addStudent);
        addButton("قائمة التلاميذ", this::showGroupStudents);
        addButton("سجل الحصص والمداخيل", this::showGroupSessions);
        addButton("تسجيل مبلغ مدفوع", this::addGroupPayment);
        addButton("عرض المدفوعات", this::showGroupPayments);
        addButton("رجوع", this::showLevels);
    }

    private void addGroupSession() {

        EditText date = field("التاريخ (مثال 2026-12-20)", InputType.TYPE_CLASS_TEXT);
        EditText present = field("عدد الحاضرين", InputType.TYPE_CLASS_NUMBER);
        EditText price = field("سعر التلميذ بالدينار", InputType.TYPE_CLASS_NUMBER);
        EditText start = field("وقت البداية (اختياري)", InputType.TYPE_CLASS_TEXT);
        EditText end = field("وقت النهاية (اختياري)", InputType.TYPE_CLASS_TEXT);
        EditText notes = field("ملاحظات (اختياري)", InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("تسجيل حصة جماعية")
                .setView(dialogBox(date, present, price, start, end, notes))
                .setPositiveButton("حفظ", (d, w) -> {

                    try {

                        String sessionDate = date.getText().toString().trim();
                        int count = Integer.parseInt(present.getText().toString());
                        double amount = Double.parseDouble(price.getText().toString());

                        if (sessionDate.isEmpty() || count < 0 || amount < 0) {
                            toast("تحقق من البيانات");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("session_date", sessionDate);
                        values.put("present_count", count);
                        values.put("price_per_student", amount);
                        values.put("start_time", start.getText().toString());
                        values.put("end_time", end.getText().toString());
                        values.put("notes", notes.getText().toString());

                        long result = helper.getWritableDatabase()
                                .insert("group_sessions", null, values);

                        if (result != -1) {
                            toast("تم حفظ الحصة. المداخيل: " +
                                    (count * amount) + " دج");
                        } else {
                            toast("تعذر حفظ الحصة");
                        }

                    } catch (Exception e) {
                        toast("أدخل عدد الحاضرين والسعر بشكل صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void addStudent() {

        EditText input = field("اسم التلميذ", InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("إضافة تلميذ")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {

                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("أدخل اسم التلميذ");
                        return;
                    }

                    SQLiteDatabase db = helper.getWritableDatabase();

                    ContentValues student = new ContentValues();
                    student.put("school_id", schoolId);
                    student.put("name", name);

                    long id = db.insert("students", null, student);

                    if (id == -1) {
                        toast("تعذر إضافة التلميذ");
                        return;
                    }

                    ContentValues link = new ContentValues();
                    link.put("group_id", groupId);
                    link.put("student_id", id);

                    db.insert("group_students", null, link);

                    toast("تمت إضافة التلميذ");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showGroupStudents() {

        setupScreen("تلاميذ " + groupName);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT s.id,s.name FROM students s " +
                "INNER JOIN group_students gs ON s.id=gs.student_id " +
                "WHERE gs.group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        while (c.moveToNext()) {
            addText(c.getString(1));
        }

        c.close();

        addButton("رجوع", this::showGroupDetails);
    }

    private void showGroupSessions() {

        setupScreen("حصص " + groupName);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT session_date,present_count,price_per_student " +
                "FROM group_sessions WHERE group_id=? ORDER BY id DESC",
                new String[]{String.valueOf(groupId)}
        );

        double total = 0;

        while (c.moveToNext()) {

            String date = c.getString(0);
            int count = c.getInt(1);
            double price = c.getDouble(2);
            double income = count * price;

            total += income;

            addText(date +
                    "\nالحضور: " + count +
                    "\nسعر التلميذ: " + price +
                    "\nمداخيل الحصة: " + income + " دج");
        }

        c.close();

        addText("مجموع المداخيل: " + total + " دج");

        addButton("رجوع", this::showGroupDetails);
    }

    private void addGroupPayment() {

        EditText amount = field("المبلغ المدفوع بالدينار", InputType.TYPE_CLASS_NUMBER);
        EditText date = field("تاريخ الدفع", InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("تسجيل دفع")
                .setView(dialogBox(amount, date))
                .setPositiveButton("حفظ", (d, w) -> {

                    try {

                        double value = Double.parseDouble(amount.getText().toString());
                        String paymentDate = date.getText().toString().trim();

                        if (value <= 0 || paymentDate.isEmpty()) {
                            toast("تحقق من البيانات");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("amount", value);
                        values.put("payment_date", paymentDate);

                        long result = helper.getWritableDatabase()
                                .insert("group_payments", null, values);

                        if (result != -1) {
                            toast("تم تسجيل الدفع");
                        } else {
                            toast("تعذر تسجيل الدفع");
                        }

                    } catch (Exception e) {
                        toast("أدخل مبلغاً صحيحاً");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showGroupPayments() {

        setupScreen("مدفوعات " + groupName);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT payment_date,amount FROM group_payments " +
                "WHERE group_id=? ORDER BY id DESC",
                new String[]{String.valueOf(groupId)}
        );

        double total = 0;

        while (c.moveToNext()) {

            String date = c.getString(0);
            double amount = c.getDouble(1);

            total += amount;

            addText(date + " : " + amount + " دج");
        }

        c.close();

        addText("مجموع المدفوعات: " + total + " دج");

        addButton("رجوع", this::showGroupDetails);
    }

    // =========================
    // الحصص الفردية
    // =========================

    private void showIndividualStudents() {

        setupScreen("الحصص الفردية - " + schoolName);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,name FROM students WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        while (c.moveToNext()) {

            int id = c.getInt(0);
            String name = c.getString(1);

            addButton(name, () -> {
                studentId = id;
                showIndividualDetails(name);
            });
        }

        c.close();

        addButton("إضافة تلميذ جديد", this::addIndividualStudent);
        addButton("رجوع", this::showLevels);
    }

    private void addIndividualStudent() {

        EditText input = field("اسم التلميذ", InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("تلميذ جديد")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {

                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("أدخل اسم التلميذ");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", name);

                    long result = helper.getWritableDatabase()
                            .insert("students", null, values);

                    if (result != -1) {
                        toast("تمت إضافة التلميذ");
                        showIndividualStudents();
                    } else {
                        toast("تعذر إضافة التلميذ");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showIndividualDetails(String name) {

        setupScreen("التلميذ: " + name);

        addButton("تسجيل حصة فردية", this::addIndividualSession);
        addButton("تسجيل دفعة مالية", this::addIndividualPayment);
        addButton("السجل المالي", this::showIndividualHistory);
        addButton("رجوع", this::showIndividualStudents);
    }

    private void addIndividualSession() {

        EditText date = field("التاريخ", InputType.TYPE_CLASS_TEXT);
        EditText amount = field("مبلغ الحصة بالدينار", InputType.TYPE_CLASS_NUMBER);
        EditText notes = field("ملاحظات", InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("حصة فردية")
                .setView(dialogBox(date, amount, notes))
                .setPositiveButton("حفظ", (d, w) -> {

                    try {

                        String sessionDate = date.getText().toString().trim();
                        double value = Double.parseDouble(amount.getText().toString());

                        if (sessionDate.isEmpty() || value <= 0) {
                            toast("تحقق من البيانات");
                            return;
         }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("session_date", sessionDate);
                        values.put("amount", value);
                        values.put("notes", notes.getText().toString());

                        long result = helper.getWritableDatabase()
                                .insert("individual_sessions", null, values);

                        if (result != -1) {
                            toast("تم تسجيل الحصة");
                        } else {
                            toast("تعذر تسجيل الحصة");
                        }

                    } catch (Exception e) {
                        toast("أدخل مبلغاً صحيحاً");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void addIndividualPayment() {

        EditText amount = field("المبلغ المدفوع بالدينار", InputType.TYPE_CLASS_NUMBER);
        EditText date = field("تاريخ الدفع", InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("تسجيل دفعة")
                .setView(dialogBox(amount, date))
                .setPositiveButton("حفظ", (d, w) -> {

                    try {

                        double value = Double.parseDouble(amount.getText().toString());
                        String paymentDate = date.getText().toString().trim();

                        if (value <= 0 || paymentDate.isEmpty()) {
                            toast("تحقق من البيانات");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("student_id", studentId);
                        values.put("amount", value);
                        values.put("payment_date", paymentDate);

                        long result = helper.getWritableDatabase()
                                .insert("individual_payments", null, values);

                        if (result != -1) {
                            toast("تم تسجيل الدفعة");
                        } else {
                            toast("تعذر تسجيل الدفعة");
                        }

                    } catch (Exception e) {
                        toast("أدخل مبلغاً صحيحاً");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // يعرض الملخص المالي فقط دون تفاصيل تواريخ الدفعات
    private void showIndividualHistory() {

        setupScreen("السجل المالي");

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor sessions = db.rawQuery(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM individual_sessions WHERE student_id=?",
                new String[]{String.valueOf(studentId)}
        );

        double due = 0;

        if (sessions.moveToFirst()) {
            due = sessions.getDouble(0);
        }

        sessions.close();

        Cursor payments = db.rawQuery(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM individual_payments WHERE student_id=?",
                new String[]{String.valueOf(studentId)}
        );

        double paid = 0;

        if (payments.moveToFirst()) {
            paid = payments.getDouble(0);
        }

        payments.close();
        addText("مجموع المستحق: " + due + " دج");
        addText("مجموع المدفوع: " + paid + " دج");
        addText("المتبقي: " + (due - paid) + " دج");

        addButton("رجوع", () -> showIndividualDetails(""));
    }

    // =========================
    // أدوات مساعدة
    // =========================

    private EditText field(String hint, int type) {

        EditText input = new EditText(this);
        input.setHint(hint);
        input.setInputType(type);

        return input;
    }

    private LinearLayout dialogBox(EditText... fields) {

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(25, 10, 25, 5);

        for (EditText field : fields) {
            box.addView(field);
        }

        return box;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
