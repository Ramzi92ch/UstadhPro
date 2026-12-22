
package com.ustadhpro.app;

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

public class IndividualManager {

    private final Context context;
    private final DatabaseHelper helper;
    private final long schoolId;
    private final String schoolName;

    private long studentId = -1;
    private String studentName = "";

    private final int navy = Color.rgb(18, 35, 75);
    private final int blue = Color.rgb(30, 64, 140);
    private final int gold = Color.rgb(210, 165, 65);
    private final int green = Color.rgb(35, 145, 95);
    private final int red = Color.rgb(190, 65, 65);
    private final int background = Color.rgb(245, 247, 252);
    private final int textColor = Color.rgb(45, 52, 65);

    public IndividualManager(Context context, long schoolId,
                             String schoolName) {
        this.context = context;
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.helper = new DatabaseHelper(context);
    }

    // =========================================
    // القائمة الرئيسية
    // =========================================

    public void showMenu() {
        LinearLayout layout = page();

        addHeader(layout, "الحصص الفردية", schoolName);

        addCard(layout, "➕ إضافة تلميذ",
                "تسجيل تلميذ جديد", this::addStudent);

        addCard(layout, "👨‍🎓 قائمة التلاميذ",
                "عرض ملفات التلاميذ والحصص", this::showStudents);

        addCard(layout, "📊 حوصلة الحصص الفردية",
                "إحصائيات الحصص والملخص المالي للمؤسسة",
                this::showSummaryMenu);

        showDialog(layout, "الحصص الفردية");
    }

    // =========================================
    // تصميم الواجهات
    // =========================================

    private LinearLayout page() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(15), dp(16), dp(15));
        layout.setBackgroundColor(background);
        return layout;
    }

    private void addHeader(LinearLayout parent,
                           String title, String subtitle) {

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER);
        header.setPadding(dp(15), dp(18), dp(15), dp(18));
        header.setBackground(round(navy, gold));

        TextView heading = text(title, 22, Color.WHITE, true);
        heading.setGravity(Gravity.CENTER);
        header.addView(heading);

        TextView sub = text(subtitle, 14, Color.WHITE, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(6), 0, 0);
        header.addView(sub);

        parent.addView(header);
        gap(parent, 12);
    }

    private void addCard(LinearLayout parent, String title,
                         String description, Runnable action) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(round(Color.WHITE, Color.rgb(225, 230, 240)));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(5), 0, dp(5));
        card.setLayoutParams(params);

        card.addView(text(title, 17, blue, true));

        TextView detail = text(description, 13, Color.GRAY, false);
        detail.setPadding(0, dp(5), 0, 0);
        card.addView(detail);

        card.setOnClickListener(v -> action.run());
        parent.addView(card);
    }

    private void addButton(LinearLayout parent,
                           String title, int color, Runnable action) {

        TextView button = text(title, 15, Color.WHITE, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), dp(13), dp(12), dp(13));
        button.setBackground(round(color, color));
        button.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(5), 0, dp(5));
        parent.addView(button, params);
    }

    private GradientDrawable round(int color, int stroke) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(15));
        bg.setStroke(dp(1), stroke);
        return bg;
    }

    private TextView text(String value, int size,
                          int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private EditText input(String hint) {
        EditText edit = new EditText(context);
        edit.setHint(hint);
        edit.setSingleLine(true);
        edit.setTextSize(15);
        return edit;
    }

    private EditText numberInput(String hint) {
        EditText edit = input(hint);
        edit.setInputType(InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_FLAG_DECIMAL);
        return edit;
    }

    private LinearLayout form() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(18), dp(8), dp(18), dp(8));
        return layout;
    }

    private void gap(LinearLayout parent, int height) {
        View view = new View(context);
        parent.addView(view,
                new LinearLayout.LayoutParams(1, dp(height)));
    }

    private int dp(float value) {
        return (int) (value * context.getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private void showDialog(LinearLayout layout, String title) {
        ScrollView scroll = new ScrollView(context);
        scroll.addView(layout);

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(scroll)
                .setNegativeButton("عودة", (d, w) -> showMenu())
                .show();
    }

    private void toast(String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }

    // =========================================
    // إضافة تلميذ
    // =========================================

    private void addStudent() {
        LinearLayout layout = form();

        EditText firstName = input("اسم التلميذ");
        EditText lastName = input("لقب التلميذ");
        EditText level = input("المستوى الدراسي");
        EditText phone = input("رقم هاتف ولي الأمر");
        EditText price = numberInput("السعر الافتراضي للحصة");

        layout.addView(firstName);
        layout.addView(lastName);
        layout.addView(level);
        layout.addView(phone);
        layout.addView(price);

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ")
                .setView(layout)
                .setPositiveButton("حفظ", (d, w) -> {

                    String first = firstName.getText().toString().trim();
                    String last = lastName.getText().toString().trim();

                    if (first.isEmpty() || last.isEmpty()) {
                        toast("أدخل الاسم واللقب");
                        return;
                    }

                    double sessionPrice;
                    try {
                        String value = price.getText().toString().trim();
                        sessionPrice = value.isEmpty()
                                ? 0 : Double.parseDouble(value);

                        if (sessionPrice < 0) {
                            toast("السعر غير صحيح");
                            return;
                        }
                    } catch (Exception e) {
                        toast("تحقق من السعر");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", first + " " + last);
                    values.put("level",
                            level.getText().toString().trim());
                    values.put("guardian_phone",
                            phone.getText().toString().trim());
                    values.put("phone",
                            phone.getText().toString().trim());
                    values.put("session_price", sessionPrice);

                    long result = helper.getWritableDatabase()
                            .insert("students", null, values);

                    toast(result > 0
                            ? "تمت إضافة التلميذ بنجاح"
                            : "تعذرت إضافة التلميذ");

                    if (result > 0) showStudents();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // قائمة التلاميذ
    // =========================================

    private void showStudents() {
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name FROM students " +
                "WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        LinearLayout layout = page();
        addHeader(layout, "قائمة التلاميذ", schoolName);

        addButton(layout, "➕ إضافة تلميذ جديد",
                blue, this::addStudent);

        int count = cursor.getCount();

        if (count == 0) {
            cursor.close();
            addEmpty(layout, "لا يوجد تلاميذ مسجلون");
        } else {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                String name = cursor.getString(1);

                addStudentCard(layout, id, name);
            }
            cursor.close();
        }

        showDialog(layout, "التلاميذ");
    }

    private void addStudentCard(LinearLayout parent,
                                long id, String name) {

        LinearLayout card = new LinearLayout(context);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackground(round(Color.WHITE,
                Color.rgb(225, 230, 240)));

        TextView open = text("👨‍🎓  " + name, 16, navy, true);
        open.setGravity(Gravity.CENTER_VERTICAL);
        open.setPadding(dp(5), dp(10), dp(5), dp(10));

        card.addView(open, new LinearLayout.LayoutParams(
                0, -2, 1));

        TextView settings = text("⚙️", 21, blue, true);
        settings.setGravity(Gravity.CENTER);
        settings.setPadding(dp(10), dp(8), dp(10), dp(8));
        card.addView(settings);

        open.setOnClickListener(v -> {
            studentId = id;
            studentName = name;
            showStudentProfile();
        });

        settings.setOnClickListener(v -> {
            studentId = id;
            studentName = name;
            showStudentSettings();
        });

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(5), 0, dp(5));
        parent.addView(card, params);
    }

    private void addEmpty(LinearLayout parent, String message) {
        TextView empty = text(message, 15, Color.GRAY, false);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(15), dp(25), dp(15), dp(25));
        parent.addView(empty);
    }

    // =========================================
    // إعدادات التلميذ
    // =========================================

    private void showStudentSettings() {
        String[] options = {
                "تعديل المستوى الدراسي",
                "تعديل رقم ولي الأمر",
                "حذف التلميذ"
        };

        new AlertDialog.Builder(context)
                .setTitle("إعدادات " + studentName)
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        verifyPin(() -> editStudentField("level",
                                "المستوى الدراسي"));
                    } else if (which == 1) {
                        verifyPin(() -> editStudentField(
                                "guardian_phone",
                                "رقم هاتف ولي الأمر"));
                    } else {
                        verifyPin(this::confirmDeleteStudent);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void editStudentField(String column, String label) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT " + column + " FROM students " +
                "WHERE id=? AND school_id=?",
                new String[]{
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                });

        String oldValue = "";
        if (cursor.moveToFirst()) {
            oldValue = safe(cursor.getString(0));
        }
        cursor.close();

        EditText edit = input(label);
        edit.setText(oldValue);

        new AlertDialog.Builder(context)
                .setTitle("تعديل " + label)
                .setView(edit)
                .setPositiveButton("حفظ", (d, w) -> {
                    ContentValues values = new ContentValues();
                    values.put(column,
                            edit.getText().toString().trim());

                    int result = helper.getWritableDatabase().update(
                            "students", values,
                            "id=? AND school_id=?",
                            new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            });

                    toast(result > 0
                            ? "تم حفظ التعديل"
                            : "تعذر حفظ التعديل");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDeleteStudent() {
        new AlertDialog.Builder(context)
                .setTitle("تأكيد حذف التلميذ")
                .setMessage("سيتم حذف التلميذ وجميع حصصه ودفعاته " +
                        "المرتبطة به نهائياً. هل تريد المتابعة؟")
                .setPositiveButton("حذف نهائياً", (d, w) -> {

                    int deleted = helper.getWritableDatabase().delete(
                            "students",
                            "id=? AND school_id=?",
                            new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            });

                    toast(deleted > 0
                            ? "تم حذف التلميذ وسجلاته المرتبطة"
                            : "تعذر حذف التلميذ");

                    showStudents();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // التحقق من PIN
    // =========================================

    private void verifyPin(Runnable action) {
        PinManager pinManager = new PinManager(context);

        if (!pinManager.hasPin()) {
            toast("يجب إعداد رمز PIN أولاً من إعدادات الحماية");
            return;
        }

        EditText pin = input("أدخل رمز PIN");
        pin.setInputType(InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD);

        new AlertDialog.Builder(context)
                .setTitle("التحقق من الحماية")
                .setView(pin)
                .setPositiveButton("تحقق", (d, w) -> {
                    if (pinManager.verifyPin(
                            pin.getText().toString())) {
                        action.run();
                    } else {
                        toast("رمز PIN غير صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // صفحة التلميذ وحصصه
    // =========================================

    private void showStudentProfile() {
        LinearLayout layout = page();

        addHeader(layout, studentName, schoolName);

        addButton(layout, "➕ إضافة حصة",
                blue, this::addSession);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, session_number, session_date, amount " +
                "FROM individual_sessions " +
                "WHERE student_id=? ORDER BY session_number DESC",
                new String[]{String.valueOf(studentId)}
        );

        if (cursor.getCount() == 0) {
            addEmpty(layout, "لم يتم تسجيل أي حصة بعد");
        } else {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                int number = cursor.getInt(1);
                String date = safe(cursor.getString(2));
                double amount = cursor.getDouble(3);

                addSessionCard(layout, id, number, date, amount);
            }
        }
        cursor.close();

        showDialog(layout, studentName);
    }

    private void addSessionCard(LinearLayout parent,
                                long id, int number,
                                String date, double amount) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(round(Color.WHITE,
                Color.rgb(225, 230, 240)));

        TextView title = text("📘 الحصة " + number,
                17, blue, true);

        TextView details = text(
                "التاريخ: " + date +
                "\nالمبلغ: " + money(amount),
                13, textColor, false);

        card.addView(title);
        gap(card, 5);
        card.addView(details);

        card.setOnClickListener(v -> showSessionDetails(id));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(5), 0, dp(5));
        parent.addView(card, params);
    }

    // =========================================
    // إضافة حصة
    // =========================================

    private void addSession() {
        int number = nextSessionNumber();

        LinearLayout layout = form();

        EditText date = input("تاريخ الحصة");
        EditText topic = input("موضوع الحصة");
        EditText amount = numberInput("سعر الحصة");
        EditText notes = input("ملاحظات");

        date.setText(today());

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT session_price FROM students WHERE id=?",
                new String[]{String.valueOf(studentId)}
        );

        if (cursor.moveToFirst()) {
            amount.setText(String.valueOf(cursor.getDouble(0)));
        }
        cursor.close();

        layout.addView(text("رقم الحصة: " + number,
                16, blue, true));
        layout.addView(date);
        layout.addView(topic);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("إضافة الحصة " + number)
                .setView(layout)
                .setPositiveButton("حفظ", (d, w) -> {

                    String topicValue =
                            topic.getText().toString().trim();

                    if (topicValue.isEmpty()) {
                        toast("أدخل موضوع الحصة");
                        return;
                    }

                    double value;
                    try {
                        value = Double.parseDouble(
                                amount.getText().toString().trim());

                        if (value < 0) {
                            toast("المبلغ غير صحيح");
                            return;
                        }
                    } catch (Exception e) {
                        toast("تحقق من مبلغ الحصة");
                        return;
                    }

                    String sessionDate =
                            date.getText().toString().trim();

                    if (sessionDate.isEmpty()) {
                        sessionDate = today();
                    }

                    ContentValues values = new ContentValues();
                    values.put("student_id", studentId);
                    values.put("session_number", number);
                    values.put("session_date", sessionDate);
                    values.put("start_time", "");
                    values.put("end_time", "");
                    values.put("amount", value);
                    values.put("notes",
                            packNotes(topicValue,
                                    notes.getText().toString().trim()));

                    long result = helper.getWritableDatabase()
                            .insert("individual_sessions", null, values);

                    toast(result > 0
                            ? "تم تسجيل الحصة بنجاح"
                            : "تعذر تسجيل الحصة");

                    if (result > 0) showStudentProfile();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private int nextSessionNumber() {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT COALESCE(MAX(session_number),0)+1 " +
                "FROM individual_sessions WHERE student_id=?",
                new String[]{String.valueOf(studentId)}
        );

        int number = 1;
        if (cursor.moveToFirst()) {
            number = cursor.getInt(0);
        }
        cursor.close();
        return number;
    }

    // =========================================
    // تفاصيل الحصة
    // =========================================

    private void showSessionDetails(long id) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT session_number, session_date, amount, notes " +
                "FROM individual_sessions " +
                "WHERE id=? AND student_id=?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(studentId)
                }
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            toast("الحصة غير موجودة");
            return;
        }

        int number = cursor.getInt(0);
        String date = safe(cursor.getString(1));
        double amount = cursor.getDouble(2);

        String[] parsed = unpackNotes(cursor.getString(3));
        cursor.close();

        String details =
                "رقم الحصة: " + number +
                "\nالتاريخ: " + date +
                "\nالموضوع: " + parsed[0] +
                "\nالمبلغ: " + money(amount) +
                "\nالملاحظات: " + parsed[1];

        new AlertDialog.Builder(context)
                .setTitle("الحصة " + number)
                .setMessage(details)
                .setPositiveButton("تعديل", (d, w) ->
                        verifyPin(() -> editSession(id)))
                .setNeutralButton("حذف", (d, w) ->
                        verifyPin(() -> confirmDeleteSession(id)))
                .setNegativeButton("عودة", null)
                .show();
    }

    // =========================================
    // تعديل الحصة
    // =========================================

    private void editSession(long id) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT session_number, session_date, amount, notes " +
                "FROM individual_sessions " +
                "WHERE id=? AND student_id=?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(studentId)
                }
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            toast("الحصة غير موجودة");
            return;
        }

        int number = cursor.getInt(0);
        String oldDate = safe(cursor.getString(1));
        double oldAmount = cursor.getDouble(2);
        String[] parsed = unpackNotes(cursor.getString(3));
        cursor.close();

        LinearLayout layout = form();

        EditText date = input("تاريخ الحصة");
        EditText topic = input("موضوع الحصة");
        EditText amount = numberInput("مبلغ الحصة");
        EditText notes = input("ملاحظات");

        date.setText(oldDate);
        topic.setText(parsed[0]);
        amount.setText(String.valueOf(oldAmount));
        notes.setText(parsed[1]);

        layout.addView(text("الحصة رقم " + number,
                15, blue, true));
        layout.addView(date);
        layout.addView(topic);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الحصة")
                .setView(layout)
                .setPositiveButton("حفظ التعديلات", (d, w) -> {
                    try {
                        String topicValue =
                                topic.getText().toString().trim();

                        if (topicValue.isEmpty()) {
                            toast("أدخل موضوع الحصة");
                            return;
                        }

                        double value = Double.parseDouble(
                                amount.getText().toString().trim());

                        if (value < 0) {
                            toast("المبلغ غير صحيح");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("session_date",
                                date.getText().toString().trim());
                        values.put("amount", value);
                        values.put("notes",
                                packNotes(topicValue,
                                        notes.getText().toString().trim()));

                        int updated = helper.getWritableDatabase().update(
                                "individual_sessions", values,
                                "id=? AND student_id=?",
                                new String[]{
                                        String.valueOf(id),
                                        String.valueOf(studentId)
                                });

                        toast(updated > 0
                                ? "تم تعديل الحصة"
                                : "تعذر تعديل الحصة");

                        if (updated > 0) showStudentProfile();

                    } catch (Exception e) {
                        toast("تحقق من البيانات المدخلة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // حذف الحصة
    // =========================================

    private void confirmDeleteSession(long id) {
        new AlertDialog.Builder(context)
                .setTitle("حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة نهائياً؟")
                .setPositiveButton("حذف", (d, w) -> {

                    int deleted = helper.getWritableDatabase().delete(
                            "individual_sessions",
                            "id=? AND student_id=?",
                            new String[]{
                                    String.valueOf(id),
                                    String.valueOf(studentId)
                            });

                    toast(deleted > 0
                            ? "تم حذف الحصة"
                            : "تعذر حذف الحصة");

                    showStudentProfile();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // حوصلة الحصص والملخص المالي
    // =========================================

    private void showSummaryMenu() {
        new AlertDialog.Builder(context)
                .setTitle("حوصلة الحصص الفردية")
                .setItems(new String[]{
                        "الحوصلة الإجمالية للمؤسسة",
                        "الحوصلة حسب فترة محددة"
                }, (d, which) -> {
                    if (which == 0) {
                        showSchoolSummary(null, null);
                    } else {
                        askPeriod();
                    }
                })
                .setNegativeButton("عودة", (d, w) -> showMenu())
                .show();
    }

    private void askPeriod() {
        LinearLayout layout = form();

        EditText from = input("من تاريخ: yyyy-MM-dd");
        EditText to = input("إلى تاريخ: yyyy-MM-dd");

        layout.addView(from);
        layout.addView(to);

        new AlertDialog.Builder(context)
                .setTitle("تحديد فترة الحوصلة")
                .setView(layout)
                .setPositiveButton("عرض الحوصلة", (d, w) -> {

                    String start = from.getText().toString().trim();
                    String end = to.getText().toString().trim();

                    if (start.isEmpty() || end.isEmpty()) {
                        toast("أدخل تاريخ البداية والنهاية");
                        return;
                    }

                    if (start.compareTo(end) > 0) {
                        toast("تاريخ البداية أكبر من تاريخ النهاية");
                        return;
                    }

                    showSchoolSummary(start, end);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSchoolSummary(String from, String to) {
        SQLiteDatabase db = helper.getReadableDatabase();

        String sessionCondition = "";
        String paymentCondition = "";

        if (from != null) {
            sessionCondition =
                    " AND ins.session_date>=? AND ins.session_date<=?";
            paymentCondition =
                    " AND ip.payment_date>=? AND ip.payment_date<=?";
        }

        String[] sessionArgs;
        String[] paymentArgs;

        if (from == null) {
            sessionArgs = new String[]{String.valueOf(schoolId)};
            paymentArgs = new String[]{String.valueOf(schoolId)};
        } else {
            sessionArgs = new String[]{
                    String.valueOf(schoolId), from, to
            };
            paymentArgs = new String[]{
                    String.valueOf(schoolId), from, to
            };
        }

        Cursor sessions = db.rawQuery(
                "SELECT COUNT(*), COUNT(DISTINCT ins.student_id), " +
                "COALESCE(SUM(ins.amount),0) " +
                "FROM individual_sessions ins " +
                "INNER JOIN students st ON st.id=ins.student_id " +
                "WHERE st.school_id=?" + sessionCondition,
                sessionArgs
        );

        int sessionCount = 0;
        int studentCount = 0;
        double due = 0;

        if (sessions.moveToFirst()) {
            sessionCount = sessions.getInt(0);
            studentCount = sessions.getInt(1);
            due = sessions.getDouble(2);
        }
        sessions.close();

        double paid = queryDouble(
                db,
                "SELECT COALESCE(SUM(ip.amount),0) " +
                "FROM individual_payments ip " +
                "INNER JOIN students st ON st.id=ip.student_id " +
                "WHERE st.school_id=?" + paymentCondition,
                paymentArgs
        );

        int totalStudents = queryInt(
                db,
                "SELECT COUNT(*) FROM students WHERE school_id=?",
                new String[]{String.valueOf(schoolId)}
        );

        double remaining = due - paid;

        LinearLayout layout = page();

        String period = from == null
                ? "الحوصلة الإجمالية"
                : "من " + from + " إلى " + to;

        addHeader(layout, "حوصلة الحصص الفردية", period);

        addFinancialCard(layout,
                "عدد التلاميذ المسجلين",
                String.valueOf(totalStudents), blue);

        addFinancialCard(layout,
                "عدد التلاميذ الذين لديهم حصص خلال الفترة",
                String.valueOf(studentCount), blue);

        addFinancialCard(layout,
                "العدد الإجمالي للحصص",
                String.valueOf(sessionCount), blue);

        addFinancialCard(layout,
                "إجمالي المستحقات",
                money(due), navy);

        addFinancialCard(layout,
                "إجمالي المبالغ المدفوعة",
                money(paid), green);

        addFinancialCard(layout,
                "المبلغ المتبقي",
                money(remaining),
                remaining > 0 ? red : green);

        TextView note = text(
                "ملاحظة: المستحقات محسوبة حسب تاريخ الحصة، " +
                "والمدفوعات حسب تاريخ الدفع.",
                12, Color.GRAY, false);

        note.setPadding(dp(5), dp(10), dp(5), dp(5));
        layout.addView(note);

        showDialog(layout, "الملخص المالي");
    }

    private double queryDouble(SQLiteDatabase db,
                               String sql, String[] args) {
        Cursor cursor = db.rawQuery(sql, args);
        double result = 0;
        if (cursor.moveToFirst()) result = cursor.getDouble(0);
        cursor.close();
        return result;
    }

    private int queryInt(SQLiteDatabase db,
                         String sql, String[] args) {
        Cursor cursor = db.rawQuery(sql, args);
        int result = 0;
        if (cursor.moveToFirst()) result = cursor.getInt(0);
        cursor.close();
        return result;
    }

    private void addFinancialCard(LinearLayout parent,
                                  String label, String value,
                                  int color) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        card.setBackground(round(Color.WHITE,
                Color.rgb(225, 230, 240)));

        TextView heading = text(label, 14, Color.GRAY, true);
        heading.setGravity(Gravity.CENTER);

        TextView amount = text(value, 21, color, true);
        amount.setGravity(Gravity.CENTER);

        card.addView(heading);
        gap(card, 5);
        card.addView(amount);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(5), 0, dp(5));
        parent.addView(card, params);
    }

    // =========================================
    // حفظ الموضوع والملاحظات معاً
    // دون إضافة أعمدة جديدة
    // =========================================

    private String packNotes(String topic, String notes) {
        return "[USTADHPRO_TOPIC]" + topic +
                "\n[USTADHPRO_NOTES]" + notes;
    }

    private String[] unpackNotes(String value) {
        String[] result = {"", safe(value)};

        if (value == null ||
                !value.startsWith("[USTADHPRO_TOPIC]")) {
            return result;
        }

        String content = value.substring(
                "[USTADHPRO_TOPIC]".length());

        String marker = "\n[USTADHPRO_NOTES]";
        int index = content.indexOf(marker);

        if (index >= 0) {
            result[0] = content.substring(0, index);
            result[1] = content.substring(
                    index + marker.length());
        } else {
            result[0] = content;
            result[1] = "";
        }

        return result;
    }

    // =========================================
    // أدوات مساعدة
    // =========================================

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault())
                .format(new Date());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String money(double value) {
        return String.format(Locale.getDefault(),
                "%.2f دج", value);
    }
}
