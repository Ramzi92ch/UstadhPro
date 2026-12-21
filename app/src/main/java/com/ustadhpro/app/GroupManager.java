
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
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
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

    // ================= شاشة إدارة الفوج =================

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
        page.setPadding(dp(16), dp(12), dp(16), dp(18));
        page.setBackgroundColor(BACKGROUND);

        // رأس الشاشة
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setPadding(dp(8), dp(12), dp(8), dp(18));

        TextView back = new TextView(context);
        back.setText("‹");
        back.setTextSize(38);
        back.setTextColor(Color.WHITE);
        back.setGravity(Gravity.CENTER);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable backBg = new GradientDrawable();
        backBg.setColor(BLUE);
        backBg.setCornerRadius(dp(40));
        back.setBackground(backBg);
        header.addView(back, new LinearLayout.LayoutParams(dp(52), dp(52)));

        TextView heading = new TextView(context);
        heading.setText("إدارة الفوج");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(25);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams headingParams =
                new LinearLayout.LayoutParams(0, dp(55), 1);
        header.addView(heading, headingParams);

        TextView cap = new TextView(context);
        cap.setText("🎓");
        cap.setTextSize(30);
        cap.setGravity(Gravity.CENTER);
        header.addView(cap, new LinearLayout.LayoutParams(dp(48), dp(52)));

        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{DARK_BLUE, BLUE});
        headerBg.setCornerRadius(dp(18));
        header.setBackground(headerBg);

        back.setOnClickListener(v -> menuDialog.dismiss());

        page.addView(header);

        // بطاقة معلومات الفوج
        LinearLayout info = new LinearLayout(context);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setGravity(Gravity.CENTER);
        info.setPadding(dp(16), dp(18), dp(16), dp(18));

        GradientDrawable infoBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.WHITE, Color.rgb(231, 239, 255)});
        infoBg.setCornerRadius(dp(24));
        infoBg.setStroke(dp(2), GOLD);
        info.setBackground(infoBg);
        info.setElevation(dp(5));

        TextView groupTitle = new TextView(context);
        groupTitle.setText("الفوج: " + groupName);
        groupTitle.setTextColor(BLUE);
        groupTitle.setTextSize(23);
        groupTitle.setTypeface(Typeface.DEFAULT_BOLD);
        groupTitle.setGravity(Gravity.CENTER);
        info.addView(groupTitle);

        TextView school = new TextView(context);
        school.setText("المؤسسة: " +
                (schoolName.isEmpty() ? "غير محددة" : schoolName));
        school.setTextColor(TEXT);
        school.setTextSize(16);
        school.setGravity(Gravity.CENTER);
        school.setPadding(0, dp(8), 0, 0);
        info.addView(school);

        TextView levelText = new TextView(context);
        levelText.setText("المستوى: " +
                (level.isEmpty() ? "غير محدد" : level));
        levelText.setTextColor(TEXT);
        levelText.setTextSize(16);
        levelText.setGravity(Gravity.CENTER);
        levelText.setPadding(0, dp(5), 0, 0);
        info.addView(levelText);

        LinearLayout.LayoutParams infoParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, -2);
        infoParams.setMargins(0, dp(16), 0, dp(20));
        page.addView(info, infoParams);

        // البطاقات - الصف الأول
        LinearLayout row1 = new LinearLayout(context);
        row1.setOrientation(LinearLayout.HORIZONTAL);

        row1.addView(createCard(
                "▦", "الحصص الجماعية",
                "تسجيل الحصص ومتابعتها",
                this::showSessionsMenu),
                new LinearLayout.LayoutParams(0, dp(190), 1));

        View gap1 = new View(context);
        row1.addView(gap1, new LinearLayout.LayoutParams(dp(10), 1));

        row1.addView(createCard(
                "▣", "المدفوعات",
                "تسجيل الدفعات ومراجعتها",
                this::showPaymentsMenu),
                new LinearLayout.LayoutParams(0, dp(190), 1));

        page.addView(row1);

        // البطاقات - الصف الثاني
        LinearLayout row2 = new LinearLayout(context);
        row2.setOrientation(LinearLayout.HORIZONTAL);

        row2.addView(createCard(
                "♙", "التلاميذ",
                "إدارة التلاميذ والحصص الفردية",
                this::openStudents),
                new LinearLayout.LayoutParams(0, dp(190), 1));

        View gap2 = new View(context);
        row2.addView(gap2, new LinearLayout.LayoutParams(dp(10), 1));

        row2.addView(createCard(
                "↗", "الملخص المالي",
                "عرض المستحقات والدفعات",
                this::showFinancialSummary),
                new LinearLayout.LayoutParams(0, dp(190), 1));

        LinearLayout.LayoutParams row2Params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, -2);
        row2Params.setMargins(0, dp(12), 0, dp(18));
        page.addView(row2, row2Params);

        // زر العودة
        TextView close = new TextView(context);
        close.setText("‹    عودة");
        close.setTextColor(BLUE);
        close.setTextSize(19);
        close.setTypeface(Typeface.DEFAULT_BOLD);
        close.setGravity(Gravity.CENTER);
        close.setPadding(dp(12), dp(12), dp(12), dp(12));

        GradientDrawable closeBg = new GradientDrawable();
        closeBg.setColor(Color.WHITE);
        closeBg.setCornerRadius(dp(35));
        closeBg.setStroke(dp(2), BLUE);
        close.setBackground(closeBg);

        page.addView(close, new LinearLayout.LayoutParams(
                dp(190), dp(52)));

        close.setOnClickListener(v -> menuDialog.dismiss());

        scroll.addView(page);
        root.addView(scroll);

        menuDialog.setContentView(root);

        Window window = menuDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(
                    android.R.color.transparent);
            window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
        }

        menuDialog.show();

        if (menuDialog.getWindow() != null) {
            menuDialog.getWindow().setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
        }
    }

    // ================= تصميم البطاقة =================

    private LinearLayout createCard(String icon, String title,
                                    String description, Runnable action) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(8), dp(12), dp(8), dp(10));

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.WHITE, Color.rgb(239, 243, 255)});
        bg.setCornerRadius(dp(25));
        bg.setStroke(dp(1), Color.rgb(190, 211, 250));
        card.setBackground(bg);
        card.setElevation(dp(6));

        TextView iconView = new TextView(context);
        iconView.setText(icon);
        iconView.setTextColor(BLUE);
        iconView.setTextSize(43);
        iconView.setGravity(Gravity.CENTER);
        iconView.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(iconView);

        TextView titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextColor(DARK_BLUE);
        titleView.setTextSize(18);
        titleView.setGravity(Gravity.CENTER);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setPadding(0, dp(5), 0, dp(3));
        card.addView(titleView);

        TextView descriptionView = new TextView(context);
        descriptionView.setText(description);
        descriptionView.setTextColor(TEXT);
        descriptionView.setTextSize(12);
        descriptionView.setGravity(Gravity.CENTER);
        descriptionView.setMaxLines(2);
        card.addView(descriptionView);

        TextView enter = new TextView(context);
        enter.setText("دخول   ›");
        enter.setTextColor(Color.WHITE);
        enter.setTextSize(16);
        enter.setGravity(Gravity.CENTER);
        enter.setTypeface(Typeface.DEFAULT_BOLD);
        enter.setPadding(dp(5), dp(8), dp(5), dp(8));

        GradientDrawable enterBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{BLUE, DARK_BLUE});
        enterBg.setCornerRadius(dp(30));
        enter.setBackground(enterBg);

        LinearLayout.LayoutParams enterParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, -2);
        enterParams.setMargins(0, dp(9), 0, 0);
        card.addView(enter, enterParams);

        card.setOnClickListener(v -> action.run());

        return card;
    }

    // ================= إدارة الحصص =================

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

    // ================= إدارة المدفوعات =================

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

    // ================= إدارة التلاميذ =================

    private void openStudents() {
        if (schoolId <= 0) {
            toast("تعذر تحديد المؤسسة");
            return;
        }

        new IndividualManager(
                context, schoolId, schoolName
        ).showMenu();
    }

    // ================= النماذج =================

    private EditText createInput(String hint) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(true);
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

    // ================= تسجيل حصة =================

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
                "yyyy-MM-dd", Locale.getDefault()).format(new Date()));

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
                                present.getText().toString().trim());

                        int a = Integer.parseInt(
                                absent.getText().toString().trim());

                        double amount = Double.parseDouble(
                                price.getText().toString().trim());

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
                                    "group_sessions", null, values);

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

    // ================= سجل الحصص =================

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
                .setNegativeButton("عودة", (d, w) -> showSessionsMenu())
                .show();
    }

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
                "\nالبداية: " + cursor.getString(2) +
                "\nالنهاية: " + cursor.getString(3) +
                "\nالحاضرون: " + cursor.getInt(4) +
                "\nالغائبون: " + cursor.getInt(5) +
                "\nسعر التلميذ: " + cursor.getDouble(6) +
                "\nالملاحظات: " + cursor.getString(7);

        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle("تفاصيل الحصة")
                .setMessage(details)
                .setPositiveButton("حذف الحصة", (d, w) ->
                        confirmDeleteSession(sessionId))
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void confirmDeleteSession(long sessionId) {
        new AlertDialog.Builder(context)
                .setTitle("حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة؟")
                .setPositiveButton("حذف", (d, w) -> {
                    SQLiteDatabase db =
                            databaseHelper.getWritableDatabase();

                    int deleted = db.delete(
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
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
    
    // ================= تسجيل دفعة =================

    private void showAddPayment() {
        LinearLayout form = createForm();

        EditText amount = createInput("مبلغ الدفعة");
        EditText date = createInput("تاريخ الدفع");
        EditText notes = createInput("ملاحظات");

        date.setText(new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()).format(new Date()));

        form.addView(amount);
        form.addView(date);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة مالية")
                .setView(form)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    try {
                        double value = Double.parseDouble(
                                amount.getText().toString().trim());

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

    // ================= سجل المدفوعات =================

    private void showPayments() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT payment_date, amount, notes " +
                "FROM group_payments WHERE group_id=? " +
                "ORDER BY id DESC",
                new String[]{String.valueOf(groupId)}
        );
        StringBuilder result = new StringBuilder();

        while (cursor.moveToNext()) {
            result.append("التاريخ: ")
                    .append(cursor.getString(0))
                    .append("\nالمبلغ: ")
                    .append(cursor.getDouble(1))
                    .append("\nملاحظات: ")
                    .append(cursor.getString(2))
                    .append("\n--------------------\n");
        }

        cursor.close();

        if (result.length() == 0) {
            result.append("لا توجد مدفوعات مسجلة");
        }

        new AlertDialog.Builder(context)
                .setTitle("سجل المدفوعات")
                .setMessage(result.toString())
                .setPositiveButton("عودة", (d, w) -> showPaymentsMenu())
                .show();
    }
    
    // ================= الملخص المالي =================

    private void showFinancialSummary() {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        double income = 0;
        double payments = 0;

        Cursor sessions = db.rawQuery(
                "SELECT SUM(present_count * price_per_student) " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        if (sessions.moveToFirst() && !sessions.isNull(0)) {
            income = sessions.getDouble(0);
        }
        sessions.close();

        Cursor paid = db.rawQuery(
                "SELECT SUM(amount) FROM group_payments WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        if (paid.moveToFirst() && !paid.isNull(0)) {
            payments = paid.getDouble(0);
        }
        paid.close();

        double difference = income - payments;

        String summary =
                "الفوج: " + groupName +
                "\n\nإجمالي مستحقات الحصص: " + income +
                "\nإجمالي الدفعات المسجلة: " + payments +
                "\n\nالفرق: " + difference;

        new AlertDialog.Builder(context)
                .setTitle("الملخص المالي")
                .setMessage(summary)
                .setPositiveButton("عودة", (d, w) -> showMenu())
                .show();
    }

    // ================= أدوات مساعدة =================

    private int dp(float value) {
        return (int) (value *
                context.getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
