
package com.ustadhpro.app;

import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

import java.util.Locale;
import java.util.Calendar;
import java.text.SimpleDateFormat;

public class SchoolManager {

    private final Activity activity;
    private final DatabaseHelper helper;
    private final PinManager pinManager;

    private final int navy = Color.rgb(12, 43, 88);
    private final int blue = Color.rgb(25, 91, 170);
    private final int gold = Color.rgb(218, 181, 65);
    private final int bg = Color.rgb(241, 245, 255);
    private final int dark = Color.rgb(25, 48, 82);
    private final int green = Color.rgb(35, 135, 100);
    private final int red = Color.rgb(175, 48, 48);

    public SchoolManager(Context context) {
        activity = (Activity) context;
        helper = new DatabaseHelper(context);
        pinManager = new PinManager(context);
    }

    public void showMenu() {
        showSchools();
    }

    // =====================================
    // المؤسسات
    // =====================================

    public void showSchools() {
        LinearLayout root = screen();
        root.addView(header("إدارة المؤسسات", "🏫"));

        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(25));

        Button add = mainButton("＋   إضافة مؤسسة");
        add.setOnClickListener(v -> addSchool());
        content.addView(add);

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,name,address,phone FROM schools ORDER BY name",
            null
        );

        try {
            while (c.moveToNext()) {
                content.addView(schoolCard(
                    c.getLong(0),
                    c.getString(1),
                    c.getString(2),
                    c.getString(3)
                ));
            }
        } finally {
            c.close();
        }

        if (content.getChildCount() == 1) {
            TextView empty = label(
                "لا توجد مؤسسات مسجلة حالياً",
                16, dark, false
            );
            empty.setPadding(0, dp(35), 0, dp(35));
            content.addView(empty);
        }

        root.addView(scroll(content),
            new LinearLayout.LayoutParams(-1, 0, 1));

        activity.setContentView(root);
    }

    private View schoolCard(
        long id, String name, String address, String phone
    ) {
        LinearLayout card = premiumCard();

        LinearLayout titleRow = new LinearLayout(activity);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = label("🏫   " + name, 20, navy, true);
        title.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);

        titleRow.addView(title,
            new LinearLayout.LayoutParams(0, dp(55), 1));

        Button settings = new Button(activity);
        settings.setText("⚙");
        settings.setTextSize(23);
        settings.setTextColor(Color.WHITE);
        settings.setAllCaps(false);
        settings.setPadding(0, 0, 0, 0);
        settings.setBackground(round(navy, 15));
        settings.setElevation(dp(3));

        LinearLayout.LayoutParams sp =
            new LinearLayout.LayoutParams(dp(52), dp(48));
        sp.setMargins(dp(5), 0, 0, 0);
        titleRow.addView(settings, sp);

        settings.setOnClickListener(v ->
            showSchoolSettings(id, name, address, phone)
        );

        card.addView(titleRow);

        if (address != null && !address.isEmpty())
            card.addView(info("📍", address));

        if (phone != null && !phone.isEmpty())
            card.addView(info("☎", phone));

        card.addView(separator());

        card.addView(actionButton(
            "📚", "الحصص الجماعية",
            blue, () -> showLevels(id, name)
        ));

        card.addView(actionButton(
            "👤", "الحصص الفردية",
            blue, () ->
                new IndividualManager(activity, id, name).showMenu()
        ));

        card.addView(actionButton(
            "💰", "الحصيلة المالية للمؤسسة",
            green, () -> showSchoolFinancialSummary(id, name)
        ));

        return card;
    }

    // =====================================
    // إعدادات المؤسسة
    // =====================================

    private void showSchoolSettings(
        long id, String name, String address, String phone
    ) {
        String[] options = {
            "✎   تعديل بيانات المؤسسة",
            "⌫   حذف المؤسسة"
        };

        new AlertDialog.Builder(activity)
            .setTitle("إعدادات المؤسسة")
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    requirePin(() ->
                        editSchool(id, name, address, phone)
                    );
                } else if (which == 1) {
                    requirePin(() -> confirmDelete(id, name));
                }
            })
            .setNegativeButton("إغلاق", null)
            .show();
    }

    // =====================================
    // الحصيلة المالية للمؤسسة
    // =====================================

    private void showSchoolFinancialSummary(
        long schoolId, String schoolName
    ) {
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            String sid = String.valueOf(schoolId);

            double groupDue = queryMoney(
                db,
                "SELECT COALESCE(SUM(gs.present_count * " +
                "gs.price_per_student),0) " +
                "FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=?",
                new String[]{sid}
            );

            double individualDue = queryMoney(
                db,
                "SELECT COALESCE(SUM(ins.amount),0) " +
                "FROM individual_sessions ins " +
                "INNER JOIN students st ON st.id=ins.student_id " +
                "WHERE st.school_id=?",
                new String[]{sid}
            );

            double groupPaid = queryMoney(
                db,
                "SELECT COALESCE(SUM(gp.amount),0) " +
                "FROM group_payments gp " +
                "INNER JOIN groups_table g ON g.id=gp.group_id " +
                "WHERE g.school_id=?",
                new String[]{sid}
            );

            double individualPaid = queryMoney(
                db,
                "SELECT COALESCE(SUM(ip.amount),0) " +
                "FROM individual_payments ip " +
                "INNER JOIN students st ON st.id=ip.student_id " +
                "WHERE st.school_id=?",
                new String[]{sid}
            );

            int groupSessions = queryCount(
                db,
                "SELECT COUNT(*) FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=?",
                new String[]{sid}
            );

            int individualSessions = queryCount(
                db,
                "SELECT COUNT(*) FROM individual_sessions ins " +
                "INNER JOIN students st ON st.id=ins.student_id " +
                "WHERE st.school_id=?",
                new String[]{sid}
            );

            double totalDue = groupDue + individualDue;
            double totalPaid = groupPaid + individualPaid;
            double remaining = totalDue - totalPaid;

            LinearLayout box = column();
            box.setPadding(dp(16), dp(12), dp(16), dp(12));
            box.setBackgroundColor(bg);

            TextView school = label(
                "🏫  " + schoolName, 19, navy, true
            );
            school.setPadding(0, dp(8), 0, dp(15));
            box.addView(school);

            addFinancialItem(
                box, "إجمالي المستحقات",
                money(totalDue), blue
            );

            addFinancialItem(
                box, "إجمالي المدفوعات",
                money(totalPaid), green
            );

            addFinancialItem(
                box,
                remaining >= 0 ? "المبلغ المتبقي" : "الدفعات الزائدة",
                money(Math.abs(remaining)),
                remaining > 0 ? red : green
            );

            box.addView(separator());

            addFinancialItem(
                box, "مستحقات الحصص الجماعية",
                money(groupDue), blue
            );

            addFinancialItem(
                box, "مدفوعات الحصص الجماعية",
                money(groupPaid), green
            );

            addFinancialItem(
                box, "مستحقات الحصص الفردية",
                money(individualDue), blue
            );

            addFinancialItem(
                box, "مدفوعات الحصص الفردية",
                money(individualPaid), green
            );

            addFinancialItem(
                box, "عدد الحصص الجماعية",
                String.valueOf(groupSessions), navy
            );

            addFinancialItem(
                box, "عدد الحصص الفردية",
                String.valueOf(individualSessions), navy
            );

            ScrollView scroll = scroll(box);

            new AlertDialog.Builder(activity)
                .setTitle("الحصيلة المالية للمؤسسة")
                .setView(scroll)
                .setPositiveButton("إغلاق", null)
                .show();

        } catch (Exception e) {
            new AlertDialog.Builder(activity)
                .setTitle("تعذر عرض الحصيلة")
                .setMessage(
                    e.getMessage() == null
                    ? "حدث خطأ أثناء تحميل البيانات."
                    : e.getMessage()
                )
                .setPositiveButton("حسناً", null)
                .show();
        }
    }

    private double queryMoney(
        SQLiteDatabase db, String sql, String[] args
    ) {
        Cursor c = db.rawQuery(sql, args);
        try {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        } finally {
            c.close();
        }
    }

    private int queryCount(
        SQLiteDatabase db, String sql, String[] args
    ) {
        Cursor c = db.rawQuery(sql, args);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    private String money(double value) {
        return String.format(Locale.US, "%,.2f دج", value);
    }

    private void addFinancialItem(
        LinearLayout box, String title, String value, int color
    ) {
        LinearLayout item = column();
        item.setPadding(dp(13), dp(10), dp(13), dp(10));

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.WHITE);
        shape.setCornerRadius(dp(15));
        shape.setStroke(dp(1), Color.rgb(225, 230, 240));
        item.setBackground(shape);
        item.setElevation(dp(2));

        TextView t = label(title, 14, dark, false);
        t.setGravity(Gravity.RIGHT);
        item.addView(t);

        TextView v = label(value, 19, color, true);
        v.setGravity(Gravity.RIGHT);
        item.addView(v);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(5), 0, dp(5));
        box.addView(item, p);
    }

    // =====================================
    // حوصلة الحصص الجماعية
    // =====================================

    private void showGroupSummary(
        long schoolId, String schoolName
    ) {
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            String sid = String.valueOf(schoolId);

            int totalGroups = queryCount(
                db,
                "SELECT COUNT(*) FROM groups_table WHERE school_id=?",
                new String[]{sid}
            );

            int totalSessions = queryCount(
                db,
                "SELECT COUNT(*) FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=?",
                new String[]{sid}
            );

            int totalAttendance = queryCount(
                db,
                "SELECT COALESCE(SUM(gs.present_count),0) " +
                "FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=?",
                new String[]{sid}
            );

            LinearLayout box = column();
            box.setPadding(dp(16), dp(12), dp(16), dp(15));
            box.setBackgroundColor(bg);

            box.addView(label(
                "🏫 " + schoolName, 19, navy, true
            ));

            box.addView(separator());

            addFinancialItem(
                box, "إجمالي الأفواج المسجلة",
                String.valueOf(totalGroups), blue
            );

            addFinancialItem(
                box, "إجمالي الحصص الجماعية",
                String.valueOf(totalSessions), green
            );

            addFinancialItem(
                box, "إجمالي الحضور",
                String.valueOf(totalAttendance), navy
            );

            box.addView(separator());

            TextView periodTitle = label(
                "📅 حوصلة فترة محددة",
                18, navy, true
            );
            periodTitle.setPadding(0, dp(10), 0, dp(10));
            box.addView(periodTitle);

            Button periodButton = actionButton(
                "📊", "اختيار الفترة وعرض الحوصلة",
                blue,
                () -> showGroupPeriodPicker(schoolId, schoolName)
            );
            box.addView(periodButton);

            new AlertDialog.Builder(activity)
                .setTitle("حوصلة الحصص الجماعية")
                .setView(scroll(box))
                .setPositiveButton("إغلاق", null)
                .show();

        } catch (Exception e) {
            showGroupSummaryError(e);
        }
    }

    private void showGroupPeriodPicker(
        long schoolId, String schoolName
    ) {
        final Calendar fromDate = Calendar.getInstance();
        final Calendar toDate = Calendar.getInstance();

        LinearLayout box = column();
        box.setPadding(dp(18), dp(12), dp(18), dp(12));

        final TextView fromText = label(
            "من تاريخ: " + formatDate(fromDate),
            16, navy, true
        );
        fromText.setPadding(0, dp(12), 0, dp(12));

        final TextView toText = label(
            "إلى تاريخ: " + formatDate(toDate),
            16, navy, true
        );
        toText.setPadding(0, dp(12), 0, dp(12));

        Button fromButton = actionButton(
            "📅", "اختيار تاريخ البداية", blue,
            () -> chooseDate(fromDate, fromText, "من تاريخ: ")
        );

        Button toButton = actionButton(
            "📅", "اختيار تاريخ النهاية", blue,
            () -> chooseDate(toDate, toText, "إلى تاريخ: ")
        );

        box.addView(fromButton);
        box.addView(fromText);
        box.addView(toButton);
        box.addView(toText);

        new AlertDialog.Builder(activity)
            .setTitle("تحديد فترة الحوصلة")
            .setView(box)
            .setPositiveButton("عرض الحوصلة", (dialog, which) -> {
                if (fromDate.after(toDate)) {
                    toast("تاريخ البداية يجب أن يسبق تاريخ النهاية");
                    return;
                }

                showGroupPeriodSummary(
                    schoolId,
                    schoolName,
                    formatDate(fromDate),
                    formatDate(toDate)
                );
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void chooseDate(
        Calendar calendar,
        TextView text,
        String prefix
    ) {
        DatePickerDialog picker = new DatePickerDialog(
            activity,
            (view, year, month, day) -> {
                calendar.set(year, month, day);
                text.setText(prefix + formatDate(calendar));
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }

    private String formatDate(Calendar calendar) {
        return new SimpleDateFormat(
            "yyyy-MM-dd", Locale.US
        ).format(calendar.getTime());
    }

    private void showGroupPeriodSummary(
        long schoolId,
        String schoolName,
        String from,
        String to
    ) {
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            String sid = String.valueOf(schoolId);

            String[] args = new String[]{sid, from, to};

            int groups = queryCount(
                db,
                "SELECT COUNT(DISTINCT gs.group_id) " +
                "FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=? " +
                "AND gs.session_date>=? " +
                "AND gs.session_date<=?",
                args
            );

            int sessions = queryCount(
                db,
                "SELECT COUNT(*) FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=? " +
                "AND gs.session_date>=? " +
                "AND gs.session_date<=?",
                args
            );

            int attendance = queryCount(
                db,
                "SELECT COALESCE(SUM(gs.present_count),0) " +
                "FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=? " +
                "AND gs.session_date>=? " +
                "AND gs.session_date<=?",
                args
            );

            LinearLayout box = column();
            box.setPadding(dp(16), dp(12), dp(16), dp(15));
            box.setBackgroundColor(bg);

            box.addView(label(
                "🏫 " + schoolName, 19, navy, true
            ));

            box.addView(label(
                "من " + from + " إلى " + to,
                15, dark, true
            ));

            box.addView(separator());

            addFinancialItem(
                box, "عدد الأفواج التي لديها حصص خلال الفترة",
                String.valueOf(groups), blue
            );

            addFinancialItem(
                box, "عدد الحصص خلال الفترة",
                String.valueOf(sessions), green
            );

            addFinancialItem(
                box, "عدد الحضور خلال الفترة",
                String.valueOf(attendance), navy
            );

            new AlertDialog.Builder(activity)
                .setTitle("نتائج الفترة المحددة")
                .setView(scroll(box))
                .setPositiveButton("إغلاق", null)
                .setNeutralButton("تغيير الفترة", (d, w) ->
                    showGroupPeriodPicker(schoolId, schoolName)
                )
                .show();

        } catch (Exception e) {
            showGroupSummaryError(e);
        }
    }

    private void showGroupSummaryError(Exception e) {
        new AlertDialog.Builder(activity)
            .setTitle("تعذر عرض الحوصلة")
            .setMessage(
                e.getMessage() == null
                ? "حدث خطأ أثناء تحميل بيانات الحصص الجماعية."
                : e.getMessage()
            )
            .setPositiveButton("حسناً", null)
            .show();
    }

    // =====================================
    // إضافة وتعديل المؤسسة
    // =====================================

    private void addSchool() {
        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
      EditText phone = field("رقم الهاتف");

        LinearLayout box = column();
        box.setPadding(dp(15), dp(8), dp(15), dp(8));
        box.addView(name);
        box.addView(address);
        box.addView(phone);

        new AlertDialog.Builder(activity)
            .setTitle("إضافة مؤسسة")
            .setView(box)
            .setPositiveButton("حفظ", (d, w) -> {
                String n = name.getText().toString().trim();

                if (n.isEmpty()) {
                    toast("أدخل اسم المؤسسة");
                    return;
                }

                ContentValues values = new ContentValues();
                values.put("name", n);
                values.put("address",
                    address.getText().toString().trim());
                values.put("phone",
                    phone.getText().toString().trim());

                long result = helper.getWritableDatabase().insert(
                    "schools", null, values
                );

                if (result != -1) showSchools();
                else toast("تعذرت إضافة المؤسسة");
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void editSchool(
        long id, String oldName, String oldAddress, String oldPhone
    ) {
        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        name.setText(oldName);
        address.setText(oldAddress);
        phone.setText(oldPhone);

        LinearLayout box = column();
        box.setPadding(dp(15), dp(8), dp(15), dp(8));
        box.addView(name);
        box.addView(address);
        box.addView(phone);

        new AlertDialog.Builder(activity)
            .setTitle("تعديل المؤسسة")
            .setView(box)
            .setPositiveButton("حفظ", (d, w) -> {
                String n = name.getText().toString().trim();

                if (n.isEmpty()) {
                    toast("اسم المؤسسة مطلوب");
                    return;
                }

                ContentValues values = new ContentValues();
                values.put("name", n);
                values.put("address",
                    address.getText().toString().trim());
                values.put("phone",
                    phone.getText().toString().trim());

                int result = helper.getWritableDatabase().update(
                    "schools", values, "id=?",
                    new String[]{String.valueOf(id)}
                );

                if (result > 0) showSchools();
                else toast("لم يتم تعديل البيانات");
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void confirmDelete(long id, String name) {
        new AlertDialog.Builder(activity)
            .setTitle("تحذير: حذف نهائي")
            .setMessage(
                "هل تريد حذف مؤسسة " + name + "؟\n\n" +
                "سيتم حذف جميع المستويات والأفواج والتلاميذ " +
                "والحصص والمدفوعات التابعة لها نهائياً."
            )
            .setPositiveButton("حذف نهائياً", (d, w) -> {
                int result = helper.getWritableDatabase().delete(
                    "schools", "id=?",
                    new String[]{String.valueOf(id)}
                );

                if (result > 0) {
                    toast("تم حذف المؤسسة");
                    showSchools();
                } else {
                    toast("تعذر حذف المؤسسة");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // =====================================
    // حماية PIN
    // =====================================

    private void requirePin(Runnable action) {
        if (!pinManager.hasPin()) {
            toast("يجب إعداد رمز PIN من قسم الحماية أولاً");
            return;
        }

        EditText input = field("أدخل رمز PIN");
        input.setInputType(2);

        new AlertDialog.Builder(activity)
            .setTitle("التحقق من الحماية")
            .setView(input)
            .setPositiveButton("تحقق", (d, w) -> {
                if (pinManager.verifyPin(
                    input.getText().toString()
                )) {
                    action.run();
                } else {
                    toast("رمز PIN غير صحيح");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // =====================================
    // الحصص الجماعية - المستويات
    // =====================================

    private void showLevels(long schoolId, String schoolName) {
        LinearLayout root = screen();
        root.addView(header("الحصص الجماعية", "📚"));

        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(25));

        Button summary = mainButton("📊   حوصلة الحصص الجماعية");
        summary.setOnClickListener(v ->
            showGroupSummary(schoolId, schoolName)
        );
        content.addView(summary);

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,name FROM school_levels " +
            "WHERE school_id=? ORDER BY id",
            new String[]{String.valueOf(schoolId)}
        );

        try {
            while (c.moveToNext()) {
                String level = c.getString(1);

                content.addView(levelCard(
                    level,
                    () -> showGroups(schoolId, schoolName, level)
                ));
            }
        } finally {
            c.close();
        }

        Button add = mainButton("＋   إضافة مستوى");
        add.setOnClickListener(v -> addLevel(schoolId, schoolName));
        content.addView(add);

        Button back = backButton();
        back.setOnClickListener(v -> showSchools());
        content.addView(back);

        root.addView(scroll(content),
            new LinearLayout.LayoutParams(-1, 0, 1));

        activity.setContentView(root);
    }

    private View levelCard(String level, Runnable click) {
        LinearLayout card = premiumCard();

        card.addView(cardTitle("📘", level));

        Button open = actionButton(
            "›", "فتح المستوى", blue, click
        );
        card.addView(open);

        return card;
    }

    private void addLevel(long schoolId, String schoolName) {
        EditText input = field("اسم المستوى");

        new AlertDialog.Builder(activity)
            .setTitle("إضافة مستوى")
            .setView(input)
            .setPositiveButton("حفظ", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) return;

                ContentValues values = new ContentValues();
                values.put("school_id", schoolId);
                values.put("name", name);

                long result = helper.getWritableDatabase().insert(
                    "school_levels", null, values
                );

                if (result == -1) toast("المستوى موجود مسبقاً");
                else showLevels(schoolId, schoolName);
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // =====================================
    // الأفواج
    // =====================================

    private void showGroups(
        long schoolId, String schoolName, String level
    ) {
        LinearLayout root = screen();
        root.addView(header("أفواج " + level, "👥"));

        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(25));

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,group_name FROM groups_table " +
            "WHERE school_id=? AND level=? ORDER BY id",
            new String[]{String.valueOf(schoolId), level}
        );

        try {
            while (c.moveToNext()) {
                long groupId = c.getLong(0);
                String groupName = c.getString(1);

                content.addView(groupCard(
                    groupName,
                    () -> openGroup(
                        groupId, schoolId, schoolName, level, groupName
                    )
                ));
            }
        } finally {
            c.close();
        }

        Button add = mainButton("＋   إضافة فوج");
        add.setOnClickListener(v ->
            addGroup(schoolId, schoolName, level)
        );
        content.addView(add);

        Button back = backButton();
        back.setOnClickListener(v -> showLevels(schoolId, schoolName));
        content.addView(back);

        root.addView(scroll(content),
            new LinearLayout.LayoutParams(-1, 0, 1));

        activity.setContentView(root);
    }

    private View groupCard(String name, Runnable click) {
        LinearLayout card = premiumCard();

        card.addView(cardTitle("👥", name));

        card.addView(actionButton(
            "›", "فتح الفوج", blue, click
        ));

        return card;
    }

    private void addGroup(
        long schoolId, String schoolName, String level
    ) {
        EditText input = field("اسم الفوج");

        new AlertDialog.Builder(activity)
            .setTitle("إضافة فوج")
            .setView(input)
            .setPositiveButton("حفظ", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) return;

                ContentValues values = new ContentValues();
                values.put("school_id", schoolId);
                values.put("level", level);
                values.put("group_name", name);

                long result = helper.getWritableDatabase().insert(
                    "groups_table", null, values
                );

                if (result == -1) toast("تعذرت إضافة الفوج");
                else showGroups(schoolId, schoolName, level);
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void openGroup(
        long groupId, long schoolId, String schoolName,
        String level, String groupName
    ) {
        GroupManager manager = new GroupManager(
            activity, schoolId, schoolName, level
        );
        manager.showGroupMenu(groupId, groupName);
    }

    // =====================================
    // عناصر التصميم
    // =====================================

    private LinearLayout screen() {
        LinearLayout root = column();
        root.setBackgroundColor(bg);
        return root;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    private View header(String title, String icon) {
        LinearLayout h = column();
        h.setGravity(Gravity.CENTER);
        h.setPadding(dp(15), dp(30), dp(15), dp(30));

        GradientDrawable gradient = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{navy, blue}
        );
        gradient.setCornerRadius(dp(35));
        h.setBackground(gradient);
        h.setElevation(dp(5));

        TextView t = label(
            icon + "    " + title, 25, Color.WHITE, true
        );
        h.addView(t);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(16), dp(18), dp(16), dp(8));
        h.setLayoutParams(p);

        return h;
    }

    private LinearLayout premiumCard() {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(17), dp(16), dp(17));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(27));
        background.setStroke(dp(1), gold);

        card.setBackground(background);
        card.setElevation(dp(5));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(12), 0, dp(12));
        card.setLayoutParams(p);

        return card;
    }

    private TextView cardTitle(String icon, String title) {
        TextView t = label(
            icon + "   " + title, 21, navy, true
        );
        t.setPadding(dp(5), dp(10), dp(5), dp(15));
        return t;
    }

    private TextView info(String icon, String value) {
        TextView t = label(
            icon + "   " + value, 15, dark, false
        );
        t.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        return t;
    }

    private View separator() {
        View v = new View(activity);
        v.setBackgroundColor(Color.rgb(225, 229, 238));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, dp(1));
        p.setMargins(0, dp(10), 0, dp(10));
        v.setLayoutParams(p);

        return v;
    }

    private Button actionButton(
        String icon, String title, int color, Runnable action
    ) {
        Button b = new Button(activity);
        b.setText(title + "    " + icon);
        b.setTextSize(16);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setBackground(round(color, 17));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, dp(55));
        p.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(p);
        b.setElevation(dp(3));
        b.setOnClickListener(v -> action.run());

        return b;
    }

    private Button mainButton(String title) {
        return actionButton("", title, blue, () -> {});
    }

    private Button backButton() {
        Button b = new Button(activity);
        b.setText("‹    عودة");
        b.setTextSize(17);
        b.setTextColor(navy);
        b.setAllCaps(false);

        GradientDrawable d = round(Color.WHITE, 17);
        d.setStroke(dp(2), blue);
        b.setBackground(d);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, dp(55));
        p.setMargins(0, dp(12), 0, dp(8));
        b.setLayoutParams(p);

        return b;
    }

    private EditText field(String hint) {
        EditText e = new EditText(activity);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        return e;
    }

    private TextView label(
        String value, int size, int color, boolean bold
    ) {
        TextView t = new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);

        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private ScrollView scroll(View content) {
        ScrollView s = new ScrollView(activity);
        s.setFillViewport(true);
        s.addView(content);
        return s;
    }

    private int dp(int value) {
        return (int) (
            value *
            activity.getResources().getDisplayMetrics().density + 0.5f
        );
    }

    private void toast(String message) {
        Toast.makeText(
            activity, message, Toast.LENGTH_SHORT
        ).show();
    }

    public void showReports() {
        new ReportsHelper(activity).showReports();
    }
}
