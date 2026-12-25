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

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class SchoolManager {

    // =========================================================
    // المتغيرات الأساسية
    // =========================================================

    private final Activity activity;
    private final DatabaseHelper helper;
    private final AppLockManager appLock;

    // ألوان UstadhPro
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

    public SchoolManager(Context context) {
        if (!(context instanceof Activity)) {
            throw new IllegalArgumentException(
                    "SchoolManager يحتاج إلى Activity"
            );
        }

        activity = (Activity) context;
        helper = new DatabaseHelper(activity);
        appLock = new AppLockManager(activity);
    }

    // =========================================================
    // القائمة الرئيسية للمؤسسات
    // =========================================================

    public void showMenu() {
        showSchools();
    }

    public void showSchools() {
        LinearLayout content = column();

        content.addView(header("إدارة المؤسسات", "🏫"));

        content.addView(mainButton(
                "＋   إضافة مؤسسة",
                this::addSchool
        ));

        LinearLayout list = column();
        content.addView(list);

        try {
            Cursor cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT id, name, address, phone " +
                    "FROM schools ORDER BY id DESC",
                    null
            );

            if (cursor.moveToFirst()) {
                do {
                    long schoolId = cursor.getLong(0);
                    String name = cursor.getString(1);
                    String address = cursor.getString(2);
                    String phone = cursor.getString(3);

                    list.addView(schoolCard(
                            schoolId,
                            name,
                            address,
                            phone
                    ));

                } while (cursor.moveToNext());
            } else {
                list.addView(info("لا توجد مؤسسات مضافة حالياً"));
            }

            cursor.close();

        } catch (Exception e) {
            showError("تعذر تحميل المؤسسات", e);
        }

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(content);

        activity.setContentView(scroll);
    }

    private LinearLayout schoolCard(
            long schoolId,
            String name,
            String address,
            String phone
    ) {
        LinearLayout card = premiumCard();

        card.addView(label(
                "🏫   " + name,
                navy,
                18,
                true
        ));

        if (address != null && !address.trim().isEmpty()) {
            card.addView(info("📍", address));
        }

        if (phone != null && !phone.trim().isEmpty()) {
            card.addView(info("☎", phone));
        }

        card.addView(separator());

        card.addView(actionButton(
                "📚",
                "إدارة المستويات والأفواج",
                blue,
                () -> showLevels(schoolId, name)
        ));

        card.addView(actionButton(
                "💰",
                "الحصيلة المالية للمؤسسة",
                green,
                () -> showSchoolFinancialSummary(schoolId, name)
        ));

        card.addView(actionButton(
                "⚙️",
                "إعدادات المؤسسة",
                navy,
                () -> showSchoolSettings(
                        schoolId,
                        name,
                        address,
                        phone
                )
        ));

        return card;
    }

    // =========================================================
    // إعدادات المؤسسة
    // =========================================================

    private void showSchoolSettings(
            long schoolId,
            String name,
            String address,
            String phone
    ) {
        String[] options = {
                "تعديل بيانات المؤسسة",
                "حذف المؤسسة"
        };

        new AlertDialog.Builder(activity)
                .setTitle("إعدادات المؤسسة")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        verifyIdentity(() ->
                                editSchool(
                                        schoolId,
                                        name,
                                        address,
                                        phone
                                )
                        );
                    } else {
                        verifyIdentity(() ->
                                confirmDelete(schoolId, name)
                        );
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void verifyIdentity(Runnable action) {
        appLock.showBiometricPrompt(action, false);
    }

    // =========================================================
    // الحصيلة المالية للمؤسسة
    // =========================================================

    private void showSchoolFinancialSummary(
            long schoolId,
            String schoolName
    ) {
        LinearLayout content = column();

        content.addView(header("الحصيلة المالية", "💰"));

        content.addView(info("المؤسسة", schoolName));

        try {
            double groupTotal = queryMoney(
                    "SELECT COALESCE(SUM(" +
                    "CAST(gs.present_count AS REAL) * " +
                    "CAST(gs.price_per_student AS REAL)" +
                    "),0) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g ON g.id=gs.group_id " +
                    "WHERE g.school_id=?",
                    schoolId
            );

            double individualTotal = queryMoney(
                    "SELECT COALESCE(SUM(" +
                    "CAST(i.amount AS REAL)" +
                    "),0) " +
                    "FROM individual_sessions i " +
                    "INNER JOIN students s ON s.id=i.student_id " +
                    "WHERE s.school_id=?",
                    schoolId
            );

            int groupsCount = queryCount(
                    "SELECT COUNT(*) FROM groups_table WHERE school_id=?",
                    schoolId
            );

            int studentsCount = queryCount(
                    "SELECT COUNT(*) FROM students WHERE school_id=?",
                    schoolId
            );

            double total = groupTotal + individualTotal;

            content.addView(financialCard(
                    "مداخيل الحصص الجماعية",
                    groupTotal,
                    blue
            ));

            content.addView(financialCard(
                    "مداخيل الحصص الفردية",
                    individualTotal,
                    purple
            ));

            content.addView(financialCard(
                    "إجمالي المداخيل",
                    total,
                    green
            ));

            content.addView(statCard(
                    "عدد الأفواج",
                    String.valueOf(groupsCount)
            ));

            content.addView(statCard(
                    "عدد التلاميذ",
                    String.valueOf(studentsCount)
            ));

        } catch (Exception e) {
            showError("تعذر حساب الحصيلة المالية", e);
        }

        content.addView(backButton(this::showSchools));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(content);
        activity.setContentView(scroll);
    }

    private double queryMoney(String sql, long schoolId) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                sql,
                new String[]{String.valueOf(schoolId)}
        );

        try {
            if (cursor.moveToFirst()) {
                return cursor.getDouble(0);
            }
            return 0;
        } finally {
            cursor.close();
        }
    }

    private int queryCount(String sql, long schoolId) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                sql,
                new String[]{String.valueOf(schoolId)}
        );

        try {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
            return 0;
        } finally {
            cursor.close();
        }
    }

    private LinearLayout financialCard(
            String title,
            double amount,
            int color
    ) {
        LinearLayout card = premiumCard();

        card.setBackground(round(Color.WHITE, color, 15));

        card.addView(label(
                title,
                muted,
                14,
                true
        ));

        card.addView(label(
                String.format(
                        Locale.getDefault(),
                        "%,.2f دج",
                        amount
                ),
                color,
                22,
                true
        ));

        return card;
    }

    private LinearLayout statCard(String title, String value) {
        LinearLayout card = premiumCard();

        card.addView(label(
                title,
                muted,
                13,
                false
        ));

        card.addView(label(
                value,
                navy,
                20,
                true
        ));

        return card;
    }
        // =========================================================
    // إضافة مؤسسة
    // =========================================================

    private void addSchool() {
        EditText nameInput = field("اسم المؤسسة");
        EditText addressInput = field("عنوان المؤسسة");
        EditText phoneInput = field("رقم الهاتف");

        LinearLayout box = formBox();
        box.addView(nameInput);
        box.addView(addressInput);
        box.addView(phoneInput);

        new AlertDialog.Builder(activity)
                .setTitle("إضافة مؤسسة جديدة")
                .setView(box)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    String address = addressInput.getText().toString().trim();
                    String phone = phoneInput.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("يرجى إدخال اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", name);
                    values.put("address", address);
                    values.put("phone", phone);
                    values.put("created_at", currentDateTime());

                    try {
                        helper.getWritableDatabase().insertOrThrow(
                                "schools", null, values
                        );
                        toast("تمت إضافة المؤسسة بنجاح");
                        showSchools();
                    } catch (Exception e) {
                        showError("تعذرت إضافة المؤسسة", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================================
    // تعديل المؤسسة
    // =========================================================

    private void editSchool(
            long schoolId,
            String oldName,
            String oldAddress,
            String oldPhone
    ) {
        EditText nameInput = field("اسم المؤسسة");
        EditText addressInput = field("عنوان المؤسسة");
        EditText phoneInput = field("رقم الهاتف");

        nameInput.setText(oldName);
        addressInput.setText(oldAddress);
        phoneInput.setText(oldPhone);

        LinearLayout box = formBox();
        box.addView(nameInput);
        box.addView(addressInput);
        box.addView(phoneInput);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل بيانات المؤسسة")
                .setView(box)
                .setPositiveButton("حفظ التعديلات", (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    String address = addressInput.getText().toString().trim();
                    String phone = phoneInput.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("اسم المؤسسة مطلوب");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", name);
                    values.put("address", address);
                    values.put("phone", phone);

                    try {
                        int updated = helper.getWritableDatabase().update(
                                "schools",
                                values,
                                "id=?",
                                new String[]{String.valueOf(schoolId)}
                        );

                        toast(updated > 0
                                ? "تم تحديث بيانات المؤسسة"
                                : "لم يتم العثور على المؤسسة");

                        showSchools();
                    } catch (Exception e) {
                        showError("تعذر تعديل المؤسسة", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================================
    // حذف المؤسسة
    // =========================================================

    private void confirmDelete(long schoolId, String schoolName) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف المؤسسة نهائياً")
                .setMessage(
                        "هل أنت متأكد من حذف مؤسسة «" + schoolName + "»؟\n\n" +
                        "سيتم حذف جميع المستويات والأفواج والتلاميذ " +
                        "والحصص والمدفوعات المرتبطة بها.\n\n" +
                        "لا يمكن التراجع عن هذا الإجراء."
                )
                .setPositiveButton("حذف نهائياً", (dialog, which) -> {
                    SQLiteDatabase db = helper.getWritableDatabase();

                    try {
                        db.delete(
                                "schools",
                                "id=?",
                                new String[]{String.valueOf(schoolId)}
                        );

                        toast("تم حذف المؤسسة");
                        showSchools();
                    } catch (Exception e) {
                        showError("تعذر حذف المؤسسة", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================================
    // الملخص المالي للأفواج
    // =========================================================

    public void showGroupSummary(
            long schoolId,
            String schoolName,
            long groupId,
            String groupName
    ) {
        showGroupPeriodSummary(
                schoolId,
                schoolName,
                groupId,
                groupName,
                null,
                null
        );
    }

    private void showGroupPeriodPicker(
            long schoolId,
            String schoolName,
            long groupId,
            String groupName
    ) {
        String[] options = {
                "كل الفترات",
                "اليوم",
                "هذا الأسبوع",
                "هذا الشهر",
                "هذه السنة",
                "فترة مخصصة"
        };

        new AlertDialog.Builder(activity)
                .setTitle("اختيار الفترة المالية")
                .setItems(options, (dialog, which) -> {
                    Calendar from = Calendar.getInstance();
                    Calendar to = Calendar.getInstance();

                    switch (which) {
                        case 0:
                            showGroupPeriodSummary(
                                    schoolId, schoolName,
                                    groupId, groupName, null, null
                            );
                            break;

                        case 1:
                            setStartOfDay(from);
                            setStartOfDay(to);
                            showGroupPeriodSummary(
                                    schoolId, schoolName,
                                    groupId, groupName,
                                    formatDate(from), formatDate(to)
                            );
                            break;

                        case 2:
                            from.set(
                                    Calendar.DAY_OF_WEEK,
                                    from.getFirstDayOfWeek()
                            );
                            setStartOfDay(from);
                            setStartOfDay(to);
                            showGroupPeriodSummary(
                                    schoolId, schoolName,
                                    groupId, groupName,
                                    formatDate(from), formatDate(to)
                            );
                            break;

                        case 3:
                            from.set(Calendar.DAY_OF_MONTH, 1);
                            setStartOfDay(from);
                            setStartOfDay(to);
                            showGroupPeriodSummary(
                                    schoolId, schoolName,
                                    groupId, groupName,
                                    formatDate(from), formatDate(to)
                            );
                            break;

                        case 4:
                            from.set(Calendar.DAY_OF_YEAR, 1);
                            setStartOfDay(from);
                            setStartOfDay(to);
                            showGroupPeriodSummary(
                                    schoolId, schoolName,
                                    groupId, groupName,
                                    formatDate(from), formatDate(to)
                            );
                            break;

                        case 5:
                            chooseDate(
                                    schoolId,
                                    schoolName,
                                    groupId,
                                    groupName
                            );
                            break;
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================================
    // اختيار فترة مخصصة
    // =========================================================

    private void chooseDate(
            long schoolId,
            String schoolName,
            long groupId,
            String groupName
    ) {
        EditText startInput = field("من تاريخ yyyy-MM-dd");
        EditText endInput = field("إلى تاريخ yyyy-MM-dd");

        LinearLayout box = formBox();
        box.addView(startInput);
        box.addView(endInput);

        new AlertDialog.Builder(activity)
                .setTitle("الفترة المخصصة")
                .setView(box)
                .setPositiveButton("عرض", (dialog, which) -> {
                    String start = startInput.getText().toString().trim();
                    String end = endInput.getText().toString().trim();

                    if (!isValidDate(start) || !isValidDate(end)) {
                        toast("صيغة التاريخ غير صحيحة");
                        return;
                    }

                    if (start.compareTo(end) > 0) {
                        toast("تاريخ البداية يجب أن يسبق تاريخ النهاية");
                        return;
                    }

                    showGroupPeriodSummary(
                            schoolId,
                            schoolName,
                            groupId,
                            groupName,
                            start,
                            end
                    );
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private boolean isValidDate(String value) {
        if (value == null ||
                !value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }

        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        );
        format.setLenient(false);

        try {
            Date date = format.parse(value);
            return date != null && format.format(date).equals(value);
        } catch (Exception e) {
            return false;
        }
    }

    private String formatDate(Calendar calendar) {
        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }

    // =========================================================
    // عرض الملخص المالي للفوج
    // =========================================================

    private void showGroupPeriodSummary(
            long schoolId,
            String schoolName,
            long groupId,
            String groupName,
            String from,
            String to
    ) {
        LinearLayout content = column();

        content.addView(header("الملخص المالي للفوج", "💰"));
        content.addView(info("المؤسسة", schoolName));
        content.addView(info("الفوج", groupName));

        if (from != null && to != null) {
            content.addView(info(
                    "الفترة",
                    from + " إلى " + to
            ));
        } else {
            content.addView(info("الفترة", "كل الفترات"));
        }

        try {
            String sql =
                    "SELECT " +
                    "COALESCE(SUM(present_count * price_per_student),0), " +
                    "COALESCE(SUM(present_count),0), " +
                    "COALESCE(SUM(absent_count),0), " +
                    "COUNT(*) " +
                    "FROM group_sessions WHERE group_id=?";

            String[] args;

            if (from != null && to != null) {
                sql += " AND session_date BETWEEN ? AND ?";
                args = new String[]{
                        String.valueOf(groupId),
                        from,
                        to
                };
            } else {
                args = new String[]{
                        String.valueOf(groupId)
                };
            }

            Cursor c = helper.getReadableDatabase().rawQuery(
                    sql,
                    args
            );

            double total = 0;
            int present = 0;
            int absent = 0;
            int sessions = 0;

            try {
                if (c.moveToFirst()) {
                    total = c.getDouble(0);
                    present = c.getInt(1);
                    absent = c.getInt(2);
                    sessions = c.getInt(3);
                }
            } finally {
                c.close();
            }

            content.addView(financialCard(
                    "إجمالي المستحقات",
                    total,
                    green
            ));

            content.addView(statCard(
                    "عدد الحصص",
                    String.valueOf(sessions)
            ));

            content.addView(statCard(
                    "مجموع الحضور",
                    String.valueOf(present)
            ));

            content.addView(statCard(
                    "مجموع الغياب",
                    String.valueOf(absent)
            ));

        } catch (Exception e) {
            showError("تعذر حساب الملخص المالي للفوج", e);
        }

        content.addView(mainButton(
                "📅   تغيير الفترة",
                () -> showGroupPeriodPicker(
                        schoolId,
                        schoolName,
                        groupId,
                        groupName
                )
        ));

        content.addView(backButton(() -> {
            String level = getGroupLevel(groupId);

            new GroupManager(
                    activity,
                    schoolId,
                    schoolName,
                    level
            ).showGroupMenu(groupId, groupName);
        }));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(content);
        activity.setContentView(scroll);
    }

    private String getGroupLevel(long groupId) {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT level FROM groups_table WHERE id=?",
                new String[]{String.valueOf(groupId)}
        );

        try {
            if (c.moveToFirst()) {
                return c.getString(0);
            }
            return "";
        } finally {
            c.close();
        }
    }

    private void setStartOfDay(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }
        // =========================================================
    // عرض مستويات المؤسسة
    // =========================================================

    private void showLevels(long schoolId, String schoolName) {
        LinearLayout content = column();

        content.addView(header("إدارة المستويات", "🏫"));
        content.addView(info("المؤسسة", schoolName));

        content.addView(mainButton(
                "＋   إضافة مستوى جديد",
                () -> addLevel(schoolId, schoolName)
        ));

        try {
            Cursor c = helper.getReadableDatabase().rawQuery(
                    "SELECT id, name FROM school_levels " +
                    "WHERE school_id=? ORDER BY id DESC",
                    new String[]{String.valueOf(schoolId)}
            );

            try {
                if (c.moveToFirst()) {
                    do {
                        long levelId = c.getLong(0);
                        String levelName = c.getString(1);

                        content.addView(levelCard(
                                schoolId,
                                schoolName,
                                levelId,
                                levelName
                        ));
                    } while (c.moveToNext());
                } else {
                    content.addView(info(
                            "ℹ",
                            "لا توجد مستويات. أضف المستوى الأول."
                    ));
                }
            } finally {
                c.close();
            }

        } catch (Exception e) {
            showError("تعذر تحميل المستويات", e);
        }

        content.addView(backButton(this::showSchools));

        activity.setContentView(scroll(content));
    }

    private View levelCard(
            long schoolId,
            String schoolName,
            long levelId,
            String levelName
    ) {
        LinearLayout card = premiumCard();

        TextView title = label(
                "📚   " + levelName,
                dark,
                19,
                true
        );
        card.addView(title);

        card.addView(mainButton(
                "إدارة الأفواج",
                () -> showGroups(
                        schoolId,
                        schoolName,
                        levelName
                )
        ));

        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);

        Button edit = actionButton(
                "تعديل",
                () -> showLevelSettings(
                        schoolId,
                        schoolName,
                        levelId,
                        levelName
                )
        );

        actions.addView(edit);
        card.addView(actions);

        return card;
    }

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
                        verifyIdentity(() -> editLevel(
                                schoolId,
                                schoolName,
                                levelId,
                                levelName
                        ));
                    } else {
                        verifyIdentity(() -> confirmDeleteLevel(
                                schoolId,
                                schoolName,
                                levelId,
                                levelName
                        ));
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================================
    // إضافة مستوى
    // =========================================================

    private void addLevel(long schoolId, String schoolName) {
        EditText nameInput = field("اسم المستوى");

        LinearLayout box = formBox();
        box.addView(nameInput);

        new AlertDialog.Builder(activity)
                .setTitle("إضافة مستوى")
                .setView(box)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = nameInput.getText()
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

                    try {
                        helper.getWritableDatabase().insertOrThrow(
                                "school_levels",
                                null,
                                values
                        );

                        toast("تمت إضافة المستوى");
                        showLevels(schoolId, schoolName);

                    } catch (Exception e) {
                        showError(
                                "تعذرت إضافة المستوى. ربما يوجد مستوى بالاسم نفسه.",
                                e
                        );
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================================
    // تعديل اسم المستوى
    // =========================================================

    private void editLevel(
            long schoolId,
            String schoolName,
            long levelId,
            String oldName
    ) {
        EditText nameInput = field("اسم المستوى");
        nameInput.setText(oldName);

        LinearLayout box = formBox();
        box.addView(nameInput);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل المستوى")
                .setView(box)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String newName = nameInput.getText()
                            .toString()
                            .trim();

                    if (newName.isEmpty()) {
                        toast("اسم المستوى مطلوب");
                        return;
                    }

                    SQLiteDatabase db = helper.getWritableDatabase();

                    try {
                        db.beginTransaction();

                        ContentValues levelValues = new ContentValues();
                        levelValues.put("name", newName);

                        db.update(
                                "school_levels",
                                levelValues,
                                "id=? AND school_id=?",
                                new String[]{
                                        String.valueOf(levelId),
                                        String.valueOf(schoolId)
                                }
                        );

                        ContentValues groupValues = new ContentValues();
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

                        toast("تم تعديل المستوى");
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

    // =========================================================
    // حذف المستوى والأفواج التابعة له
    // =========================================================

    private void confirmDeleteLevel(
            long schoolId,
            String schoolName,
            long levelId,
            String levelName
    ) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف المستوى")
                .setMessage(
                        "هل تريد حذف المستوى «" + levelName + "»؟\n\n" +
                        "سيتم حذف جميع الأفواج التابعة له، " +
                        "وكذلك حصصها ومدفوعاتها.\n\n" +
                        "لا يمكن التراجع عن هذا الإجراء."
                )
                .setPositiveButton("حذف", (dialog, which) -> {
                    SQLiteDatabase db = helper.getWritableDatabase();

                    try {
                        db.beginTransaction();

                        db.delete(
                                "groups_table",
                                "school_id=? AND level=?",
                                new String[]{
                                        String.valueOf(schoolId),
                                        levelName
                                }
                        );

                        db.delete(
                                "school_levels",
                                "id=? AND school_id=?",
                                new String[]{
                                        String.valueOf(levelId),
                                        String.valueOf(schoolId)
                                }
                        );

                        db.setTransactionSuccessful();

                        toast("تم حذف المستوى والأفواج التابعة له");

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

    // =========================================================
    // عرض أفواج المستوى
    // =========================================================

    private void showGroups(
            long schoolId,
            String schoolName,
            String levelName
    ) {
        LinearLayout content = column();

        content.addView(header("إدارة الأفواج", "👥"));
        content.addView(info("المؤسسة", schoolName));
        content.addView(info("المستوى", levelName));

        content.addView(mainButton(
                "＋   إضافة فوج جديد",
                () -> addGroup(
                        schoolId,
                        schoolName,
                        levelName
                )
        ));

        try {
            Cursor c = helper.getReadableDatabase().rawQuery(
                    "SELECT id, group_name FROM groups_table " +
                    "WHERE school_id=? AND level=? ORDER BY id DESC",
                    new String[]{
                            String.valueOf(schoolId),
                            levelName
                    }
            );

            try {
                if (c.moveToFirst()) {
                    do {
                        long groupId = c.getLong(0);
                        String groupName = c.getString(1);

                        content.addView(groupCard(
                                schoolId,
                                schoolName,
                                levelName,
                                groupId,
                                groupName
                        ));

                    } while (c.moveToNext());
                } else {
                    content.addView(info(
                            "ℹ",
                            "لا توجد أفواج في هذا المستوى."
                    ));
                }
            } finally {
                c.close();
            }

        } catch (Exception e) {
            showError("تعذر تحميل الأفواج", e);
        }

        content.addView(backButton(
                () -> showLevels(schoolId, schoolName)
        ));

        activity.setContentView(scroll(content));
    }

    private View groupCard(
            long schoolId,
            String schoolName,
            String levelName,
            long groupId,
            String groupName
    ) {
        LinearLayout card = premiumCard();

        card.addView(label(
                "👥   " + groupName,
                dark,
                19,
                true
        ));

        card.addView(mainButton(
                "فتح إدارة الفوج",
                () -> openGroup(
                        schoolId,
                        schoolName,
                        levelName,
                        groupId,
                        groupName
                )
        ));

        Button settings = actionButton(
                "⚙ إعدادات الفوج",
                () -> showGroupSettings(
                        schoolId,
                        schoolName,
                        levelName,
                        groupId,
                        groupName
                )
        );

        card.addView(settings);

        return card;
    }

    // =========================================================
    // فتح الفوج
    // =========================================================

    private void openGroup(
            long schoolId,
            String schoolName,
            String levelName,
            long groupId,
            String groupName
    ) {
        new GroupManager(
                activity,
                schoolId,
                schoolName,
                levelName
        ).showGroupMenu(groupId, groupName);
    }

    // =========================================================
    // إعدادات الفوج
    // =========================================================

    private void showGroupSettings(
            long schoolId,
            String schoolName,
            String levelName,
            long groupId,
            String groupName
    ) {
        String[] options = {
                "تعديل اسم الفوج",
                "حذف الفوج"
        };

        new AlertDialog.Builder(activity)
                .setTitle(groupName)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        verifyIdentity(() -> editGroup(
                                schoolId,
                                schoolName,
                                levelName,
                                groupId,
                                groupName
                        ));
                    } else {
                        verifyIdentity(() -> confirmDeleteGroup(
                                schoolId,
                                schoolName,
                                levelName,
                                groupId,
                                groupName
                        ));
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================================
    // إضافة فوج
    // =========================================================

    private void addGroup(
            long schoolId,
            String schoolName,
            String levelName
    ) {
        EditText nameInput = field("اسم الفوج");

        LinearLayout box = formBox();
        box.addView(nameInput);

        new AlertDialog.Builder(activity)
                .setTitle("إضافة فوج جديد")
                .setView(box)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = nameInput.getText()
                            .toString()
                            .trim();

                    if (name.isEmpty()) {
                        toast("يرجى إدخال اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", levelName);
                    values.put("group_name", name);
                    values.put("created_at", currentDateTime());

                    try {
                        helper.getWritableDatabase().insertOrThrow(
                                "groups_table",
                                null,
                                values
                        );

                        toast("تمت إضافة الفوج");

                        showGroups(
                                schoolId,
                                schoolName,
                                levelName
                        );

                    } catch (Exception e) {
                        showError("تعذرت إضافة الفوج", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================================
    // تعديل اسم الفوج
    // =========================================================

    private void editGroup(
            long schoolId,
            String schoolName,
            String levelName,
            long groupId,
            String oldName
    ) {
        EditText nameInput = field("اسم الفوج");
        nameInput.setText(oldName);

        LinearLayout box = formBox();
        box.addView(nameInput);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل اسم الفوج")
                .setView(box)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String newName = nameInput.getText()
                            .toString()
                            .trim();

                    if (newName.isEmpty()) {
                        toast("اسم الفوج مطلوب");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("group_name", newName);

                    try {
                        int updated = helper.getWritableDatabase().update(
                                "groups_table",
                                values,
                                "id=? AND school_id=?",
                                new String[]{
                                        String.valueOf(groupId),
                                        String.valueOf(schoolId)
                                }
                        );

                        toast(updated > 0
                                ? "تم تعديل اسم الفوج"
                                : "لم يتم العثور على الفوج");

                        showGroups(
                                schoolId,
                                schoolName,
                                levelName
                        );

                    } catch (Exception e) {
                        showError("تعذر تعديل الفوج", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================================
    // حذف الفوج
    // =========================================================
    private void confirmDeleteGroup(
            long schoolId,
            String schoolName,
            String levelName,
            long groupId,
            String groupName
    ) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف الفوج")
                .setMessage(
                        "هل تريد حذف الفوج «" + groupName + "»؟\n\n" +
                        "سيتم حذف حصص الفوج ومدفوعاته والتلاميذ " +
                        "المرتبطين به من جدول الربط.\n\n" +
                        "لا يمكن التراجع عن هذا الإجراء."
                )
                .setPositiveButton("حذف نهائياً", (dialog, which) -> {
                    try {
                        helper.getWritableDatabase().delete(
                                "groups_table",
                                "id=? AND school_id=?",
                                new String[]{
                                        String.valueOf(groupId),
                                        String.valueOf(schoolId)
                                }
                        );

                        toast("تم حذف الفوج");

                        showGroups(
                                schoolId,
                                schoolName,
                                levelName
                        );

                    } catch (Exception e) {
                        showError("تعذر حذف الفوج", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
    
        // =========================================================
    // واجهات البحث داخل المؤسسة
    // =========================================================

    public void openSearchSchool(long schoolId) {
        showLevels(schoolId, getSchoolName(schoolId));
    }

    public void openSearchLevel(long schoolId, String levelName) {
        showGroups(
                schoolId,
                getSchoolName(schoolId),
                levelName
        );
    }

    public void openSearchGroup(
            long schoolId,
            long groupId
    ) {
        String schoolName = getSchoolName(schoolId);
        String groupName = "";
        String levelName = "";

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT group_name, level FROM groups_table " +
                "WHERE id=? AND school_id=?",
                new String[]{
                        String.valueOf(groupId),
                        String.valueOf(schoolId)
                }
        );

        try {
            if (c.moveToFirst()) {
                groupName = c.getString(0);
                levelName = c.getString(1);
            }
        } finally {
            c.close();
        }

        if (!groupName.isEmpty()) {
            new GroupManager(
                    activity,
                    schoolId,
                    schoolName,
                    levelName
            ).openSearchGroup(groupId, groupName);
        }
    }

    public void openSearchStudent(
            long schoolId,
            long studentId
    ) {
        String schoolName = getSchoolName(schoolId);
        String studentName = "";

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT name FROM students WHERE id=? AND school_id=?",
                new String[]{
                        String.valueOf(studentId),
                        String.valueOf(schoolId)
                }
        );

        try {
            if (c.moveToFirst()) {
                studentName = c.getString(0);
            }
        } finally {
            c.close();
        }

        if (!studentName.isEmpty()) {
            new IndividualManager(
                    activity,
                    schoolId,
                    schoolName
            ).openSearchStudent(studentId, studentName);
        }
    }

    public void openSearchGroupSession(
            long schoolId,
            long groupId,
            long sessionId
    ) {
        String schoolName = getSchoolName(schoolId);
        String groupName = "";
        String levelName = "";

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT group_name, level FROM groups_table " +
                "WHERE id=? AND school_id=?",
                new String[]{
                        String.valueOf(groupId),
                        String.valueOf(schoolId)
                }
        );

        try {
            if (c.moveToFirst()) {
                groupName = c.getString(0);
                levelName = c.getString(1);
            }
        } finally {
            c.close();
        }

        if (!groupName.isEmpty()) {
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
        }
    }

    public void openSearchIndividualSession(
            long schoolId,
            long studentId,
            String studentName,
            long sessionId
    ) {
        new IndividualManager(
                activity,
                schoolId,
                getSchoolName(schoolId)
        ).openSearchSession(
                studentId,
                studentName,
                sessionId
        );
    }

    private String getSchoolName(long schoolId) {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT name FROM schools WHERE id=?",
                new String[]{String.valueOf(schoolId)}
        );

        try {
            if (c.moveToFirst()) {
                return c.getString(0);
            }
            return "";
        } finally {
            c.close();
        }
    }

    // =========================================================
    // إنشاء الواجهات الأساسية
    // =========================================================

    private LinearLayout screen() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(background);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        return layout;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        layout.setBackgroundColor(background);
        return layout;
    }

    private LinearLayout formBox() {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(12), dp(18), dp(8));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return box;
    }

    private LinearLayout formBox(View child) {
        LinearLayout box = formBox();
        box.addView(child);
        return box;
    }

    private LinearLayout premiumCard() {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(round(Color.WHITE, border, 18));
        card.setElevation(dp(3));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(params);

        return card;
    }

    // =========================================================
    // العناوين
    // =========================================================

    private View header(String title) {
        return header(title, "");
    }

    private View header(String title, String symbol) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(18), dp(22), dp(18), dp(22));
        box.setBackground(round(navy, navy, 20));

        TextView text = label(
                (symbol == null || symbol.isEmpty()
                        ? ""
                        : symbol + "   ") + title,
                Color.WHITE,
                21,
                true
        );

        text.setGravity(Gravity.CENTER);
        box.addView(text);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, dp(16));
        box.setLayoutParams(params);

        return box;
    }

    private TextView label(String value) {
        return label(value, dark, 16, false);
    }

    private TextView label(
            String value,
            int color,
            int size,
            boolean bold
    ) {
        TextView text = new TextView(activity);
        text.setText(value);
        text.setTextColor(color);
        text.setTextSize(size);
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setTypeface(
                Typeface.DEFAULT,
                bold ? Typeface.BOLD : Typeface.NORMAL
        );
        text.setPadding(dp(4), dp(7), dp(4), dp(7));
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        return text;
    }

    // =========================================================
    // أزرار الواجهة
    // =========================================================

    private Button mainButton(String title) {
        return mainButton(title, null);
    }

    private Button mainButton(
            String title,
            Runnable action
    ) {
        Button button = new Button(activity);
        button.setText(title);
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(round(blue, blue, 14));
        button.setPadding(dp(10), dp(8), dp(10), dp(8));

        if (action != null) {
            button.setOnClickListener(v -> action.run());
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(7), 0, dp(7));
        button.setLayoutParams(params);

        return button;
    }

    private Button actionButton(
            String title,
            Runnable action
    ) {
        return actionButton(title, "blue", blue, action);
    }

    private Button actionButton(
            String title,
            String style,
            int color,
            Runnable action
    ) {
        Button button = new Button(activity);
        button.setText(title);
        button.setTextColor(Color.WHITE);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setBackground(round(color, color, 12));
        button.setOnClickListener(v -> {
            if (action != null) {
                action.run();
            }
        });

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        params.setMargins(dp(4), dp(6), dp(4), dp(6));
        button.setLayoutParams(params);

        return button;
    }

    private Button backButton(Runnable action) {
        Button button = new Button(activity);
        button.setText("رجوع");
        button.setTextColor(navy);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setBackground(round(Color.WHITE, border, 12));
        button.setOnClickListener(v -> {
            if (action != null) {
                action.run();
            }
        });

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(16), 0, dp(8));
        button.setLayoutParams(params);

        return button;
    }

    // =========================================================
    // حقول الإدخال
    // =========================================================

    private EditText field(String hint) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setTextSize(15);
        input.setTextColor(dark);
        input.setHintTextColor(muted);
        input.setSingleLine(true);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        input.setBackground(round(Color.WHITE, border, 12));
        input.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        input.setTextDirection(View.TEXT_DIRECTION_RTL);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, dp(7), 0, dp(7));
        input.setLayoutParams(params);

        return input;
    }

    // =========================================================
    // معلومات المؤسسة
    // =========================================================

    private LinearLayout info(String value) {
        return info("", value);
    }

    private LinearLayout info(
            String title,
            String value
    ) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(dp(10), dp(8), dp(10), dp(8));

        TextView text = label(
                (title == null || title.isEmpty()
                        ? ""
                        : title + " : ") +
                        (value == null ? "" : value),
                muted,
                14,
                false
        );

        row.addView(
                text,
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        return row;
    }

    private View separator() {
        View line = new View(activity);
        line.setBackgroundColor(border);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(1)
                );

        params.setMargins(0, dp(8), 0, dp(8));
        line.setLayoutParams(params);

        return line;
    }

    // =========================================================
    // بطاقات الإحصائيات والمالية
    // =========================================================

    private View financialCard(
            String title,
            double amount,
            int color
    ) {
        LinearLayout card = premiumCard();
        card.setBackground(round(navy, navy, 18));

        TextView heading = label(
                title,
                Color.WHITE,
                15,
                false
        );

        TextView value = label(
                String.format(Locale.US, "%.2f دج", amount),
                gold,
                25,
                true
        );

        value.setGravity(Gravity.CENTER);

        card.addView(heading);
        card.addView(value);

        return card;
    }

    private View statCard(
            String title,
            String value
    ) {
        LinearLayout card = premiumCard();

        card.setBackground(round(Color.WHITE, border, 14));

        card.addView(label(
                title,
                muted,
                14,
                false
        ));

        TextView number = label(
                value,
                blue,
                23,
                true
        );

        number.setGravity(Gravity.CENTER);
        card.addView(number);

        return card;
    }

    // =========================================================
    // أدوات العرض والتنسيق
    // =========================================================

    private ScrollView scroll(View content) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);
        scroll.addView(content);
        return scroll;
    }

    private GradientDrawable round(
            int color,
            int strokeColor,
            int radius
    ) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private int dp(float value) {
        return (int) (
                value * activity.getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    // =========================================================
    // الحماية بالبصمة أو كلمة المرور
    // =========================================================

    private void verifyIdentity(Runnable action) {
        appLock.showBiometricPrompt(action, false);
    }

    // =========================================================
    // التاريخ والوقت
    // =========================================================

    private String currentDateTime() {
        return new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.US
        ).format(new Date());
    }

    // =========================================================
    // الرسائل والأخطاء
    // =========================================================

    private void toast(String message) {
        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    private void showError(String message) {
        new AlertDialog.Builder(activity)
                .setTitle("تنبيه")
                .setMessage(message)
                .setPositiveButton("حسناً", null)
                .show();
    }

    private void showError(
            String message,
            Exception error
    ) {
        String details = error == null
                ? ""
                : error.getMessage();

        new AlertDialog.Builder(activity)
                .setTitle("حدث خطأ")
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
