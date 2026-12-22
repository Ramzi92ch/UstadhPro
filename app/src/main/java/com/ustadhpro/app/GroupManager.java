package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.Dialog;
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
import java.text.ParseException;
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
        row2Params.setMargins(0, dp(12), 0, dp(18));
        page.addView(row2, row2Params);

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
    // قوائم الحصص والمدفوعات
    // =========================================

    private void showSessionsMenu() {

        String[] options = {
                "تسجيل حصة جديدة",
                "سجل الحصص",
                "إحصاء الحضور بين تاريخين"
        };

        new AlertDialog.Builder(context)
                .setTitle("الحصص الجماعية")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        showAddSession();
                    } else if (which == 1) {
                        showSessions();
                    } else {
                        showAttendancePeriod();
                    }
                })
                .setNegativeButton("عودة", (d, w) -> showMenu())
                .show();
    }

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
    // إحصاء الحضور بين تاريخين
    // =========================================

    private void showAttendancePeriod() {

        LinearLayout form = createForm();

        EditText fromDate = createInput(
                "من تاريخ (yyyy-MM-dd)"
        );

        EditText toDate = createInput(
                "إلى تاريخ (yyyy-MM-dd)"
        );

        String today = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date());

        fromDate.setText(today);
        toDate.setText(today);

        form.addView(fromDate);
        form.addView(toDate);

        new AlertDialog.Builder(context)
                .setTitle("إحصاء حضور الفوج")
                .setMessage("أدخل تاريخ بداية الفترة ونهايتها")
                .setView(form)
                .setPositiveButton("عرض الإحصاء", (dialog, which) -> {

                    String from = fromDate.getText()
                            .toString().trim();

                    String to = toDate.getText()
                            .toString().trim();

                    if (!isValidDate(from) || !isValidDate(to)) {
                        toast("أدخل التاريخ بصيغة yyyy-MM-dd");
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

    private boolean isValidDate(String date) {

        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.US
        );

        format.setLenient(false);

        try {
            Date parsed = format.parse(date);
            return parsed != null &&
                    format.format(parsed).equals(date);

        } catch (ParseException e) {
            return false;
        }
    }

    private void calculateAttendance(
            String fromDate,
            String toDate
    ) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*), " +
                        "COALESCE(SUM(present_count), 0), " +
                        "COALESCE(SUM(absent_count), 0), " +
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

        int sessionCount = 0;
        int totalPresent = 0;
        int totalAbsent = 0;
        double averagePresent = 0;

        try {
            if (cursor.moveToFirst()) {
                sessionCount = cursor.getInt(0);
                totalPresent = cursor.getInt(1);
                totalAbsent = cursor.getInt(2);
                averagePresent = cursor.getDouble(3);
            }
        } finally {
            cursor.close();
        }

        if (sessionCount == 0) {
            new AlertDialog.Builder(context)
                    .setTitle("إحصاء الحضور")
                    .setMessage(
                            "لا توجد حصص مسجلة خلال هذه الفترة.\n\n" +
                                    "من: " + fromDate +
                                    "\nإلى: " + toDate
                    )
                    .setPositiveButton("حسناً", null)
                    .show();
            return;
        }

        showAttendanceResult(
                fromDate,
                toDate,
                sessionCount,
                totalPresent,
                totalAbsent,
                averagePresent
        );
    }

    private void showAttendanceResult(
            String fromDate,
            String toDate,
            int sessionCount,
            int totalPresent,
            int totalAbsent,
            double averagePresent
    ) {

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(15), dp(20), dp(15));
        content.setBackgroundColor(BACKGROUND);

        TextView group = createText(
                "الفوج: " + groupName, 21, BLUE, true
        );
        group.setGravity(Gravity.CENTER);
        content.addView(group);

        TextView period = createText(
                "الفترة: " + fromDate + " إلى " + toDate,
                13, TEXT, false
        );
        period.setGravity(Gravity.CENTER);
        period.setPadding(0, dp(8), 0, dp(15));
        content.addView(period);

        addAttendanceRow(
                content, "عدد الحصص المسجلة",
                String.valueOf(sessionCount), BLUE
        );

        addAttendanceRow(
                content, "مجموع الحاضرين",
                String.valueOf(totalPresent), GREEN
        );

        addAttendanceRow(
                content, "مجموع الغائبين",
                String.valueOf(totalAbsent), RED
        );

        View separator = new View(context);
        separator.setBackgroundColor(GOLD);

        LinearLayout.LayoutParams separatorParams =
                new LinearLayout.LayoutParams(-1, dp(2));

        separatorParams.setMargins(0, dp(12), 0, dp(12));
        content.addView(separator, separatorParams);

        TextView averageTitle = createText(
                "متوسط الحضور في الحصة الواحدة",
                16, BLUE, true
        );
        averageTitle.setGravity(Gravity.CENTER);
        content.addView(averageTitle);

        TextView averageValue = createText(
                String.format(Locale.US, "%.2f", averagePresent),
                30, GREEN, true
        );
        averageValue.setGravity(Gravity.CENTER);
        averageValue.setPadding(0, dp(8), 0, dp(5));
        content.addView(averageValue);

        new AlertDialog.Builder(context)
                .setTitle("نتيجة إحصاء الحضور")
                .setView(content)
                .setPositiveButton("حسناً", null)
                .show();
    }

    private void addAttendanceRow(
            LinearLayout content,
            String label,
            String value,
            int color
    ) {

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));

        TextView name = createText(label, 14, TEXT, false);

        row.addView(
                name,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        TextView number = createText(value, 18, color, true);
        row.addView(number);

        content.addView(row);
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

        try {
            if (cursor.moveToFirst()) {
                nextNumber = cursor.getInt(0);
            }
        } finally {
            cursor.close();
        }

        return nextNumber;
    }

    // =========================================
    // تسجيل حصة جديدة
    // عدد الحاضرين هو الحقل الإجباري الوحيد
    // =========================================

    private void showAddSession() {

        LinearLayout form = createForm();

        EditText present = createInput(
                "عدد الحاضرين (إجباري)"
        );

        EditText absent = createInput(
                "عدد الغائبين (اختياري)"
        );

        EditText start = createInput(
                "وقت البداية (اختياري)"
        );

        EditText end = createInput(
                "وقت النهاية (اختياري)"
        );

        EditText price = createInput(
                "سعر التلميذ (اختياري)"
        );

        EditText notes = createInput(
                "ملاحظات (اختياري)"
        );

        form.addView(present);
        form.addView(absent);
        form.addView(start);
        form.addView(end);
        form.addView(price);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل حصة جماعية")
                .setMessage("أدخل عدد الحاضرين فقط لتسجيل الحصة")
                .setView(form)
                .setPositiveButton("تسجيل الحصة", (dialog, which) -> {

                    String presentText =
                            present.getText().toString().trim();

                    if (presentText.isEmpty()) {
                        toast("أدخل عدد الحاضرين");
                        return;
                    }

                    try {

                        int p = Integer.parseInt(presentText);

                        String absentText =
                                absent.getText().toString().trim();

                        int a = absentText.isEmpty()
                                ? 0 : Integer.parseInt(absentText);

                        String priceText =
                                price.getText().toString().trim();

                        double amount = priceText.isEmpty()
                                ? 0 : Double.parseDouble(priceText);

                        if (p < 0 || a < 0 || amount < 0) {
                            toast("القيم يجب أن تكون موجبة");
                            return;
                        }

                        String sessionDate = new SimpleDateFormat(
                                "yyyy-MM-dd",
                                Locale.getDefault()
                        ).format(new Date());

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
                        toast("تحقق من عدد الحاضرين والغائبين والسعر");
                    } catch (Exception e) {
                        toast("حدث خطأ أثناء تسجيل الحصة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
        // =========================================
    // سجل الحصص - جدول احترافي
    // =========================================

    private void showSessions() {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, session_number, present_count, " +
                "absent_count, price_per_student " +
                "FROM group_sessions WHERE group_id=? " +
                "ORDER BY session_number ASC",
                new String[]{String.valueOf(groupId)}
        );

        if (cursor.getCount() == 0) {
            cursor.close();
            toast("لا توجد حصص مسجلة");
            return;
        }

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(12), dp(12), dp(12));
        content.setBackgroundColor(BACKGROUND);

        TextView subtitle = createText(
                "متابعة حضور ومداخيل الفوج",
                14, TEXT, false
        );
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, dp(12));
        content.addView(subtitle);

        LinearLayout table = new LinearLayout(context);
        table.setOrientation(LinearLayout.VERTICAL);

        GradientDrawable tableBg = new GradientDrawable();
        tableBg.setColor(Color.WHITE);
        tableBg.setCornerRadius(dp(18));
        tableBg.setStroke(dp(1), Color.rgb(205, 218, 240));
        table.setBackground(tableBg);
        table.setClipToOutline(true);

        // رأس الجدول
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER);
        header.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        header.setPadding(dp(5), dp(14), dp(5), dp(14));

        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{DARK_BLUE, BLUE}
        );
        header.setBackground(headerBg);

        String[] headings = {
                "الحصة", "حضور", "غياب", "مداخيل"
        };

        float[] weights = {
                1.25f, 0.8f, 0.8f, 1.15f
        };

        for (int i = 0; i < headings.length; i++) {

            TextView title = createText(
                    headings[i], 12, Color.WHITE, true
            );

            title.setGravity(Gravity.CENTER);

            header.addView(title,
                    new LinearLayout.LayoutParams(
                            0, -2, weights[i]
                    ));
        }

        table.addView(header);

        double totalIncome = 0;

        try {

            while (cursor.moveToNext()) {

                final long sessionId = cursor.getLong(0);

                int number = cursor.getInt(1);
                int present = cursor.getInt(2);
                int absent = cursor.getInt(3);
                double price = cursor.getDouble(4);

                double income = present * price;
                totalIncome += income;

                LinearLayout row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER);
                row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                row.setPadding(dp(5), dp(15), dp(5), dp(15));

                row.setBackgroundColor(
                        number % 2 == 0
                                ? Color.rgb(239, 244, 255)
                                : Color.WHITE
                );

                String[] values = {
                        "الحصة " + number,
                        String.valueOf(present),
                        String.valueOf(absent),
                        formatMoney(income)
                };

                int[] colors = {
                        BLUE, GREEN, RED, DARK_BLUE
                };

                for (int i = 0; i < values.length; i++) {

                    TextView value = createText(
                            values[i],
                            i == 0 ? 12 : 13,
                            colors[i],
                            true
                    );

                    value.setGravity(Gravity.CENTER);

                    row.addView(value,
                            new LinearLayout.LayoutParams(
                                    0, -2, weights[i]
                            ));
                }

                row.setOnClickListener(
                        v -> showSessionDetails(sessionId)
                );

                table.addView(row);

                View divider = new View(context);
                divider.setBackgroundColor(
                        Color.rgb(225, 232, 245)
                );

                table.addView(divider,
                        new LinearLayout.LayoutParams(
                                -1, dp(1)
                        ));
            }

        } finally {
            cursor.close();
        }

        content.addView(table);

        // بطاقة إجمالي المداخيل
        LinearLayout totalCard = new LinearLayout(context);
        totalCard.setOrientation(LinearLayout.VERTICAL);
        totalCard.setGravity(Gravity.CENTER);
        totalCard.setPadding(
                dp(15), dp(18), dp(15), dp(18)
        );

        GradientDrawable totalBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{DARK_BLUE, BLUE}
        );

        totalBg.setCornerRadius(dp(20));
        totalCard.setBackground(totalBg);
        totalCard.setElevation(dp(4));

        TextView totalTitle = createText(
                "إجمالي مداخيل الحصص",
                15, Color.WHITE, true
        );

        totalTitle.setGravity(Gravity.CENTER);
        totalCard.addView(totalTitle);

        TextView totalValue = createText(
                formatMoney(totalIncome),
                25, GOLD, true
        );

        totalValue.setGravity(Gravity.CENTER);
        totalValue.setPadding(0, dp(8), 0, 0);
        totalCard.addView(totalValue);

        LinearLayout.LayoutParams totalParams =
                new LinearLayout.LayoutParams(-1, -2);

        totalParams.setMargins(0, dp(15), 0, dp(5));
        content.addView(totalCard, totalParams);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.addView(content);

        new AlertDialog.Builder(context)
                .setTitle("سجل حصص " + groupName)
                .setView(scroll)
                .setPositiveButton("عودة",
                        (d, w) -> showSessionsMenu())
                .show();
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
    // تسجيل دفعة مالية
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

                        toast(updated > 0
                                ? "تم تعديل الدفعة بنجاح"
                                : "تعذر تعديل الدفعة");

                    } catch (Exception e) {
                        toast("تحقق من المبلغ المدخل");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // حذف دفعة
    // =========================================

    private void confirmDeletePayment(long paymentId) {

        new AlertDialog.Builder(context)
                .setTitle("تأكيد حذف الدفعة")
                .setMessage("هل تريد حذف هذه الدفعة؟")
                .setPositiveButton("حذف", (dialog, which) -> {

                    int deleted = databaseHelper
                            .getWritableDatabase()
                            .delete(
                                    "group_payments",
                                    "id=? AND group_id=?",
                                    new String[]{
                                            String.valueOf(paymentId),
                                            String.valueOf(groupId)
                                    }
                            );

                    toast(deleted > 0
                            ? "تم حذف الدفعة"
                            : "تعذر حذف الدفعة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // الملخص المالي
    // =========================================

    private void showFinancialSummary() {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        double income = 0;
        double payments = 0;
        int sessionCount = 0;

        Cursor sessions = db.rawQuery(
                "SELECT COUNT(*), " +
                "COALESCE(SUM(present_count * price_per_student), 0) " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        if (sessions.moveToFirst()) {
            sessionCount = sessions.getInt(0);
            income = sessions.getDouble(1);
        }

        sessions.close();

        Cursor paid = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) " +
                "FROM group_payments WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        if (paid.moveToFirst()) {
            payments = paid.getDouble(0);
        }

        paid.close();

        double difference = income - payments;

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(18), dp(20), dp(18));

        TextView group = createText(
                "الفوج: " + groupName, 21, BLUE, true
        );
        group.setGravity(Gravity.CENTER);
        group.setPadding(0, 0, 0, dp(15));
        content.addView(group);

        addSummaryRow(
                content, "عدد الحصص المسجلة",
                String.valueOf(sessionCount), BLUE
        );

    addSummaryRow(
                content, "إجمالي الدفعات",
                formatMoney(payments), GREEN
        );

        View separator = new View(context);
        separator.setBackgroundColor(GOLD);

        LinearLayout.LayoutParams separatorParams =
                new LinearLayout.LayoutParams(-1, dp(2));

        separatorParams.setMargins(0, dp(15), 0, dp(15));
        content.addView(separator, separatorParams);

        int differenceColor = difference > 0
                ? RED : difference < 0 ? GREEN : TEXT;

        String differenceLabel = difference > 0
                ? "المبلغ المتبقي"
                : difference < 0
                ? "الدفعات الزائدة"
                : "الحساب متوازن";

        TextView label = createText(
                differenceLabel, 18, differenceColor, true
        );
        label.setGravity(Gravity.CENTER);
        content.addView(label);

        TextView value = createText(
                formatMoney(Math.abs(difference)),
                27, differenceColor, true
        );
        value.setGravity(Gravity.CENTER);
        value.setPadding(0, dp(8), 0, dp(8));
        content.addView(value);

        new AlertDialog.Builder(context)
                .setTitle("الملخص المالي")
                .setView(content)
                .setPositiveButton("عودة", (d, w) -> showMenu())
                .show();
    }

    private void addSummaryRow(
            LinearLayout content,
            String label,
            String value,
            int color
    ) {

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        TextView name = createText(label, 14, TEXT, false);

        row.addView(
                name,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        TextView amount = createText(value, 16, color, true);
        amount.setGravity(Gravity.CENTER);

        row.addView(amount);
        content.addView(row);
    }

    private String formatMoney(double value) {
        return String.format(
                Locale.getDefault(), "%.2f", value
        );
    }

    // =========================================
    // عناصر التصميم
    // =========================================

    private TextView createText(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return text;
    }

    private TextView createPrimaryButton(String value) {

        TextView button = createText(
                value, 16, Color.WHITE, true
        );

        button.setGravity(Gravity.CENTER);

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{BLUE, DARK_BLUE}
        );

        bg.setCornerRadius(dp(30));
        button.setBackground(bg);

        return button;
    }

    private TextView createOutlineButton(String value) {

        TextView button = createText(
                value, 19, BLUE, true
        );

        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), dp(12), dp(12), dp(12));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(35));
        bg.setStroke(dp(2), BLUE);

        button.setBackground(bg);

        return button;
    }

    private void addGap(LinearLayout row, int width) {

        View gap = new View(context);

        row.addView(gap, new LinearLayout.LayoutParams(
                dp(width), 1
        ));
    }

    private int dp(float value) {

        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private void toast(String message) {

        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
