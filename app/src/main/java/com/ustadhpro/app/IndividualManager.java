Java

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
import android.util.Base64;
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
    private final PinManager pinManager;

    private final long schoolId;
    private final String schoolName;

    private long studentId;
    private String studentName = "";

    private static final int NAVY = Color.rgb(18, 37, 70);
    private static final int BLUE = Color.rgb(35, 91, 170);
    private static final int GOLD = Color.rgb(195, 151, 61);
    private static final int GREEN = Color.rgb(35, 145, 85);
    private static final int RED = Color.rgb(190, 65, 65);
    private static final int BG = Color.rgb(245, 247, 251);
    private static final int TEXT = Color.rgb(40, 48, 60);

    private static final String MARKER = "[[USTADHPRO_SESSION_V1]]";

    public IndividualManager(Context context) {
        this(context, 0, "");
    }

    public IndividualManager(Context context, long schoolId, String schoolName) {
        this.context = context;
        this.helper = new DatabaseHelper(context);
        this.pinManager = new PinManager(context);
        this.schoolId = schoolId;
        this.schoolName = schoolName == null ? "" : schoolName;
    }

    // =====================================================
    // أدوات عامة
    // =====================================================

    private void toast(String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private int dp(float value) {
        return (int) (value * context.getResources()
                .getDisplayMetrics().density);
    }

    private String money(double value) {
        return String.format(Locale.getDefault(), "%.2f دج", value);
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(new Date());
    }

    private double parseAmount(String value) {
        try {
            double result = Double.parseDouble(
                    value.trim().replace(',', '.'));

            return result < 0 ? 0 : result;
        } catch (Exception e) {
            return 0;
        }
    }

    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(15));

        if (stroke != 0) {
            drawable.setStroke(dp(1), stroke);
        }

        return drawable;
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(14), dp(16), dp(14));
        layout.setBackgroundColor(BG);
        return layout;
    }

    private TextView text(String value, int size, int color,
                          boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        view.setTextDirection(View.TEXT_DIRECTION_RTL);
        view.setPadding(dp(5), dp(7), dp(5), dp(7));

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private TextView button(String value) {
        TextView view = text(value, 15, Color.WHITE, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(13), dp(12), dp(13));
        view.setBackground(shape(BLUE, 0));
        return view;
    }

    private void addButton(LinearLayout layout, String label,
                           Runnable action) {
        TextView view = button(label);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, dp(5), 0, dp(5));
        layout.addView(view, params);
        view.setOnClickListener(v -> action.run());
    }

    private void addCard(LinearLayout layout, View content) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(13), dp(10), dp(13), dp(10));
        card.setBackground(shape(Color.WHITE, 0xFFE2E7EF));
        card.addView(content);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, dp(5), 0, dp(5));
        layout.addView(card, params);
    }

    private EditText edit(String hint, String value, int type) {
        EditText field = new EditText(context);
        field.setHint(hint);
        field.setText(value);
        field.setTextSize(15);
        field.setTextColor(TEXT);
        field.setHintTextColor(Color.GRAY);
        field.setInputType(type);
        field.setGravity(Gravity.RIGHT);
        field.setTextDirection(View.TEXT_DIRECTION_RTL);
        field.setPadding(dp(10), dp(8), dp(10), dp(8));
        field.setBackground(shape(Color.WHITE, 0xFFD9DFE8));
        return field;
    }

    private ScrollView scroll(View view) {
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.addView(view);
        return scroll;
    }

    private void showPage(String title, View content, Runnable back) {
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(scroll(content))
                .setNegativeButton("عودة", (d, w) -> {
                    if (back != null) back.run();
                })
                .create();

        if (back != null) {
            dialog.setOnCancelListener(d -> back.run());
        }

        dialog.show();
    }

    private boolean validSchool() {
        if (schoolId > 0) return true;

        toast("يرجى فتح الحصص الفردية من داخل المؤسسة");
        return false;
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    private double scalar(String sql, String[] args) {
        Cursor cursor = helper.getReadableDatabase()
                .rawQuery(sql, args);

        double result = 0;

        if (cursor.moveToFirst()) {
            result = cursor.getDouble(0);
        }

        cursor.close();
        return result;
    }

    // =====================================================
    // حماية PIN
    // =====================================================

    private void verifyPin(Runnable action) {
        if (!pinManager.hasPin()) {
            new AlertDialog.Builder(context)
                    .setTitle("الحماية")
                    .setMessage(
                            "يجب ضبط رمز PIN أولاً من قسم الحماية.")
                    .setPositiveButton("حسناً", null)
                    .show();
            return;
        }

        EditText pin = edit(
                "أدخل رمز PIN",
                "",
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        new AlertDialog.Builder(context)
                .setTitle("التحقق من الهوية")
                .setView(pin)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("تحقق", (d, w) -> {
                    if (pinManager.verifyPin(
                            pin.getText().toString().trim())) {
                        action.run();
                    } else {
                        toast("رمز PIN غير صحيح");
                    }
                })
                .show();
    }

    // =====================================================
    // القائمة الرئيسية
    // =====================================================

    public void showMenu() {
        if (!validSchool()) return;

        LinearLayout layout = vertical();

        TextView header = text(
                "إدارة الحصص الفردية", 21, NAVY, true);
        header.setGravity(Gravity.CENTER);
        layout.addView(header);

        TextView school = text(
                "المؤسسة: " + schoolName, 14, GOLD, true);
        school.setGravity(Gravity.CENTER);
        layout.addView(school);

        addButton(layout, "➕ إضافة تلميذ", this::addStudent);
        addButton(layout, "👨‍🎓 قائمة التلاميذ", this::showStudents);
        addButton(layout, "📊 حوصلة الحصص الفردية",
                this::showSummary);

        showPage("UstadhPro", layout, null);
    }

    // =====================================================
    // إضافة تلميذ
    // =====================================================

    private void addStudent() {
        EditText first = edit(
                "الاسم", "", InputType.TYPE_CLASS_TEXT);

        EditText last = edit(
                "اللقب", "", InputType.TYPE_CLASS_TEXT);

        EditText level = edit(
                "المستوى الدراسي", "", InputType.TYPE_CLASS_TEXT);

        EditText phone = edit(
                "رقم هاتف ولي الأمر", "",
                InputType.TYPE_CLASS_PHONE);

        EditText price = edit(
                "السعر الافتراضي للحصة", "0",
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL);

        LinearLayout layout = vertical();
        layout.addView(first);
        layout.addView(last);
        layout.addView(level);
        layout.addView(phone);
        layout.addView(price);

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (d, w) -> {

                    String name = first.getText().toString().trim();
                    String surname = last.getText().toString().trim();

                    if (name.isEmpty() || surname.isEmpty()) {
                        toast("يرجى إدخال الاسم واللقب");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", name + " " + surname);
                    values.put("level",
                            level.getText().toString().trim());
                    values.put("guardian_phone",
                            phone.getText().toString().trim());
                    values.put("session_price",
                            parseAmount(price.getText().toString()));

                    long result = db().insert(
                            "students", null, values);

                    if (result != -1) {
                        toast("تمت إضافة التلميذ بنجاح");
                        showStudents();
                    } else {
                        toast("تعذرت إضافة التلميذ");
                    }
                })
                .show();
    }

    // =====================================================
    // قائمة التلاميذ
    // =====================================================

    private void showStudents() {
        if (!validSchool()) return;

        LinearLayout layout = vertical();

        addButton(layout, "➕ إضافة تلميذ", this::addStudent);

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT id, name FROM students " +
                        "WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        if (cursor.getCount() == 0) {
            layout.addView(text(
                    "لا يوجد تلاميذ مسجلون",
                    15, TEXT, false));
        }

        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            String name = safe(cursor.getString(1));

            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView nameView = text(
                    "👨‍🎓  " + name, 16, NAVY, true);

            nameView.setLayoutParams(
                    new LinearLayout.LayoutParams(0, -2, 1));

            TextView settings = button("⚙");
            settings.setBackground(shape(NAVY, 0));

            row.addView(nameView);
            row.addView(settings);
            addCard(layout, row);

            nameView.setOnClickListener(v -> {
                studentId = id;
                studentName = name;
                showStudentSessions();
            });

            settings.setOnClickListener(v -> {
                studentId = id;
                studentName = name;
                showStudentSettings();
            });
        }

        cursor.close();
        showPage("قائمة التلاميذ", layout, this::showMenu);
    }

    // =====================================================
    // إعدادات التلميذ
    // =====================================================

    private void showStudentSettings() {
        LinearLayout layout = vertical();

        layout.addView(text(studentName, 19, NAVY, true));

        addButton(layout, "✏️ تعديل الاسم واللقب",
                () -> verifyPin(this::editStudentName));

        addButton(layout, "✏️ تعديل المستوى الدراسي",
                () -> verifyPin(() ->
                        editStudentField("level", "تعديل المستوى")));

        addButton(layout, "✏️ تعديل رقم الهاتف",
                () -> verifyPin(() ->
                        editStudentField(
                                "guardian_phone", "تعديل رقم الهاتف")));

        addButton(layout, "🗑️ حذف التلميذ",
                () -> verifyPin(this::confirmDeleteStudent));

        showPage("إعدادات التلميذ",
                layout, this::showStudents);
    }

    private void editStudentName() {
        String firstValue = studentName;
        String lastValue = "";

        int split = studentName.indexOf(' ');

        if (split >= 0) {
            firstValue = studentName.substring(0, split).trim();
            lastValue = studentName.substring(split + 1).trim();
        }

        EditText first = edit(
                "الاسم", firstValue, InputType.TYPE_CLASS_TEXT);

        EditText last = edit(
                "اللقب", lastValue, InputType.TYPE_CLASS_TEXT);

        LinearLayout layout = vertical();
        layout.addView(first);
        layout.addView(last);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الاسم واللقب")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (d, w) -> {

                    String name = first.getText().toString().trim();
                    String surname = last.getText().toString().trim();

                    if (name.isEmpty() || surname.isEmpty()) {
                        toast("يرجى إدخال الاسم واللقب");
                        return;
                    }

                    String newName = name + " " + surname;

                    ContentValues values = new ContentValues();
                    values.put("name", newName);

                    int result = db().update(
                            "students",
                            values,
                            "id=? AND school_id=?",
                            new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            }
                    );

                    if (result > 0) {
                        studentName = newName;
                        toast("تم تعديل الاسم واللقب");
                        showStudentSettings();
                    } else {
                        toast("تعذر تعديل بيانات التلميذ");
                    }
                })
                .show();
    }

    private void editStudentField(String column, String title) {
        if (!column.equals("level") &&
                !column.equals("guardian_phone")) {
            return;
        }

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT " + column + " FROM students " +
                        "WHERE id=? AND school_id=?",
                new String[]{
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                }
        );

        String old = "";

        if (cursor.moveToFirst()) {
            old = safe(cursor.getString(0));
        }

        cursor.close();

        int type = column.equals("guardian_phone")
                ? InputType.TYPE_CLASS_PHONE
                : InputType.TYPE_CLASS_TEXT;

        EditText input = edit("القيمة الجديدة", old, type);

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (d, w) -> {

                    ContentValues values = new ContentValues();
                    values.put(column,
                            input.getText().toString().trim());

                    int result = db().update(
                            "students",
                            values,
                            "id=? AND school_id=?",
                            new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            }
                    );

                    toast(result > 0
                            ? "تم حفظ التعديل"
                            : "تعذر حفظ التعديل");

                    showStudentSettings();
                })
                .show();
    }

    private void confirmDeleteStudent() {
        new AlertDialog.Builder(context)
                .setTitle("حذف التلميذ")
                .setMessage(
                        "سيتم حذف التلميذ وجميع حصصه ومدفوعاته نهائياً. " +
                                "هل تريد المتابعة؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف نهائياً", (d, w) -> {

                    int result = db().delete(
                            "students",
                            "id=? AND school_id=?",
                            new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            }
                    );

                    toast(result > 0
                            ? "تم حذف التلميذ"
                            : "تعذر حذف التلميذ");

                    showStudents();
                })
                .show();
    }

    // =====================================================
    // بيانات الحصة وملاحظاتها
    // =====================================================

    /*
     * نخزن الموضوع والملاحظات وحالة الدفع داخل notes
     * دون إضافة أعمدة جديدة إلى قاعدة البيانات.
     *
     * الملاحظات القديمة التي لا تحمل العلامة الخاصة
     * تبقى محفوظة وتُعرض كملاحظات عادية.
     */

    private String encode(String value) {
        return Base64.encodeToString(
                safe(value).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                Base64.NO_WRAP
        );
    }

    private String decode(String value) {
        try {
            return new String(
                    Base64.decode(value, Base64.NO_WRAP),
                    java.nio.charset.StandardCharsets.UTF_8
            );
        } catch (Exception e) {
            return "";
        }
    }

    private String packNotes(String topic, String notes,
                             boolean paid) {
        return MARKER +
                encode(topic) + "|" +
                encode(notes) + "|" +
                (paid ? "1" : "0");
    }

    // النتيجة: الموضوع، الملاحظات، حالة الدفع
    private String[] unpackNotes(String raw) {
        String value = safe(raw);

        if (!value.startsWith(MARKER)) {
            return new String[]{"", value, "0"};
        }

        try {
            String data = value.substring(MARKER.length());
            String[] parts = data.split("\\|", -1);

            if (parts.length != 3) {
                return new String[]{"", value, "0"};
            }

            return new String[]{
                    decode(parts[0]),
                    decode(parts[1]),
                    "1".equals(parts[2]) ? "1" : "0"
            };

        } catch (Exception e) {
            return new String[]{"", value, "0"};
        }
    }

    // =====================================================
    // قائمة حصص التلميذ
    // =====================================================

    private void showStudentSessions() {
        if (!validSchool()) return;

        LinearLayout layout = vertical();

        layout.addView(text(studentName, 20, NAVY, true));

        addButton(layout, "➕ إضافة حصة", this::addSession);

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ins.id, ins.session_number, " +
                        "ins.session_date, ins.amount, ins.notes " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.student_id=? AND st.school_id=? " +
                        "ORDER BY ins.session_number DESC",
                new String[]{
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                }
        );

        if (cursor.getCount() == 0) {
            layout.addView(text(
                    "لا توجد حصص مسجلة لهذا التلميذ",
                    15, TEXT, false));
        }

        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            int number = cursor.getInt(1);
            String date = safe(cursor.getString(2));
            double amount = cursor.getDouble(3);
            boolean paid = "1".equals(
                    unpackNotes(cursor.getString(4))[2]);

            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(12), dp(10), dp(12), dp(10));

            // لون البطاقة يميز حالة الدفع دون كتابة الحالة عليها.
            card.setBackground(shape(
                    paid ? 0xFFE8F5EC : Color.WHITE,
                    paid ? 0xFF9BCBA9 : 0xFFE2E7EF
            ));

            LinearLayout info = new LinearLayout(context);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(
                    new LinearLayout.LayoutParams(0, -2, 1));

            info.addView(text(
                    "الحصة " + number, 17, NAVY, true));

            info.addView(text(
                    "التاريخ: " + date, 14, TEXT, false));

            info.addView(text(
                    "المبلغ: " + money(amount), 14, TEXT, true));

            TextView settings = button("⚙");
            settings.setBackground(shape(NAVY, 0));

            card.addView(info);
            card.addView(settings);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(-1, -2);

            params.setMargins(0, dp(6), 0, dp(6));
            layout.addView(card, params);

            card.setOnClickListener(v -> showSessionDetails(id));
            settings.setOnClickListener(v -> showSessionDetails(id));
        }

        cursor.close();

        showPage("حصص " + studentName,
                layout, this::showStudents);
    }

    // =====================================================
    // إضافة حصة
    // =====================================================

    private void addSession() {
        Cursor student = helper.getReadableDatabase().rawQuery(
                "SELECT session_price FROM students " +
                        "WHERE id=? AND school_id=?",
                new String[]{
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                }
        );

        double defaultPrice = 0;

        if (student.moveToFirst()) {
            defaultPrice = student.getDouble(0);
        } else {
            student.close();
            toast("التلميذ غير موجود");
            return;
        }

        student.close();

        EditText date = edit(
                "تاريخ الحصة yyyy-MM-dd", today(),
                InputType.TYPE_CLASS_DATETIME);

        EditText topic = edit(
                "موضوع الحصة", "", InputType.TYPE_CLASS_TEXT);

        EditText amount = edit(
                "مبلغ الحصة", String.valueOf(defaultPrice),
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL);

        EditText notes = edit(
                "ملاحظات إضافية", "",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        LinearLayout layout = vertical();
        layout.addView(date);
        layout.addView(topic);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("إضافة حصة جديدة")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ الحصة", (d, w) -> {

                    String sessionDate =
                            date.getText().toString().trim();

                    if (sessionDate.isEmpty()) {
                        toast("يرجى إدخال تاريخ الحصة");
                        return;
                    }

                    SQLiteDatabase database = db();

                    Cursor numberCursor = database.rawQuery(
                            "SELECT COALESCE(MAX(ins.session_number),0)+1 " +
                                    "FROM individual_sessions ins " +
                                    "INNER JOIN students st " +
                                    "ON st.id=ins.student_id " +
                                    "WHERE ins.student_id=? " +
                                    "AND st.school_id=?",
                            new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            }
                    );

                    int number = 1;

                    if (numberCursor.moveToFirst()) {
                        number = numberCursor.getInt(0);
                    }

                    numberCursor.close();

                    ContentValues values = new ContentValues();
                    values.put("student_id", studentId);
                    values.put("session_number", number);
                    values.put("session_date", sessionDate);
                    values.put("amount",
                            parseAmount(amount.getText().toString()));
                    values.put("notes", packNotes(
                            topic.getText().toString().trim(),
                            notes.getText().toString().trim(),
                            false
                    ));

                    long result = database.insert(
                            "individual_sessions", null, values);

                    if (result != -1) {
                        toast("تمت إضافة الحصة رقم " + number);
                        showStudentSessions();
                    } else {
                        toast("تعذرت إضافة الحصة");
                    }
                })
                .show();
    }

    // =====================================================
    // تفاصيل الحصة وخياراتها
    // =====================================================

    private void showSessionDetails(long id) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ins.session_number, ins.session_date, " +
                        "ins.amount, ins.notes " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.id=? AND ins.student_id=? " +
                        "AND st.school_id=?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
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
        String[] data = unpackNotes(cursor.getString(3));

        cursor.close();

        boolean paid = "1".equals(data[2]);

        String details =
                "رقم الحصة: " + number +
                "\nالتاريخ: " + date +
                "\nالموضوع: " + data[0] +
                "\nالمبلغ: " + money(amount) +
                "\nالملاحظات: " + data[1] +
                "\nحالة الدفع: " + (paid ? "مدفوعة" : "غير مدفوعة");

        String[] options = {
                paid ? "🔴 إلغاء الدفع" : "🟢 تم الدفع",
                "⚙️ تعديل معلومات الحصة",
                "🗑️ حذف الحصة نهائياً",
                "إغلاق"
        };

        new AlertDialog.Builder(context)
                .setTitle("الحصة " + number)
                .setMessage(details)
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        setSessionPaid(id, !paid);

                    } else if (which == 1) {
                        verifyPin(() -> editSession(id));

                    } else if (which == 2) {
                        verifyPin(() -> confirmDeleteSession(id));
                    }
                })
                .show();
    }

    // =====================================================
    // تغيير حالة الدفع
    // =====================================================

    private void setSessionPaid(long id, boolean paid) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ins.notes FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.id=? AND ins.student_id=? " +
                        "AND st.school_id=?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                }
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            toast("الحصة غير موجودة");
            return;
        }

        String[] old = unpackNotes(cursor.getString(0));
        cursor.close();

        ContentValues values = new ContentValues();
        values.put("notes", packNotes(old[0], old[1], paid));

        int result = db().update(
                "individual_sessions",
                values,
                "id=? AND student_id=? AND student_id IN " +
                        "(SELECT id FROM students WHERE school_id=?)",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                }
        );

        toast(result > 0
                ? (paid ? "تم تأكيد الدفع" : "تم إلغاء الدفع")
                : "تعذر تحديث حالة الدفع");

        showStudentSessions();
    }

    // =====================================================
    // تعديل الحصة
    // =====================================================

    private void editSession(long id) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ins.session_date, ins.amount, ins.notes " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.id=? AND ins.student_id=? " +
                        "AND st.school_id=?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                }
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            toast("الحصة غير موجودة");
            return;
        }

        String oldDate = safe(cursor.getString(0));
        String oldAmount = String.valueOf(cursor.getDouble(1));
        String[] old = unpackNotes(cursor.getString(2));

        cursor.close();

        EditText date = edit(
                "تاريخ الحصة yyyy-MM-dd",
                oldDate, InputType.TYPE_CLASS_DATETIME);

        EditText topic = edit(
                "موضوع الحصة", old[0],
                InputType.TYPE_CLASS_TEXT);

        EditText amount = edit(
                "مبلغ الحصة", oldAmount,
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL);

        EditText notes = edit(
                "ملاحظات إضافية", old[1],
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        LinearLayout layout = vertical();
        layout.addView(date);
        layout.addView(topic);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الحصة")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ التعديلات", (d, w) -> {

                    String newDate =
                            date.getText().toString().trim();

                    if (newDate.isEmpty()) {
                        toast("يرجى إدخال التاريخ");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("session_date", newDate);
                    values.put("amount",
                            parseAmount(amount.getText().toString()));
                    values.put("notes", packNotes(
                            topic.getText().toString().trim(),
                            notes.getText().toString().trim(),
                            "1".equals(old[2])
                    ));

                    int result = db().update(
                            "individual_sessions",
                            values,
                            "id=? AND student_id=? AND student_id IN " +
                                    "(SELECT id FROM students WHERE school_id=?)",
                            new String[]{
                                    String.valueOf(id),
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            }
                    );

                    toast(result > 0
                            ? "تم تعديل الحصة بنجاح"
                            : "تعذر تعديل الحصة");

                    showStudentSessions();
                })
                .show();
    }

    // =====================================================
    // حذف الحصة نهائياً
    // =====================================================

    private void confirmDeleteSession(long id) {
        new AlertDialog.Builder(context)
                .setTitle("حذف الحصة")
                .setMessage(
                        "هل تريد حذف هذه الحصة نهائياً؟ " +
                                "لا يمكن التراجع عن هذا الإجراء.")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف نهائياً", (d, w) -> {

                    int result = db().delete(
                            "individual_sessions",
                            "id=? AND student_id=? AND student_id IN " +
                                    "(SELECT id FROM students WHERE school_id=?)",
                            new String[]{
                                    String.valueOf(id),
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            }
                    );

                    toast(result > 0
                            ? "تم حذف الحصة نهائياً"
                            : "تعذر حذف الحصة");

                    showStudentSessions();
                })
                .show();
    }

    // =====================================================
    // الحوصلة العامة
    // =====================================================

    private void showSummary() {
        if (!validSchool()) return;

        String[] args = {String.valueOf(schoolId)};

        double students = scalar(
                "SELECT COUNT(*) FROM students WHERE school_id=?",
                args
        );

        double sessions = scalar(
                "SELECT COUNT(*) FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=?",
                args
        );

        double due = scalar(
                "SELECT COALESCE(SUM(ins.amount),0) " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=?",
                args
        );

        double payments = scalar(
                "SELECT COALESCE(SUM(ip.amount),0) " +
                        "FROM individual_payments ip " +
                        "INNER JOIN students st ON st.id=ip.student_id " +
                        "WHERE st.school_id=?",
                args
        );

        LinearLayout layout = vertical();

        layout.addView(text(
                "عدد التلاميذ: " + (int) students,
                17, NAVY, true));

        layout.addView(text(
                "عدد الحصص: " + (int) sessions,
                17, NAVY, true));

        layout.addView(text(
                "مجموع مستحقات الحصص: " + money(due),
                17, BLUE, true));

        layout.addView(text(
                "إجمالي المدفوعات المسجلة: " + money(payments),
                17, GREEN, true));

        layout.addView(text(
                "المتبقي: " + money(due - payments),
                18, RED, true));

        addButton(layout, "📅 حوصلة حسب فترة زمنية",
                this::showPeriodSummary);

        addButton(layout, "➕ تسجيل دفعة",
                this::addPayment);

        addButton(layout, "📜 سجل المدفوعات",
                this::showPaymentsHistory);

        showPage("حوصلة الحصص الفردية", layout, this::showMenu);
    }

    // =====================================================
    // تسجيل دفعة
    // =====================================================

    private void addPayment() {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT id, name FROM students " +
                        "WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        if (cursor.getCount() == 0) {
            cursor.close();
            toast("لا يوجد تلاميذ لتسجيل دفعة لهم");
            return;
        }

        final long[] ids = new long[cursor.getCount()];
        final String[] names = new String[cursor.getCount()];

        int index = 0;

        while (cursor.moveToNext()) {
            ids[index] = cursor.getLong(0);
            names[index] = safe(cursor.getString(1));
            index++;
        }

        cursor.close();

        final int[] selected = {0};

        EditText amount = edit(
                "مبلغ الدفعة", "",
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL);

        EditText date = edit(
                "تاريخ الدفع yyyy-MM-dd", today(),
                InputType.TYPE_CLASS_DATETIME);

        EditText notes = edit(
                "ملاحظات", "", InputType.TYPE_CLASS_TEXT);

        LinearLayout layout = vertical();

        TextView studentLabel = text(
                "التلميذ: " + names[0], 15, NAVY, true);

        layout.addView(studentLabel);

        TextView choose = button("اختيار التلميذ");
        layout.addView(choose);

        choose.setOnClickListener(v ->
                new AlertDialog.Builder(context)
                        .setTitle("اختيار التلميذ")
                        .setSingleChoiceItems(names, selected[0],
                                (dialog, which) -> {
                                    selected[0] = which;
                                    studentLabel.setText(
                                            "التلميذ: " + names[which]);
                                    dialog.dismiss();
                                })
                        .setNegativeButton("إلغاء", null)
                        .show()
        );

        layout.addView(amount);
        layout.addView(date);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ الدفعة", (d, w) -> {

                    double value = parseAmount(
                            amount.getText().toString());

                    String paymentDate =
                            date.getText().toString().trim();

                    if (value <= 0 || paymentDate.isEmpty()) {
                        toast("يرجى إدخال مبلغ وتاريخ صحيحين");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("student_id", ids[selected[0]]);
                    values.put("amount", value);
                    values.put("payment_date", paymentDate);
                    values.put("notes",
                            notes.getText().toString().trim());

                    long result = db().insert(
                            "individual_payments", null, values);

                    if (result != -1) {
                        toast("تم تسجيل الدفعة بنجاح");
                        showSummary();
                    } else {
                        toast("تعذر تسجيل الدفعة");
                    }
                })
                .show();
    }
    // =====================================================
    // سجل المدفوعات
    // =====================================================

    private void showPaymentsHistory() {
        if (!validSchool()) return;

        LinearLayout layout = vertical();

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ip.payment_date, st.name, ip.amount, ip.notes " +
                        "FROM individual_payments ip " +
                        "INNER JOIN students st ON st.id=ip.student_id " +
                        "WHERE st.school_id=? " +
                        "ORDER BY ip.payment_date DESC, ip.id DESC",
                new String[]{String.valueOf(schoolId)}
        );

        double total = 0;

        if (cursor.getCount() == 0) {
            layout.addView(text(
                    "لا توجد مدفوعات مسجلة",
                    15, TEXT, false));
        }

        while (cursor.moveToNext()) {
            String date = safe(cursor.getString(0));
            String name = safe(cursor.getString(1));
            double amount = cursor.getDouble(2);
            String notes = safe(cursor.getString(3));

            total += amount;

            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.VERTICAL);

            item.addView(text(name, 16, NAVY, true));
            item.addView(text(
                    "التاريخ: " + date, 14, TEXT, false));
            item.addView(text(
                    "المبلغ: " + money(amount),
                    15, GREEN, true));

            if (!notes.isEmpty()) {
                item.addView(text(
                        "ملاحظات: " + notes,
                        13, TEXT, false));
            }

            addCard(layout, item);
        }

        cursor.close();

        layout.addView(text(
                "إجمالي المدفوعات: " + money(total),
                17, GREEN, true));

        showPage("سجل المدفوعات", layout, this::showSummary);
    }

    // =====================================================
    // الحوصلة حسب الفترة
    // =====================================================

    private void showPeriodSummary() {
        EditText start = edit(
                "تاريخ البداية yyyy-MM-dd", today(),
                InputType.TYPE_CLASS_DATETIME);

        EditText end = edit(
                "تاريخ النهاية yyyy-MM-dd", today(),
                InputType.TYPE_CLASS_DATETIME);

        LinearLayout layout = vertical();
        layout.addView(start);
        layout.addView(end);

        new AlertDialog.Builder(context)
                .setTitle("تحديد فترة الحوصلة")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("عرض الحوصلة", (d, w) -> {

                    String from = start.getText().toString().trim();
                    String to = end.getText().toString().trim();

                    if (from.isEmpty() || to.isEmpty()
                            || from.compareTo(to) > 0) {
                        toast("يرجى التحقق من التاريخين");
                        return;
                    }

                    displayPeriodSummary(from, to);
                })
                .show();
    }

    private void displayPeriodSummary(String from, String to) {
        String[] args = {
                String.valueOf(schoolId), from, to
        };

        double students = scalar(
                "SELECT COUNT(DISTINCT st.id) " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? " +
                        "AND ins.session_date BETWEEN ? AND ?",
                args
        );

        double sessions = scalar(
                "SELECT COUNT(*) FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? " +
                        "AND ins.session_date BETWEEN ? AND ?",
                args
        );

        double due = scalar(
                "SELECT COALESCE(SUM(ins.amount),0) " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? " +
                        "AND ins.session_date BETWEEN ? AND ?",
                args
        );

        double payments = scalar(
                "SELECT COALESCE(SUM(ip.amount),0) " +
                        "FROM individual_payments ip " +
                        "INNER JOIN students st ON st.id=ip.student_id " +
                        "WHERE st.school_id=? " +
                        "AND ip.payment_date BETWEEN ? AND ?",
                args
        );

        LinearLayout layout = vertical();

        layout.addView(text(
                "الفترة: " + from + " إلى " + to,
                15, GOLD, true));

        layout.addView(text(
                "عدد التلاميذ ذوي الحصص: " + (int) students,
                16, NAVY, true));

        layout.addView(text(
                "عدد الحصص: " + (int) sessions,
                16, NAVY, true));

        layout.addView(text(
                "مستحقات الحصص: " + money(due),
                16, BLUE, true));

        layout.addView(text(
                "المدفوعات خلال الفترة: " + money(payments),
                16, GREEN, true));

        layout.addView(text(
                "الفرق بينهما: " + money(due - payments),
                17, RED, true));

        layout.addView(text(
                "ملاحظة: تُحسب المستحقات حسب تاريخ الحصة، " +
                        "والمدفوعات حسب تاريخ استلامها.",
                13, TEXT, false));

        showPage("نتيجة الحوصلة", layout, this::showSummary);
    }
}
