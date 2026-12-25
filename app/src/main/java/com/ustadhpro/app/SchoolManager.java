package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.FragmentActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class SchoolManager {

    private final Activity activity;
    private final DatabaseHelper helper;
    private final AppLockManager appLock;

    private final int navy = Color.rgb(16, 27, 53);
    private final int deepBlue = Color.rgb(25, 52, 95);
    private final int blue = Color.rgb(50, 108, 229);
    private final int gold = Color.rgb(217, 185, 120);
    private final int background = Color.rgb(244, 246, 250);
    private final int green = Color.rgb(39, 155, 131);
    private final int purple = Color.rgb(133, 98, 201);
    private final int red = Color.rgb(211, 106, 106);
    private final int dark = Color.rgb(32, 45, 69);
    private final int muted = Color.rgb(137, 147, 165);
    private final int border = Color.rgb(233, 237, 244);

    private LinearLayout root;
    private LinearLayout content;

    public SchoolManager(Context context) {
        if (!(context instanceof Activity)) {
            throw new IllegalArgumentException(
                    "SchoolManager requires an Activity context"
            );
        }

        activity = (Activity) context;
        helper = new DatabaseHelper(activity);

        if (activity instanceof FragmentActivity) {
            appLock = new AppLockManager(activity);
        } else {
            appLock = null;
        }
    }

    public void showMenu() {
        showSchools();
    }

    // =========================
    // عرض المؤسسات
    // =========================

    public void showSchools() {

        if (activity.isFinishing()) return;

        root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(background);

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(22), dp(20), dp(22));
        header.setGravity(Gravity.CENTER);
        header.setBackground(rounded(navy, 0, 0));

        TextView title = text(
                "إدارة المؤسسات",
                23,
                Color.WHITE,
                true
        );
        title.setGravity(Gravity.CENTER);
        header.addView(title);

        TextView subtitle = text(
                "إدارة وتنظيم المؤسسات التعليمية",
                13,
                gold,
                false
        );
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(7), 0, 0);
        header.addView(subtitle);

        root.addView(header);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(20));

        scroll.addView(content);
        root.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1
                )
        );

        Button addButton = mainButton("＋ إضافة مؤسسة جديدة");
        addButton.setOnClickListener(v -> addSchool());

        LinearLayout.LayoutParams addParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(52)
                );
        addParams.setMargins(dp(16), dp(10), dp(16), dp(14));
        root.addView(addButton, addParams);

        activity.setContentView(root);

        loadSchools();
    }

    private void loadSchools() {

        content.removeAllViews();

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = null;

        int count = 0;

        try {
            cursor = db.rawQuery(
                    "SELECT id, name, address, phone " +
                    "FROM schools ORDER BY id DESC",
                    null
            );

            count = cursor.getCount();

            TextView countLabel = text(
                    "عدد المؤسسات: " + count,
                    14,
                    muted,
                    true
            );
            countLabel.setPadding(
                    dp(5), dp(5), dp(5), dp(14)
            );
            content.addView(countLabel);

            if (count == 0) {
                TextView empty = text(
                        "لا توجد مؤسسات حالياً",
                        16,
                        muted,
                        false
                );
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(0, dp(45), 0, dp(45));
                content.addView(empty);
                return;
            }

            while (cursor.moveToNext()) {

                long schoolId = cursor.getLong(0);
                String schoolName = cursor.getString(1);
                String address = cursor.getString(2);
                String phone = cursor.getString(3);

                addSchoolCard(
                        schoolId,
                        schoolName,
                        address,
                        phone
                );
            }

        } catch (Exception e) {

            Toast.makeText(
                    activity,
                    "تعذر تحميل المؤسسات: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private void addSchoolCard(
            long schoolId,
            String schoolName,
            String address,
            String phone
    ) {

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(rounded(Color.WHITE, border, 16));
        card.setElevation(dp(2));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        cardParams.setMargins(0, 0, 0, dp(13));

        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setOrientation(LinearLayout.HORIZONTAL);

        TextView name = text(
                schoolName,
                18,
                navy,
                true
        );
        name.setGravity(Gravity.CENTER_VERTICAL);

        top.addView(
                name,
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        Button settings = smallButton("⚙");
        settings.setOnClickListener(
                v -> showSchoolSettings(schoolId, schoolName)
        );
        top.addView(settings);

        card.addView(top);

        if (address != null && !address.trim().isEmpty()) {
            TextView addressView = text(
                    "العنوان: " + address,
                    13,
                    muted,
                    false
            );
            addressView.setPadding(0, dp(9), 0, 0);
            card.addView(addressView);
        }

        if (phone != null && !phone.trim().isEmpty()) {
            TextView phoneView = text(
                    "الهاتف: " + phone,
                    13,
                    muted,
                    false
            );
            phoneView.setPadding(0, dp(5), 0, 0);
            card.addView(phoneView);
        }

        Button openButton = mainButton("فتح المؤسسة");
        openButton.setOnClickListener(
                v -> showLevels(schoolId, schoolName)
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(45)
                );
        buttonParams.setMargins(0, dp(14), 0, 0);

        card.addView(openButton, buttonParams);

        content.addView(card, cardParams);
    }

    // =========================
    // إعدادات المؤسسة
    // =========================

    private void showSchoolSettings(
            long schoolId,
            String schoolName
    ) {

        String[] options = {
                "تعديل بيانات المؤسسة",
                "الحصيلة المالية للمؤسسة",
                "حذف المؤسسة"
        };

        new AlertDialog.Builder(activity)
                .setTitle(schoolName)
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        verifyIdentity(
                                () -> editSchool(schoolId)
                        );

                    } else if (which == 1) {
                        showSchoolFinancialSummary(
                                schoolId,
                                schoolName
                        );

                    } else if (which == 2) {
                        verifyIdentity(
                                () -> confirmDeleteSchool(
                                        schoolId,
                                        schoolName
                                )
                        );
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    // =========================
    // التحقق من الهوية
    // =========================

    private void verifyIdentity(Runnable action) {

        if (action == null) return;

        if (appLock == null) {
            Toast.makeText(
                    activity,
                    "تعذر تشغيل نظام الحماية",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        appLock.showBiometricPrompt(action, false);
    }
        // =========================
    // إضافة مؤسسة
    // =========================

    private void addSchool() {

        LinearLayout form = formBox();

        EditText name = field("اسم المؤسسة");
        EditText address = field("عنوان المؤسسة");
        EditText phone = field("رقم الهاتف");

        form.addView(name);
        form.addView(address);
        form.addView(phone);

        new AlertDialog.Builder(activity)
                .setTitle("إضافة مؤسسة جديدة")
                .setView(form)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String schoolName =
                            name.getText().toString().trim();

                    String schoolAddress =
                            address.getText().toString().trim();

                    String schoolPhone =
                            phone.getText().toString().trim();

                    if (schoolName.isEmpty()) {
                        toast("يرجى إدخال اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", schoolName);
                    values.put("address", schoolAddress);
                    values.put("phone", schoolPhone);
                    values.put("created_at", currentDateTime());

                    SQLiteDatabase db =
                            helper.getWritableDatabase();

                    long result = db.insert(
                            "schools",
                            null,
                            values
                    );

                    if (result == -1) {
                        toast("تعذرت إضافة المؤسسة");
                    } else {
                        toast("تمت إضافة المؤسسة بنجاح");
                        showSchools();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================
    // تعديل بيانات مؤسسة
    // =========================

    private void editSchool(long schoolId) {

        SQLiteDatabase db = helper.getReadableDatabase();

        String oldName = "";
        String oldAddress = "";
        String oldPhone = "";

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT name, address, phone " +
                    "FROM schools WHERE id=?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (!cursor.moveToFirst()) {
                toast("المؤسسة غير موجودة");
                return;
            }

            oldName = cursor.getString(0);
            oldAddress = cursor.getString(1);
            oldPhone = cursor.getString(2);

        } catch (Exception e) {
            showError("تعذر قراءة بيانات المؤسسة", e);
            return;

        } finally {
            if (cursor != null) cursor.close();
        }

        LinearLayout form = formBox();

        EditText name = field("اسم المؤسسة");
        EditText address = field("عنوان المؤسسة");
        EditText phone = field("رقم الهاتف");

        name.setText(oldName);
        address.setText(oldAddress);
        phone.setText(oldPhone);

        form.addView(name);
        form.addView(address);
        form.addView(phone);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل بيانات المؤسسة")
                .setView(form)
                .setPositiveButton("حفظ التعديلات", (dialog, which) -> {

                    String newName =
                            name.getText().toString().trim();

                    String newAddress =
                            address.getText().toString().trim();

                    String newPhone =
                            phone.getText().toString().trim();

                    if (newName.isEmpty()) {
                        toast("اسم المؤسسة مطلوب");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", newName);
                    values.put("address", newAddress);
                    values.put("phone", newPhone);

                    int rows = helper.getWritableDatabase()
                            .update(
                                    "schools",
                                    values,
                                    "id=?",
                                    new String[]{
                                            String.valueOf(schoolId)
                                    }
                            );

                    if (rows > 0) {
                        toast("تم تعديل بيانات المؤسسة");
                        showSchools();
                    } else {
                        toast("لم يتم تعديل البيانات");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================
    // تأكيد حذف مؤسسة
    // =========================

    private void confirmDeleteSchool(
            long schoolId,
            String schoolName
    ) {

        new AlertDialog.Builder(activity)
                .setTitle("حذف المؤسسة")
                .setMessage(
                        "هل تريد حذف المؤسسة:\n\n" +
                        schoolName +
                        "\n\nسيؤدي ذلك إلى حذف المستويات والأفواج " +
                        "والطلاب والحصص والسجلات المالية المرتبطة بها نهائياً."
                )
                .setPositiveButton("حذف نهائياً", (dialog, which) -> {

                    SQLiteDatabase db =
                            helper.getWritableDatabase();

                    try {
                        int rows = db.delete(
                                "schools",
                                "id=?",
                                new String[]{
                                        String.valueOf(schoolId)
                                }
                        );

                        if (rows > 0) {
                            toast("تم حذف المؤسسة");
                            showSchools();
                        } else {
                            toast("المؤسسة غير موجودة");
                        }

                    } catch (Exception e) {
                        showError("تعذر حذف المؤسسة", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================
    // الحصيلة المالية للمؤسسة
    // =========================

    private void showSchoolFinancialSummary(
            long schoolId,
            String schoolName
    ) {

        SQLiteDatabase db = helper.getReadableDatabase();

        double groupTotal = 0;
        double individualTotal = 0;

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT COALESCE(SUM(" +
                    "gs.present_count * gs.price_per_student" +
                    "), 0) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g " +
                    "ON g.id = gs.group_id " +
                    "WHERE g.school_id=?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (cursor.moveToFirst()) {
                groupTotal = cursor.getDouble(0);
            }

            cursor.close();
            cursor = null;

            cursor = db.rawQuery(
                    "SELECT COALESCE(SUM(isess.amount), 0) " +
                    "FROM individual_sessions isess " +
                    "INNER JOIN students s " +
                    "ON s.id = isess.student_id " +
                    "WHERE s.school_id=?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (cursor.moveToFirst()) {
                individualTotal = cursor.getDouble(0);
            }

        } catch (Exception e) {
            showError("تعذر حساب الحصيلة المالية", e);
            return;

        } finally {
            if (cursor != null) cursor.close();
        }

        double total = groupTotal + individualTotal;

        LinearLayout box = formBox();

        TextView schoolTitle = text(
                schoolName,
                19,
                navy,
                true
        );
        schoolTitle.setGravity(Gravity.CENTER);
        box.addView(schoolTitle);

        box.addView(
                financialCard(
                        "مداخيل الحصص الجماعية",
                        groupTotal,
                        blue
                )
        );

        box.addView(
                financialCard(
                        "مداخيل الحصص الفردية",
                        individualTotal,
                        purple
                )
        );

        box.addView(
                financialCard(
                        "إجمالي المداخيل",
                        total,
                        green
                )
        );

        new AlertDialog.Builder(activity)
                .setTitle("الحصيلة المالية")
                .setView(box)
                .setPositiveButton("إغلاق", null)
                .show();
    }

    // =========================
    // ملخص مالي لفترة محددة
    // =========================

    private void showGroupPeriodSummary(
            long schoolId,
            String schoolName,
            String startDate,
            String endDate
    ) {

        SQLiteDatabase db = helper.getReadableDatabase();

        double total = 0;
        int sessions = 0;

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT " +
                    "COALESCE(SUM(gs.present_count * " +
                    "gs.price_per_student), 0), " +
                    "COUNT(gs.id) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g " +
                    "ON g.id = gs.group_id " +
                    "WHERE g.school_id=? " +
                    "AND gs.session_date BETWEEN ? AND ?",
                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (cursor.moveToFirst()) {
                total = cursor.getDouble(0);
                sessions = cursor.getInt(1);
            }

        } catch (Exception e) {
            showError("تعذر حساب الحصيلة للفترة المحددة", e);
            return;

        } finally {
            if (cursor != null) cursor.close();
        }

        LinearLayout box = formBox();

        TextView title = text(
                schoolName,
                18,
                navy,
                true
        );
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        box.addView(info(
                "من تاريخ: " + startDate,
                "تاريخ البداية"
        ));

        box.addView(info(
                "إلى تاريخ: " + endDate,
                "تاريخ النهاية"
        ));

        box.addView(
                statCard(
                        "عدد الحصص",
                        String.valueOf(sessions)
                )
        );

        box.addView(
                financialCard(
                        "إجمالي مداخيل الأفواج",
                        total,
                        green
                )
        );

        new AlertDialog.Builder(activity)
                .setTitle("الحصيلة المالية للفترة")
                .setView(box)
                .setPositiveButton("إغلاق", null)
                .show();
    }
        // =========================
    // عرض مستويات المؤسسة
    // =========================

    private void showLevels(long schoolId, String schoolName) {

        root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(background);

        root.addView(
                header(
                        schoolName,
                        "إدارة المستويات التعليمية"
                )
        );

        ScrollView scroll = new ScrollView(activity);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(20));

        scroll.addView(content);

        root.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1
                )
        );

        Button addButton = mainButton("＋ إضافة مستوى");
        addButton.setOnClickListener(
                v -> addLevel(schoolId, schoolName)
        );

        Button backButton = backButton("العودة إلى المؤسسات");
        backButton.setOnClickListener(v -> showSchools());

        root.addView(addButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50)
        ));

        root.addView(backButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46)
        ));

        LinearLayout.LayoutParams bottomParams =
                (LinearLayout.LayoutParams) backButton.getLayoutParams();

        bottomParams.setMargins(
                dp(16), dp(8), dp(16), dp(12)
        );

        backButton.setLayoutParams(bottomParams);

        LinearLayout.LayoutParams addParams =
                (LinearLayout.LayoutParams) addButton.getLayoutParams();

        addParams.setMargins(
                dp(16), dp(10), dp(16), 0
        );

        addButton.setLayoutParams(addParams);

        activity.setContentView(root);

        loadLevels(schoolId, schoolName);
    }

    private void loadLevels(long schoolId, String schoolName) {

        content.removeAllViews();

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id, name FROM school_levels " +
                    "WHERE school_id=? ORDER BY id ASC",
                    new String[]{String.valueOf(schoolId)}
            );

            if (cursor.getCount() == 0) {
                TextView empty = text(
                        "لا توجد مستويات مضافة لهذه المؤسسة",
                        15,
                        muted,
                        false
                );
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(0, dp(35), 0, dp(35));
                content.addView(empty);
                return;
            }

            while (cursor.moveToNext()) {

                long levelId = cursor.getLong(0);
                String levelName = cursor.getString(1);

                LinearLayout card = premiumCard();

                LinearLayout row = new LinearLayout(activity);
                row.setGravity(Gravity.CENTER_VERTICAL);

                TextView name = text(
                        levelName,
                        18,
                        navy,
                        true
                );

                row.addView(
                        name,
                        new LinearLayout.LayoutParams(
                                0,
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                1
                        )
                );

                Button settings = smallButton("⚙");
                settings.setOnClickListener(
                        v -> showLevelSettings(
                                schoolId,
                                schoolName,
                                levelId,
                                levelName
                        )
                );

                row.addView(settings);
                card.addView(row);

                Button open = mainButton("إدارة أفواج المستوى");
                open.setOnClickListener(
                        v -> showGroups(
                                schoolId,
                                schoolName,
                                levelName
                        )
                );

                LinearLayout.LayoutParams p =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                dp(44)
                        );

                p.setMargins(0, dp(12), 0, 0);
                card.addView(open, p);

                content.addView(card, cardParams());
            }

        } catch (Exception e) {
            showError("تعذر تحميل المستويات", e);

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    // =========================
    // إضافة مستوى
    // =========================

    private void addLevel(long schoolId, String schoolName) {

        EditText input = field("اسم المستوى");

        new AlertDialog.Builder(activity)
                .setTitle("إضافة مستوى جديد")
                .setView(formBox(input))
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String name = input.getText()
                            .toString()
                            .trim();

                    if (name.isEmpty()) {
                        toast("يرجى إدخال اسم المستوى");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", name);
                    values.put("created_at", currentDateTime());

                    long result = helper.getWritableDatabase()
                            .insert("school_levels", null, values);

                    if (result == -1) {
                        toast("هذا المستوى موجود مسبقاً أو تعذرت إضافته");
                    } else {
                        toast("تمت إضافة المستوى");
                        showLevels(schoolId, schoolName);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================
    // إعدادات المستوى
    // =========================

    private void showLevelSettings(
            long schoolId,
            String schoolName,
            long levelId,
            String levelName
    ) {

        String[] options = {
                "تعديل اسم المستوى",
                "حذف المستوى"
        };

        new AlertDialog.Builder(activity)
                .setTitle(levelName)
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        verifyIdentity(
                                () -> editLevel(
                                        schoolId,
                                        schoolName,
                                        levelId,
                                        levelName
                                )
                        );

                    } else if (which == 1) {
                        verifyIdentity(
                                () -> confirmDeleteLevel(
                                        schoolId,
                                        schoolName,
                                        levelId,
                                        levelName
                                )
                        );
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void editLevel(
            long schoolId,
            String schoolName,
            long levelId,
            String oldName
    ) {

        EditText input = field("اسم المستوى الجديد");
        input.setText(oldName);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل المستوى")
                .setView(formBox(input))
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String newName = input.getText()
                            .toString()
                            .trim();

                    if (newName.isEmpty()) {
                        toast("اسم المستوى مطلوب");
                        return;
                    }

                    SQLiteDatabase db = helper.getWritableDatabase();

                    db.beginTransaction();

                    try {
                        ContentValues values = new ContentValues();
                        values.put("name", newName);

                        int changed = db.update(
                                "school_levels",
                                values,
                                "id=? AND school_id=?",
                                new String[]{
                                        String.valueOf(levelId),
                                        String.valueOf(schoolId)
                                }
                        );

                        if (changed > 0) {

                            ContentValues groupValues =
                                    new ContentValues();

                            groupValues.put("level", newName);

                            db.update(
                                    "groups_table",
                                    groupValues,
                                    "school_id=? AND level=?",
                                    new String[]{
                                            String.valueOf(schoolId),
                                            oldName
                                    }
                            );

                            db.setTransactionSuccessful();
                            toast("تم تعديل اسم المستوى");

                        } else {
                            toast("المستوى غير موجود");
                        }

                    } catch (Exception e) {
                        showError("تعذر تعديل المستوى", e);

                    } finally {
                        db.endTransaction();
                    }

                    showLevels(schoolId, schoolName);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================
    // حذف المستوى
    // =========================

    private void confirmDeleteLevel(
            long schoolId,
            String schoolName,
            long levelId,
            String levelName
    ) {

        new AlertDialog.Builder(activity)
                .setTitle("حذف المستوى")
                .setMessage(
                        "هل تريد حذف المستوى:\n" +
                        levelName +
                        "\n\nسيتم حذف جميع الأفواج والحصص " +
                        "والسجلات المرتبطة بهذه الأفواج نهائياً."
                )
                .setPositiveButton("حذف نهائياً", (dialog, which) -> {

                    SQLiteDatabase db = helper.getWritableDatabase();

                    db.beginTransaction();

                    try {
                        db.delete(
                                "groups_table",
                                "school_id=? AND level=?",
                                new String[]{
                                        String.valueOf(schoolId),
                                        levelName
                                }
                        );

                        int deleted = db.delete(
                                "school_levels",
                                "id=? AND school_id=?",
                                new String[]{
                                        String.valueOf(levelId),
                                        String.valueOf(schoolId)
                                }
                        );

                        db.setTransactionSuccessful();

                        if (deleted > 0) {
                            toast("تم حذف المستوى والأفواج التابعة له");
                        } else {
                            toast("المستوى غير موجود");
                        }

                    } catch (Exception e) {
                        showError("تعذر حذف المستوى", e);

                    } finally {
                        db.endTransaction();
                    }

                    showLevels(schoolId, schoolName);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================
    // عرض أفواج المستوى
    // =========================

    private void showGroups(
            long schoolId,
            String schoolName,
            String levelName
    ) {

        root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(background);

        root.addView(
                header(
                        schoolName,
                        "أفواج " + levelName
                )
        );

        ScrollView scroll = new ScrollView(activity);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(20));

        scroll.addView(content);

        root.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1
                )
        );

        Button add = mainButton("＋ إضافة فوج");
        add.setOnClickListener(
                v -> addGroup(schoolId, schoolName, levelName)
        );

        Button back = backButton("العودة إلى المستويات");
        back.setOnClickListener(
                v -> showLevels(schoolId, schoolName)
        );

        LinearLayout.LayoutParams p1 =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(50)
                );
        p1.setMargins(dp(16), dp(8), dp(16), 0);
        root.addView(add, p1);

        LinearLayout.LayoutParams p2 =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(46)
                );
        p2.setMargins(dp(16), dp(8), dp(16), dp(12));
        root.addView(back, p2);

        activity.setContentView(root);

        loadGroups(schoolId, schoolName, levelName);
    }

    private void loadGroups(
            long schoolId,
            String schoolName,
            String levelName
    ) {

        content.removeAllViews();

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id, group_name FROM groups_table " +
                    "WHERE school_id=? AND level=? ORDER BY id DESC",
                    new String[]{
                            String.valueOf(schoolId),
                            levelName
                    }
            );

            if (cursor.getCount() == 0) {
                TextView empty = text(
                        "لا توجد أفواج في هذا المستوى",
                        15,
                        muted,
                        false
                );
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(0, dp(35), 0, dp(35));
                content.addView(empty);
                return;
            }

            while (cursor.moveToNext()) {

                long groupId = cursor.getLong(0);
                String groupName = cursor.getString(1);

                LinearLayout card = premiumCard();

                TextView name = text(
                        groupName,
                        18,
                        navy,
                        true
                );

                card.addView(name);

                Button open = mainButton("فتح الفوج");
                open.setOnClickListener(v ->
                        new GroupManager(
                                activity,
                                schoolId,
                                schoolName,
                                levelName
                        ).showGroupMenu(groupId, groupName)
                );

                LinearLayout.LayoutParams p =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                dp(45)
                        );
                p.setMargins(0, dp(12), 0, 0);

                card.addView(open, p);
                content.addView(card, cardParams());
            }

        } catch (Exception e) {
            showError("تعذر تحميل الأفواج", e);

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    // =========================
    // إضافة فوج
    // =========================

    private void addGroup(
            long schoolId,
            String schoolName,
            String levelName
    ) {

        EditText name = field("اسم الفوج");

        new AlertDialog.Builder(activity)
                .setTitle("إضافة فوج جديد")
                .setView(formBox(name))
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String groupName = name.getText()
                            .toString()
                            .trim();

                    if (groupName.isEmpty()) {
                        toast("يرجى إدخال اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", levelName);
                    values.put("group_name", groupName);
                    values.put("created_at", currentDateTime());

                    long result = helper.getWritableDatabase()
                            .insert("groups_table", null, values);

                    if (result == -1) {
                        toast("تعذرت إضافة الفوج");
                    } else {
                        toast("تمت إضافة الفوج");
                        showGroups(schoolId, schoolName, levelName);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
        // =========================
    // البحث والانتقال المباشر
    // =========================

    public void openSearchSchool(long schoolId) {

        Cursor cursor = null;

        try {
            cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT name FROM schools WHERE id=?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (cursor.moveToFirst()) {
                String schoolName = cursor.getString(0);
                showLevels(schoolId, schoolName);
            } else {
                toast("المؤسسة غير موجودة");
            }

        } catch (Exception e) {
            showError("تعذر فتح المؤسسة", e);

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    public void openSearchLevel(long schoolId, String levelName) {

        Cursor cursor = null;

        try {
            cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT name FROM schools WHERE id=?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (cursor.moveToFirst()) {
                showGroups(
                        schoolId,
                        cursor.getString(0),
                        levelName
                );
            } else {
                toast("المؤسسة غير موجودة");
            }

        } catch (Exception e) {
            showError("تعذر فتح المستوى", e);

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    public void openSearchGroup(long schoolId, long groupId) {

        Cursor cursor = null;

        try {
            cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT s.name, g.level, g.group_name " +
                    "FROM groups_table g " +
                    "INNER JOIN schools s ON s.id=g.school_id " +
                    "WHERE g.id=? AND g.school_id=?",
                    new String[]{
                            String.valueOf(groupId),
                            String.valueOf(schoolId)
                    }
            );

            if (cursor.moveToFirst()) {

                String schoolName = cursor.getString(0);
                String levelName = cursor.getString(1);
                String groupName = cursor.getString(2);

                new GroupManager(
                        activity,
                        schoolId,
                        schoolName,
                        levelName
                ).openSearchGroup(groupId, groupName);

            } else {
                toast("الفوج غير موجود");
            }

        } catch (Exception e) {
            showError("تعذر فتح الفوج", e);

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    public void openSearchStudent(long schoolId, long studentId) {

        Cursor cursor = null;

        try {
            cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT name FROM students " +
                    "WHERE id=? AND school_id=?",
                    new String[]{
                            String.valueOf(studentId),
                            String.valueOf(schoolId)
                    }
            );

            if (cursor.moveToFirst()) {

                String studentName = cursor.getString(0);

                new IndividualManager(
                        activity,
                        studentId,
                        studentName
                ).openSearchStudent(studentId, studentName);

            } else {
                toast("الطالب غير موجود");
            }

        } catch (Exception e) {
            showError("تعذر فتح الطالب", e);

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    public void openSearchGroupSession(
            long schoolId,
            long groupId,
            long sessionId
    ) {

        Cursor cursor = null;

        try {
            cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT s.name, g.level, g.group_name " +
                    "FROM groups_table g " +
                    "INNER JOIN schools s ON s.id=g.school_id " +
                    "WHERE g.id=? AND g.school_id=?",
                    new String[]{
                            String.valueOf(groupId),
                            String.valueOf(schoolId)
                    }
            );

            if (cursor.moveToFirst()) {

                String schoolName = cursor.getString(0);
                String levelName = cursor.getString(1);
                String groupName = cursor.getString(2);

                new GroupManager(
                        activity,
                        schoolId,
                        schoolName,
                        levelName
                ).openSearchSession(
                        groupId,
                        groupName,
                        sessionId
                );

            } else {
                toast("الفوج غير موجود");
            }

        } catch (Exception e) {
            showError("تعذر فتح الحصة الجماعية", e);

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    public void openSearchIndividualSession(
            long schoolId,
            long studentId,
            String studentName,
            long sessionId
    ) {

        Cursor cursor = null;

        try {
            cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT name FROM students " +
                    "WHERE id=? AND school_id=?",
                    new String[]{
                            String.valueOf(studentId),
                            String.valueOf(schoolId)
                    }
            );

            if (cursor.moveToFirst()) {

                String actualName = cursor.getString(0);

                new IndividualManager(
                        activity,
                        studentId,
                        actualName
                ).openSearchSession(
                        studentId,
                        actualName,
                        sessionId
                );

            } else {
                toast("الطالب غير موجود");
            }

        } catch (Exception e) {
            showError("تعذر فتح الحصة الفردية", e);

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    // =========================
    // اختيار فترة الحصيلة
    // =========================

    private void showGroupPeriodPicker(
            long schoolId,
            String schoolName
    ) {

        LinearLayout box = formBox();

        EditText startInput = field("تاريخ البداية yyyy-MM-dd");
        EditText endInput = field("تاريخ النهاية yyyy-MM-dd");

        box.addView(startInput);
        box.addView(endInput);

        new AlertDialog.Builder(activity)
                .setTitle("تحديد فترة الحصيلة")
                .setView(box)
                .setPositiveButton("عرض الحصيلة", (dialog, which) -> {

                    String start = startInput.getText()
                            .toString().trim();

                    String end = endInput.getText()
                            .toString().trim();

                    if (!isValidDate(start) || !isValidDate(end)) {
                        toast("أدخل التاريخ بصيغة yyyy-MM-dd");
                        return;
                    }

                    if (start.compareTo(end) > 0) {
                        toast("تاريخ البداية يجب أن يسبق تاريخ النهاية");
                        return;
                    }

                    showGroupPeriodSummary(
                            schoolId,
                            schoolName,
                            start,
                            end
                    );
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private boolean isValidDate(String value) {

        if (value == null || !value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }

        SimpleDateFormat format =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        format.setLenient(false);

        try {
            Date date = format.parse(value);

            return date != null &&
                    format.format(date).equals(value);

        } catch (Exception e) {
            return false;
        }
    }

    private void setStartOfDay(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    // =========================
    // مكونات الواجهة
    // =========================

    private LinearLayout screen() {

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setBackgroundColor(background);

        return layout;
    }

    private LinearLayout premiumCard() {

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(rounded(Color.WHITE, border, 16));
        card.setElevation(dp(2));

        return card;
    }

    private LinearLayout formBox(View... views) {

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(18), dp(12), dp(18), dp(8));

        if (views != null) {
            for (View view : views) {
                if (view != null) {
                    LinearLayout.LayoutParams params =
                            new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                            );

                    params.setMargins(0, dp(5), 0, dp(8));
                    box.addView(view, params);
                }
            }
        }

        return box;
    }

    private LinearLayout header(
            String title,
            String subtitle
    ) {

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(18), dp(22), dp(18), dp(22));
        layout.setBackground(rounded(navy, 0, 0));

        TextView titleView = text(
                title,
                21,
                Color.WHITE,
                true
        );
        titleView.setGravity(Gravity.CENTER);

        TextView subtitleView = text(
                subtitle,
                13,
                gold,
                false
        );
        subtitleView.setGravity(Gravity.CENTER);
        subtitleView.setPadding(0, dp(7), 0, 0);

        layout.addView(titleView);
        layout.addView(subtitleView);

        return layout;
    }

    private TextView text(
            String value,
            float size,
            int color,
            boolean bold
    ) {

        TextView view = new TextView(activity);
        view.setText(value == null ? "" : value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setFontFeatureSettings("kern");

        view.setTypeface(
                Typeface.create(
                        "sans-serif",
                        bold ? Typeface.BOLD : Typeface.NORMAL
                )
        );

        view.setIncludeFontPadding(true);

        return view;
    }

    private EditText field(String hint) {

        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setTextColor(dark);
        input.setHintTextColor(muted);
        input.setPadding(dp(13), dp(10), dp(13), dp(10));
        input.setBackground(rounded(Color.WHITE, border, 10));

        return input;
    }

    private Button mainButton(String title) {

        Button button = new Button(activity);
        button.setText(title);
        button.setTextSize(14);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setTypeface(
                Typeface.create("sans-serif-medium", Typeface.BOLD)
        );
        button.setBackground(rounded(blue, blue, 12));

        return button;
    }

    private Button smallButton(String title) {

        Button button = new Button(activity);
        button.setText(title);
        button.setTextSize(15);
        button.setTextColor(navy);
        button.setAllCaps(false);
        button.setMinWidth(dp(45));
        button.setBackground(rounded(
                background,
                border,
                10
        ));

        return button;
    }

    private Button backButton(String title) {

        Button button = new Button(activity);
        button.setText(title);
        button.setTextSize(13);
        button.setTextColor(navy);
        button.setAllCaps(false);
        button.setBackground(rounded(
                Color.WHITE,
                border,
                12
        ));

        return button;
    }

    private LinearLayout financialCard(
            String title,
            double amount,
            int color
    ) {

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(rounded(Color.WHITE, border, 12));

        TextView label = text(
                title,
                13,
                muted,
                false
        );

        TextView value = text(
                String.format(Locale.US, "%,.2f دج", amount),
                19,
                color,
                true
        );

        value.setPadding(0, dp(7), 0, 0);

        card.addView(label);
        card.addView(value);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(6), 0, dp(6));
        card.setLayoutParams(params);

        return card;
    }

    private LinearLayout statCard(
            String title,
            String value
    ) {

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(rounded(Color.WHITE, border, 12));

        card.addView(text(title, 13, muted, false));

        TextView result = text(
                value,
                19,
                navy,
                true
        );
        result.setPadding(0, dp(6), 0, 0);

        card.addView(result);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(6), 0, dp(6));
        card.setLayoutParams(params);

        return card;
    }

    private LinearLayout info(
            String value,
            String caption
    ) {

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(10), dp(7), dp(10), dp(7));

        row.addView(text(caption, 12, muted, false));
        row.addView(text(value, 14, dark, true));

        return row;
    }

    private LinearLayout.LayoutParams cardParams() {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, dp(13));

        return params;
    }

    private GradientDrawable rounded(
            int color,
            int strokeColor,
            int radius
    ) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        if (strokeColor != 0) {
            drawable.setStroke(dp(1), strokeColor);
        }

        return drawable;
    }

    // =========================
    // أدوات مساعدة
    // =========================

    private String currentDateTime() {

        return new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.US
        ).format(new Date());
    }

    private int dp(float value) {

        return (int) (
                value * activity.getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private void toast(String message) {

        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    private void showError(String message) {
        toast(message);
    }

    private void showError(
            String message,
            Exception exception
    ) {

        String details = exception == null
                ? ""
                : exception.getMessage();

        new AlertDialog.Builder(activity)
                .setTitle("خطأ")
                .setMessage(
                        message +
                        (details == null || details.isEmpty()
                                ? ""
                                : "\n\n" + details)
                )
                .setPositiveButton("حسناً", null)
                .show();
    }
}
