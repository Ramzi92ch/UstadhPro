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
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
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
        header.setPadding(dp(8), dp(10), dp(8), dp(10));

        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{DARK_BLUE, BLUE}
        );
        headerBg.setCornerRadius(dp(18));
        header.setBackground(headerBg);

        TextView back = createText("‹", 38, Color.WHITE, true);
        back.setGravity(Gravity.CENTER);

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

        TextView icon = createText("🎓", 28, Color.WHITE, true);
        icon.setGravity(Gravity.CENTER);
        header.addView(icon, new LinearLayout.LayoutParams(
                dp(48), dp(52)
        ));

        back.setOnClickListener(v -> menuDialog.dismiss());
        page.addView(header);

        // معلومات الفوج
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
                15, TEXT, false
        );
        school.setGravity(Gravity.CENTER);
        school.setPadding(0, dp(8), 0, 0);
        info.addView(school);

        TextView levelText = createText(
                "المستوى: " +
                        (level.isEmpty() ? "غير محدد" : level),
                15, TEXT, false
        );
        levelText.setGravity(Gravity.CENTER);
        levelText.setPadding(0, dp(5), 0, 0);
        info.addView(levelText);

        LinearLayout.LayoutParams infoParams =
                new LinearLayout.LayoutParams(-1, -2);
        infoParams.setMargins(0, dp(16), 0, dp(15));
        page.addView(info, infoParams);

        addStatistics(page);

        // إدارة الحصص والملخص المالي
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);

        row.addView(createCardButton(
                "▦",
                "إدارة الحصص",
                "تسجيل الحصص ومتابعة السجل",
                this::showSessionsMenu
        ), new LinearLayout.LayoutParams(0, dp(180), 1));

        addGap(row, 10);

        row.addView(createCardButton(
                "↗",
                "الملخص المالي",
                "حساب المداخيل حسب الفترة",
                this::showFinancialSummary
        ), new LinearLayout.LayoutParams(0, dp(180), 1));

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(-1, -2);
        rowParams.setMargins(0, dp(12), 0, dp(18));
        page.addView(row, rowParams);

        TextView close = createOutlineButton("‹    عودة");

        LinearLayout.LayoutParams closeParams =
                new LinearLayout.LayoutParams(dp(190), dp(52));
        closeParams.gravity = Gravity.CENTER;
        page.addView(close, closeParams);

        // الرجوع يغلق الشاشة فقط ولا يحذف أي بيانات
        close.setOnClickListener(v -> menuDialog.dismiss());

        scroll.addView(page);
        root.addView(scroll);

        menuDialog.setContentView(root);
        menuDialog.setCancelable(true);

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
    // إحصائيات الفوج
    // =========================================

    private void addStatistics(LinearLayout page) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        int sessionCount = 0;
        double average = 0;
        double income = 0;

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*), " +
                        "COALESCE(AVG(present_count), 0), " +
                        "COALESCE(SUM(present_count * price_per_student), 0) " +
                        "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        try {
            if (cursor.moveToFirst()) {
                sessionCount = cursor.getInt(0);
                average = cursor.getDouble(1);
                income = cursor.getDouble(2);
            }
        } finally {
            cursor.close();
        }

        LinearLayout stats = new LinearLayout(context);
        stats.setOrientation(LinearLayout.HORIZONTAL);

        stats.addView(createStatCard(
                "متوسط الحضور",
                String.format(Locale.US, "%.2f", average),
                "👥",
                GREEN
        ), new LinearLayout.LayoutParams(0, dp(112), 1));

        addGap(stats, 8);

        stats.addView(createStatCard(
                "إجمالي المداخيل",
                formatMoney(income) + " دج",
                "💰",
                BLUE
        ), new LinearLayout.LayoutParams(0, dp(112), 1));

        page.addView(stats);

        TextView count = createText(
                "عدد الحصص المسجلة: " + sessionCount,
                14, TEXT, true
        );
        count.setGravity(Gravity.CENTER);
        count.setPadding(0, dp(12), 0, dp(10));
        page.addView(count);
    }

    private LinearLayout createStatCard(
            String title,
            String value,
            String icon,
            int color
    ) {

        LinearLayout card = createCard();
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(5), dp(10), dp(5), dp(10));

        TextView iconView = createText(icon, 22, color, true);
        iconView.setGravity(Gravity.CENTER);
        card.addView(iconView);

        TextView titleView = createText(title, 13, TEXT, true);
        titleView.setGravity(Gravity.CENTER);
        titleView.setPadding(0, dp(4), 0, dp(4));
        card.addView(titleView);

        TextView valueView = createText(value, 17, color, true);
        valueView.setGravity(Gravity.CENTER);
        card.addView(valueView);

        return card;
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

        TextView iconView = createText(icon, 40, BLUE, true);
        iconView.setGravity(Gravity.CENTER);
        card.addView(iconView);

        TextView titleView = createText(
                title, 17, DARK_BLUE, true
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
                new LinearLayout.LayoutParams(-1, dp(40));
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
        card.setElevation(dp(5));

        return card;
    }

    // =========================================
    // قائمة إدارة الحصص
    // =========================================

    private void showSessionsMenu() {

        String[] options = {
                "تسجيل حصة جديدة",
                "سجل الحصص"
        };

        new AlertDialog.Builder(context)
                .setTitle("إدارة الحصص")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showAddSession();
                    } else {
                        showSessions();
                    }
                })
                .setNegativeButton("عودة", (d, w) -> {
                    // إغلاق القائمة فقط
                })
                .show();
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
        input.setPadding(dp(12), dp(9), dp(12), dp(9));

        return input;
    }

    private EditText createNumberInput(String hint, boolean decimal) {

        EditText input = createInput(hint);

        input.setInputType(
                decimal
                        ? InputType.TYPE_CLASS_NUMBER |
                          InputType.TYPE_NUMBER_FLAG_DECIMAL |
                          InputType.TYPE_NUMBER_FLAG_SIGNED
                        : InputType.TYPE_CLASS_NUMBER
        );

        return input;
    }

    private LinearLayout createForm() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(10), dp(20), dp(10));

        return layout;
    }

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.US
        ).format(new Date());
    }

    private boolean isValidDate(String date) {

        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.US
        );

        format.setLenient(false);

        try {
            Date parsed = format.parse(date);
            return parsed != null && format.format(parsed).equals(date);
        } catch (ParseException e) {
            return false;
        }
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
    // =========================================

    private void showAddSession() {

        LinearLayout form = createForm();

        EditText date = createInput("تاريخ الحصة yyyy-MM-dd");
        date.setText(today());

        EditText present = createNumberInput(
                "عدد الحاضرين (إجباري)", false
        );

        EditText absent = createNumberInput(
                "عدد الغائبين (إجباري)", false
        );

        EditText price = createNumberInput(
                "سعر التلميذ الواحد (إجباري)", true
        );

        TextView totalStudents = createText(
                "إجمالي التلاميذ: 0", 16, BLUE, true
        );

        TextView incomePreview = createText(
                "مداخيل الحصة: 0 دج", 17, GREEN, true
        );

        totalStudents.setGravity(Gravity.CENTER);
        incomePreview.setGravity(Gravity.CENTER);

        form.addView(date);
        form.addView(present);
        form.addView(absent);
        form.addView(price);

        View separator = new View(context);
        separator.setBackgroundColor(GOLD);

        LinearLayout.LayoutParams separatorParams =
                new LinearLayout.LayoutParams(-1, dp(1));
        separatorParams.setMargins(0, dp(12), 0, dp(12));
        form.addView(separator, separatorParams);

        form.addView(totalStudents);
        form.addView(incomePreview);

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                int p = parseInt(present.getText().toString());
                int a = parseInt(absent.getText().toString());
                double priceValue = parseDouble(price.getText().toString());

                totalStudents.setText(
                        "إجمالي التلاميذ: " + (p + a)
                );

                incomePreview.setText(
                        "مداخيل الحصة: " +
                                formatMoney(p * priceValue) + " دج"
                );
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };

        present.addTextChangedListener(watcher);
        absent.addTextChangedListener(watcher);
        price.addTextChangedListener(watcher);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("تسجيل حصة جديدة")
                .setView(form)
                .setPositiveButton("تسجيل الحصة", null)
                .setNegativeButton("إلغاء", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String dateValue =
                                date.getText().toString().trim();

                        String pText =
                                present.getText().toString().trim();

                        String aText =
                                absent.getText().toString().trim();

                        String priceText =
                                price.getText().toString().trim();

                        if (!isValidDate(dateValue)) {
                            toast("تحقق من تاريخ الحصة");
                            return;
                        }

                        if (pText.isEmpty() || aText.isEmpty()
                                || priceText.isEmpty()) {
                            toast("جميع الحقول مطلوبة");
                            return;
                        }

                        try {

                            int p = Integer.parseInt(pText);
                            int a = Integer.parseInt(aText);
                            double priceValue =
                                    Double.parseDouble(priceText);

                            if (p < 0 || a < 0 || priceValue < 0) {
                                toast("لا يمكن إدخال قيم سالبة");
                                return;
                            }

                            SQLiteDatabase db =
                                    databaseHelper.getWritableDatabase();

                            db.beginTransaction();

                            try {

                                int number = getNextSessionNumber(db);

                                ContentValues values = new ContentValues();
                                values.put("group_id", groupId);
                                values.put("session_number", number);
                                values.put("session_date", dateValue);
                                values.put("present_count", p);
                                values.put("absent_count", a);
                                values.put("price_per_student", priceValue);
                                values.put("start_time", "");
                                values.put("end_time", "");
                                values.put("notes", "");

                                long result = db.insert(
                                        "group_sessions", null, values
                                );

                                if (result == -1) {
                                    toast("تعذر تسجيل الحصة");
                                    return;
                                }

                                db.setTransactionSuccessful();

                                dialog.dismiss();

                                toast("تم تسجيل الحصة رقم " +
                                        number + " بنجاح");

                            } finally {
                                db.endTransaction();
                            }

                        } catch (NumberFormatException e) {
                            toast("تحقق من الأعداد والسعر");
                        } catch (Exception e) {
                            toast("حدث خطأ أثناء تسجيل الحصة");
                        }
                    });
        });

        dialog.show();
    }

    private int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private double parseDouble(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    // =========================================
    // سجل الحصص
    // =========================================

    private void showSessions() {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, session_number, session_date, " +
                        "present_count, absent_count, price_per_student " +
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
                "اضغط على الحصة لعرض تفاصيلها وتعديلها",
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

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER);
        header.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        header.setPadding(dp(4), dp(12), dp(4), dp(12));

        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{DARK_BLUE, BLUE}
        );
        header.setBackground(headerBg);

        String[] headings = {
                "الحصة", "التاريخ", "حضور", "غياب", "المداخيل"
        };

        float[] weights = {
                1.0f, 1.25f, 0.7f, 0.7f, 1.1f
        };

        for (int i = 0; i < headings.length; i++) {
            TextView title = createText(
                    headings[i], 10, Color.WHITE, true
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

                long sessionId = cursor.getLong(0);
                int number = cursor.getInt(1);
                String sessionDate = cursor.getString(2);
                int present = cursor.getInt(3);
                int absent = cursor.getInt(4);
                double price = cursor.getDouble(5);

                double income = present * price;
                totalIncome += income;

                LinearLayout row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER);
                row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                row.setPadding(dp(3), dp(14), dp(3), dp(14));

                row.setBackgroundColor(
                        number % 2 == 0
                                ? Color.rgb(239, 244, 255)
                                : Color.WHITE
                );

                String[] values = {
                        "الحصة " + number,
                        sessionDate,
                        String.valueOf(present),
                        String.valueOf(absent),
                        formatMoney(income)
                };

                int[] colors = {
                        BLUE, TEXT, GREEN, RED, DARK_BLUE
                };

                for (int i = 0; i < values.length; i++) {
                    TextView value = createText(
                            values[i], 10, colors[i], true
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
                        new LinearLayout.LayoutParams(-1, dp(1)));
            }
        } finally {
            cursor.close();
        }

        content.addView(table);

        LinearLayout totalCard = new LinearLayout(context);
        totalCard.setOrientation(LinearLayout.VERTICAL);
        totalCard.setGravity(Gravity.CENTER);
        totalCard.setPadding(dp(15), dp(18), dp(15), dp(18));

        GradientDrawable totalBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{DARK_BLUE, BLUE}
        );
        totalBg.setCornerRadius(dp(20));
        totalCard.setBackground(totalBg);

        TextView totalTitle = createText(
                "إجمالي مداخيل الحصص",
                15, Color.WHITE, true
        );
        totalTitle.setGravity(Gravity.CENTER);
        totalCard.addView(totalTitle);

        TextView totalValue = createText(
                formatMoney(totalIncome) + " دج",
                24, GOLD, true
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
                .setPositiveButton("عودة", (d, w) -> {
                    // العودة تغلق سجل الحصص فقط
                })
                .show();
    }

    // =========================================
    // تفاصيل الحصة
    // =========================================

    private void showSessionDetails(long sessionId) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT session_number, session_date, " +
                        "present_count, absent_count, price_per_student " +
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

        int number = cursor.getInt(0);
        String date = cursor.getString(1);
        int present = cursor.getInt(2);
        int absent = cursor.getInt(3);
        double price = cursor.getDouble(4);

        cursor.close();

        double income = present * price;

        String details =
                "رقم الحصة: " + number +
                "\nالتاريخ: " + date +
                "\nالحاضرون: " + present +
                "\nالغائبون: " + absent +
                "\nإجمالي التلاميذ: " + (present + absent) +
                "\nسعر التلميذ: " + formatMoney(price) + " دج" +
                "\nمداخيل الحصة: " + formatMoney(income) + " دج";

        new AlertDialog.Builder(context)
                .setTitle("تفاصيل الحصة")
                .setMessage(details)
                .setPositiveButton("تعديل الحصة",
                        (dialog, which) ->
                                showEditSession(sessionId))
                .setNegativeButton("حذف الحصة",
                        (dialog, which) ->
                                confirmDeleteSession(sessionId))
                .setNeutralButton("إغلاق", null)
                .show();
    }

    // =========================================
    // تعديل الحصة
    // =========================================

    private void showEditSession(long sessionId) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT session_date, present_count, absent_count, " +
                        "price_per_student " +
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

        String oldDate = cursor.getString(0);
        int oldPresent = cursor.getInt(1);
        int oldAbsent = cursor.getInt(2);
        double oldPrice = cursor.getDouble(3);

        cursor.close();

        LinearLayout form = createForm();

        EditText date = createInput("تاريخ الحصة yyyy-MM-dd");
        EditText present = createNumberInput("عدد الحاضرين", false);
        EditText absent = createNumberInput("عدد الغائبين", false);
        EditText price = createNumberInput("سعر التلميذ الواحد", true);

        date.setText(oldDate);
        present.setText(String.valueOf(oldPresent));
        absent.setText(String.valueOf(oldAbsent));
        price.setText(String.valueOf(oldPrice));

        TextView totalStudents = createText(
                "إجمالي التلاميذ: " + (oldPresent + oldAbsent),
                16, BLUE, true
        );
        totalStudents.setGravity(Gravity.CENTER);

        TextView preview = createText(
                "مداخيل الحصة: " +
                        formatMoney(oldPresent * oldPrice) + " دج",
                17, GREEN, true
        );
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(0, dp(12), 0, dp(8));

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                int p = parseInt(present.getText().toString());
                int a = parseInt(absent.getText().toString());
                double pr = parseDouble(price.getText().toString());

                totalStudents.setText(
                        "إجمالي التلاميذ: " + (p + a)
                );

                preview.setText(
                        "مداخيل الحصة: " +
                                formatMoney(p * pr) + " دج"
                );
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };

        present.addTextChangedListener(watcher);
        absent.addTextChangedListener(watcher);
        price.addTextChangedListener(watcher);

        form.addView(date);
        form.addView(present);
        form.addView(absent);
        form.addView(price);
        form.addView(totalStudents);
        form.addView(preview);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("تعديل بيانات الحصة")
                .setView(form)
                .setPositiveButton("حفظ التعديلات", null)
                .setNegativeButton("إلغاء", null)
                .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String dateValue =
                                date.getText().toString().trim();

                        String pText =
                                present.getText().toString().trim();

                        String aText =
                                absent.getText().toString().trim();

                        String priceText =
                                price.getText().toString().trim();

                        if (!isValidDate(dateValue)) {
                            toast("تحقق من تاريخ الحصة");
                            return;
                        }

                        if (pText.isEmpty() ||
                                aText.isEmpty() ||
                                priceText.isEmpty()) {

                            toast("جميع الحقول مطلوبة");
                            return;
                        }

                        try {

                            int p = Integer.parseInt(pText);
                            int a = Integer.parseInt(aText);
                            double pr = Double.parseDouble(priceText);

                            if (p < 0 || a < 0 || pr < 0) {
                                toast("لا يمكن إدخال قيم سالبة");
                                return;
                            }

                            ContentValues values = new ContentValues();
                            values.put("session_date", dateValue);
                            values.put("present_count", p);
                            values.put("absent_count", a);
                            values.put("price_per_student", pr);

                            int updated = databaseHelper
                                    .getWritableDatabase()
                                    .update(
                                            "group_sessions",
                                            values,
                                            "id=? AND group_id=?",
                                            new String[]{
                                                    String.valueOf(sessionId),
                                                    String.valueOf(groupId)
                                            }
                                    );

                            if (updated > 0) {

                                dialog.dismiss();
                                toast("تم تعديل الحصة بنجاح");
                                showSessions();

                            } else {
                                toast("تعذر تعديل الحصة");
                            }

                        } catch (NumberFormatException e) {
                            toast("تحقق من الأعداد والسعر");
                        } catch (Exception e) {
                            toast("حدث خطأ أثناء تعديل الحصة");
                        }
                    });
        });

        dialog.show();
    }

    // =========================================
    // حذف الحصة
    // =========================================

    private void confirmDeleteSession(long sessionId) {

        new AlertDialog.Builder(context)
                .setTitle("تأكيد حذف الحصة")
                .setMessage(
                        "هل تريد حذف هذه الحصة نهائياً؟\n" +
                        "لن يمكن استرجاع بياناتها بعد الحذف."
                )
                .setPositiveButton("حذف نهائياً", (dialog, which) -> {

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

                    if (deleted > 0) {
                        toast("تم حذف الحصة");
                        showSessions();
                    } else {
                        toast("تعذر حذف الحصة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // الملخص المالي بين تاريخين
    // =========================================

    private void showFinancialSummary() {

        LinearLayout form = createForm();

        EditText fromDate = createInput(
                "من تاريخ yyyy-MM-dd"
        );

        EditText toDate = createInput(
                "إلى تاريخ yyyy-MM-dd"
        );

        fromDate.setText(today());
        toDate.setText(today());

        form.addView(fromDate);
        form.addView(toDate);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("الملخص المالي")
                .setMessage("حدد الفترة التي تريد حساب مداخيلها")
                .setView(form)
                .setPositiveButton("عرض الملخص", null)
                .setNegativeButton("عودة", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(v -> {

                            String from = fromDate.getText()
                                    .toString().trim();

                            String to = toDate.getText()
                                    .toString().trim();

                            if (!isValidDate(from) || !isValidDate(to)) {
                                toast("أدخل التاريخ بصيغة yyyy-MM-dd");
                                return;
                            }

                            if (from.compareTo(to) > 0) {
                                toast("تاريخ البداية يجب أن يسبق النهاية");
                                return;
                            }

                            dialog.dismiss();
                            calculateFinancialSummary(from, to);
                        })
        );

        dialog.show();
    }

    private void calculateFinancialSummary(
            String fromDate,
            String toDate
    ) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT session_number, session_date, " +
                        "present_count, absent_count, price_per_student " +
                        "FROM group_sessions " +
                        "WHERE group_id=? AND session_date>=? " +
                        "AND session_date<=? " +
                        "ORDER BY session_date ASC, session_number ASC",
                new String[]{
                        String.valueOf(groupId),
                        fromDate,
                        toDate
                }
        );

        int count = 0;
        int totalPresent = 0;
        int totalAbsent = 0;
        double totalIncome = 0;
        double average = 0;

        StringBuilder sessionNumbers = new StringBuilder();

        try {
            while (cursor.moveToNext()) {

                int number = cursor.getInt(0);
                int present = cursor.getInt(2);
                int absent = cursor.getInt(3);
                double price = cursor.getDouble(4);

                count++;
                totalPresent += present;
                totalAbsent += absent;
                totalIncome += present * price;

                if (sessionNumbers.length() > 0) {
                    sessionNumbers.append("، ");
                }

                sessionNumbers.append(number);
            }
        } finally {
            cursor.close();
        }

        if (count > 0) {
            average = (double) totalPresent / count;
        }

        showFinancialResult(
                fromDate,
                toDate,
                count,
                totalPresent,
                totalAbsent,
                average,
                totalIncome,
                sessionNumbers.toString()
        );
    }

    private void showFinancialResult(
            String fromDate,
            String toDate,
            int count,
            int totalPresent,
            int totalAbsent,
            double average,
            double income,
            String sessionNumbers
    ) {

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(15), dp(18), dp(15));
        content.setBackgroundColor(BACKGROUND);

        TextView group = createText(
                "الفوج: " + groupName, 20, BLUE, true
        );
        group.setGravity(Gravity.CENTER);
        content.addView(group);

        TextView period = createText(
                "من " + fromDate + " إلى " + toDate,
                13, TEXT, false
        );
        period.setGravity(Gravity.CENTER);
        period.setPadding(0, dp(8), 0, dp(15));
        content.addView(period);

        addSummaryRow(
                content, "عدد الحصص",
                String.valueOf(count), BLUE
        );

        addSummaryRow(
                content, "مجموع الحاضرين",
                String.valueOf(totalPresent), GREEN
        );

        addSummaryRow(
                content, "مجموع الغائبين",
                String.valueOf(totalAbsent), RED
        );

        addSummaryRow(
                content, "متوسط الحضور",
                String.format(Locale.US, "%.2f", average), BLUE
        );

        View separator = new View(context);
        separator.setBackgroundColor(GOLD);

        LinearLayout.LayoutParams separatorParams =
                new LinearLayout.LayoutParams(-1, dp(2));
        separatorParams.setMargins(0, dp(12), 0, dp(12));
        content.addView(separator, separatorParams);

        TextView numbersTitle = createText(
                "أرقام الحصص المسجلة خلال الفترة",
                14, BLUE, true
        );
        numbersTitle.setGravity(Gravity.CENTER);
        content.addView(numbersTitle);

        TextView numbers = createText(
                count == 0 ? "لا توجد حصص" : "الحصة " +
                        sessionNumbers.replace("، ", "، الحصة "),
                15, TEXT, true
        );
        numbers.setGravity(Gravity.CENTER);
        numbers.setPadding(0, dp(8), 0, dp(12));
        content.addView(numbers);

        TextView incomeTitle = createText(
                "إجمالي المداخيل خلال الفترة",
                16, BLUE, true
        );
        incomeTitle.setGravity(Gravity.CENTER);
        content.addView(incomeTitle);

        TextView incomeValue = createText(
                formatMoney(income) + " دج",
                27, GREEN, true
        );
        incomeValue.setGravity(Gravity.CENTER);
        incomeValue.setPadding(0, dp(8), 0, dp(8));
        content.addView(incomeValue);

        if (count > 0) {
            TextView note = createText(
                    "الحصص التي قدمها الفوج خلال الفترة المحددة هي: " +
                            "الحصة " +
                            sessionNumbers.replace("، ", "، الحصة "),
                    13, TEXT, false
            );
            note.setGravity(Gravity.CENTER);
            note.setPadding(0, dp(8), 0, 0);
            content.addView(note);
        }

        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);

        new AlertDialog.Builder(context)
                .setTitle("نتيجة الملخص المالي")
                .setView(scroll)
                .setPositiveButton("عودة", null)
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
        row.setPadding(0, dp(8), 0, dp(8));

        TextView name = createText(label, 14, TEXT, false);

        row.addView(name,
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView amount = createText(value, 16, color, true);
        amount.setGravity(Gravity.CENTER);
        row.addView(amount);

        content.addView(row);
    }

    // =========================================
    // تنسيق المبالغ
    // =========================================

    private String formatMoney(double value) {
        return String.format(
                Locale.US, "%.2f", value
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
