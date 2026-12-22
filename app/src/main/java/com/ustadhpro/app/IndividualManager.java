
package com.ustadhpro.app;

import android.app.AlertDialog;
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
    private final PinManager pinManager;

    private long schoolId;
    private String schoolName = "";

    private long studentId;
    private String studentName = "";

    private AlertDialog activeDialog;

    private static final int NAVY = Color.rgb(18, 37, 70);
    private static final int BLUE = Color.rgb(35, 91, 170);
    private static final int GOLD = Color.rgb(195, 151, 61);
    private static final int GREEN = Color.rgb(35, 145, 85);
    private static final int RED = Color.rgb(190, 65, 65);
    private static final int BG = Color.rgb(245, 247, 251);
    private static final int TEXT = Color.rgb(40, 48, 60);

    private static final String NOTES_MARKER = "[[USTADHPRO_SESSION_V1]]";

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

    // =========================================================
    // أدوات عامة
    // =========================================================

    private void toast(String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String money(double value) {
        return String.format(Locale.getDefault(), "%.2f دج", value);
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private int dp(float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int color, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(15));
        if (strokeColor != 0) {
            drawable.setStroke(dp(1), strokeColor);
        }
        return drawable;
    }

    private LinearLayout verticalLayout() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(14), dp(16), dp(14));
        layout.setBackgroundColor(BG);
        return layout;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        view.setTextDirection(View.TEXT_DIRECTION_RTL);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        view.setPadding(dp(5), dp(7), dp(5), dp(7));
        return view;
    }

    private TextView button(String value) {
        TextView view = text(value, 15, Color.WHITE, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(13), dp(12), dp(13));
        view.setBackground(shape(BLUE, 0));
        return view;
    }

    private void addButton(LinearLayout layout, String label, Runnable action) {
        TextView view = button(label);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, -2);
        params.setMargins(0, dp(5), 0, dp(5));
        layout.addView(view, params);
        view.setOnClickListener(v -> action.run());
    }

    private void addCard(LinearLayout layout, View content, int background, int border) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(13), dp(10), dp(13), dp(10));
        card.setBackground(shape(background, border));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, -2);
        params.setMargins(0, dp(5), 0, dp(5));

        card.addView(content);
        layout.addView(card, params);
    }

    private EditText edit(String hint, String value, int inputType) {
        EditText field = new EditText(context);
        field.setSingleLine(false);
        field.setHint(hint);
        field.setText(value);
        field.setTextSize(15);
        field.setTextColor(TEXT);
        field.setHintTextColor(Color.GRAY);
        field.setInputType(inputType);
        field.setGravity(Gravity.RIGHT);
        field.setTextDirection(View.TEXT_DIRECTION_RTL);
        field.setPadding(dp(10), dp(8), dp(10), dp(8));
        field.setBackground(shape(Color.WHITE, 0xFFD9DFE8));
        return field;
    }

    private ScrollView scroll(View content) {
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.addView(content);
        return scroll;
    }

    private void showPage(String title, View content, Runnable backAction) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setView(scroll(content));
        builder.setNegativeButton("عودة", (dialog, which) -> {
            if (backAction != null) backAction.run();
        });

        activeDialog = builder.create();
        activeDialog.setOnCancelListener(dialog -> {
            if (backAction != null) backAction.run();
        });
        activeDialog.show();
    }

    private void closeCurrent() {
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.setOnCancelListener(null);
            activeDialog.dismiss();
        }
        activeDialog = null;
    }

    private void openPage(Runnable action) {
        closeCurrent();
        action.run();
    }

    private boolean validSchool() {
        if (schoolId > 0) return true;
        toast("يرجى فتح الحصص الفردية من داخل المؤسسة");
        return false;
    }

    // =========================================================
    // PIN
    // =========================================================

    private void verifyPin(Runnable action) {
        if (!pinManager.hasPin()) {
            new AlertDialog.Builder(context)
                    .setTitle("الحماية")
                    .setMessage("يجب ضبط رمز PIN أولاً من قسم الحماية قبل إجراء هذه العملية.")
                    .setPositiveButton("حسناً", null)
                    .show();
            return;
        }

        EditText pin = edit("أدخل رمز PIN", "", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);

        new AlertDialog.Builder(context)
                .setTitle("التحقق من الهوية")
                .setView(pin)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("تحقق", (dialog, which) -> {
                    if (pinManager.verifyPin(pin.getText().toString().trim())) {
                        action.run();
                    } else {
                        toast("رمز PIN غير صحيح");
                    }
                })
                .show();
    }

    // =========================================================
    // القائمة الرئيسية
    // =========================================================

    public void showMenu() {
        if (!validSchool()) return;

        LinearLayout layout = verticalLayout();

        TextView header = text("إدارة الحصص الفردية", 21, NAVY, true);
        header.setGravity(Gravity.CENTER);
        layout.addView(header);

        TextView school = text("المؤسسة: " + schoolName, 14, GOLD, true);
        school.setGravity(Gravity.CENTER);
        layout.addView(school);

        addButton(layout, "➕ إضافة تلميذ", this::addStudent);
        addButton(layout, "👨‍🎓 قائمة التلاميذ", this::showStudents);
        addButton(layout, "📊 حوصلة الحصص الفردية", this::showSummary);

        showPage("UstadhPro", layout, null);
    }

    // =========================================================
    // إضافة تلميذ
    // =========================================================

    private void addStudent() {
        LinearLayout layout = verticalLayout();

        EditText firstName = edit("الاسم", "", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText lastName = edit("اللقب", "", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText level = edit("المستوى الدراسي", "", InputType.TYPE_CLASS_TEXT);
        EditText guardian = edit("رقم هاتف ولي الأمر", "", InputType.TYPE_CLASS_PHONE);
        EditText price = edit("السعر الافتراضي للحصة (اختياري)", "0",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        layout.addView(firstName);
        layout.addView(lastName);
        layout.addView(level);
        layout.addView(guardian);
        layout.addView(price);

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ جديد")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = firstName.getText().toString().trim();
                    String surname = lastName.getText().toString().trim();

                    if (name.isEmpty() || surname.isEmpty()) {
                        toast("يرجى إدخال الاسم واللقب");
                        return;
                    }

                    double sessionPrice = parseAmount(price.getText().toString());

                    android.content.ContentValues values =
                            new android.content.ContentValues();

                    values.put("school_id", schoolId);
                    values.put("name", name + " " + surname);
                    values.put("level", level.getText().toString().trim());
                    values.put("guardian_phone", guardian.getText().toString().trim());
                    values.put("session_price", sessionPrice);

                    long result = helper.getWritableDatabase()
                            .insert("students", null, values);

                    if (result != -1) {
                        toast("تمت إضافة التلميذ بنجاح");
                        showStudents();
                    } else {
                        toast("تعذرت إضافة التلميذ");
                    }
                })
                .show();
    }

    // =========================================================
    // قائمة التلاميذ
    // =========================================================

    private void showStudents() {
        if (!validSchool()) return;

        LinearLayout layout = verticalLayout();
        addButton(layout, "➕ إضافة تلميذ", this::addStudent);

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT id, name FROM students WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        if (cursor.getCount() == 0) {
            layout.addView(text("لا يوجد تلاميذ مسجلون في هذه المؤسسة",
                    15, TEXT, false));
        }

        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            String name = safe(cursor.getString(1));

            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView nameView = text("👨‍🎓  " + name, 16, NAVY, true);
            nameView.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));

            TextView settings = button("⚙");
            settings.setBackground(shape(NAVY, 0));
            settings.setPadding(dp(15), dp(9), dp(15), dp(9));

            row.addView(nameView);
            row.addView(settings);

            addCard(layout, row, Color.WHITE, 0xFFE2E7EF);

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

    // =========================================================
    // إعدادات التلميذ
    // =========================================================

    private void showStudentSettings() {
        LinearLayout layout = verticalLayout();

        layout.addView(text(studentName, 19, NAVY, true));

        addButton(layout, "تعديل المستوى الدراسي", () ->
                verifyPin(() -> editStudentField("level", "تعديل المستوى")));

        addButton(layout, "تعديل رقم هاتف ولي الأمر", () ->
                verifyPin(() -> editStudentField("guardian_phone",
                        "تعديل رقم ولي الأمر")));

        addButton(layout, "🗑️ حذف التلميذ", () ->
                verifyPin(this::confirmDeleteStudent));

        showPage("إعدادات التلميذ", layout, this::showStudents);
    }

    private void editStudentField(String column, String title) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT " + column + " FROM students WHERE id=? AND school_id=?",
                new String[]{String.valueOf(studentId), String.valueOf(schoolId)}
        );

        String oldValue = "";
        if (cursor.moveToFirst()) oldValue = safe(cursor.getString(0));
        cursor.close();

        EditText input = edit("القيمة الجديدة", oldValue, InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    android.content.ContentValues values =
                            new android.content.ContentValues();
                    values.put(column, input.getText().toString().trim());

                    int changed = helper.getWritableDatabase().update(
                            "students", values,
                            "id=? AND school_id=?",
                            new String[]{String.valueOf(studentId),
                                    String.valueOf(schoolId)}
                    );

                    toast(changed > 0 ? "تم الحفظ" : "لم يتم العثور على التلميذ");
                    showStudentSettings();
                })
                .show();
    }

    private void confirmDeleteStudent() {
        new AlertDialog.Builder(context)
                .setTitle("حذف التلميذ")
                .setMessage("سيتم حذف التلميذ وجميع حصصه ومدفوعاته نهائياً. هل تريد المتابعة؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف نهائياً", (dialog, which) -> {
                    int deleted = helper.getWritableDatabase().delete(
                            "students",
                            "id=? AND school_id=?",
                            new String[]{String.valueOf(studentId),
                                    String.valueOf(schoolId)}
                    );

                    toast(deleted > 0 ? "تم حذف التلميذ" : "تعذر حذف التلميذ");
                    showStudents();
                })
                .show();
    }

    // =========================================================
    // ملف التلميذ وحصصه
    // =========================================================

    private void showStudentSessions() {
        LinearLayout layout = verticalLayout();

        layout.addView(text(studentName, 20, NAVY, true));

        addButton(layout, "➕ إضافة حصة", this::addSession);

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ins.id, ins.session_number, ins.session_date, " +
                        "ins.amount, ins.notes " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.student_id=? AND st.school_id=? " +
                        "ORDER BY ins.session_number DESC",
                new String[]{String.valueOf(studentId), String.valueOf(schoolId)}
        );

        if (cursor.getCount() == 0) {
            layout.addView(text("لا توجد حصص مسجلة لهذا التلميذ",
                    15, TEXT, false));
        }

        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            int number = cursor.getInt(1);
            String date = safe(cursor.getString(2));
            double amount = cursor.getDouble(3);
            String[] data = unpackNotes(cursor.getString(4));
            boolean paid = "1".equals(data[2]);

            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(13), dp(10), dp(13), dp(10));
            card.setBackground(shape(
                    paid ? 0xFFE9F6EE : 0xFFFFEEEE,
                    paid ? 0xFF9ACDAA : 0xFFE5A2A2
            ));

            card.addView(text("الحصة " + number, 17, NAVY, true));
            card.addView(text("التاريخ: " + date, 14, TEXT, false));
            card.addView(text("المبلغ: " + money(amount), 14, TEXT, true));
            card.addView(text(
                    paid ? "🟢 تم استلام قيمة الحصة" : "🔴 لم يتم استلام قيمة الحصة",
                    14, paid ? GREEN : RED, true
            ));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    -1, -2);
            params.setMargins(0, dp(6), 0, dp(6));
            layout.addView(card, params);

            card.setOnClickListener(v -> showSessionDetails(id));
        }

        cursor.close();
        showPage("حصص " + studentName, layout, this::showStudents);
    }

    // =========================================================
    // إضافة حصة
    // =========================================================

    private void addSession() {
        EditText date = edit("تاريخ الحصة", today(), InputType.TYPE_CLASS_DATETIME);
        EditText topic = edit("موضوع الحصة", "", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        EditText amount = edit("مبلغ الحصة", getStudentPrice(),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText notes = edit("ملاحظات إضافية", "",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        LinearLayout layout = verticalLayout();
        layout.addView(date);
        layout.addView(topic);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("إضافة حصة جديدة")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ الحصة", (dialog, which) -> {
                    String sessionDate = date.getText().toString().trim();
                    if (sessionDate.isEmpty()) {
                        toast("يرجى إدخال تاريخ الحصة");
                        return;
                    }

                    int number = getNextSessionNumber();
                    double value = parseAmount(amount.getText().toString());

                    android.content.ContentValues values =
                            new android.content.ContentValues();

                    values.put("student_id", studentId);
                    values.put("session_number", number);
                    values.put("session_date", sessionDate);
                    values.put("amount", value);
                    values.put("notes", packNotes(
                            topic.getText().toString().trim(),
                            notes.getText().toString().trim(),
                            false
                    ));

                    long result = helper.getWritableDatabase()
                            .insert("individual_sessions", null, values);

                    if (result != -1) {
                        toast("تم تسجيل الحصة رقم " + number);
                        showStudentSessions();
                    } else {
                        toast("تعذر تسجيل الحصة");
                    }
                })
                .show();
    }

    private int getNextSessionNumber() {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT COALESCE(MAX(ins.session_number),0)+1 " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.student_id=? AND st.school_id=?",
                new String[]{String.valueOf(studentId), String.valueOf(schoolId)}
        );

        int number = 1;
        if (cursor.moveToFirst()) number = cursor.getInt(0);
        cursor.close();
        return number;
    }

    private String getStudentPrice() {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT session_price FROM students WHERE id=? AND school_id=?",
                new String[]{String.valueOf(studentId), String.valueOf(schoolId)}
        );

        String result = "0";
        if (cursor.moveToFirst()) result = String.valueOf(cursor.getDouble(0));
        cursor.close();
        return result;
    }

    // =========================================================
    // تفاصيل الحصة
    // =========================================================

    private void showSessionDetails(long id) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ins.session_number, ins.session_date, " +
                        "ins.amount, ins.notes " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.id=? AND ins.student_id=? AND st.school_id=?",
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
        String[] parsed = unpackNotes(cursor.getString(3));
        cursor.close();

        boolean paid = "1".equals(parsed[2]);

        String details =
                "رقم الحصة: " + number +
                "\nالتاريخ: " + date +
                "\nالموضوع: " + parsed[0] +
                "\nالمبلغ: " + money(amount) +
                "\nحالة الدفع: " +
                (paid ? "🟢 تم الدفع" : "🔴 لم يتم الدفع") +
                "\nالملاحظات: " + parsed[1];

        String[] options = {
                paid ? "🔴 إلغاء تأكيد الدفع" : "🟢 تأكيد استلام المبلغ",
                "✏️ تعديل الحصة",
                "🗑️ حذف الحصة",
                "عودة"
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

    // =========================================================
    // حالة الدفع
    // =========================================================

    private void setSessionPaid(long id, boolean paid) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ins.notes FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.id=? AND ins.student_id=? AND st.school_id=?",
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

        android.content.ContentValues values =
                new android.content.ContentValues();

        values.put("notes", packNotes(old[0], old[1], paid));

        int changed = helper.getWritableDatabase().update(
                "individual_sessions",
                values,
                "id=? AND student_id=?",
                new String[]{String.valueOf(id), String.valueOf(studentId)}
        );

        toast(changed > 0
                ? (paid ? "تم تأكيد استلام المبلغ" : "تم إلغاء تأكيد الدفع")
                : "تعذر تحديث حالة الدفع");

        showStudentSessions();
    }

    // =========================================================
    // تعديل الحصة
    // =========================================================

    private void editSession(long id) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ins.session_date, ins.amount, ins.notes " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.id=? AND ins.student_id=? AND st.school_id=?",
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
        String[] oldNotes = unpackNotes(cursor.getString(2));
        cursor.close();

        EditText date = edit("تاريخ الحصة", oldDate, InputType.TYPE_CLASS_DATETIME);
        EditText topic = edit("موضوع الحصة", oldNotes[0], InputType.TYPE_CLASS_TEXT);
        EditText amount = edit("مبلغ الحصة", oldAmount,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText notes = edit("ملاحظات إضافية", oldNotes[1],
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        LinearLayout layout = verticalLayout();
        layout.addView(date);
        layout.addView(topic);
        layout.addView(amount);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الحصة")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ التعديلات", (dialog, which) -> {
                    if (date.getText().toString().trim().isEmpty()) {
                        toast("يرجى إدخال التاريخ");
                        return;
                    }

                    android.content.ContentValues values =
                            new android.content.ContentValues();

                    values.put("session_date", date.getText().toString().trim());
                    values.put("amount", parseAmount(amount.getText().toString()));
                    values.put("notes", packNotes(
                            topic.getText().toString().trim(),
                            notes.getText().toString().trim(),
                            "1".equals(oldNotes[2])
                    ));

                    int changed = helper.getWritableDatabase().update(
                            "individual_sessions",
                            values,
                            "id=? AND student_id=?",
                            new String[]{String.valueOf(id), String.valueOf(studentId)}
                    );

                    toast(changed > 0 ? "تم تعديل الحصة" : "تعذر تعديل الحصة");
                    showStudentSessions();
                })
                .show();
    }

    // =========================================================
    // حذف الحصة
    // =========================================================

    private void confirmDeleteSession(long id) {
        new AlertDialog.Builder(context)
                .setTitle("حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة نهائياً؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (dialog, which) -> {
                    int deleted = helper.getWritableDatabase().delete(
                            "individual_sessions",
                            "id=? AND student_id=?",
                            new String[]{String.valueOf(id), String.valueOf(studentId)}
                    );

                    toast(deleted > 0 ? "تم حذف الحصة" : "تعذر حذف الحصة");
                    showStudentSessions();
                })
                .show();
    }

    // =========================================================
    // حفظ الموضوع والملاحظات وحالة الدفع داخل notes
    // =========================================================

    private String packNotes(String topic, String notes, boolean paid) {
        return NOTES_MARKER +
                "\n" + encode(topic) +
                "\n" + encode(notes) +
                "\n" + (paid ? "1" : "0");
    }

    private String[] unpackNotes(String raw) {
        String value = safe(raw);

        if (!value.startsWith(NOTES_MARKER + "\n")) {
            // توافق مع الملاحظات القديمة التي كانت نصاً عادياً.
            return new String[]{"", value, "0"};
        }

        try {
            String[] parts = value.substring(NOTES_MARKER.length() + 1)
                    .split("\n", -1);

            if (parts.length >= 3) {
                return new String[]{
                        decode(parts[0]),
                        decode(parts[1]),
                        "1".equals(parts[2]) ? "1" : "0"
                };
            }
        } catch (Exception ignored) {
        }

        return new String[]{"", value, "0"};
    }

    private String encode(String value) {
        try {
            return android.util.Base64.encodeToString(
                    safe(value).getBytes("UTF-8"),
                    android.util.Base64.NO_WRAP
            );
        } catch (Exception e) {
            return "";
        }
    }

    private String decode(String value) {
        try {
            byte[] bytes = android.util.Base64.decode(
                    value, android.util.Base64.DEFAULT
            );
            return new String(bytes, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    // =========================================================
    // الحوصلة المالية
    // =========================================================

    private void showSummary() {
        LinearLayout layout = verticalLayout();

        double students = scalar(
                "SELECT COUNT(*) FROM students WHERE school_id=?",
                new String[]{String.valueOf(schoolId)}
        );

        double sessions = scalar(
                "SELECT COUNT(*) FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=?",
                new String[]{String.valueOf(schoolId)}
        );

        double due = scalar(
                "SELECT COALESCE(SUM(ins.amount),0) " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=?",
                new String[]{String.valueOf(schoolId)}
        );

        double paid = scalar(
                "SELECT COALESCE(SUM(ip.amount),0) " +
                        "FROM individual_payments ip " +
                        "INNER JOIN students st ON st.id=ip.student_id " +
                        "WHERE st.school_id=?",
                new String[]{String.valueOf(schoolId)}
        );

        layout.addView(text("عدد التلاميذ: " + (int) students, 16, NAVY, true));
        layout.addView(text("عدد الحصص: " + (int) sessions, 16, NAVY, true));
        layout.addView(text("مجموع مبالغ الحصص: " + money(due), 16, BLUE, true));
        layout.addView(text("إجمالي المدفوعات المسجلة: " + money(paid),
                16, GREEN, true));
        layout.addView(text("المتبقي: " + money(due - paid), 17, RED, true));

        addButton(layout, "➕ تسجيل دفعة مالية", this::addPayment);
        addButton(layout, "📒 سجل المدفوعات", this::showPayments);
        addButton(layout, "📅 حوصلة حسب الفترة", this::showPeriodSummary);

        showPage("الحوصلة المالية", layout, this::showMenu);
    }

    private double scalar(String sql, String[] args) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(sql, args);
        double value = 0;
        if (cursor.moveToFirst()) value = cursor.getDouble(0);
        cursor.close();
        return value;
    }

    // =========================================================
    // تسجيل دفعة
    // =========================================================

    private void addPayment() {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT id, name FROM students WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        if (cursor.getCount() == 0) {
            cursor.close();
            toast("لا يوجد تلاميذ لتسجيل دفعاتهم");
            return;
        }

        long[] ids = new long[cursor.getCount()];
        String[] names = new String[cursor.getCount()];

        int index = 0;
        while (cursor.moveToNext()) {
            ids[index] = cursor.getLong(0);
            names[index] = safe(cursor.getString(1));
            index++;
        }
        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("اختر التلميذ")
                .setItems(names, (dialog, which) ->
                        showPaymentForm(ids[which], names[which]))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showPaymentForm(long targetStudentId, String targetStudentName) {
        EditText amount = edit("المبلغ المستلم", "",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText date = edit("تاريخ الدفع", today(), InputType.TYPE_CLASS_DATETIME);
        EditText notes = edit("ملاحظات", "", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        LinearLayout layout = verticalLayout();
        layout.addView(text(targetStudentName, 17, NAVY, true));
        layout.addView(amount);
        layout.addView(date);
        layout.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة")
                .setView(scroll(layout))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    double value = parseAmount(amount.getText().toString());
                    String paymentDate = date.getText().toString().trim();

                    if (value <= 0 || paymentDate.isEmpty()) {
                        toast("يرجى إدخال مبلغ صحيح وتاريخ الدفع");
                        return;
                    }

                    android.content.ContentValues values =
                            new android.content.ContentValues();

                    values.put("student_id", targetStudentId);
                    values.put("amount", value);
                    values.put("payment_date", paymentDate);
                    values.put("notes", notes.getText().toString().trim());

                    long result = helper.getWritableDatabase()
                            .insert("individual_payments", null, values);

                    toast(result != -1 ? "تم تسجيل الدفعة" : "تعذر تسجيل الدفعة");
                    showSummary();
                })
                .show();
    }

    // =========================================================
    // سجل المدفوعات
    // =========================================================

    private void showPayments() {
        LinearLayout layout = verticalLayout();

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT ip.payment_date, st.name, ip.amount, ip.notes " +
                        "FROM individual_payments ip " +
                        "INNER JOIN students st ON st.id=ip.student_id " +
                        "WHERE st.school_id=? " +
                        "ORDER BY ip.payment_date DESC, ip.id DESC",
                new String[]{String.valueOf(schoolId)}
        );

        double total = 0;

        while (cursor.moveToNext()) {
            String date = safe(cursor.getString(0));
            String name = safe(cursor.getString(1));
            double amount = cursor.getDouble(2);
            String notes = safe(cursor.getString(3));
            total += amount;

            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.VERTICAL);
            item.addView(text(name, 16, NAVY, true));
            item.addView(text("التاريخ: " + date, 14, TEXT, false));
            item.addView(text("المبلغ: " + money(amount), 15, GREEN, true));
            if (!notes.isEmpty()) {
                item.addView(text("ملاحظات: " + notes, 13, TEXT, false));
            }
            addCard(layout, item, Color.WHITE, 0xFFE2E7EF);
        }

        cursor.close();

        layout.addView(text("إجمالي المدفوعات: " + money(total),
                17, GREEN, true));

        showPage("سجل المدفوعات", layout, this::showSummary);
    }

    // =========================================================
    // الحوصلة حسب الفترة
    // =========================================================

    private void showPeriodSummary() {
        EditText start = edit("تاريخ البداية yyyy-MM-dd", today(),
                InputType.TYPE_CLASS_DATETIME);
        EditText end = edit("تاريخ النهاية yyyy-MM-dd", today(),
                InputType.TYPE_CLASS_DATETIME);

        LinearLayout layout = verticalLayout();
        layout.addView(start);
        layout.addView(end);

        new AlertDialog.Builder(context)
                .setTitle("تحديد فترة الحوصلة")
                .setView(layout)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("عرض الحوصلة", (dialog, which) -> {
                    String from = start.getText().toString().trim();
                    String to = end.getText().toString().trim();

                    if (from.isEmpty() || to.isEmpty() || from.compareTo(to) > 0) {
                        toast("يرجى التحقق من تاريخ البداية والنهاية");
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
                        "WHERE st.school_id=? AND ins.session_date BETWEEN ? AND ?",
                args
        );

        double sessions = scalar(
                "SELECT COUNT(*) " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? AND ins.session_date BETWEEN ? AND ?",
                args
        );

        double due = scalar(
                "SELECT COALESCE(SUM(ins.amount),0) " +
                        "FROM individual_sessions ins " +
                        "INNER JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? AND ins.session_date BETWEEN ? AND ?",
                args
        );

        double payments = scalar(
                "SELECT COALESCE(SUM(ip.amount),0) " +
                        "FROM individual_payments ip " +
                        "INNER JOIN students st ON st.id=ip.student_id " +
                        "WHERE st.school_id=? AND ip.payment_date BETWEEN ? AND ?",
                args
        );

        LinearLayout layout = verticalLayout();

        layout.addView(text("الفترة: " + from + " إلى " + to,
                15, GOLD, true));
        layout.addView(text("عدد التلاميذ ذوي الحصص: " + (int) students,
                16, NAVY, true));
        layout.addView(text("عدد الحصص: " + (int) sessions,
                16, NAVY, true));
        layout.addView(text("مستحقات الحصص: " + money(due),
                16, BLUE, true));
        layout.addView(text("المدفوعات خلال الفترة: " + money(payments),
                16, GREEN, true));
        layout.addView(text("الفرق بينهما: " + money(due - payments),
                17, RED, true));

        layout.addView(text(
                "ملاحظة: تُحسب المستحقات حسب تاريخ الحصة، وتُحسب المدفوعات حسب تاريخ استلامها.",
                13, TEXT, false
        ));

        showPage("نتيجة الحوصلة", layout, this::showSummary);
    }

    // =========================================================
    // تحويل المبالغ
    // =========================================================

    private double parseAmount(String value) {
        try {
            return Double.parseDouble(value.trim().replace(',', '.'));
        } catch (Exception e) {
            return 0;
        }
    }
}
