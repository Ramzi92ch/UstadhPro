
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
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
    private FrameLayout pageContainer;
    private Runnable currentBack;

    private static final int NAVY = 0xFF122546;
    private static final int BLUE = 0xFF235BAA;
    private static final int GOLD = 0xFFC3973D;
    private static final int GREEN = 0xFF239155;
    private static final int BG = 0xFFF5F7FB;
    private static final int TEXT = 0xFF28303C;

    private static final int PAID_BG = 0xFFE8F5EC;
    private static final int PAID_BORDER = 0xFF9BCBA9;
    private static final int UNPAID_BG = 0xFFFFF1E5;
    private static final int UNPAID_BORDER = 0xFFF0BD8D;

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
        Cursor c = null;
        try {
            c = helper.getReadableDatabase().rawQuery(sql, args);
            return c.moveToFirst() ? c.getDouble(0) : 0;
        } finally {
            if (c != null) c.close();
        }
    }

    // نظام التنقل بين الصفحات
    private void page(String title, View content, Runnable back) {

        LinearLayout root = vertical();

        TextView heading = text(title, 20, NAVY, true);
        heading.setGravity(Gravity.CENTER);
        root.addView(heading);
        root.addView(content);

        currentBack = back;

        if (back != null) {
            addButton(root, "↩ عودة", back);
        }

        if (mainDialog == null || !mainDialog.isShowing()) {

            pageContainer = new FrameLayout(context);
            pageContainer.setBackgroundColor(BG);
            pageContainer.addView(scroll(root));

            mainDialog = new AlertDialog.Builder(context)
                    .setView(pageContainer)
                    .create();

            mainDialog.setOnKeyListener((dialog, key, event) -> {
                if (key == KeyEvent.KEYCODE_BACK &&
                        event.getAction() == KeyEvent.ACTION_UP) {

                    if (currentBack != null) {
                        Runnable action = currentBack;
                        action.run();
                    } else {
                        mainDialog.dismiss();
                    }
                    return true;
                }
                return false;
            });

            mainDialog.setOnDismissListener(dialog -> {
                mainDialog = null;
                pageContainer = null;
                currentBack = null;
            });

            mainDialog.show();

            if (mainDialog.getWindow() != null) {
                mainDialog.getWindow().setLayout(
                        (int) (context.getResources()
                                .getDisplayMetrics().widthPixels * 0.94),
                        -1);
            }

        } else {
            pageContainer.removeAllViews();
            pageContainer.addView(scroll(root));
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
                    if (pin.verifyPin(e.getText().toString().trim())) {
                        action.run();
                    } else {
                        toast("رمز PIN غير صحيح");
                    }
                }).show();
    }

    // القائمة الرئيسية
    public void showMenu() {
        if (!validSchool()) return;

        LinearLayout l = vertical();

        TextView school = text(
                "المؤسسة: " + schoolName, 14, GOLD, true);
        school.setGravity(Gravity.CENTER);
        l.addView(school);

        addButton(l, "➕ إضافة تلميذ", this::addStudent);
        addButton(l, "👨‍🎓 قائمة التلاميذ", this::showStudents);
        addButton(l, "📊 حوصلة الحصص الفردية", this::showSummary);

        page("إدارة الحصص الفردية", l, null);
    }

    // =========================================
// فتح تلميذ من نتائج البحث الشامل
// =========================================

public void openSearchStudent(long id, String name) {

    if (!validSchool()) return;

    if (id <= 0) {
        toast("معرّف التلميذ غير صحيح");
        return;
    }

    Cursor c = null;

    try {
        c = db().rawQuery(
                "SELECT id, name FROM students " +
                "WHERE id=? AND school_id=?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(schoolId)
                }
        );

        if (!c.moveToFirst()) {
            toast("التلميذ غير موجود في هذه المؤسسة");
            return;
        }

        studentId = c.getLong(0);
        studentName = safe(c.getString(1));

    } finally {
        if (c != null) c.close();
    }

    showStudentSessions();
}


// =========================================
// فتح حصة فردية من نتائج البحث الشامل
// =========================================

public void openSearchSession(
        long studentIdValue,
        String studentNameValue,
        long sessionId
) {

    if (!validSchool()) return;

    if (studentIdValue <= 0 || sessionId <= 0) {
        toast("بيانات الحصة غير صحيحة");
        return;
    }

    studentId = studentIdValue;
    studentName = safe(studentNameValue);

    Cursor c = null;

    try {
        c = db().rawQuery(
                "SELECT st.name " +
                "FROM individual_sessions ins " +
                "JOIN students st ON st.id=ins.student_id " +
                "WHERE ins.id=? " +
                "AND ins.student_id=? " +
                "AND st.school_id=?",
                new String[]{
                        String.valueOf(sessionId),
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                }
        );

        if (!c.moveToFirst()) {
            toast("الحصة غير موجودة في هذه المؤسسة");
            return;
        }

        studentName = safe(c.getString(0));

    } finally {
        if (c != null) c.close();
    }

    showSessionDetails(sessionId);
}
    
    // إضافة تلميذ
    private void addStudent() {

        EditText name = edit(
                "الاسم واللقب", "", InputType.TYPE_CLASS_TEXT);

        EditText level = edit(
                "المستوى الدراسي", "", InputType.TYPE_CLASS_TEXT);

        EditText phone = edit(
                "رقم هاتف ولي الأمر", "",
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
                    v.put("guardian_phone",
                            phone.getText().toString().trim());

                    long result = db().insert("students", null, v);

                    if (result != -1) {
                        toast("تمت إضافة التلميذ");
                        showStudents();
                    } else {
                        toast("تعذرت إضافة التلميذ");
                    }

                }).show();
    }

    // قائمة التلاميذ والبحث
    private void showStudents() {

        LinearLayout l = vertical();

        addButton(l, "➕ إضافة تلميذ", this::addStudent);

        EditText search = edit(
                "ابحث عن تلميذ بالاسم واللقب",
                "", InputType.TYPE_CLASS_TEXT);

        l.addView(search);

        LinearLayout list = vertical();
        l.addView(list);

        Runnable refresh = () -> {

            list.removeAllViews();

            Cursor c = null;

            try {
                c = db().rawQuery(
                        "SELECT id,name,level,guardian_phone " +
                                "FROM students WHERE school_id=? " +
                                "AND name LIKE ? ORDER BY name",
                        new String[]{
                                String.valueOf(schoolId),
                                "%" + search.getText().toString().trim() + "%"
                        });

                if (!c.moveToFirst()) {
                    list.addView(text(
                            "لا يوجد تلاميذ مطابقون للبحث",
                            15, TEXT, false));
                    return;
                }

                do {
                    long id = c.getLong(0);
                    String name = safe(c.getString(1));
                    String level = safe(c.getString(2));
                    String phone = safe(c.getString(3));

                    LinearLayout row = new LinearLayout(context);
                    row.setGravity(Gravity.CENTER_VERTICAL);

                    LinearLayout info = new LinearLayout(context);
                    info.setOrientation(LinearLayout.VERTICAL);
                    info.setLayoutParams(
                            new LinearLayout.LayoutParams(0, -2, 1));

                    TextView label = text(
                            "👨‍🎓 " + name, 16, NAVY, true);

                    info.addView(label);

                    if (!level.isEmpty()) {
                        info.addView(text(
                                "المستوى: " + level,
                                13, TEXT, false));
                    }

                    if (!phone.isEmpty()) {
                        info.addView(text(
                                "هاتف ولي الأمر: " + phone,
                                13, TEXT, false));
                    }

                    TextView settings = button("⚙");
                    settings.setBackground(shape(NAVY, 0));

                    row.addView(info);
                    row.addView(settings);

                    addCard(list, row);

                    info.setOnClickListener(v -> {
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

            } finally {
                if (c != null) c.close();
            }
        };

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                refresh.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        refresh.run();

        page("قائمة التلاميذ", l, this::showMenu);
    }

    // إعدادات التلميذ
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
                        editStudentField(
                                "guardian_phone", "تعديل رقم الهاتف")));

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

        EditText a = edit(
                "الاسم", first, InputType.TYPE_CLASS_TEXT);

        EditText b = edit(
                "اللقب", last, InputType.TYPE_CLASS_TEXT);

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

                    int r = db().update(
                            "students", v,
                            "id=? AND school_id=?",
                            new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            });

                    if (r > 0) {
                        studentName = full;
                        toast("تم تعديل الاسم واللقب");
                        showStudentSettings();
                    } else {
                        toast("تعذر تعديل بيانات التلميذ");
                    }

                }).show();
    }

    private void editStudentField(String column, String title) {

        if (!column.equals("level") &&
                !column.equals("guardian_phone")) return;

        Cursor c = null;
        String old = "";

        try {
            c = db().rawQuery(
                    "SELECT " + column +
                            " FROM students WHERE id=? AND school_id=?",
                    new String[]{
                            String.valueOf(studentId),
                            String.valueOf(schoolId)
                    });

            if (c.moveToFirst()) old = safe(c.getString(0));

        } finally {
            if (c != null) c.close();
        }

        int type = column.equals("guardian_phone")
                ? InputType.TYPE_CLASS_PHONE
                : InputType.TYPE_CLASS_TEXT;

        EditText e = edit("القيمة الجديدة", old, type);

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(e)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (d, w) -> {

                    ContentValues v = new ContentValues();
                    v.put(column, e.getText().toString().trim());

                    int r = db().update(
                            "students", v,
                            "id=? AND school_id=?",
                            new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            });

                    toast(r > 0
                            ? "تم حفظ التعديل"
                            : "تعذر حفظ التعديل");

                    showStudentSettings();

                }).show();
    }

    private void confirmDeleteStudent() {

        new AlertDialog.Builder(context)
                .setTitle("حذف التلميذ")
                .setMessage(
                        "سيتم حذف التلميذ وحصصه نهائياً. " +
                                "هل تريد المتابعة؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف نهائياً", (d, w) -> {

                    int r = db().delete(
                            "students",
                            "id=? AND school_id=?",
                            new String[]{
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            });

                    toast(r > 0
                            ? "تم حذف التلميذ"
                            : "تعذر الحذف");

                    showStudents();

                }).show();
    }

  
    // =========================================
    // قائمة حصص التلميذ
    // =========================================

    private void showStudentSessions() {

        LinearLayout l = vertical();

        l.addView(text(studentName, 20, NAVY, true));

        addButton(l, "➕ إضافة حصة", this::addSession);

        Cursor c = null;

        try {
            c = db().rawQuery(
                    "SELECT ins.id,ins.session_number," +
                            "ins.session_date,ins.start_time," +
                            "ins.end_time,ins.amount,ins.notes " +
                            "FROM individual_sessions ins " +
                            "JOIN students st ON st.id=ins.student_id " +
                            "WHERE ins.student_id=? AND st.school_id=? " +
                            "ORDER BY ins.session_number DESC",
                    new String[]{
                            String.valueOf(studentId),
                            String.valueOf(schoolId)
                    });

            if (!c.moveToFirst()) {
                l.addView(text(
                        "لا توجد حصص مسجلة",
                        15, TEXT, false));
            } else {

                do {
                    long id = c.getLong(0);
                    int number = c.getInt(1);
                    String date = safe(c.getString(2));
                    String start = safe(c.getString(3));
                    String end = safe(c.getString(4));
                    double value = c.getDouble(5);

                    boolean paid =
                            "1".equals(unpack(c.getString(6))[2]);

                    LinearLayout row = new LinearLayout(context);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(10), dp(8), dp(10), dp(8));

                    row.setBackground(shape(
                            paid ? PAID_BG : UNPAID_BG,
                            paid ? PAID_BORDER : UNPAID_BORDER));

                    LinearLayout info = new LinearLayout(context);
                    info.setOrientation(LinearLayout.VERTICAL);
                    info.setLayoutParams(
                            new LinearLayout.LayoutParams(0, -2, 1));

                    info.addView(text(
                            "الحصة " + number,
                            17, NAVY, true));

                    info.addView(text(
                            "التاريخ: " + date,
                            14, TEXT, false));

                    if (!start.isEmpty() || !end.isEmpty()) {
                        info.addView(text(
                                "الوقت: " + start + " - " + end,
                                14, TEXT, false));
                    }

                    info.addView(text(
                            "المبلغ: " + money(value),
                            14, TEXT, true));

                    TextView gear = button("⚙");
                    gear.setBackground(shape(NAVY, 0));

                    row.addView(info);
                    row.addView(gear);

                    LinearLayout.LayoutParams p =
                            new LinearLayout.LayoutParams(-1, -2);

                    p.setMargins(0, dp(5), 0, dp(5));
                    l.addView(row, p);

                    row.setOnClickListener(v ->
                            showSessionDetails(id));

                    gear.setOnClickListener(v ->
                            showSessionOptions(id));

                } while (c.moveToNext());
            }

        } finally {
            if (c != null) c.close();
        }

        page("حصص " + studentName, l, this::showStudents);
    }

    // =========================================
    // إضافة حصة
    // =========================================

    private void addSession() {

        EditText date = edit(
                "تاريخ الحصة yyyy-MM-dd",
                today(), InputType.TYPE_CLASS_DATETIME);

        EditText start = edit(
                "وقت البداية مثال 08:00",
                "", InputType.TYPE_CLASS_DATETIME);

        EditText end = edit(
                "وقت النهاية مثال 09:30",
                "", InputType.TYPE_CLASS_DATETIME);

        EditText topic = edit(
                "موضوع الحصة",
                "", InputType.TYPE_CLASS_TEXT);

        EditText amountField = edit(
                "مبلغ الحصة",
                "0",
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL);

        EditText notes = edit(
                "ملاحظات إضافية",
                "",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        LinearLayout l = vertical();
        l.addView(date);
        l.addView(start);
        l.addView(end);
        l.addView(topic);
        l.addView(amountField);
        l.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("إضافة حصة")
                .setView(scroll(l))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (d, w) -> {

                    String dt = date.getText().toString().trim();
                    String st = start.getText().toString().trim();
                    String en = end.getText().toString().trim();

                    if (dt.isEmpty()) {
                        toast("يرجى إدخال التاريخ");
                        return;
                    }

                    if (!validTime(st) || !validTime(en)) {
                        toast("صيغة الوقت يجب أن تكون مثل 08:00");
                        return;
                    }

                    SQLiteDatabase database = db();
                    long result = -1;
                    int number = 0;

                    database.beginTransaction();

                    try {
                        Cursor cursor = null;

                        try {
                            cursor = database.rawQuery(
                                    "SELECT COALESCE(MAX(session_number),0)+1 " +
                                            "FROM individual_sessions " +
                                            "WHERE student_id=?",
                                    new String[]{
                                            String.valueOf(studentId)
                                    });

                            if (cursor.moveToFirst()) {
                                number = cursor.getInt(0);
                            } else {
                                number = 1;
                            }

                        } finally {
                            if (cursor != null) cursor.close();
                        }

                        ContentValues v = new ContentValues();
                        v.put("student_id", studentId);
                        v.put("session_number", number);
                        v.put("session_date", dt);
                        v.put("start_time", st);
                        v.put("end_time", en);
                        v.put("amount",
                                amount(amountField.getText().toString()));

                        v.put("notes", pack(
                                topic.getText().toString().trim(),
                                notes.getText().toString().trim(),
                                false));

                        result = database.insert(
                                "individual_sessions", null, v);

                        if (result != -1) {
                            database.setTransactionSuccessful();
                        }

                    } finally {
                        database.endTransaction();
                    }

                    if (result != -1) {
                        toast("تمت إضافة الحصة رقم " + number);
                        showStudentSessions();
                    } else {
                        toast("تعذرت إضافة الحصة");
                    }

                }).show();
    }

    private boolean validTime(String time) {
        if (time == null || time.trim().isEmpty()) return true;

        return time.matches("^([01]\\d|2[0-3]):[0-5]\\d$");
    }

    // =========================================
    // تفاصيل الحصة وزر الدفع
    // =========================================

    private void showSessionDetails(long id) {

        Cursor c = sessionCursor(id);
        if (c == null) return;

        int number = c.getInt(0);
        String date = safe(c.getString(1));
        String start = safe(c.getString(2));
        String end = safe(c.getString(3));
        double value = c.getDouble(4);

        String[] data = unpack(c.getString(5));
        c.close();

        boolean paid = "1".equals(data[2]);

        String details =
                "رقم الحصة: " + number +
                "\nالتاريخ: " + date +
                "\nوقت البداية: " + (start.isEmpty() ? "غير محدد" : start) +
                "\nوقت النهاية: " + (end.isEmpty() ? "غير محدد" : end) +
                "\nالموضوع: " + data[0] +
                "\nالمبلغ: " + money(value) +
                "\nالملاحظات: " + data[1] +
                "\nحالة الدفع: " + (paid ? "تم الدفع" : "لم يتم الدفع");

        AlertDialog detailsDialog = new AlertDialog.Builder(context)
                .setTitle("تفاصيل الحصة " + number)
                .setMessage(details)
                .setNegativeButton("إغلاق", null)
                .setPositiveButton(
                        paid ? "إلغاء الدفع" : "تسجيل الدفع – تم الدفع",
                        (dialog, which) -> setPaid(id, !paid))
                .create();

        detailsDialog.show();

        Button paymentButton =
                detailsDialog.getButton(AlertDialog.BUTTON_POSITIVE);

        if (paymentButton != null) {
            paymentButton.setTextColor(
                    paid ? Color.rgb(190, 75, 45) : GREEN);
        }
    }

    // =========================================
    // خيارات الحصة من المسنن
    // =========================================

    private void showSessionOptions(long id) {

        new AlertDialog.Builder(context)
                .setTitle("إعدادات الحصة")
                .setItems(new String[]{
                        "✏️ تعديل معلومات الحصة",
                        "🗑️ حذف الحصة نهائياً"
                }, (d, which) -> {

                    if (which == 0) {
                        verifyPin(() -> editSession(id));
                    } else {
                        verifyPin(() -> confirmDeleteSession(id));
                    }

                }).show();
    }

    // =========================================
    // قراءة بيانات الحصة
    // =========================================

    private Cursor sessionCursor(long id) {

        Cursor c = db().rawQuery(
                "SELECT ins.session_number,ins.session_date," +
                        "ins.start_time,ins.end_time," +
                        "ins.amount,ins.notes " +
                        "FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE ins.id=? AND ins.student_id=? " +
                        "AND st.school_id=?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                });

        if (!c.moveToFirst()) {
            c.close();
            toast("الحصة غير موجودة");
            return null;
        }

        return c;
    }

    // =========================================
    // تفعيل وإلغاء الدفع
    // =========================================

    private void setPaid(long id, boolean paid) {

        Cursor c = sessionCursor(id);
        if (c == null) return;

        String[] old = unpack(c.getString(5));
        c.close();

        ContentValues v = new ContentValues();

        v.put("notes", pack(old[0], old[1], paid));

        int r = db().update(
                "individual_sessions",
                v,
                "id=? AND student_id=? AND student_id IN " +
                        "(SELECT id FROM students WHERE school_id=?)",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                });

        if (r > 0) {
            toast(paid
                    ? "تم تسجيل دفع الحصة"
                    : "تم إلغاء حالة الدفع");
        } else {
            toast("تعذر تحديث حالة الدفع");
        }

        showStudentSessions();
    }

    // =========================================
    // تعديل الحصة
    // =========================================

    private void editSession(long id) {

        Cursor c = sessionCursor(id);
        if (c == null) return;

        String oldDate = safe(c.getString(1));
        String oldStart = safe(c.getString(2));
        String oldEnd = safe(c.getString(3));
        String oldAmount = String.valueOf(c.getDouble(4));

        String[] old = unpack(c.getString(5));
        c.close();

        EditText date = edit(
                "تاريخ الحصة yyyy-MM-dd",
                oldDate, InputType.TYPE_CLASS_DATETIME);

        EditText start = edit(
                "وقت البداية مثال 08:00",
                oldStart, InputType.TYPE_CLASS_DATETIME);

        EditText end = edit(
                "وقت النهاية مثال 09:30",
                oldEnd, InputType.TYPE_CLASS_DATETIME);

        EditText topic = edit(
                "موضوع الحصة",
                old[0], InputType.TYPE_CLASS_TEXT);

        EditText value = edit(
                "مبلغ الحصة",
                oldAmount,
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL);

        EditText notes = edit(
                "ملاحظات إضافية",
                old[1],
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        LinearLayout l = vertical();
        l.addView(date);
        l.addView(start);
        l.addView(end);
        l.addView(topic);
        l.addView(value);
        l.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الحصة")
                .setView(scroll(l))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ التعديلات", (d, w) -> {

                    String dt = date.getText().toString().trim();
                    String st = start.getText().toString().trim();
                    String en = end.getText().toString().trim();

                    if (dt.isEmpty()) {
                        toast("يرجى إدخال التاريخ");
                        return;
                    }

                    if (!validTime(st) || !validTime(en)) {
                        toast("صيغة الوقت يجب أن تكون مثل 08:00");
                        return;
                    }

                    ContentValues v = new ContentValues();

                    v.put("session_date", dt);
                    v.put("start_time", st);
                    v.put("end_time", en);

                    v.put("amount",
                            amount(value.getText().toString()));

                    // الحفاظ على حالة الدفع الحالية
                    v.put("notes", pack(
                            topic.getText().toString().trim(),
                            notes.getText().toString().trim(),
                            "1".equals(old[2])));

                    int r = db().update(
                            "individual_sessions",
                            v,
                            "id=? AND student_id=? AND student_id IN " +
                                    "(SELECT id FROM students WHERE school_id=?)",
                            new String[]{
                                    String.valueOf(id),
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            });

                    toast(r > 0
                            ? "تم تعديل الحصة"
                            : "تعذر تعديل الحصة");

                    showStudentSessions();

                }).show();
    }

    // =========================================
    // حذف الحصة
    // =========================================

    private void confirmDeleteSession(long id) {

        new AlertDialog.Builder(context)
                .setTitle("حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة نهائياً؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (d, w) -> {

                    int r = db().delete(
                            "individual_sessions",
                            "id=? AND student_id=? AND student_id IN " +
                                    "(SELECT id FROM students WHERE school_id=?)",
                            new String[]{
                                    String.valueOf(id),
                                    String.valueOf(studentId),
                                    String.valueOf(schoolId)
                            });

                    toast(r > 0
                            ? "تم حذف الحصة"
                            : "تعذر حذف الحصة");

                    showStudentSessions();

                }).show();
    }

    // =========================================
    // الحوصلة العامة
    // =========================================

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

        l.addView(text(
                "عدد التلاميذ: " + (int) students,
                17, NAVY, true));

        l.addView(text(
                "عدد الحصص: " + (int) sessions,
                17, NAVY, true));

        l.addView(text(
                "مجموع مبالغ الحصص: " + money(total),
                18, BLUE, true));

        addButton(l, "📅 حوصلة حسب فترة زمنية",
                this::showPeriodSummary);

        page("حوصلة الحصص الفردية", l, this::showMenu);
    }

    // =========================================
    // تحديد الفترة الزمنية
    // =========================================

    private void showPeriodSummary() {

        EditText from = edit(
                "تاريخ البداية yyyy-MM-dd",
                today(), InputType.TYPE_CLASS_DATETIME);

        EditText to = edit(
                "تاريخ النهاية yyyy-MM-dd",
                today(), InputType.TYPE_CLASS_DATETIME);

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

                    if (a.isEmpty() || b.isEmpty() ||
                            a.compareTo(b) > 0) {
                        toast("يرجى التحقق من التاريخين");
                        return;
                    }

                    displayPeriodSummary(a, b);

                }).show();
    }

    private void displayPeriodSummary(String from, String to) {

        String[] a = {
                String.valueOf(schoolId),
                from,
                to
        };

        double students = scalar(
                "SELECT COUNT(DISTINCT st.id) " +
                        "FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? " +
                        "AND ins.session_date BETWEEN ? AND ?", a);

        double sessions = scalar(
                "SELECT COUNT(*) FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? " +
                        "AND ins.session_date BETWEEN ? AND ?", a);

        double total = scalar(
                "SELECT COALESCE(SUM(ins.amount),0) " +
                        "FROM individual_sessions ins " +
                        "JOIN students st ON st.id=ins.student_id " +
                        "WHERE st.school_id=? " +
                        "AND ins.session_date BETWEEN ? AND ?", a);

        LinearLayout l = vertical();

        l.addView(text(
                "الفترة: " + from + " إلى " + to,
                15, GOLD, true));

        l.addView(text(
                "عدد التلاميذ: " + (int) students,
                16, NAVY, true));

        l.addView(text(
                "عدد الحصص: " + (int) sessions,
                16, NAVY, true));

        l.addView(text(
                "مجموع مبالغ الحصص: " + money(total),
                17, BLUE, true));

        page("نتيجة الحوصلة", l, this::showSummary);
    }
    // حفظ موضوع الحصة والملاحظات وحالة الدفع
private String pack(String topic, String notes, boolean paid) {
    try {
        String data = (topic == null ? "" : topic)
                + "\n" + (notes == null ? "" : notes)
                + "\n" + (paid ? "1" : "0");

        return "[[USTADHPRO_SESSION_V1]]"
                + android.util.Base64.encodeToString(
                data.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                android.util.Base64.NO_WRAP);

    } catch (Exception e) {
        return (notes == null ? "" : notes);
    }
}

// قراءة بيانات الحصة
private String[] unpack(String value) {
    String[] result = {"", "", "0"};

    if (value == null || value.isEmpty()) {
        return result;
    }

    String marker = "[[USTADHPRO_SESSION_V1]]";

    if (!value.startsWith(marker)) {
        result[1] = value;
        return result;
    }

    try {
        String encoded = value.substring(marker.length());

        String data = new String(
                android.util.Base64.decode(
                        encoded,
                        android.util.Base64.DEFAULT),
                java.nio.charset.StandardCharsets.UTF_8
        );

        String[] parts = data.split("\n", -1);

        if (parts.length > 0) result[0] = parts[0];
        if (parts.length > 1) result[1] = parts[1];
        if (parts.length > 2) result[2] = parts[2];

    } catch (Exception e) {
        result[1] = value;
    }

    return result;
}
}

    
