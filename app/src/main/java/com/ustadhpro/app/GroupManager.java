
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.view.View;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class GroupManager {

    private final Context context;
    private final DatabaseHelper databaseHelper;

    private long schoolId = -1;
    private long groupId = -1;

    private String schoolName = "";
    private String level = "";
    private String groupName = "";

    private Dialog menuDialog;

    private final int BLUE = Color.rgb(5, 57, 135);
    private final int DARK_BLUE = Color.rgb(3, 39, 99);
    private final int GOLD = Color.rgb(224, 177, 39);
    private final int BACKGROUND = Color.rgb(239, 244, 255);
    private final int TEXT = Color.rgb(12, 43, 91);
    private final int GREEN = Color.rgb(35, 145, 85);
    private final int RED = Color.rgb(190, 55, 55);

    public GroupManager(Context context) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
    }

    public GroupManager(Context context, long schoolId,
                        String schoolName, String level) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.level = level;
    }

    public void showGroupMenu(long id, String name) {
        this.groupId = id;
        this.groupName = name;
        showMenu();
    }

    public void showGroups() {
        showMenu();
    }

    // =========================================
    // الشاشة الرئيسية للفوج
    // =========================================

    private void showMenu() {

        if (groupId <= 0) {
            toast("يرجى اختيار فوج أولاً");
            return;
        }

        menuDialog = new Dialog(context);
        menuDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);

        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(12), dp(16), dp(20));
        page.setBackgroundColor(BACKGROUND);

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setPadding(dp(8), dp(10), dp(8), dp(10));

        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{DARK_BLUE, BLUE}
        );
        headerBg.setCornerRadius(dp(18));
        header.setBackground(headerBg);

        TextView back = new TextView(context);
        back.setText("‹");
        back.setTextSize(38);
        back.setTextColor(Color.WHITE);
        back.setGravity(Gravity.CENTER);
        back.setTypeface(Typeface.DEFAULT_BOLD);

        header.addView(back, new LinearLayout.LayoutParams(
                dp(52), dp(52)
        ));

        TextView heading = createText(
                "إدارة الفوج", 24, Color.WHITE, true
        );
        heading.setGravity(Gravity.CENTER);

        header.addView(heading, new LinearLayout.LayoutParams(
                0, dp(55), 1
        ));

        TextView cap = createText("🎓", 30, Color.WHITE, true);
        cap.setGravity(Gravity.CENTER);

        header.addView(cap, new LinearLayout.LayoutParams(
                dp(48), dp(52)
        ));

        back.setOnClickListener(v -> menuDialog.dismiss());
        page.addView(header);

        LinearLayout info = createCard();
        info.setGravity(Gravity.CENTER);
        info.setPadding(dp(16), dp(18), dp(16), dp(18));

        GradientDrawable infoBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.WHITE, Color.rgb(231, 239, 255)}
        );
        infoBg.setCornerRadius(dp(24));
        infoBg.setStroke(dp(2), GOLD);
        info.setBackground(infoBg);

        TextView groupTitle = createText(
                "الفوج: " + groupName, 23, BLUE, true
        );
        groupTitle.setGravity(Gravity.CENTER);
        info.addView(groupTitle);

        TextView school = createText(
                "المؤسسة: " +
                (schoolName.isEmpty() ? "غير محددة" : schoolName),
                16, TEXT, false
        );
        school.setGravity(Gravity.CENTER);
        school.setPadding(0, dp(8), 0, 0);
        info.addView(school);

        TextView levelText = createText(
                "المستوى: " +
                (level.isEmpty() ? "غير محدد" : level),
                16, TEXT, false
        );
        levelText.setGravity(Gravity.CENTER);
        levelText.setPadding(0, dp(5), 0, 0);
        info.addView(levelText);

        LinearLayout.LayoutParams infoParams =
                new LinearLayout.LayoutParams(-1, -2);
        infoParams.setMargins(0, dp(16), 0, dp(20));
        page.addView(info, infoParams);

        LinearLayout row1 = new LinearLayout(context);
        row1.setOrientation(LinearLayout.HORIZONTAL);

        row1.addView(createCardButton(
                "▦",
                "الحصص الجماعية",
                "تسجيل الحصص ومتابعتها",
                this::showSessionsMenu
        ), new LinearLayout.LayoutParams(0, dp(190), 1));

        addGap(row1, 10);

        row1.addView(createCardButton(
                "▣",
                "المدفوعات",
                "تسجيل الدفعات ومراجعتها",
                this::showPaymentsMenu
        ), new LinearLayout.LayoutParams(0, dp(190), 1));

        page.addView(row1);

        LinearLayout row2 = new LinearLayout(context);
        row2.setOrientation(LinearLayout.HORIZONTAL);

        row2.addView(createCardButton(
                "♙",
                "التلاميذ",
                "إدارة التلاميذ والحصص الفردية",
                this::openStudents
        ), new LinearLayout.LayoutParams(0, dp(190), 1));

        addGap(row2, 10);

        row2.addView(createCardButton(
                "↗",
                "الملخص المالي",
                "عرض المستحقات والدفعات",
                this::showFinancialSummary
        ), new LinearLayout.LayoutParams(0, dp(190), 1));

        LinearLayout.LayoutParams row2Params =
                new LinearLayout.LayoutParams(-1, -2);
        row2Params.setMargins(0, dp(12), 0, dp(12));
        page.addView(row2, row2Params);

        // إحصاء الحضور بين تاريخين
        LinearLayout attendanceCard = createCardButton(
                "◉",
                "إحصاء الحضور",
                "مجموع الحاضرين ومتوسط الحضور بين تاريخين",
                this::showAttendanceStatistics
        );

        LinearLayout.LayoutParams attendanceParams =
                new LinearLayout.LayoutParams(-1, dp(155));
        attendanceParams.setMargins(0, dp(2), 0, dp(18));
        page.addView(attendanceCard, attendanceParams);

        TextView close = createOutlineButton("‹    عودة");

        LinearLayout.LayoutParams closeParams =
                new LinearLayout.LayoutParams(dp(190), dp(52));
        closeParams.gravity = Gravity.CENTER;
        page.addView(close, closeParams);

        close.setOnClickListener(v -> menuDialog.dismiss());

        scroll.addView(page);
        root.addView(scroll);

        menuDialog.setContentView(root);
        menuDialog.show();

        Window window = menuDialog.getWindow();

        if (window != null) {
            window.setBackgroundDrawableResource(
                    android.R.color.transparent
            );
            window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
            );
        }
    }

    // =========================================
    // تصميم البطاقات
    // =========================================

    private LinearLayout createCardButton(
            String icon,
            String title,
            String description,
            Runnable action
    ) {

        LinearLayout card = createCard();
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(8), dp(12), dp(8), dp(10));

        TextView iconView = createText(icon, 43, BLUE, true);
        iconView.setGravity(Gravity.CENTER);
        card.addView(iconView);

        TextView titleView = createText(
                title, 18, DARK_BLUE, true
        );
        titleView.setGravity(Gravity.CENTER);
        titleView.setPadding(0, dp(5), 0, dp(3));
        card.addView(titleView);

        TextView descriptionView = createText(
                description, 12, TEXT, false
        );
        descriptionView.setGravity(Gravity.CENTER);
        descriptionView.setMaxLines(2);
        card.addView(descriptionView);

        TextView enter = createPrimaryButton("دخول   ›");

        LinearLayout.LayoutParams enterParams =
                new LinearLayout.LayoutParams(-1, dp(42));
        enterParams.setMargins(0, dp(9), 0, 0);
        card.addView(enter, enterParams);

        card.setOnClickListener(v -> action.run());
        enter.setOnClickListener(v -> action.run());

        return card;
    }

    private LinearLayout createCard() {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        Color.WHITE,
                        Color.rgb(239, 243, 255)
                }
        );

        bg.setCornerRadius(dp(25));
        bg.setStroke(dp(1), Color.rgb(190, 211, 250));

        card.setBackground(bg);
        card.setElevation(dp(6));

        return card;
    }

    // =========================================
    // قائمة الحصص
    // =========================================

    private void showSessionsMenu() {

        String[] options = {
                "تسجيل حصة جديدة",
                "سجل الحصص"
        };

        new AlertDialog.Builder(context)
                .setTitle("الحصص الجماعية")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showAddSession();
                    } else {
                        showSessions();
                    }
                })
                .setNegativeButton("عودة", (d, w) -> showMenu())
                .show();
    }

    // =========================================
    // قائمة المدفوعات
    // =========================================

    private void showPaymentsMenu() {

        String[] options = {
                "تسجيل دفعة مالية",
                "سجل المدفوعات"
        };

        new AlertDialog.Builder(context)
                .setTitle("المدفوعات")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showAddPayment();
                    } else {
                        showPayments();
                    }
                })
                .setNegativeButton("عودة", (d, w) -> showMenu())
                .show();
    }

    // =========================================
    // التلاميذ
    // =========================================

    private void openStudents() {

        if (schoolId <= 0) {
            toast("تعذر تحديد المؤسسة");
            return;
        }

        new IndividualManager(
                context, schoolId, schoolName
        ).showMenu();
    }

    // =========================================
    // أدوات النماذج
    // =========================================

    private EditText createInput(String hint) {

        EditText input = new EditText(context);
        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setTextColor(TEXT);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));

        return input;
    }

    private LinearLayout createForm() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(10), dp(20), dp(10));

        return layout;
    }

    private int getNextSessionNumber(SQLiteDatabase db) {

        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(MAX(session_number), 0) + 1 " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        int nextNumber = 1;

        if (cursor.moveToFirst()) {
            nextNumber = cursor.getInt(0);
        }

        cursor.close();
        return nextNumber;
    }

    // =========================================
    // تسجيل حصة جديدة
    // =========================================

    private void showAddSession() {

        LinearLayout form = createForm();

        EditText date = createInput("تاريخ الحصة (yyyy-MM-dd)");
        EditText start = createInput("وقت البداية");
        EditText end = createInput("وقت النهاية");
        EditText present = createInput("عدد الحاضرين");
        EditText absent = createInput("عدد الغائبين");
        EditText price = createInput("سعر الحصة لكل تلميذ");
        EditText notes = createInput("ملاحظات");

        present.setText("0");
        absent.setText("0");

        date.setText(new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date()));

        form.addView(date);
        form.addView(start);
        form.addView(end);
        form.addView(present);
        form.addView(absent);
        form.addView(price);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل حصة جماعية")
                .setView(form)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    try {

                        String sessionDate =
                                date.getText().toString().trim();

                        if (sessionDate.isEmpty()) {
                            toast("أدخل تاريخ الحصة");
                            return;
                        }

                        int p = Integer.parseInt(
                                present.getText().toString().trim()
                        );

                        int a = Integer.parseInt(
                                absent.getText().toString().trim()
                        );

                        double amount = Double.parseDouble(
                                price.getText().toString().trim()
                        );

                        if (p < 0 || a < 0 || amount < 0) {
                            toast("القيم يجب أن تكون موجبة");
                            return;
                        }

                        SQLiteDatabase db =
                                databaseHelper.getWritableDatabase();

                        db.beginTransaction();

                        try {

                            int sessionNumber =
                                    getNextSessionNumber(db);

                            ContentValues values = new ContentValues();

                            values.put("group_id", groupId);
                            values.put("session_number", sessionNumber);
                            values.put("session_date", sessionDate);
                            values.put("start_time",
                                    start.getText().toString().trim());
                            values.put("end_time",
                                    end.getText().toString().trim());
                            values.put("present_count", p);
                            values.put("absent_count", a);
                            values.put("price_per_student", amount);
                            values.put("notes",
                                    notes.getText().toString().trim());

                            long result = db.insert(
                                    "group_sessions", null, values
                            );

                            if (result != -1) {
                                db.setTransactionSuccessful();
                                toast("تم تسجيل الحصة رقم " +
                                        sessionNumber + " بنجاح");
                            } else {
                                toast("تعذر تسجيل الحصة");
                            }

                        } finally {
                            db.endTransaction();
                        }

                    } catch (NumberFormatException e) {
                        toast("تحقق من إدخال الأعداد والسعر");
                    } catch (Exception e) {
                        toast("حدث خطأ أثناء تسجيل الحصة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // سجل الحصص
    // =========================================

    private void showSessions() {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, session_number, session_date, " +
                "start_time, end_time, present_count, absent_count, " +
                "price_per_student, notes " +
                "FROM group_sessions WHERE group_id=? " +
                "ORDER BY session_number DESC",
                new String[]{String.valueOf(groupId)}
        );

        if (cursor.getCount() == 0) {
            cursor.close();
            toast("لا توجد حصص مسجلة");
            return;
        }

        String[] items = new String[cursor.getCount()];
        long[] ids = new long[cursor.getCount()];

        int index = 0;

        while (cursor.moveToNext()) {

            ids[index] = cursor.getLong(0);

            items[index] =
                    "الحصة رقم: " + cursor.getInt(1) +
                    "\nالتاريخ: " + cursor.getString(2) +
                    "\nالوقت: " + cursor.getString(3) +
                    " - " + cursor.getString(4) +
                    "\nالحاضرون: " + cursor.getInt(5) +
                    " | الغائبون: " + cursor.getInt(6) +
                    "\nالسعر للتلميذ: " + cursor.getDouble(7);

            index++;
        }

        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("سجل حصص " + groupName)
                .setItems(items, (dialog, which) ->
                        showSessionDetails(ids[which]))
                .setNegativeButton("عودة",
                        (d, w) -> showSessionsMenu())
                .show();
    }
    
    // =========================================
    // إحصاء الحضور بين تاريخين
    // =========================================

    private void showAttendanceStatistics() {

        LinearLayout form = createForm();

        EditText startDate = createInput("تاريخ البداية");
        EditText endDate = createInput("تاريخ النهاية");

        SimpleDateFormat sdf = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        );

        Calendar today = Calendar.getInstance();

        endDate.setText(sdf.format(today.getTime()));

        Calendar firstDay = Calendar.getInstance();
        firstDay.add(Calendar.MONTH, -1);
        startDate.setText(sdf.format(firstDay.getTime()));

        startDate.setFocusable(false);
        startDate.setClickable(true);

        endDate.setFocusable(false);
        endDate.setClickable(true);

        startDate.setOnClickListener(v ->
                showDatePicker(startDate));

        endDate.setOnClickListener(v ->
                showDatePicker(endDate));

        TextView info = createText(
                "اختر الفترة الزمنية التي تريد معرفة إحصائيات حضورها",
                14, TEXT, false
        );

        info.setGravity(Gravity.CENTER);
        info.setPadding(0, dp(8), 0, dp(12));

        form.addView(info);
        form.addView(startDate);
        form.addView(endDate);

        new AlertDialog.Builder(context)
                .setTitle("إحصاء حضور الفوج")
                .setView(form)
                .setPositiveButton("حساب الإحصائيات",
                        (dialog, which) -> {

                    String from = startDate.getText()
                            .toString().trim();

                    String to = endDate.getText()
                            .toString().trim();

                    if (!isValidDate(from) || !isValidDate(to)) {
                        toast("يرجى اختيار تاريخين صحيحين");
                        return;
                    }

                    if (from.compareTo(to) > 0) {
                        toast("تاريخ البداية يجب أن يسبق تاريخ النهاية");
                        return;
                    }

                    calculateAttendance(from, to);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // اختيار التاريخ
    // =========================================

    private void showDatePicker(EditText target) {

        Calendar calendar = Calendar.getInstance();

        try {
            SimpleDateFormat sdf = new SimpleDateFormat(
                    "yyyy-MM-dd", Locale.getDefault()
            );

            Date date = sdf.parse(
                    target.getText().toString()
            );

            if (date != null) {
                calendar.setTime(date);
            }

        } catch (Exception ignored) {
        }

        DatePickerDialog picker = new DatePickerDialog(
                context,
                (view, year, month, day) -> {

                    String selected = String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            year, month + 1, day
                    );

                    target.setText(selected);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }

    // =========================================
    // التحقق من صحة التاريخ
    // =========================================

    private boolean isValidDate(String value) {

        try {

            SimpleDateFormat sdf = new SimpleDateFormat(
                    "yyyy-MM-dd", Locale.US
            );

            sdf.setLenient(false);

            Date date = sdf.parse(value);

            return date != null &&
                    value.equals(sdf.format(date));

        } catch (Exception e) {
            return false;
        }
    }

    // =========================================
    // حساب إحصائيات الحضور
    // =========================================

    private void calculateAttendance(
            String fromDate,
            String toDate
    ) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT " +
                "COUNT(*), " +
                "COALESCE(SUM(present_count), 0), " +
                "COALESCE(AVG(present_count), 0) " +
                "FROM group_sessions " +
                "WHERE group_id=? " +
                "AND session_date >= ? " +
                "AND session_date <= ?",
                new String[]{
                        String.valueOf(groupId),
                        fromDate,
                        toDate
                }
        );

        int sessionsCount = 0;
        int totalPresent = 0;
        double average = 0;

        if (cursor.moveToFirst()) {

            sessionsCount = cursor.getInt(0);
            totalPresent = cursor.getInt(1);
            average = cursor.getDouble(2);
        }

        cursor.close();

        showAttendanceResult(
                fromDate,
                toDate,
                sessionsCount,
                totalPresent,
                average
        );
    }

    // =========================================
    // عرض نتيجة إحصائيات الحضور
    // =========================================

    private void showAttendanceResult(
            String fromDate,
            String toDate,
            int sessionsCount,
            int totalPresent,
            double average
    ) {

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(18), dp(18), dp(18));
        content.setBackgroundColor(BACKGROUND);

        TextView title = createText(
                "إحصائيات حضور الفوج",
                21, DARK_BLUE, true
        );

        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, dp(8));
        content.addView(title);

        TextView group = createText(
                groupName, 17, BLUE, true
        );

        group.setGravity(Gravity.CENTER);
        group.setPadding(0, 0, 0, dp(12));
        content.addView(group);

        LinearLayout periodCard = createCard();
        periodCard.setPadding(dp(12), dp(12), dp(12), dp(12));

        TextView period = createText(
                "الفترة المحددة\nمن: " + fromDate +
                "\nإلى: " + toDate,
                14, TEXT, true
        );

        period.setGravity(Gravity.CENTER);
        periodCard.addView(period);

        LinearLayout.LayoutParams periodParams =
                new LinearLayout.LayoutParams(-1, -2);

        periodParams.setMargins(0, 0, 0, dp(14));
        content.addView(periodCard, periodParams);

        addAttendanceStat(
                content,
                "مجموع الحاضرين",
                String.valueOf(totalPresent),
                BLUE,
                "👥"
        );

        addAttendanceStat(
                content,
                "عدد الحصص",
                String.valueOf(sessionsCount),
                GOLD,
                "▦"
        );

        addAttendanceStat(
                content,
                "متوسط الحضور في الحصة",
                String.format(
                        Locale.getDefault(),
                        "%.2f",
                        average
                ),
                GREEN,
                "◉"
        );

        if (sessionsCount == 0) {

            TextView empty = createText(
                    "لا توجد حصص مسجلة خلال هذه الفترة",
                    14, RED, true
            );

            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(14), 0, dp(5));
            content.addView(empty);
        }

        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);

        new AlertDialog.Builder(context)
                .setTitle("نتائج الإحصائيات")
                .setView(scroll)
                .setPositiveButton("إغلاق", (d, w) -> {
                })
                .setNeutralButton("فترة أخرى",
                        (d, w) -> showAttendanceStatistics())
                .show();
    }

    // =========================================
    // بطاقة إحصائية
    // =========================================

    private void addAttendanceStat(
            LinearLayout content,
            String label,
            String value,
            int color,
            String icon
    ) {

        LinearLayout card = createCard();

        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(12), dp(14), dp(12), dp(14));

        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        Color.WHITE,
                        Color.rgb(230, 239, 255)
                }
        );

        background.setCornerRadius(dp(20));
        background.setStroke(dp(1), color);

        card.setBackground(background);

        TextView iconView = createText(
                icon, 27, color, true
        );

        iconView.setGravity(Gravity.CENTER);
        card.addView(iconView);

        TextView title = createText(
                label, 15, TEXT, true
        );

        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(5), 0, dp(5));
        card.addView(title);

        TextView number = createText(
                value, 29, color, true
        );

        number.setGravity(Gravity.CENTER);
        card.addView(number);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, 0, 0, dp(12));

        content.addView(card, params);
    }

    // =========================================
    // تفاصيل الحصة وحذفها
    // =========================================

    private void showSessionDetails(long sessionId) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT session_number, session_date, start_time, " +
                "end_time, present_count, absent_count, " +
                "price_per_student, notes " +
                "FROM group_sessions WHERE id=? AND group_id=?",
                new String[]{
                        String.valueOf(sessionId),
                        String.valueOf(groupId)
                }
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            toast("الحصة غير موجودة");
            return;
        }

        String details =
                "رقم الحصة: " + cursor.getInt(0) +
                "\nالتاريخ: " + cursor.getString(1) +
                "\nوقت البداية: " + cursor.getString(2) +
                "\nوقت النهاية: " + cursor.getString(3) +
                "\nالحاضرون: " + cursor.getInt(4) +
                "\nالغائبون: " + cursor.getInt(5) +
                "\nالسعر للتلميذ: " + cursor.getDouble(6) +
                "\nالملاحظات: " + cursor.getString(7);

        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("تفاصيل الحصة")
                .setMessage(details)
                .setPositiveButton("حذف الحصة",
                        (dialog, which) ->
                                confirmDeleteSession(sessionId))
                .setNegativeButton("عودة", null)
                .show();
    }

    private void confirmDeleteSession(long sessionId) {

        new AlertDialog.Builder(context)
                .setTitle("تأكيد حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة نهائياً؟")
                .setPositiveButton("حذف", (dialog, which) -> {

                    int deleted = databaseHelper
                            .getWritableDatabase()
                            .delete(
                                    "group_sessions",
                                    "id=? AND group_id=?",
                                    new String[]{
                                            String.valueOf(sessionId),
                                            String.valueOf(groupId)
                                    }
                            );

                    toast(deleted > 0
                            ? "تم حذف الحصة"
                            : "تعذر حذف الحصة");

                    showSessions();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // تسجيل دفعة
    // =========================================

    private void showAddPayment() {

        LinearLayout form = createForm();

        EditText amount = createInput("مبلغ الدفعة");
        EditText date = createInput("تاريخ الدفع");
        EditText notes = createInput("ملاحظات");

        date.setText(new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date()));

        form.addView(amount);
        form.addView(date);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة مالية")
                .setView(form)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    try {

                        double value = Double.parseDouble(
                                amount.getText().toString().trim()
                        );

                        String paymentDate =
                                date.getText().toString().trim();

                        if (value <= 0 || paymentDate.isEmpty()) {
                            toast("أدخل مبلغاً وتاريخاً صحيحين");
                            return;
                        }

                        ContentValues values = new ContentValues();

                        values.put("group_id", groupId);
                        values.put("amount", value);
                        values.put("payment_date", paymentDate);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = databaseHelper
                                .getWritableDatabase()
                                .insert("group_payments", null, values);

                        toast(result != -1
                                ? "تم تسجيل الدفعة"
                                : "تعذر تسجيل الدفعة");

                    } catch (Exception e) {
                        toast("تحقق من المبلغ المدخل");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // سجل المدفوعات
    // =========================================

    private void showPayments() {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, payment_date, amount, notes " +
                "FROM group_payments WHERE group_id=? " +
                "ORDER BY id DESC",
                new String[]{String.valueOf(groupId)}
        );

        if (cursor.getCount() == 0) {
            cursor.close();
            toast("لا توجد مدفوعات مسجلة");
            return;
        }

        String[] items = new String[cursor.getCount()];
        long[] ids = new long[cursor.getCount()];

        int index = 0;

        while (cursor.moveToNext()) {

            ids[index] = cursor.getLong(0);

            items[index] =
                    "التاريخ: " + cursor.getString(1) +
                    "\nالمبلغ: " + cursor.getDouble(2) +
                    "\nملاحظات: " + cursor.getString(3);

            index++;
        }

        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("سجل المدفوعات")
                .setItems(items, (dialog, which) ->
                        showPaymentDetails(ids[which]))
                .setNegativeButton("عودة",
                        (d, w) -> showPaymentsMenu())
                .show();
    }

    // =========================================
    // تفاصيل الدفعة
    // =========================================

    private void showPaymentDetails(long paymentId) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT payment_date, amount, notes " +
                "FROM group_payments WHERE id=? AND group_id=?",
                new String[]{
                        String.valueOf(paymentId),
                        String.valueOf(groupId)
                }
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            toast("الدفعة غير موجودة");
            return;
        }

        String date = cursor.getString(0);
        double amount = cursor.getDouble(1);
        String notes = cursor.getString(2);

        cursor.close();

        String details =
                "التاريخ: " + date +
                "\nالمبلغ: " + amount +
                "\nالملاحظات: " + notes;

        new AlertDialog.Builder(context)
                .setTitle("تفاصيل الدفعة")
                .setMessage(details)
                .setPositiveButton("تعديل",
                        (dialog, which) ->
                                showEditPayment(
                                        paymentId, date, amount, notes
                                ))
                .setNeutralButton("حذف",
                        (dialog, which) ->
                                confirmDeletePayment(paymentId))
                .setNegativeButton("عودة", null)
                .show();
    }

    // =========================================
    // تعديل دفعة
    // =========================================

    private void showEditPayment(
            long paymentId,
            String oldDate,
            double oldAmount,
            String oldNotes
    ) {

        LinearLayout form = createForm();

        EditText amount = createInput("مبلغ الدفعة");
        EditText date = createInput("تاريخ الدفع");
        EditText notes = createInput("ملاحظات");

        amount.setText(String.valueOf(oldAmount));
        date.setText(oldDate);
        notes.setText(oldNotes == null ? "" : oldNotes);

        form.addView(amount);
        form.addView(date);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تعديل الدفعة")
                .setView(form)
                .setPositiveButton("حفظ التعديلات", (dialog, which) -> {

                    try {

                        double value = Double.parseDouble(
                                amount.getText().toString().trim()
                        );

                        String newDate =
                                date.getText().toString().trim();

                        if (value <= 0 || newDate.isEmpty()) {
                            toast("تحقق من المبلغ والتاريخ");
                            return;
                        }

                        ContentValues values = new ContentValues();

                        values.put("amount", value);
                        values.put("payment_date", newDate);
                        values.put("notes",
                                notes.getText().toString().trim());

                        int updated = databaseHelper
                                .getWritableDatabase()
                                .update(
                                        "group_payments",
                                        values,
                                        "id=? AND group_id=?",
                                        new String[]{
                                                                                        String.valueOf(paymentId),
                                        String.valueOf(groupId)
                                }
                        );

                        if (updated > 0) {
                            toast("تم تعديل الدفعة بنجاح");
                            showPayments();
                        } else {
                            toast("لم يتم تعديل الدفعة");
                        }

                    } catch (Exception e) {
                        toast("تحقق من قيمة المبلغ");
                    }

                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
