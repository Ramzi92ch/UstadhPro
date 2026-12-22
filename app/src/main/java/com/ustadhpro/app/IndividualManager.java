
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
import android.view.KeyEvent;
import android.view.View;
import android.widget.*;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class IndividualManager {

    private final Context context;
    private final DatabaseHelper helper;
    private final PinManager pin;
    private final long schoolId;
    private final String schoolName;

    private long studentId;
    private String studentName = "";
    private AlertDialog mainDialog;

    private static final int NAVY = 0xFF122546;
    private static final int BLUE = 0xFF235BAA;
    private static final int GOLD = 0xFFC3973D;
    private static final int GREEN = 0xFF239155;
    private static final int RED = 0xFFBE4141;
    private static final int BG = 0xFFF5F7FB;
    private static final int TEXT = 0xFF28303C;

    private static final String MARK = "[[USTADHPRO_SESSION_V1]]";

    public IndividualManager(Context c) {
        this(c, 0, "");
    }

    public IndividualManager(Context c, long id, String name) {
        context = c;
        helper = new DatabaseHelper(c);
        pin = new PinManager(c);
        schoolId = id;
        schoolName = name == null ? "" : name;
    }

    // أدوات الواجهة
    private int dp(float n) {
        return (int) (n * context.getResources()
                .getDisplayMetrics().density);
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(new Date());
    }

    private String money(double n) {
        return String.format(Locale.getDefault(), "%.2f دج", n);
    }

    private double amount(String s) {
        try {
            return Math.max(0, Double.parseDouble(
                    s.trim().replace(',', '.')));
        } catch (Exception e) {
            return 0;
        }
    }

    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(15));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(context);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(12), dp(16), dp(12));
        l.setBackgroundColor(BG);
        return l;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView v = new TextView(context);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        v.setTextDirection(View.TEXT_DIRECTION_RTL);
        v.setPadding(dp(5), dp(7), dp(5), dp(7));
        if (bold) v.setTypeface(null, Typeface.BOLD);
        return v;
    }

    private TextView button(String s) {
        TextView v = text(s, 15, Color.WHITE, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(12), dp(12), dp(12), dp(12));
        v.setBackground(shape(BLUE, 0));
        return v;
    }

    private void addButton(LinearLayout l, String s, Runnable action) {
        TextView b = button(s);
        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(5), 0, dp(5));
        l.addView(b, p);
        b.setOnClickListener(v -> action.run());
    }

    private void addCard(LinearLayout l, View v) {
        LinearLayout card = new LinearLayout(context);
        card.setPadding(dp(12), dp(9), dp(12), dp(9));
        card.setBackground(shape(Color.WHITE, 0xFFE2E7EF));
        card.addView(v);
        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(5), 0, dp(5));
        l.addView(card, p);
    }

    private EditText edit(String hint, String value, int type) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setText(value);
        e.setTextSize(15);
        e.setTextColor(TEXT);
        e.setHintTextColor(Color.GRAY);
        e.setInputType(type);
        e.setGravity(Gravity.RIGHT);
        e.setTextDirection(View.TEXT_DIRECTION_RTL);
        e.setPadding(dp(10), dp(8), dp(10), dp(8));
        e.setBackground(shape(Color.WHITE, 0xFFD9DFE8));
        return e;
    }

    private ScrollView scroll(View v) {
        ScrollView s = new ScrollView(context);
        s.setFillViewport(true);
        s.addView(v);
        return s;
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    private boolean validSchool() {
        if (schoolId > 0) return true;
        toast("يرجى فتح الحصص الفردية من داخل المؤسسة");
        return false;
    }

    private void toast(String s) {
        Toast.makeText(context, s, Toast.LENGTH_SHORT).show();
    }

    private double scalar(String sql, String[] args) {
        Cursor c = helper.getReadableDatabase().rawQuery(sql, args);
        double n = c.moveToFirst() ? c.getDouble(0) : 0;
        c.close();
        return n;
    }

    // نافذة رئيسية واحدة للصفحات
    private void page(String title, View content, Runnable back) {
        LinearLayout root = vertical();

        TextView heading = text(title, 20, NAVY, true);
        heading.setGravity(Gravity.CENTER);
        root.addView(heading);

        root.addView(content);

        if (back != null) {
            addButton(root, "↩ عودة", back);
        }

        if (mainDialog == null) {
            mainDialog = new AlertDialog.Builder(context)
                    .setView(scroll(root))
                    .create();
            mainDialog.setOnKeyListener((d, key, event) -> {
                if (key == KeyEvent.KEYCODE_BACK &&
                        event.getAction() == KeyEvent.ACTION_UP) {
                    mainDialog.dismiss();
                    mainDialog = null;
                    return true;
                }
                return false;
            });
            mainDialog.show();
        } else {
            mainDialog.setTitle("UstadhPro");
            mainDialog.setView(scroll(root));
        }
    }

    // الحماية
    private void verifyPin(Runnable action) {
        if (!pin.hasPin()) {
            new AlertDialog.Builder(context)
                    .setTitle("الحماية")
                    .setMessage("يجب ضبط رمز PIN من قسم الحماية أولاً.")
                    .setPositiveButton("حسناً", null)
                    .show();
            return;
        }

        EditText e = edit("أدخل رمز PIN", "",
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD);

        new AlertDialog.Builder(context)
                .setTitle("التحقق من الهوية")
                .setView(e)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("تحقق", (d, w) -> {
                    if (pin.verifyPin(e.getText().toString().trim()))
                        action.run();
                    else toast("رمز PIN غير صحيح");
                }).show();
    }

    // القائمة الرئيسية
    public void showMenu() {
        if (!validSchool()) return;
        mainDialog = null;

        LinearLayout l = vertical();
        TextView school = text("المؤسسة: " + schoolName, 14, GOLD, true);
        school.setGravity(Gravity.CENTER);
        l.addView(school);

        addButton(l, "➕ إضافة تلميذ", this::addStudent);
        addButton(l, "👨‍🎓 قائمة التلاميذ", this::showStudents);
        addButton(l, "📊 حوصلة الحصص الفردية", this::showSummary);

        page("إدارة الحصص الفردية", l, null);
    }

    // إضافة تلميذ: الاسم واللقب في خانة واحدة
    private void addStudent() {
        EditText name = edit("الاسم واللقب", "", InputType.TYPE_CLASS_TEXT);
        EditText level = edit("المستوى الدراسي", "", InputType.TYPE_CLASS_TEXT);
        EditText phone = edit("رقم هاتف ولي الأمر", "",
                InputType.TYPE_CLASS_PHONE);

        LinearLayout l = vertical();
        l.addView(name);
        l.addView(level);
        l.addView(phone);

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ")
                .setView(scroll(l))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) {
                        toast("يرجى إدخال الاسم واللقب");
                        return;
                    }

                    ContentValues v = new ContentValues();
                    v.put("school_id", schoolId);
                    v.put("name", n);
                    v.put("level", level.getText().toString().trim());
                    v.put("guardian_phone", phone.getText().toString().trim());

                    long result = db().insert("students", null, v);
                    if (result != -1) {
                        toast("تمت إضافة التلميذ");
                        showStudents();
                    } else toast("تعذرت إضافة التلميذ");
                }).show();
    }

    // قائمة التلاميذ
    private void showStudents() {
        LinearLayout l = vertical();
        addButton(l, "➕ إضافة تلميذ", this::addStudent);

        Cursor c = db().rawQuery(
                "SELECT id,name FROM students WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)});

        if (!c.moveToFirst())
            l.addView(text("لا يوجد تلاميذ مسجلون", 15, TEXT, false));

        do {
            if (c.isAfterLast()) break;

            long id = c.getLong(0);
            String name = safe(c.getString(1));

            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView label = text("👨‍🎓 " + name, 16, NAVY, true);
            label.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));

            TextView settings = button("⚙");
            settings.setBackground(shape(NAVY, 0));

            row.addView(label);
            row.addView(settings);
            addCard(l, row);

            label.setOnClickListener(v -> {
                studentId = id;
                studentName = name;
                showStudentSessions();
            });

            settings.setOnClickListener(v -> {
                studentId = id;
                studentName = name;
                showStudentSettings();
            });
        } while (c.moveToNext());

        c.close();
        page("قائمة التلاميذ", l, this::showMenu);
    }

    // إعدادات التلميذ: الإبقاء على وظائف المسنن
    private void showStudentSettings() {
        LinearLayout l = vertical();
        l.addView(text(studentName, 19, NAVY, true));

        addButton(l, "✏️ تعديل الاسم واللقب",
                () -> verifyPin(this::editStudentName));

        addButton(l, "✏️ تعديل المستوى الدراسي",
                () -> verifyPin(() ->
                        editStudentField("level", "تعديل المستوى")));

        addButton(l, "✏️ تعديل رقم الهاتف",
                () -> verifyPin(() ->
                        editStudentField("guardian_phone", "تعديل رقم الهاتف")));

        addButton(l, "🗑️ حذف التلميذ",
                () -> verifyPin(this::confirmDeleteStudent));

        page("إعدادات التلميذ", l, this::showStudents);
    }

    private void editStudentName() {
        String first = studentName;
        String last = "";
        int split = studentName.indexOf(' ');
        if (split >= 0) {
            first = studentName.substring(0, split).trim();
            last = studentName.substring(split + 1).trim();
        }

        EditText a = edit("الاسم", first, InputType.TYPE_CLASS_TEXT);
        EditText b = edit("اللقب", last, InputType.TYPE_CLASS_TEXT);

        LinearLayout l = vertical();
        l.addView(a);
        l.addView(b);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الاسم واللقب")
                .setView(scroll(l))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (d, w) -> {
                    String n = a.getText().toString().trim();
                    String s = b.getText().toString().trim();

                    if (n.isEmpty() || s.isEmpty()) {
                        toast("يرجى إدخال الاسم واللقب");
                        return;
                    }

                    String full = n + " " + s;
                    ContentValues v = new ContentValues();
                    v.put("name", full);

                    int r = db().update("students", v,
                            "id=? AND school_id=?",
                            new String[]{String.valueOf(studentId),
                                    String.valueOf(schoolId)});

                    if (r > 0) {
                        studentName = full;
                        toast("تم تعديل الاسم واللقب");
                        showStudentSettings();
                    } else toast("تعذر تعديل بيانات التلميذ");
                }).show();
    }

    private void editStudentField(String column, String title) {
        if (!column.equals("level") &&
                !column.equals("guardian_phone")) return;

        Cursor c = db().rawQuery("SELECT " + column +
                " FROM students WHERE id=? AND school_id=?",
                new String[]{String.valueOf(studentId),
                        String.valueOf(schoolId)});

        String old = c.moveToFirst() ? safe(c.getString(0)) : "";
        c.close();

        int type = column.equals("guardian_phone")
                ? InputType.TYPE_CLASS_PHONE : InputType.TYPE_CLASS_TEXT;

        EditText e = edit("القيمة الجديدة", old, type);

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(e)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (d, w) -> {
                    ContentValues v = new ContentValues();
                    v.put(column, e.getText().toString().trim());

                    int r = db().update("students", v,
                            "id=? AND school_id=?",
                            new String[]{String.valueOf(studentId),
                                    String.valueOf(schoolId)});

                    toast(r > 0 ? "تم حفظ التعديل" : "تعذر حفظ التعديل");
                    showStudentSettings();
                }).show();
    }

    private void confirmDeleteStudent() {
        new AlertDialog.Builder(context)
                .setTitle("حذف التلميذ")
                .setMessage("سيتم حذف التلميذ وحصصه نهائياً. هل تريد المتابعة؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف نهائياً", (d, w) -> {
                    int r = db().delete("students",
                            "id=? AND school_id=?",
                            new String[]{String.valueOf(studentId),
                                    String.valueOf(schoolId)});
                    toast(r > 0 ? "تم حذف التلميذ" : "تعذر الحذف");
                    showStudents();
                }).show();
    }

    // حفظ الموضوع والملاحظات وحالة الدفع داخل notes
    private String encode(String s) {
        return Base64.encodeToString(
                safe(s).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    private String decode(String s) {
        try {
            return new String(Base64.decode(s, Base64.NO_WRAP),
                    StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    private String pack(String topic, String notes, boolean paid) {
        return MARK + encode(topic) + "|" + encode(notes) +
                "|" + (paid ? "1" : "0");
    }

    private String[] unpack(String raw) {
        if (raw == null || !raw.startsWith(MARK))
            return new String[]{"", safe(raw), "0"};

        try {
            String[] p = raw.substring(MARK.length()).split("\\|", -1);
            if (p.length != 3) return new String[]{"", safe(raw), "0"};
            return new String[]{decode(p[0]), decode(p[1]),
                    "1".equals(p[2]) ? "1" : "0"};
        } catch (Exception e) {
            return new String[]{"", safe(raw), "0"};
        }
    }

    // حصص التلميذ
    private void showStudentSessions() {
        LinearLayout l = vertical();
        l.addView(text(studentName, 20, NAVY, true));
        addButton(l, "➕ إضافة حصة", this::addSession);

        Cursor c = db().rawQuery(
                "SELECT ins.id,ins.session_number,ins.session_date," +
                        "ins.amount,ins.notes FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.student_id=? AND st.school_id=? " +
                        "ORDER BY ins.session_number DESC",
                new String[]{String.valueOf(studentId),
                        String.valueOf(schoolId)});

        if (!c.moveToFirst())
            l.addView(text("لا توجد حصص مسجلة", 15, TEXT, false));

        do {
            if (c.isAfterLast()) break;

            long id = c.getLong(0);
            int number = c.getInt(1);
            String date = safe(c.getString(2));
            double value = c.getDouble(3);
            boolean paid = "1".equals(unpack(c.getString(4))[2]);

            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(8), dp(10), dp(8));
            row.setBackground(shape(
                    paid ? 0xFFE8F5EC : Color.WHITE,
                    paid ? 0xFF9BCBA9 : 0xFFE2E7EF));

            LinearLayout info = new LinearLayout(context);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
            info.addView(text("الحصة " + number, 17, NAVY, true));
            info.addView(text("التاريخ: " + date, 14, TEXT, false));
            info.addView(text("المبلغ: " + money(value), 14, TEXT, true));

            TextView gear = button("⚙");
            gear.setBackground(shape(NAVY, 0));

            row.addView(info);
            row.addView(gear);

            LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(-1, -2);
            p.setMargins(0, dp(5), 0, dp(5));
            l.addView(row, p);

            row.setOnClickListener(v -> showSessionDetails(id));
            gear.setOnClickListener(v -> showSessionOptions(id));
        } while (c.moveToNext());

        c.close();
        page("حصص " + studentName, l, this::showStudents);
    }

    // إضافة حصة دون سعر افتراضي للتلميذ
    private void addSession() {
        EditText date = edit("تاريخ الحصة yyyy-MM-dd", today(),
                InputType.TYPE_CLASS_DATETIME);
        EditText topic = edit("موضوع الحصة", "", InputType.TYPE_CLASS_TEXT);
        EditText amountField = edit("مبلغ الحصة", "0",
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText notes = edit("ملاحظات إضافية", "",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        LinearLayout l = vertical();
        l.addView(date);
        l.addView(topic);
        l.addView(amountField);
        l.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("إضافة حصة")
                .setView(scroll(l))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (d, w) -> {
                    String dt = date.getText().toString().trim();
                    if (dt.isEmpty()) {
                        toast("يرجى إدخال التاريخ");
                        return;
                    }

                    Cursor c = db().rawQuery(
                            "SELECT COALESCE(MAX(session_number),0)+1 " +
                                    "FROM individual_sessions WHERE student_id=?",
                            new String[]{String.valueOf(studentId)});
                    int number = c.moveToFirst() ? c.getInt(0) : 1;
                    c.close();

                    ContentValues v = new ContentValues();
                    v.put("student_id", studentId);
                    v.put("session_number", number);
                    v.put("session_date", dt);
                    v.put("amount", amount(amountField.getText().toString()));
                    v.put("notes", pack(topic.getText().toString().trim(),
                            notes.getText().toString().trim(), false));

                    long result = db().insert("individual_sessions", null, v);
                    if (result != -1) {
                        toast("تمت إضافة الحصة رقم " + number);
                        showStudentSessions();
                    } else toast("تعذرت إضافة الحصة");
                }).show();
    }

    // تفاصيل الحصة
    private void showSessionDetails(long id) {
        Cursor c = sessionCursor(id);
        if (c == null) return;

        int number = c.getInt(0);
        String date = safe(c.getString(1));
        double value = c.getDouble(2);
        String[] data = unpack(c.getString(3));
        c.close();

        boolean paid = "1".equals(data[2]);

        String details = "رقم الحصة: " + number +
                "\nالتاريخ: " + date +
                "\nالموضوع: " + data[0] +
                "\nالمبلغ: " + money(value) +
                "\nالملاحظات: " + data[1] +
                "\nحالة الدفع: " + (paid ? "مدفوعة" : "غير مدفوعة");

        new AlertDialog.Builder(context)
                .setTitle("الحصة " + number)
                .setMessage(details)
                .setNegativeButton("إغلاق", null)
                .setPositiveButton(paid ? "إلغاء الدفع" : "تم الدفع",
                        (d, w) -> setPaid(id, !paid))
                .show();
    }

    // مسنن الحصة: خيارات مباشرة
    private void showSessionOptions(long id) {
        new AlertDialog.Builder(context)
                .setTitle("إعدادات الحصة")
                .setItems(new String[]{
                        "✏️ تعديل معلومات الحصة",
                        "🗑️ حذف الحصة نهائياً"
                }, (d, which) -> {
                    if (which == 0) verifyPin(() -> editSession(id));
                    else verifyPin(() -> confirmDeleteSession(id));
                }).show();
    }

    private Cursor sessionCursor(long id) {
        Cursor c = db().rawQuery(
                "SELECT ins.session_number,ins.session_date," +
                        "ins.amount,ins.notes FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.id=? AND ins.student_id=? AND st.school_id=?",
                new String[]{String.valueOf(id),
                        String.valueOf(studentId),
                        String.valueOf(schoolId)});

        if (!c.moveToFirst()) {
            c.close();
            toast("الحصة غير موجودة");
            return null;
        }
        return c;
    }

    private void setPaid(long id, boolean paid) {
        Cursor c = sessionCursor(id);
        if (c == null) return;
        String[] old = unpack(c.getString(3));
        c.close();

        ContentValues v = new ContentValues();
        v.put("notes", pack(old[0], old[1], paid));

        int r = db().update("individual_sessions", v,
                "id=? AND student_id=? AND student_id IN " +
                        "(SELECT id FROM students WHERE school_id=?)",
                new String[]{String.valueOf(id),
                        String.valueOf(studentId),
                        String.valueOf(schoolId)});

        toast(r > 0 ? "تم تحديث حالة الدفع" : "تعذر التحديث");
        showStudentSessions();
    }

    // تعديل الحصة
    private void editSession(long id) {
        Cursor c = sessionCursor(id);
        if (c == null) return;

        String oldDate = safe(c.getString(1));
        String oldAmount = String.valueOf(c.getDouble(2));
        String[] old = unpack(c.getString(3));
        c.close();

        EditText date = edit("تاريخ الحصة", oldDate,
                InputType.TYPE_CLASS_DATETIME);
        EditText topic = edit("موضوع الحصة", old[0],
                InputType.TYPE_CLASS_TEXT);
        EditText value = edit("مبلغ الحصة", oldAmount,
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText notes = edit("ملاحظات إضافية", old[1],
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        LinearLayout l = vertical();
        l.addView(date);
        l.addView(topic);
        l.addView(value);
        l.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الحصة")
                .setView(scroll(l))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ التعديلات", (d, w) -> {
                    String dt = date.getText().toString().trim();
                    if (dt.isEmpty()) {
                        toast("يرجى إدخال التاريخ");
                        return;
                    }

                    ContentValues v = new ContentValues();
                    v.put("session_date", dt);
                    v.put("amount", amount(value.getText().toString()));
                    v.put("notes", pack(topic.getText().toString().trim(),
                            notes.getText().toString().trim(),
                            "1".equals(old[2])));

                    int r = db().update("individual_sessions", v,
                            "id=? AND student_id=? AND student_id IN " +
                                    "(SELECT id FROM students WHERE school_id=?)",
                            new String[]{String.valueOf(id),
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)});

                    toast(r > 0 ? "تم تعديل الحصة" : "تعذر تعديل الحصة");
                    showStudentSessions();
                }).show();
    }

    private void confirmDeleteSession(long id) {
        new AlertDialog.Builder(context)
                .setTitle("حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة نهائياً؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (d, w) -> {
                    int r = db().delete("individual_sessions",
                            "id=? AND student_id=? AND student_id IN " +
                                    "(SELECT id FROM students WHERE school_id=?)",
                            new String[]{String.valueOf(id),
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)});

                    toast(r > 0 ? "تم حذف الحصة" : "تعذر حذف الحصة");
                    showStudentSessions();
                }).show();
    }

    // الحوصلة العامة دون مدفوعات
    private void showSummary() {
        String[] a = {String.valueOf(schoolId)};

        double students = scalar(
                "SELECT COUNT(*) FROM students WHERE school_id=?", a);

        double sessions = scalar(
                "SELECT COUNT(*) FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=?", a);

        double total = scalar(
                "SELECT COALESCE(SUM(ins.amount),0) " +
                        "FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=?", a);

        LinearLayout l = vertical();
        l.addView(text("عدد التلاميذ: " + (int) students, 17, NAVY, true));
        l.addView(text("عدد الحصص: " + (int) sessions, 17, NAVY, true));
        l.addView(text("مجموع مبالغ الحصص: " + money(total),
                18, BLUE, true));

        addButton(l, "📅 حوصلة حسب فترة زمنية",
                this::showPeriodSummary);

        page("حوصلة الحصص الفردية", l, this::showMenu);
    }

    // تحديد الفترة
    private void showPeriodSummary() {
        EditText from = edit("تاريخ البداية yyyy-MM-dd", today(),
                InputType.TYPE_CLASS_DATETIME);
        EditText to = edit("تاريخ النهاية yyyy-MM-dd", today(),
                InputType.TYPE_CLASS_DATETIME);

        LinearLayout l = vertical();
        l.addView(from);
        l.addView(to);

        new AlertDialog.Builder(context)
                .setTitle("تحديد فترة الحوصلة")
                .setView(scroll(l))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("عرض", (d, w) -> {
                    String a = from.getText().toString().trim();
                    String b = to.getText().toString().trim();

                    if (a.isEmpty() || b.isEmpty() || a.compareTo(b) > 0) {
                        toast("يرجى التحقق من التاريخين");
                        return;
                    }
                    displayPeriodSummary(a, b);
                }).show();
    }

    private void displayPeriodSummary(String from, String to) {
        String[] a = {String.valueOf(schoolId), from, to};

        double students = scalar(
                "SELECT COUNT(DISTINCT st.id) FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? AND ins.session_date BETWEEN ? AND ?", a);

        double sessions = scalar(
                "SELECT COUNT(*) FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? AND ins.session_date BETWEEN ? AND ?", a);

        double total = scalar(
                "SELECT COALESCE(SUM(ins.amount),0) FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? AND ins.session_date BETWEEN ? AND ?", a);

        LinearLayout l = vertical();
        l.addView(text("الفترة: " + from + " إلى " + to,
                15, GOLD, true));
        l.addView(text("عدد التلاميذ: " + (int) students,
                16, NAVY, true));
        l.addView(text("عدد الحصص: " + (int) sessions,
                16, NAVY, true));
        l.addView(text("مجموع مبالغ الحصص: " + money(total),
                17, BLUE, true));

        page("نتيجة الحوصلة", l, this::showSummary);
    }
}
