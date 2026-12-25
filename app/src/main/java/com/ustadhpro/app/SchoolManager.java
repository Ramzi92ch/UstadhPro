package com.ustadhpro.app;

import android.app.*;
import android.content.*;
import android.content.ContentValues;
import android.database.*;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

import java.util.Locale;
import java.text.SimpleDateFormat;
import java.util.Calendar;

public class SchoolManager {

    private final Activity activity;
    private final DatabaseHelper helper;
    private final AppLockManager appLock;

    private final int navy = Color.rgb(12,43,88);
    private final int blue = Color.rgb(25,91,170);
    private final int gold = Color.rgb(218,181,65);
    private final int bg = Color.rgb(241,245,255);
    private final int dark = Color.rgb(25,48,82);
    private final int green = Color.rgb(35,135,100);
    private final int red = Color.rgb(175,48,48);

    public SchoolManager(Context context) {
        activity = (Activity) context;
        helper = new DatabaseHelper(context);
        appLock = new AppLockManager(activity);
    }

    public void showMenu() {
        showSchools();
    }

    // =====================================
    // إدارة المؤسسات
    // =====================================

    public void showSchools() {
        LinearLayout root = screen();
        root.addView(header("إدارة المؤسسات", "🏫"));

        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(25));

        content.addView(mainButton(
                "＋   إضافة مؤسسة",
                this::addSchool
        ));

        Cursor cursor = null;

        try {
            cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT id,name,address,phone " +
                    "FROM schools ORDER BY name",
                    null
            );

            while (cursor.moveToNext()) {
                content.addView(schoolCard(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3)
                ));
            }

        } catch (Exception e) {
            showError("تعذر تحميل المؤسسات", e);
        } finally {
            if (cursor != null) cursor.close();
        }

        if (content.getChildCount() == 1) {
            TextView empty = label(
                    "لا توجد مؤسسات مسجلة حالياً",
                    16, dark, false
            );
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(35), 0, dp(35));
            content.addView(empty);
        }

        root.addView(
                scroll(content),
                new LinearLayout.LayoutParams(-1, 0, 1)
        );

        activity.setContentView(root);
    }

    private View schoolCard(
            long id,
            String name,
            String address,
            String phone
    ) {
        LinearLayout card = premiumCard();

        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = label(
                "🏫   " + name, 20, navy, true
        );
        title.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);

        row.addView(
                title,
                new LinearLayout.LayoutParams(0, dp(55), 1)
        );

        Button settings = settingsButton();

        row.addView(
                settings,
                new LinearLayout.LayoutParams(dp(52), dp(48))
        );

        settings.setOnClickListener(v ->
                showSchoolSettings(id, name, address, phone)
        );

        card.addView(row);

        if (address != null && !address.trim().isEmpty()) {
            card.addView(info("📍", address));
        }

        if (phone != null && !phone.trim().isEmpty()) {
            card.addView(info("☎", phone));
        }

        card.addView(separator());

        card.addView(actionButton(
                "📚", "الحصص الجماعية", blue,
                () -> showLevels(id, name)
        ));

        card.addView(actionButton(
                "👤", "الحصص الفردية", blue,
                () -> new IndividualManager(
                        activity, id, name
                ).showMenu()
        ));

        card.addView(actionButton(
                "💰", "الحصيلة المالية للمؤسسة", green,
                () -> showSchoolFinancialSummary(id, name)
        ));

        return card;
    }

    private void showSchoolSettings(
            long id,
            String name,
            String address,
            String phone
    ) {
        String[] options = {
                "✎   تعديل بيانات المؤسسة",
                "⌫   حذف المؤسسة"
        };

        new AlertDialog.Builder(activity)
                .setTitle("إعدادات المؤسسة")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        verifyIdentity(() ->
                                editSchool(id, name, address, phone)
                        );
                    } else {
                        verifyIdentity(() ->
                                confirmDelete(id, name)
                        );
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    // =====================================
    // التحقق بالبصمة وكلمة المرور
    // =====================================

    private void verifyIdentity(Runnable action) {
        if (!appLock.hasPassword()) {
            toast(
                    "يجب إنشاء كلمة المرور السرية من إعدادات الحماية أولاً"
            );
            return;
        }

        appLock.showBiometricPrompt(action, false);
    }

    // =====================================
    // الحصيلة المالية للمؤسسة
    // =====================================

    private void showSchoolFinancialSummary(
            long schoolId,
            String schoolName
    ) {
        String[] options = {
                "كل الأوقات",
                "اختيار فترة محددة"
        };

        new AlertDialog.Builder(activity)
                .setTitle("اختيار فترة الحصيلة")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        displaySchoolFinancialSummary(
                                schoolId, schoolName, null, null
                        );
                    } else {
                        showSchoolFinancialPeriodPicker(
                                schoolId, schoolName
                        );
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSchoolFinancialPeriodPicker(
            long schoolId,
            String schoolName
    ) {
        final Calendar from = Calendar.getInstance();
        final Calendar to = Calendar.getInstance();

        setStartOfDay(from);
        setStartOfDay(to);

        LinearLayout box = column();
        box.setPadding(dp(18), dp(12), dp(18), dp(12));

        TextView fromText = label(
                "من تاريخ: " + formatDate(from),
                16, navy, true
        );

        TextView toText = label(
                "إلى تاريخ: " + formatDate(to),
                16, navy, true
        );

        fromText.setPadding(0, dp(12), 0, dp(12));
        toText.setPadding(0, dp(12), 0, dp(12));

        box.addView(actionButton(
                "📅", "اختيار تاريخ البداية", blue,
                () -> chooseDate(from, fromText, "من تاريخ: ")
        ));

        box.addView(fromText);

        box.addView(actionButton(
                "📅", "اختيار تاريخ النهاية", blue,
                () -> chooseDate(to, toText, "إلى تاريخ: ")
        ));

        box.addView(toText);

        new AlertDialog.Builder(activity)
                .setTitle("تحديد فترة الحصيلة")
                .setView(box)
                .setPositiveButton("عرض الحصيلة", (dialog, which) -> {
                    if (from.after(to)) {
                        toast(
                                "تاريخ البداية يجب أن يسبق تاريخ النهاية"
                        );
                        return;
                    }

                    displaySchoolFinancialSummary(
                            schoolId,
                            schoolName,
                            formatDate(from),
                            formatDate(to)
                    );
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void displaySchoolFinancialSummary(
            long schoolId,
            String schoolName,
            String from,
            String to
    ) {
        try {
            SQLiteDatabase db = helper.getReadableDatabase();

            String sid = String.valueOf(schoolId);
            boolean period = from != null && to != null;

            String groupCondition = period
                    ? " AND gs.session_date>=? AND gs.session_date<=? "
                    : "";

            String[] groupArgs = period
                    ? new String[]{sid, from, to}
                    : new String[]{sid};

            String groupSql =
                    "SELECT COALESCE(SUM(" +
                    "gs.present_count * gs.price_per_student),0) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g ON g.id=gs.group_id " +
                    "WHERE g.school_id=? " + groupCondition;

            double groupDue = queryMoney(
                    db, groupSql, groupArgs
            );

            String individualCondition = period
                    ? " AND ins.session_date>=? AND ins.session_date<=? "
                    : "";

            String individualSql =
                    "SELECT COALESCE(SUM(ins.amount),0) " +
                    "FROM individual_sessions ins " +
                    "INNER JOIN students st ON st.id=ins.student_id " +
                    "WHERE st.school_id=? " + individualCondition;

            String[] individualArgs = period
                    ? new String[]{sid, from, to}
                    : new String[]{sid};

            double individualDue = queryMoney(
                    db, individualSql, individualArgs
            );

            double totalDue = groupDue + individualDue;

            String sessionsSql =
                    "SELECT COUNT(*) FROM group_sessions gs " +
                    "INNER JOIN groups_table g ON g.id=gs.group_id " +
                    "WHERE g.school_id=? " + groupCondition;

            int groupSessions = queryCount(
                    db, sessionsSql, groupArgs
            );

            String attendanceSql =
                    "SELECT COALESCE(SUM(gs.present_count),0) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g ON g.id=gs.group_id " +
                    "WHERE g.school_id=? " + groupCondition;

            int totalAttendance = queryCount(
                    db, attendanceSql, groupArgs
            );

            LinearLayout box = column();
            box.setPadding(dp(16), dp(12), dp(16), dp(16));
            box.setBackgroundColor(bg);

            TextView school = label(
                    "🏫  " + schoolName, 19, navy, true
            );
            school.setPadding(0, dp(8), 0, dp(10));
            box.addView(school);

            TextView periodText = label(
                    period
                            ? "📅 من " + from + " إلى " + to
                            : "📅 الحصيلة الإجمالية منذ بداية التسجيل",
                    14, dark, true
            );
            periodText.setPadding(0, 0, 0, dp(12));
            box.addView(periodText);

            box.addView(separator());

            addFinancialItem(
                    box, "إجمالي المستحقات",
                    money(totalDue), blue
            );

            addFinancialItem(
                    box, "مستحقات الحصص الجماعية",
                    money(groupDue), blue
            );

            addFinancialItem(
                    box, "مستحقات الحصص الفردية",
                    money(individualDue), blue
            );

            box.addView(separator());

            addFinancialItem(
                    box, "عدد الحصص الجماعية",
                    String.valueOf(groupSessions), navy
            );

            addFinancialItem(
                    box, "إجمالي عدد الحضور",
                    String.valueOf(totalAttendance), green
            );

            box.addView(separator());

            TextView groupsTitle = label(
                    "👥 تفاصيل الحضور ومداخيل كل فوج",
                    18, navy, true
            );
            groupsTitle.setGravity(Gravity.RIGHT);
            groupsTitle.setPadding(0, dp(10), 0, dp(10));
            box.addView(groupsTitle);

            String groupDetailsSql =
                    "SELECT g.id,g.group_name," +
                    "COALESCE(SUM(gs.present_count),0)," +
                    "COALESCE(SUM(" +
                    "gs.present_count * gs.price_per_student),0) " +
                    "FROM groups_table g " +
                    "LEFT JOIN group_sessions gs ON gs.group_id=g.id " +
                    (period
                            ? "AND gs.session_date>=? AND gs.session_date<=? "
                            : "") +
                    "WHERE g.school_id=? " +
                    "GROUP BY g.id,g.group_name " +
                    "ORDER BY g.level,g.group_name";

            String[] detailsArgs = period
                    ? new String[]{from, to, sid}
                    : new String[]{sid};

            Cursor cursor = db.rawQuery(
                    groupDetailsSql, detailsArgs
            );

            try {
                if (cursor.getCount() == 0) {
                    TextView empty = label(
                            "لا توجد أفواج مسجلة في هذه المؤسسة",
                            15, dark, false
                    );
                    empty.setPadding(0, dp(15), 0, dp(15));
                    box.addView(empty);
                }

                while (cursor.moveToNext()) {
                    String groupName = cursor.getString(1);
                    int attendance = cursor.getInt(2);
                    double income = cursor.getDouble(3);

                    LinearLayout groupCard = column();
                    groupCard.setPadding(
                            dp(13), dp(12), dp(13), dp(12)
                    );

                    GradientDrawable shape = new GradientDrawable();
                    shape.setColor(Color.WHITE);
                    shape.setCornerRadius(dp(17));
                    shape.setStroke(dp(1), gold);

                    groupCard.setBackground(shape);
                    groupCard.setElevation(dp(2));

                    TextView name = label(
                            "👥  " + groupName, 17, navy, true
                    );
                    name.setGravity(Gravity.RIGHT);
                    groupCard.addView(name);

                    addFinancialItem(
                            groupCard,
                            "مجموع الحضور في جميع حصص الفوج",
                            String.valueOf(attendance), green
                    );

                    addFinancialItem(
                            groupCard,
                            "مداخيل الفوج خلال الفترة",
                            money(income), blue
                    );

                    LinearLayout.LayoutParams params =
                            new LinearLayout.LayoutParams(-1, -2);
                    params.setMargins(0, dp(6), 0, dp(6));
                    box.addView(groupCard, params);
                }

            } finally {
                cursor.close();
            }

            new AlertDialog.Builder(activity)
                    .setTitle("الحصيلة المالية للمؤسسة")
                    .setView(scroll(box))
                    .setPositiveButton("إغلاق", null)
                    .setNeutralButton("تغيير الفترة", (dialog, which) ->
                            showSchoolFinancialSummary(
                                    schoolId, schoolName
                            )
                    )
                    .show();

        } catch (Exception e) {
            showError("تعذر عرض الحصيلة", e);
        }
    }

    private double queryMoney(
            SQLiteDatabase db,
            String sql,
            String[] args
    ) {
        Cursor cursor = db.rawQuery(sql, args);
        try {
            return cursor.moveToFirst()
                    ? cursor.getDouble(0)
                    : 0;
        } finally {
            cursor.close();
        }
    }

    private int queryCount(
            SQLiteDatabase db,
            String sql,
            String[] args
    ) {
        Cursor cursor = db.rawQuery(sql, args);
        try {
            return cursor.moveToFirst()
                    ? cursor.getInt(0)
                    : 0;
        } finally {
            cursor.close();
        }
    }

    private String money(double value) {
        return String.format(
                Locale.US, "%,.2f دج", value
        );
    }

    private void addFinancialItem(
            LinearLayout box,
            String title,
            String value,
            int color
    ) {
        LinearLayout item = column();
        item.setPadding(dp(13), dp(10), dp(13), dp(10));

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.WHITE);
        shape.setCornerRadius(dp(15));
        shape.setStroke(dp(1), Color.rgb(225,230,240));

        item.setBackground(shape);
        item.setElevation(dp(2));

        TextView titleView = label(title, 14, dark, false);
        titleView.setGravity(Gravity.RIGHT);
        item.addView(titleView);

        TextView valueView = label(value, 19, color, true);
        valueView.setGravity(Gravity.RIGHT);
        item.addView(valueView);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(5), 0, dp(5));
        box.addView(item, params);
    }
        // =====================================
    // إضافة وتعديل وحذف المؤسسات
    // =====================================

    private void addSchool() {
        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        LinearLayout box = formBox();
        box.addView(label("اسم المؤسسة"));
        box.addView(name);
        box.addView(label("العنوان"));
        box.addView(address);
        box.addView(label("رقم الهاتف"));
        box.addView(phone);

        new AlertDialog.Builder(activity)
                .setTitle("إضافة مؤسسة")
                .setView(box)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String schoolName =
                            name.getText().toString().trim();

                    if (schoolName.isEmpty()) {
                        toast("يرجى إدخال اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", schoolName);
                    values.put(
                            "address",
                            address.getText().toString().trim()
                    );
                    values.put(
                            "phone",
                            phone.getText().toString().trim()
                    );
                    values.put(
                            "created_at",
                            currentDateTime()
                    );

                    long result = helper.getWritableDatabase().insert(
                            "schools", null, values
                    );

                    if (result != -1) {
                        toast("تمت إضافة المؤسسة بنجاح");
                        showSchools();
                    } else {
                        showError("تعذر إضافة المؤسسة");
                    }
                })
                .show();
    }

    private void editSchool(
            long schoolId,
            String oldName,
            String oldAddress,
            String oldPhone
    ) {
        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        name.setText(oldName);
        address.setText(oldAddress);
        phone.setText(oldPhone);

        LinearLayout box = formBox();
        box.addView(label("اسم المؤسسة"));
        box.addView(name);
        box.addView(label("العنوان"));
        box.addView(address);
        box.addView(label("رقم الهاتف"));
        box.addView(phone);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل المؤسسة")
                .setView(box)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) ->
                        verifyIdentity(() -> {
                            String newName =
                                    name.getText().toString().trim();

                            if (newName.isEmpty()) {
                                toast("يرجى إدخال اسم المؤسسة");
                                return;
                            }

                            ContentValues values = new ContentValues();
                            values.put("name", newName);
                            values.put(
                                    "address",
                                    address.getText().toString().trim()
                            );
                            values.put(
                                    "phone",
                                    phone.getText().toString().trim()
                            );

                            int changed =
                                    helper.getWritableDatabase().update(
                                            "schools",
                                            values,
                                            "id=?",
                                            new String[]{
                                                    String.valueOf(schoolId)
                                            }
                                    );

                            if (changed > 0) {
                                toast("تم تعديل المؤسسة");
                                showSchools();
                            } else {
                                showError("لم يتم العثور على المؤسسة");
                            }
                        }))
                .show();
    }

    private void confirmDelete(
            long schoolId,
            String schoolName
    ) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف المؤسسة")
                .setMessage(
                        "هل تريد حذف مؤسسة \"" + schoolName +
                        "\" نهائياً؟\n\n" +
                        "سيؤدي ذلك إلى حذف المستويات والأفواج والتلاميذ " +
                        "والحصص والسجلات المالية المرتبطة بها."
                )
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (dialog, which) ->
                        verifyIdentity(() -> {
                            int deleted =
                                    helper.getWritableDatabase().delete(
                                            "schools",
                                            "id=?",
                                            new String[]{
                                                    String.valueOf(schoolId)
                                            }
                                    );

                            if (deleted > 0) {
                                toast("تم حذف المؤسسة");
                                showSchools();
                            } else {
                                showError("تعذر حذف المؤسسة");
                            }
                        }))
                .show();
    }

    // =====================================
    // الحصيلة الجماعية
    // =====================================

    private void showGroupSummary(
            long schoolId,
            String schoolName
    ) {
        String[] options = {
                "الحصيلة منذ بداية الاستخدام",
                "حصيلة فترة محددة"
        };

        new AlertDialog.Builder(activity)
                .setTitle("الحصيلة الجماعية - " + schoolName)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showGroupPeriodSummary(
                                schoolId, schoolName, null, null
                        );
                    } else {
                        showGroupPeriodPicker(
                                schoolId, schoolName
                        );
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showGroupPeriodPicker(
            long schoolId,
            String schoolName
    ) {
        Calendar start = Calendar.getInstance();
        start.set(Calendar.DAY_OF_MONTH, 1);
        setStartOfDay(start);

        Calendar end = Calendar.getInstance();
        setStartOfDay(end);

        TextView startValue = label(
                formatDate(start), 15, navy, true
        );

        TextView endValue = label(
                formatDate(end), 15, navy, true
        );

        LinearLayout box = formBox();

        box.addView(label("من تاريخ"));
        box.addView(startValue);

        box.addView(actionButton(
                "📅", "اختيار تاريخ البداية", blue,
                () -> chooseDate(
                        start, startValue, "تاريخ البداية"
                )
        ));

        box.addView(label("إلى تاريخ"));
        box.addView(endValue);

        box.addView(actionButton(
                "📅", "اختيار تاريخ النهاية", blue,
                () -> chooseDate(
                        end, endValue, "تاريخ النهاية"
                )
        ));

        new AlertDialog.Builder(activity)
                .setTitle("تحديد فترة الحصيلة")
                .setView(box)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("عرض الحصيلة", (dialog, which) -> {
                    if (start.after(end)) {
                        toast(
                                "تاريخ البداية يجب أن يسبق تاريخ النهاية"
                        );
                        return;
                    }

                    showGroupPeriodSummary(
                            schoolId,
                            schoolName,
                            formatDate(start),
                            formatDate(end)
                    );
                })
                .show();
    }

    private void chooseDate(
            Calendar calendar,
            TextView target,
            String title
    ) {
        DatePickerDialog picker = new DatePickerDialog(
                activity,
                (view, year, month, day) -> {
                    calendar.set(
                            year, month, day,
                            0, 0, 0
                    );
                    calendar.set(Calendar.MILLISECOND, 0);
                    target.setText(formatDate(calendar));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.setTitle(title);
        picker.show();
    }

    private String formatDate(Calendar calendar) {
        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }

    private void showGroupPeriodSummary(
            long schoolId,
            String schoolName,
            String from,
            String to
    ) {
        Cursor cursor = null;

        try {
            String sql =
                    "SELECT COUNT(*), " +
                    "COALESCE(SUM(gs.present_count),0), " +
                    "COALESCE(SUM(gs.absent_count),0), " +
                    "COALESCE(SUM(" +
                    "gs.present_count * gs.price_per_student),0) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g ON g.id=gs.group_id " +
                    "WHERE g.school_id=?";

            String[] args;

            if (from != null && to != null) {
                sql +=
                        " AND gs.session_date>=? " +
                        "AND gs.session_date<=?";

                args = new String[]{
                        String.valueOf(schoolId),
                        from,
                        to
                };
            } else {
                args = new String[]{
                        String.valueOf(schoolId)
                };
            }

            cursor = helper.getReadableDatabase().rawQuery(
                    sql, args
            );

            int sessions = 0;
            int present = 0;
            int absent = 0;
            double total = 0;

            if (cursor.moveToFirst()) {
                sessions = cursor.getInt(0);
                present = cursor.getInt(1);
                absent = cursor.getInt(2);
                total = cursor.getDouble(3);
            }

            LinearLayout content = column();
            content.setPadding(
                    dp(18), dp(16), dp(18), dp(16)
            );

            content.addView(header("الحصيلة الجماعية"));

            content.addView(info("المؤسسة", schoolName));

            content.addView(info(
                    "الفترة",
                    from == null
                            ? "منذ بداية الاستخدام"
                            : from + "  إلى  " + to
            ));

            content.addView(separator());

            addFinancialItem(
                    content,
                    "عدد الحصص",
                    String.valueOf(sessions),
                    navy
            );

            addFinancialItem(
                    content,
                    "مجموع الحضور",
                    String.valueOf(present),
                    green
            );

            addFinancialItem(
                    content,
                    "مجموع الغياب",
                    String.valueOf(absent),
                    red
            );

            content.addView(separator());

            TextView totalTitle = label(
                    "إجمالي المستحقات",
                    17, navy, true
            );
            totalTitle.setGravity(Gravity.CENTER);

            TextView totalValue = label(
                    money(total),
                    25, green, true
            );
            totalValue.setGravity(Gravity.CENTER);

            content.addView(totalTitle);
            content.addView(totalValue);

            new AlertDialog.Builder(activity)
                    .setTitle("الحصيلة المالية والجماعية")
                    .setView(scroll(content))
                    .setPositiveButton("إغلاق", null)
                    .show();

        } catch (Exception e) {
            showError("تعذر حساب الحصيلة الجماعية", e);
        } finally {
            if (cursor != null) cursor.close();
        }
    }
        // =========================================================
    // إدارة المستويات
    // =========================================================

    public void showLevels(long schoolId, String schoolName) {
        LinearLayout root = screen();
        root.addView(header("المستويات الدراسية", "📚"));

        TextView schoolInfo = label(
                schoolName,
                dark,
                15,
                true
        );
        root.addView(schoolInfo);

        root.addView(mainButton(
                "＋   إضافة مستوى جديد",
                () -> addLevel(schoolId, schoolName)
        ));

        LinearLayout list = column();
        root.addView(list);

        try {
            SQLiteDatabase db = helper.getReadableDatabase();

            Cursor c = db.rawQuery(
                    "SELECT id, name FROM school_levels " +
                    "WHERE school_id=? ORDER BY id DESC",
                    new String[]{String.valueOf(schoolId)}
            );

            if (c.moveToFirst()) {
                do {
                    long levelId = c.getLong(0);
                    String levelName = c.getString(1);

                    list.addView(levelCard(
                            schoolId,
                            schoolName,
                            levelId,
                            levelName
                    ));

                } while (c.moveToNext());
            } else {
                list.addView(info("لا توجد مستويات مضافة حالياً"));
            }

            c.close();

        } catch (Exception e) {
            showError("تعذر تحميل المستويات", e);
        }

        root.addView(backButton(() -> showSchools()));
        setContentView(root);
    }

    private LinearLayout levelCard(
            long schoolId,
            String schoolName,
            long levelId,
            String levelName
    ) {
        LinearLayout card = premiumCard();

        TextView title = label(
                "📘   " + levelName,
                dark,
                17,
                true
        );
        card.addView(title);

        card.addView(actionButton(
                "📂",
                "عرض الأفواج",
                blue,
                () -> showGroups(schoolId, schoolName, levelName)
        ));

        card.addView(actionButton(
                "⚙️",
                "إعدادات المستوى",
                navy,
                () -> showLevelSettings(
                        schoolId,
                        schoolName,
                        levelId,
                        levelName
                )
        ));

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
                .setTitle("إعدادات " + levelName)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        editLevel(
                                schoolId,
                                schoolName,
                                levelId,
                                levelName
                        );
                    } else {
                        confirmDeleteLevel(
                                schoolId,
                                schoolName,
                                levelId,
                                levelName
                        );
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void addLevel(long schoolId, String schoolName) {
        EditText input = field("اسم المستوى");

        new AlertDialog.Builder(activity)
                .setTitle("إضافة مستوى")
                .setView(formBox(input))
                .setPositiveButton("إضافة", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("يرجى إدخال اسم المستوى");
                        return;
                    }

                    SQLiteDatabase db = helper.getWritableDatabase();

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", name);
                    values.put("created_at", currentDateTime());

                    try {
                        db.insertOrThrow("school_levels", null, values);
                        toast("تمت إضافة المستوى بنجاح");
                        showLevels(schoolId, schoolName);

                    } catch (Exception e) {
                        showError("تعذرت إضافة المستوى. قد يكون الاسم موجوداً مسبقاً", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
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
                    String newName = input.getText().toString().trim();

                    if (newName.isEmpty()) {
                        toast("يرجى إدخال اسم المستوى");
                        return;
                    }

                    SQLiteDatabase db = helper.getWritableDatabase();

                    db.beginTransaction();

                    try {
                        ContentValues levelValues = new ContentValues();
                        levelValues.put("name", newName);

                        int updated = db.update(
                                "school_levels",
                                levelValues,
                                "id=? AND school_id=?",
                                new String[]{
                                        String.valueOf(levelId),
                                        String.valueOf(schoolId)
                                }
                        );

                        if (updated > 0) {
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
                        }

                        db.setTransactionSuccessful();

                        toast("تم تعديل المستوى بنجاح");
                        showLevels(schoolId, schoolName);

                    } catch (Exception e) {
                        showError("تعذر تعديل المستوى", e);

                    } finally {
                        db.endTransaction();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDeleteLevel(
            long schoolId,
            String schoolName,
            long levelId,
            String levelName
    ) {
        new AlertDialog.Builder(activity)
                .setTitle("تأكيد حذف المستوى")
                .setMessage(
                        "سيتم حذف المستوى «" + levelName +
                        "» وجميع الأفواج التابعة له، " +
                        "بما في ذلك الحصص والمدفوعات المرتبطة بها.\n\n" +
                        "هذا الإجراء نهائي ولا يمكن التراجع عنه."
                )
                .setPositiveButton("حذف نهائياً", (dialog, which) -> {

                    SQLiteDatabase db = helper.getWritableDatabase();

                    db.beginTransaction();

                    try {
                        // حذف الأفواج التابعة للمستوى أولاً.
                        // الحذف المتتالي يحذف حصصها ومدفوعاتها وارتباطاتها.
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
                        showLevels(schoolId, schoolName);

                    } catch (Exception e) {
                        showError("تعذر حذف المستوى", e);

                    } finally {
                        db.endTransaction();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }


    // =========================================================
    // إدارة الأفواج
    // =========================================================

    public void showGroups(
            long schoolId,
            String schoolName,
            String levelName
    ) {
        LinearLayout root = screen();

        root.addView(header("إدارة الأفواج", "👥"));

        root.addView(label(
                schoolName + "  •  " + levelName,
                dark,
                14,
                true
        ));

        root.addView(mainButton(
                "＋   إضافة فوج جديد",
                () -> addGroup(schoolId, schoolName, levelName)
        ));

        LinearLayout list = column();
        root.addView(list);

        try {
            SQLiteDatabase db = helper.getReadableDatabase();

            Cursor c = db.rawQuery(
                    "SELECT id, group_name FROM groups_table " +
                    "WHERE school_id=? AND level=? ORDER BY id DESC",
                    new String[]{
                            String.valueOf(schoolId),
                            levelName
                    }
            );

            if (c.moveToFirst()) {
                do {
                    long groupId = c.getLong(0);
                    String groupName = c.getString(1);

                    list.addView(groupCard(
                            schoolId,
                            schoolName,
                            levelName,
                            groupId,
                            groupName
                    ));

                } while (c.moveToNext());
            } else {
                list.addView(info("لا توجد أفواج في هذا المستوى"));
            }

            c.close();

        } catch (Exception e) {
            showError("تعذر تحميل الأفواج", e);
        }

        root.addView(backButton(
                () -> showLevels(schoolId, schoolName)
        ));

        setContentView(root);
    }

    private LinearLayout groupCard(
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
                17,
                true
        ));

        card.addView(actionButton(
                "📂",
                "فتح الفوج",
                blue,
                () -> openGroup(
                        groupId,
                        schoolId,
                        schoolName,
                        levelName,
                        groupName
                )
        ));

        card.addView(actionButton(
                "⚙️",
                "إعدادات الفوج",
                navy,
                () -> showGroupSettings(
                        schoolId,
                        schoolName,
                        levelName,
                        groupId,
                        groupName
                )
        ));

        return card;
    }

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
                .setTitle("إعدادات " + groupName)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        editGroup(
                                schoolId,
                                schoolName,
                                levelName,
                                groupId,
                                groupName
                        );
                    } else {
                        confirmDeleteGroup(
                                schoolId,
                                schoolName,
                                levelName,
                                groupId,
                                groupName
                        );
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void addGroup(
            long schoolId,
            String schoolName,
            String levelName
    ) {
        EditText input = field("اسم الفوج");

        new AlertDialog.Builder(activity)
                .setTitle("إضافة فوج جديد")
                .setView(formBox(input))
                .setPositiveButton("إضافة", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("يرجى إدخال اسم الفوج");
                        return;
                    }

                    SQLiteDatabase db = helper.getWritableDatabase();

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", levelName);
                    values.put("group_name", name);
                    values.put("created_at", currentDateTime());

                    try {
                        db.insertOrThrow("groups_table", null, values);

                        toast("تمت إضافة الفوج بنجاح");
                        showGroups(schoolId, schoolName, levelName);

                    } catch (Exception e) {
                        showError("تعذرت إضافة الفوج", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void editGroup(
            long schoolId,
            String schoolName,
            String levelName,
            long groupId,
            String oldName
    ) {
        EditText input = field("اسم الفوج الجديد");
        input.setText(oldName);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل اسم الفوج")
                .setView(formBox(input))
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String newName = input.getText().toString().trim();

                    if (newName.isEmpty()) {
                        toast("يرجى إدخال اسم الفوج");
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

                        if (updated > 0) {
                            toast("تم تعديل اسم الفوج");
                        }

                        showGroups(schoolId, schoolName, levelName);

                    } catch (Exception e) {
                        showError("تعذر تعديل الفوج", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDeleteGroup(
            long schoolId,
            String schoolName,
            String levelName,
            long groupId,
            String groupName
    ) {
        new AlertDialog.Builder(activity)
                .setTitle("تأكيد حذف الفوج")
                .setMessage(
                        "هل تريد حذف الفوج «" + groupName + "»؟\n\n" +
                        "سيتم حذف الحصص والمدفوعات والارتباطات التابعة له نهائياً."
                )
                .setPositiveButton("حذف", (dialog, which) -> {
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
                        showGroups(schoolId, schoolName, levelName);

                    } catch (Exception e) {
                        showError("تعذر حذف الفوج", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void openGroup(
            long groupId,
            long schoolId,
            String schoolName,
            String levelName,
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
    // الربط مع البحث الشامل SearchManager
    // =========================================================

    public void openSearchSchool(long schoolId) {
        try {
            Cursor c = helper.getReadableDatabase().rawQuery(
                    "SELECT name FROM schools WHERE id=?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (c.moveToFirst()) {
                String schoolName = c.getString(0);
                c.close();
                showLevels(schoolId, schoolName);
            } else {
                c.close();
                toast("المؤسسة غير موجودة");
            }

        } catch (Exception e) {
            showError("تعذر فتح المؤسسة", e);
        }
    }

    public void openSearchLevel(long schoolId, String levelName) {
        try {
            Cursor c = helper.getReadableDatabase().rawQuery(
                    "SELECT name FROM schools WHERE id=?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (c.moveToFirst()) {
                String schoolName = c.getString(0);
                c.close();

                showGroups(schoolId, schoolName, levelName);
            } else {
                c.close();
                toast("المؤسسة غير موجودة");
            }

        } catch (Exception e) {
            showError("تعذر فتح المستوى", e);
        }
    }

    public void openSearchGroup(long schoolId, long groupId) {
        try {
            SQLiteDatabase db = helper.getReadableDatabase();

            Cursor c = db.rawQuery(
                    "SELECT group_name, level FROM groups_table " +
                    "WHERE id=? AND school_id=?",
                    new String[]{
                            String.valueOf(groupId),
                            String.valueOf(schoolId)
                    }
            );

            if (!c.moveToFirst()) {
                c.close();
                toast("الفوج غير موجود");
                return;
            }

            String groupName = c.getString(0);
            String levelName = c.getString(1);
            c.close();

            String schoolName = getSchoolName(schoolId);

            if (schoolName == null) {
                toast("المؤسسة غير موجودة");
                return;
            }

            new GroupManager(
                    activity,
                    schoolId,
                    schoolName,
                    levelName
            ).openSearchGroup(groupId, groupName);

        } catch (Exception e) {
            showError("تعذر فتح الفوج", e);
        }
    }

    public void openSearchStudent(long schoolId, long studentId) {
        try {
            Cursor c = helper.getReadableDatabase().rawQuery(
                    "SELECT name FROM students WHERE id=? AND school_id=?",
                    new String[]{
                            String.valueOf(studentId),
                            String.valueOf(schoolId)
                    }
            );

            if (!c.moveToFirst()) {
                c.close();
                toast("التلميذ غير موجود");
                return;
            }

            String studentName = c.getString(0);
            c.close();

            String schoolName = getSchoolName(schoolId);

            if (schoolName == null) {
                toast("المؤسسة غير موجودة");
                return;
            }

            new IndividualManager(
                    activity,
                    schoolId,
                    schoolName
            ).openSearchStudent(studentId, studentName);

        } catch (Exception e) {
            showError("تعذر فتح التلميذ", e);
        }
    }

    public void openSearchGroupSession(
            long schoolId,
            long groupId,
            long sessionId
    ) {
        try {
            Cursor c = helper.getReadableDatabase().rawQuery(
                    "SELECT group_name, level FROM groups_table " +
                    "WHERE id=? AND school_id=?",
                    new String[]{
                            String.valueOf(groupId),
                            String.valueOf(schoolId)
                    }
            );

            if (!c.moveToFirst()) {
                c.close();
                toast("الفوج غير موجود");
                return;
            }

            String groupName = c.getString(0);
            String levelName = c.getString(1);
            c.close();

            String schoolName = getSchoolName(schoolId);

            if (schoolName == null) {
                toast("المؤسسة غير موجودة");
                return;
            }

            new GroupManager(
                    activity,
                    schoolId,
                    schoolName,
                    levelName
            ).openSearchSession(groupId, groupName, sessionId);

        } catch (Exception e) {
            showError("تعذر فتح الحصة الجماعية", e);
        }
    }

    public void openSearchIndividualSession(
            long schoolId,
            long studentId,
            String studentName,
            long sessionId
    ) {
        try {
            String schoolName = getSchoolName(schoolId);

            if (schoolName == null) {
                toast("المؤسسة غير موجودة");
                return;
            }

            new IndividualManager(
                    activity,
                    schoolId,
                    schoolName
            ).openSearchSession(
                    studentId,
                    studentName,
                    sessionId
            );

        } catch (Exception e) {
            showError("تعذر فتح الحصة الفردية", e);
        }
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
            return null;
        } finally {
            c.close();
        }
    }


    // =========================================================
    // عناصر الواجهة والتصميم
    // =========================================================

    private LinearLayout screen() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(background);
        root.setPadding(dp(16), dp(12), dp(16), dp(12));
        return root;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setPadding(0, dp(5), 0, dp(5));
        return layout;
    }

    private LinearLayout formBox(View view) {
        LinearLayout box = column();
        box.setPadding(dp(16), dp(12), dp(16), dp(12));
        box.addView(view);
        return box;
    }

    private LinearLayout premiumCard() {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(15), dp(14), dp(15), dp(14));
        card.setBackground(round(Color.WHITE, border, 16));
        card.setElevation(dp(2));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );
        params.setMargins(0, dp(7), 0, dp(7));
        card.setLayoutParams(params);

        return card;
    }

    private TextView header(String text) {
        return header(text, " ");
    }

    private TextView header(String text, String emoji) {
        TextView view = new TextView(activity);
        view.setText(emoji + "   " + text);
        view.setTextColor(Color.WHITE);
        view.setTextSize(20);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        view.setPadding(dp(18), dp(18), dp(18), dp(18));
        view.setBackground(round(navy, navy, 18));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, dp(14));
        view.setLayoutParams(params);

        return view;
    }

    private TextView label(String text) {
        return label(text, dark, 15, false);
    }

    private TextView label(
            String text,
            int color,
            int size,
            boolean bold
    ) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(size);
        view.setGravity(Gravity.RIGHT);
        view.setTypeface(
                Typeface.DEFAULT,
                bold ? Typeface.BOLD : Typeface.NORMAL
        );
        view.setPadding(dp(3), dp(7), dp(3), dp(7));

        return view;
    }

    private Button mainButton(String text) {
        return mainButton(text, null);
    }

    private Button mainButton(String text, Runnable action) {
        Button button = new Button(activity);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setBackground(round(blue, blue, 14));

        if (action != null) {
            button.setOnClickListener(v -> action.run());
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(7), 0, dp(7));
        button.setLayoutParams(params);

        return button;
    }

    private Button actionButton(
            String emoji,
            String text,
            int color,
            Runnable action
    ) {
        Button button = new Button(activity);
        button.setText(emoji + "   " + text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setBackground(round(color, color, 12));
        button.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(5), 0, dp(5));
        button.setLayoutParams(params);

        return button;
    }

    private Button actionButton(String text, Runnable action) {
        return actionButton("•", text, blue, action);
    }

    private Button settingsButton() {
        return actionButton(
                "⚙️",
                "الإعدادات",
                navy,
                () -> toast("اختر إعدادات المؤسسة من القائمة")
        );
    }

    private Button settingsButton(String text, Runnable action) {
        return actionButton("⚙️", text, navy, action);
    }

    private Button backButton(Runnable action) {
        return actionButton(
                "↩",
                "رجوع",
                navy,
                action
        );
    }

    private EditText field(String hint) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setTextColor(dark);
        input.setHintTextColor(muted);
        input.setGravity(Gravity.RIGHT);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        input.setBackground(round(Color.WHITE, border, 12));
        return input;
    }

    private TextView info(String text) {
        TextView view = label(text, muted, 14, false);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(10), dp(22), dp(10), dp(22));
        return view;
    }

    private View separator() {
        View view = new View(activity);
        view.setBackgroundColor(border);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(1));
        params.setMargins(0, dp(8), 0, dp(8));
        view.setLayoutParams(params);

        return view;
    }

    private ScrollView scroll(View content) {
        ScrollView view = new ScrollView(activity);
        view.setFillViewport(true);
        view.addView(content);
        return view;
    }

    private GradientDrawable round(
            int fill,
            int stroke,
            int radius
    ) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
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
        new AlertDialog.Builder(activity)
                .setTitle("تنبيه")
                .setMessage(message)
                .setPositiveButton("حسناً", null)
                .show();
    }

    private void showError(String message, Exception error) {
        android.util.Log.e(
                "SchoolManager",
                message,
                error
        );

        showError(message + "\n" + error.getMessage());
    }

    private String currentDateTime() {
        return new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.getDefault()
        ).format(new java.util.Date());
    }

    private void setContentView(View view) {
        if (activity instanceof Activity) {
            activity.setContentView(view);
        }
    }
}
