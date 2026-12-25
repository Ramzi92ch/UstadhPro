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
        root.addView(header("إدارة المؤسسات","🏫"));

        LinearLayout content = column();
        content.setPadding(dp(18),dp(18),dp(18),dp(25));

        Button add = mainButton("＋   إضافة مؤسسة");
        add.setOnClickListener(v -> addSchool());
        content.addView(add);

        Cursor c = null;

        try {
            c = helper.getReadableDatabase().rawQuery(
                "SELECT id,name,address,phone " +
                "FROM schools ORDER BY name",
                null
            );

            while (c.moveToNext()) {
                content.addView(schoolCard(
                    c.getLong(0),
                    c.getString(1),
                    c.getString(2),
                    c.getString(3)
                ));
            }

        } catch (Exception e) {
            showError("تعذر تحميل المؤسسات",e);
        } finally {
            if (c != null) c.close();
        }

        if (content.getChildCount()==1) {
            TextView empty = label(
                "لا توجد مؤسسات مسجلة حالياً",
                16,dark,false
            );
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0,dp(35),0,dp(35));
            content.addView(empty);
        }

        root.addView(
            scroll(content),
            new LinearLayout.LayoutParams(-1,0,1)
        );

        activity.setContentView(root);
    }

    private View schoolCard(
            long id,String name,String address,String phone) {

        LinearLayout card = premiumCard();

        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = label(
            "🏫   "+name,20,navy,true
        );
        title.setGravity(
            Gravity.RIGHT|Gravity.CENTER_VERTICAL
        );

        row.addView(
            title,
            new LinearLayout.LayoutParams(0,dp(55),1)
        );

        Button settings = settingsButton();

        row.addView(
            settings,
            new LinearLayout.LayoutParams(dp(52),dp(48))
        );

        settings.setOnClickListener(v ->
            showSchoolSettings(id,name,address,phone)
        );

        card.addView(row);

        if (address!=null&&!address.trim().isEmpty()) {
            card.addView(info("📍",address));
        }

        if (phone!=null&&!phone.trim().isEmpty()) {
            card.addView(info("☎",phone));
        }

        card.addView(separator());

        card.addView(actionButton(
            "📚","الحصص الجماعية",blue,
            () -> showLevels(id,name)
        ));

        card.addView(actionButton(
            "👤","الحصص الفردية",blue,
            () -> new IndividualManager(
                activity,id,name
            ).showMenu()
        ));

        card.addView(actionButton(
            "💰","الحصيلة المالية للمؤسسة",green,
            () -> showSchoolFinancialSummary(id,name)
        ));

        return card;
    }

    private void showSchoolSettings(
            long id,String name,String address,String phone) {

        String[] options = {
            "✎   تعديل بيانات المؤسسة",
            "⌫   حذف المؤسسة"
        };

        new AlertDialog.Builder(activity)
            .setTitle("إعدادات المؤسسة")
            .setItems(options,(d,w) -> {
                if (w==0) {
                    verifyIdentity(
                        () -> editSchool(id,name,address,phone)
                    );
                } else {
                    verifyIdentity(
                        () -> confirmDelete(id,name)
                    );
                }
            })
            .setNegativeButton("إغلاق",null)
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

        appLock.showBiometricPrompt(action,false);
    }

    // =====================================
    // الحصيلة المالية للمؤسسة
    // =====================================

    private void showSchoolFinancialSummary(
            long schoolId,String schoolName) {

        String[] options = {
            "كل الأوقات",
            "اختيار فترة محددة"
        };

        new AlertDialog.Builder(activity)
            .setTitle("اختيار فترة الحصيلة")
            .setItems(options,(dialog,which) -> {
                if (which==0) {
                    displaySchoolFinancialSummary(
                        schoolId,schoolName,null,null
                    );
                } else {
                    showSchoolFinancialPeriodPicker(
                        schoolId,schoolName
                    );
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void showSchoolFinancialPeriodPicker(
            long schoolId,String schoolName) {

        final Calendar from = Calendar.getInstance();
        final Calendar to = Calendar.getInstance();

        setStartOfDay(from);
        setStartOfDay(to);

        LinearLayout box = column();
        box.setPadding(dp(18),dp(12),dp(18),dp(12));

        TextView fromText = label(
            "من تاريخ: "+formatDate(from),16,navy,true
        );

        TextView toText = label(
            "إلى تاريخ: "+formatDate(to),16,navy,true
        );

        fromText.setPadding(0,dp(12),0,dp(12));
        toText.setPadding(0,dp(12),0,dp(12));

        box.addView(actionButton(
            "📅","اختيار تاريخ البداية",blue,
            () -> chooseDate(from,fromText,"من تاريخ: ")
        ));

        box.addView(fromText);

        box.addView(actionButton(
            "📅","اختيار تاريخ النهاية",blue,
            () -> chooseDate(to,toText,"إلى تاريخ: ")
        ));

        box.addView(toText);

        new AlertDialog.Builder(activity)
            .setTitle("تحديد فترة الحصيلة")
            .setView(box)
            .setPositiveButton("عرض الحصيلة",(d,w) -> {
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
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void displaySchoolFinancialSummary(
            long schoolId,String schoolName,
            String from,String to) {

        try {
            SQLiteDatabase db = helper.getReadableDatabase();

            String sid = String.valueOf(schoolId);
            boolean period = from!=null && to!=null;

            String groupCondition = period
                ? " AND gs.session_date>=? AND gs.session_date<=? "
                : "";

            String[] groupArgs = period
                ? new String[]{sid,from,to}
                : new String[]{sid};

            String groupSql =
                "SELECT COALESCE(SUM(" +
                "gs.present_count * gs.price_per_student),0) " +
                "FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=? "+groupCondition;

            double groupDue = queryMoney(
                db,groupSql,groupArgs
            );

            String individualCondition = period
                ? " AND ins.session_date>=? AND ins.session_date<=? "
                : "";

            String individualSql =
                "SELECT COALESCE(SUM(ins.amount),0) " +
                "FROM individual_sessions ins " +
                "INNER JOIN students st ON st.id=ins.student_id " +
                "WHERE st.school_id=? "+individualCondition;

            String[] individualArgs = period
                ? new String[]{sid,from,to}
                : new String[]{sid};

            double individualDue = queryMoney(
                db,individualSql,individualArgs
            );

            double totalDue = groupDue+individualDue;

            String sessionsSql =
                "SELECT COUNT(*) FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=? "+groupCondition;

            int groupSessions = queryCount(
                db,sessionsSql,groupArgs
            );

            String attendanceSql =
                "SELECT COALESCE(SUM(gs.present_count),0) " +
                "FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=? "+groupCondition;

            int totalAttendance = queryCount(
                db,attendanceSql,groupArgs
            );

            LinearLayout box = column();
            box.setPadding(dp(16),dp(12),dp(16),dp(16));
            box.setBackgroundColor(bg);

            TextView school = label(
                "🏫  "+schoolName,19,navy,true
            );

            school.setPadding(0,dp(8),0,dp(10));
            box.addView(school);

            TextView periodText = label(
                period
                    ? "📅 من "+from+" إلى "+to
                    : "📅 الحصيلة الإجمالية منذ بداية التسجيل",
                14,dark,true
            );

            periodText.setPadding(0,0,0,dp(12));
            box.addView(periodText);

            box.addView(separator());

            addFinancialItem(
                box,"إجمالي المستحقات",
                money(totalDue),blue
            );

            addFinancialItem(
                box,"مستحقات الحصص الجماعية",
                money(groupDue),blue
            );

            addFinancialItem(
                box,"مستحقات الحصص الفردية",
                money(individualDue),blue
            );

            box.addView(separator());

            addFinancialItem(
                box,"عدد الحصص الجماعية",
                String.valueOf(groupSessions),navy
            );

            addFinancialItem(
                box,"إجمالي عدد الحضور",
                String.valueOf(totalAttendance),green
            );

            box.addView(separator());

            TextView groupsTitle = label(
                "👥 تفاصيل الحضور ومداخيل كل فوج",
                18,navy,true
            );

            groupsTitle.setGravity(Gravity.RIGHT);
            groupsTitle.setPadding(0,dp(10),0,dp(10));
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
                ? new String[]{from,to,sid}
                : new String[]{sid};

            Cursor c = db.rawQuery(
                groupDetailsSql,detailsArgs
            );

            try {
                if (c.getCount()==0) {
                    TextView empty = label(
                        "لا توجد أفواج مسجلة في هذه المؤسسة",
                        15,dark,false
                    );

                    empty.setPadding(0,dp(15),0,dp(15));
                    box.addView(empty);
                }

                while (c.moveToNext()) {
                    String groupName = c.getString(1);
                    int attendance = c.getInt(2);
                    double income = c.getDouble(3);

                    LinearLayout groupCard = column();
                    groupCard.setPadding(
                        dp(13),dp(12),dp(13),dp(12)
                    );

                    GradientDrawable shape = new GradientDrawable();
                    shape.setColor(Color.WHITE);
                    shape.setCornerRadius(dp(17));
                    shape.setStroke(dp(1),gold);

                    groupCard.setBackground(shape);
                    groupCard.setElevation(dp(2));

                    TextView name = label(
                        "👥  "+groupName,17,navy,true
                    );

                    name.setGravity(Gravity.RIGHT);
                    groupCard.addView(name);

                    addFinancialItem(
                        groupCard,
                        "مجموع الحضور في جميع حصص الفوج",
                        String.valueOf(attendance),green
                    );

                    addFinancialItem(
                        groupCard,
                        "مداخيل الفوج خلال الفترة",
                        money(income),blue
                    );

                    LinearLayout.LayoutParams p =
                        new LinearLayout.LayoutParams(-1,-2);

                    p.setMargins(0,dp(6),0,dp(6));
                    box.addView(groupCard,p);
                }

            } finally {
                c.close();
            }

            new AlertDialog.Builder(activity)
                .setTitle("الحصيلة المالية للمؤسسة")
                .setView(scroll(box))
                .setPositiveButton("إغلاق",null)
                .setNeutralButton("تغيير الفترة",(d,w) ->
                    showSchoolFinancialSummary(
                        schoolId,schoolName
                    )
                )
                .show();

        } catch (Exception e) {
            showError("تعذر عرض الحصيلة",e);
        }
    }

    private double queryMoney(
            SQLiteDatabase db,String sql,String[] args) {

        Cursor c = db.rawQuery(sql,args);

        try {
            return c.moveToFirst()?c.getDouble(0):0;
        } finally {
            c.close();
        }
    }

    private int queryCount(
            SQLiteDatabase db,String sql,String[] args) {

        Cursor c = db.rawQuery(sql,args);

        try {
            return c.moveToFirst()?c.getInt(0):0;
        } finally {
            c.close();
        }
    }

    private String money(double value) {
        return String.format(
            Locale.US,"%,.2f دج",value
        );
    }

    private void addFinancialItem(
            LinearLayout box,String title,
            String value,int color) {

        LinearLayout item = column();
        item.setPadding(dp(13),dp(10),dp(13),dp(10));

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.WHITE);
        shape.setCornerRadius(dp(15));
        shape.setStroke(
            dp(1),Color.rgb(225,230,240)
        );

        item.setBackground(shape);
        item.setElevation(dp(2));

        TextView t = label(title,14,dark,false);
        t.setGravity(Gravity.RIGHT);
        item.addView(t);

        TextView v = label(value,19,color,true);
        v.setGravity(Gravity.RIGHT);
        item.addView(v);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1,-2);

        p.setMargins(0,dp(5),0,dp(5));
        box.addView(item,p);
    }
        // ==============================
    // إدارة المؤسسات
    // ==============================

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
                    String schoolName = name.getText().toString().trim();
                    if (schoolName.isEmpty()) {
                        toast("يرجى إدخال اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", schoolName);
                    values.put("address", address.getText().toString().trim());
                    values.put("phone", phone.getText().toString().trim());
                    values.put("created_at", new SimpleDateFormat(
                            "yyyy-MM-dd HH:mm:ss", Locale.getDefault()
                    ).format(Calendar.getInstance().getTime()));

                    SQLiteDatabase db = helper.getWritableDatabase();
                    long result = db.insert("schools", null, values);

                    if (result != -1) {
                        toast("تمت إضافة المؤسسة بنجاح");
                        showSchools();
                    } else {
                        showError("تعذر إضافة المؤسسة");
                    }
                })
                .show();
    }

    private void editSchool(long schoolId, String oldName,
                            String oldAddress, String oldPhone) {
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
                            String newName = name.getText().toString().trim();

                            if (newName.isEmpty()) {
                                toast("يرجى إدخال اسم المؤسسة");
                                return;
                            }

                            ContentValues values = new ContentValues();
                            values.put("name", newName);
                            values.put("address",
                                    address.getText().toString().trim());
                            values.put("phone",
                                    phone.getText().toString().trim());

                            int changed = helper.getWritableDatabase().update(
                                    "schools",
                                    values,
                                    "id=?",
                                    new String[]{String.valueOf(schoolId)}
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

    private void confirmDelete(long schoolId, String schoolName) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف المؤسسة")
                .setMessage(
                        "هل تريد حذف مؤسسة \"" + schoolName + "\" نهائياً؟\n\n" +
                        "سيؤدي ذلك إلى حذف المستويات والأفواج والتلاميذ " +
                        "والحصص والسجلات المالية المرتبطة بها."
                )
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (dialog, which) ->
                        verifyIdentity(() -> {
                            int deleted = helper.getWritableDatabase().delete(
                                    "schools",
                                    "id=?",
                                    new String[]{String.valueOf(schoolId)}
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

    // ==============================
    // حوصلة الحصص الجماعية
    // ==============================

    private void showGroupSummary(long schoolId, String schoolName) {
        String[] options = {
                "الحصيلة منذ بداية الاستخدام",
                "حصيلة فترة محددة"
        };

        new AlertDialog.Builder(activity)
                .setTitle("الحصيلة الجماعية - " + schoolName)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showGroupPeriodSummary(schoolId, schoolName, null, null);
                    } else {
                        showGroupPeriodPicker(schoolId, schoolName);
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showGroupPeriodPicker(long schoolId, String schoolName) {
        Calendar start = Calendar.getInstance();
        start.set(Calendar.DAY_OF_MONTH, 1);
        setStartOfDay(start);

        Calendar end = Calendar.getInstance();
        setStartOfDay(end);

        TextView startValue = label(formatDate(start));
        TextView endValue = label(formatDate(end));

        LinearLayout box = formBox();

        box.addView(label("من تاريخ"));
        box.addView(startValue);
        box.addView(actionButton("اختيار تاريخ البداية",
                () -> chooseDate(start, startValue, "تاريخ البداية")));

        box.addView(label("إلى تاريخ"));
        box.addView(endValue);
        box.addView(actionButton("اختيار تاريخ النهاية",
                () -> chooseDate(end, endValue, "تاريخ النهاية")));

        new AlertDialog.Builder(activity)
                .setTitle("تحديد فترة الحصيلة")
                .setView(box)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("عرض الحصيلة", (dialog, which) -> {
                    if (start.after(end)) {
                        toast("تاريخ البداية يجب أن يسبق تاريخ النهاية");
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

    private void chooseDate(Calendar calendar, TextView target, String title) {
        DatePickerDialog picker = new DatePickerDialog(
                activity,
                (view, year, month, day) -> {
                    calendar.set(year, month, day);
                    setStartOfDay(calendar);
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

    private void showGroupPeriodSummary(long schoolId, String schoolName,
                                        String from, String to) {
        Cursor cursor = null;

        try {
            String sql =
                    "SELECT COUNT(*), " +
                    "COALESCE(SUM(gs.present_count),0), " +
                    "COALESCE(SUM(gs.absent_count),0), " +
                    "COALESCE(SUM(gs.present_count * gs.price_per_student),0) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g ON g.id=gs.group_id " +
                    "WHERE g.school_id=?";

            String[] args;

            if (from != null && to != null) {
                sql += " AND gs.session_date>=? AND gs.session_date<=?";
                args = new String[]{
                        String.valueOf(schoolId), from, to
                };
            } else {
                args = new String[]{String.valueOf(schoolId)};
            }

            cursor = helper.getReadableDatabase().rawQuery(sql, args);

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
            content.setPadding(dp(18), dp(16), dp(18), dp(16));

            content.addView(header("الحصيلة الجماعية"));

            content.addView(info("المؤسسة", schoolName));
            content.addView(info(
                    "الفترة",
                    from == null ? "منذ بداية الاستخدام" :
                            from + "  إلى  " + to
            ));

            content.addView(separator());

            content.addView(info("عدد الحصص", String.valueOf(sessions)));
            content.addView(info("مجموع الحضور", String.valueOf(present)));
            content.addView(info("مجموع الغياب", String.valueOf(absent)));

            content.addView(separator());

            TextView totalTitle = label("إجمالي المستحقات");
            totalTitle.setGravity(Gravity.CENTER);

            TextView totalValue = label(money(total));
            totalValue.setTextSize(25);
            totalValue.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            totalValue.setTextColor(green);
            totalValue.setGravity(Gravity.CENTER);

            content.addView(totalTitle);
            content.addView(totalValue);

            new AlertDialog.Builder(activity)
                    .setTitle("الحصيلة المالية والجماعية")
                    .setView(scroll(content))
                    .setPositiveButton("إغلاق", null)
                    .show();

        } catch (Exception e) {
            showError("تعذر حساب الحصيلة الجماعية");
        } finally {
            if (cursor != null) cursor.close();
        }
    }

        // ==============================
    // إدارة المستويات
    // ==============================

    private void showLevels(long schoolId, String schoolName) {
        LinearLayout root = screen();
        root.addView(header("مستويات المؤسسة"));
        root.addView(info("المؤسسة", schoolName));

        Cursor cursor = null;

        try {
            cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT id,name FROM school_levels " +
                    "WHERE school_id=? ORDER BY name",
                    new String[]{String.valueOf(schoolId)}
            );

            if (cursor.moveToFirst()) {
                do {
                    long levelId = cursor.getLong(0);
                    String levelName = cursor.getString(1);
                    root.addView(levelCard(
                            levelId, levelName, schoolId, schoolName
                    ));
                } while (cursor.moveToNext());
            } else {
                root.addView(info(
                        "المستويات",
                        "لا توجد مستويات مضافة بعد"
                ));
            }
        } catch (Exception e) {
            showError("تعذر تحميل المستويات");
        } finally {
            if (cursor != null) cursor.close();
        }

        root.addView(mainButton("إضافة مستوى جديد",
                () -> addLevel(schoolId, schoolName)));

        root.addView(backButton("العودة إلى المؤسسات", this::showSchools));

        activity.setContentView(scroll(root));
    }

    private View levelCard(long levelId, String levelName,
                           long schoolId, String schoolName) {
        LinearLayout card = premiumCard();

        TextView title = label(levelName);
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(navy);

        card.addView(title);
        card.addView(actionButton("فتح الأفواج",
                () -> showGroups(levelName, schoolId, schoolName)));

        card.addView(settingsButton("إعدادات المستوى",
                () -> showLevelSettings(
                        levelId, levelName, schoolId, schoolName
                )));

        return card;
    }

    private void showLevelSettings(long levelId, String levelName,
                                   long schoolId, String schoolName) {
        String[] options = {"تعديل المستوى", "حذف المستوى"};

        new AlertDialog.Builder(activity)
                .setTitle(levelName)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        editLevel(levelId, levelName, schoolId, schoolName);
                    } else {
                        confirmDeleteLevel(
                                levelId, levelName, schoolId, schoolName
                        );
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void addLevel(long schoolId, String schoolName) {
        EditText input = field("اسم المستوى");

        new AlertDialog.Builder(activity)
                .setTitle("إضافة مستوى")
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("يرجى إدخال اسم المستوى");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", name);
                    values.put("created_at",
                            new SimpleDateFormat(
                                    "yyyy-MM-dd HH:mm:ss",
                                    Locale.getDefault()
                            ).format(Calendar.getInstance().getTime()));

                    long result = helper.getWritableDatabase().insert(
                            "school_levels", null, values
                    );

                    if (result != -1) {
                        toast("تمت إضافة المستوى");
                        showLevels(schoolId, schoolName);
                    } else {
                        toast("هذا المستوى موجود مسبقاً أو تعذرت إضافته");
                    }
                })
                .show();
    }

    private void editLevel(long levelId, String oldName,
                           long schoolId, String schoolName) {
        EditText input = field("اسم المستوى");
        input.setText(oldName);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل المستوى")
                .setView(input)
                .setNegativeButton("إلغاء", null)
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

                        int changed = db.update(
                                "school_levels",
                                levelValues,
                                "id=? AND school_id=?",
                                new String[]{
                                        String.valueOf(levelId),
                                        String.valueOf(schoolId)
                                }
                        );

                        if (changed > 0) {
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
                        } else {
                            toast("تعذر العثور على المستوى");
                        }
                    } catch (Exception e) {
                        showError("تعذر تعديل المستوى");
                    } finally {
                        db.endTransaction();
                    }

                    showLevels(schoolId, schoolName);
                })
                .show();
    }

    private void confirmDeleteLevel(long levelId, String levelName,
                                    long schoolId, String schoolName) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف المستوى")
                .setMessage(
                        "هل تريد حذف المستوى \"" + levelName + "\"؟\n\n" +
                        "سيتم حذف جميع الأفواج والحصص والسجلات المالية " +
                        "المرتبطة بهذا المستوى."
                )
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (dialog, which) -> {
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
                        showError("تعذر حذف المستوى");
                    } finally {
                        db.endTransaction();
                    }

                    showLevels(schoolId, schoolName);
                })
                .show();
    }

    // ==============================
    // إدارة الأفواج
    // ==============================

    private void showGroups(String levelName, long schoolId,
                            String schoolName) {
        LinearLayout root = screen();

        root.addView(header("أفواج " + levelName));
        root.addView(info("المؤسسة", schoolName));
        root.addView(info("المستوى", levelName));

        Cursor cursor = null;

        try {
            cursor = helper.getReadableDatabase().rawQuery(
                    "SELECT id,group_name FROM groups_table " +
                    "WHERE school_id=? AND level=? ORDER BY group_name",
                    new String[]{
                            String.valueOf(schoolId),
                            levelName
                    }
            );

            if (cursor.moveToFirst()) {
                do {
                    long groupId = cursor.getLong(0);
                    String groupName = cursor.getString(1);

                    root.addView(groupCard(
                            groupId,
                            groupName,
                            levelName,
                            schoolId,
                            schoolName
                    ));
                } while (cursor.moveToNext());
            } else {
                root.addView(info("الأفواج", "لا توجد أفواج في هذا المستوى"));
            }

        } catch (Exception e) {
            showError("تعذر تحميل الأفواج");
        } finally {
            if (cursor != null) cursor.close();
        }

        root.addView(mainButton("إضافة فوج جديد",
                () -> addGroup(levelName, schoolId, schoolName)));

        root.addView(backButton("العودة إلى المستويات",
                () -> showLevels(schoolId, schoolName)));

        activity.setContentView(scroll(root));
    }

    private View groupCard(long groupId, String groupName,
                           String levelName, long schoolId,
                           String schoolName) {
        LinearLayout card = premiumCard();

        TextView title = label(groupName);
        title.setTextSize(19);
        title.setTextColor(navy);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        card.addView(title);

        card.addView(actionButton("فتح إدارة الفوج",
                () -> openGroup(groupId, groupName)));

        card.addView(settingsButton("إعدادات الفوج",
                () -> showGroupSettings(
                        groupId, groupName, levelName,
                        schoolId, schoolName
                )));

        return card;
    }

    private void showGroupSettings(long groupId, String groupName,
                                   String levelName, long schoolId,
                                   String schoolName) {
        String[] options = {"تعديل اسم الفوج", "حذف الفوج"};

        new AlertDialog.Builder(activity)
                .setTitle(groupName)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        editGroup(
                                groupId, groupName, levelName,
                                schoolId, schoolName
                        );
                    } else {
                        confirmDeleteGroup(
                                groupId, groupName, levelName,
                                schoolId, schoolName
                        );
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void addGroup(String levelName, long schoolId,
                          String schoolName) {
        EditText input = field("اسم الفوج");

        new AlertDialog.Builder(activity)
                .setTitle("إضافة فوج")
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("يرجى إدخال اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", levelName);
                    values.put("group_name", name);
                    values.put("created_at",
                            new SimpleDateFormat(
                                    "yyyy-MM-dd HH:mm:ss",
                                    Locale.getDefault()
                            ).format(Calendar.getInstance().getTime()));

                    long result = helper.getWritableDatabase().insert(
                            "groups_table", null, values
                    );

                    if (result != -1) {
                        toast("تمت إضافة الفوج");
                        showGroups(levelName, schoolId, schoolName);
                    } else {
                        showError("تعذر إضافة الفوج");
                    }
                })
                .show();
    }

    private void editGroup(long groupId, String oldName,
                           String levelName, long schoolId,
                           String schoolName) {
        EditText input = field("اسم الفوج");
        input.setText(oldName);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل الفوج")
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String newName = input.getText().toString().trim();

                    if (newName.isEmpty()) {
                        toast("يرجى إدخال اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("group_name", newName);

                    int changed = helper.getWritableDatabase().update(
                            "groups_table",
                            values,
                            "id=? AND school_id=? AND level=?",
                            new String[]{
                                    String.valueOf(groupId),
                                    String.valueOf(schoolId),
                                    levelName
                            }
                    );

                    if (changed > 0) {
                        toast("تم تعديل اسم الفوج");
                    } else {
                        showError("تعذر تعديل الفوج");
                    }

                    showGroups(levelName, schoolId, schoolName);
                })
                .show();
    }

    private void confirmDeleteGroup(long groupId, String groupName,
                                    String levelName, long schoolId,
                                    String schoolName) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف الفوج")
                .setMessage(
                        "هل تريد حذف الفوج \"" + groupName + "\" نهائياً؟\n\n" +
                        "سيتم حذف الحصص والسجلات المالية المرتبطة به."
                )
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (dialog, which) -> {
                    int deleted = helper.getWritableDatabase().delete(
                            "groups_table",
                            "id=? AND school_id=? AND level=?",
                            new String[]{
                                    String.valueOf(groupId),
                                    String.valueOf(schoolId),
                                    levelName
                            }
                    );

                    if (deleted > 0) {
                        toast("تم حذف الفوج");
                    } else {
                        showError("تعذر حذف الفوج");
                    }

                    showGroups(levelName, schoolId, schoolName);
                })
                .show();
    }

    private void openGroup(long groupId, String groupName) {
        new GroupManager(activity, groupId, groupName).showMenu();
    }
        // ==============================
    // أدوات تصميم الواجهة
    // ==============================

    private LinearLayout screen() {
        LinearLayout root = column();
        root.setBackgroundColor(bg);
        root.setPadding(dp(16), dp(18), dp(16), dp(20));
        return root;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private LinearLayout formBox() {
        LinearLayout box = column();
        box.setPadding(dp(18), dp(12), dp(18), dp(12));
        return box;
    }

    private TextView header(String text) {
        TextView view = label(text);
        view.setTextSize(23);
        view.setTextColor(Color.WHITE);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(16), dp(22), dp(16), dp(22));
        view.setBackground(round(navy, 18));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(16);
        view.setLayoutParams(params);

        return view;
    }

    private LinearLayout premiumCard() {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(round(Color.WHITE, 18));
        card.setElevation(dp(3));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(13);
        card.setLayoutParams(params);

        return card;
    }

    private LinearLayout info(String title, String value) {
        LinearLayout card = column();
        card.setPadding(dp(14), dp(10), dp(14), dp(10));
        card.setBackground(round(Color.WHITE, 13));

        TextView titleView = label(title);
        titleView.setTextColor(Color.GRAY);
        titleView.setTextSize(13);

        TextView valueView = label(value);
        valueView.setTextColor(dark);
        valueView.setTextSize(16);
        valueView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        card.addView(titleView);
        card.addView(valueView);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(9);
        card.setLayoutParams(params);

        return card;
    }

    private View separator() {
        View line = new View(activity);
        line.setBackgroundColor(Color.rgb(225, 230, 240));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
        );
        params.topMargin = dp(12);
        params.bottomMargin = dp(12);
        line.setLayoutParams(params);

        return line;
    }

    private Button actionButton(String text, Runnable action) {
        Button button = new Button(activity);
        button.setText(text);
        button.setTextColor(blue);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setBackground(round(
                Color.rgb(235, 242, 253), 12
        ));
        button.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = dp(7);
        button.setLayoutParams(params);

        return button;
    }

    private Button mainButton(String text, Runnable action) {
        Button button = new Button(activity);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setBackground(round(blue, 14));
        button.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = dp(10);
        params.bottomMargin = dp(8);
        button.setLayoutParams(params);

        return button;
    }

    private Button settingsButton(String text, Runnable action) {
        Button button = new Button(activity);
        button.setText("⚙ " + text);
        button.setTextColor(navy);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setBackground(round(
                Color.rgb(246, 243, 232), 12
        ));
        button.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = dp(7);
        button.setLayoutParams(params);

        return button;
    }

    private Button backButton(String text, Runnable action) {
        Button button = new Button(activity);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setBackground(round(
                Color.rgb(90, 105, 125), 13
        ));
        button.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = dp(12);
        button.setLayoutParams(params);

        return button;
    }

    private EditText field(String hint) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setTextColor(dark);
        input.setHintTextColor(Color.GRAY);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        input.setBackground(round(
                Color.rgb(246, 248, 252), 10
        ));
        input.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(9);
        input.setLayoutParams(params);

        return input;
    }

    private TextView label(String text) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(15);
        view.setTextColor(dark);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setPadding(dp(3), dp(5), dp(3), dp(5));
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return view;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private ScrollView scroll(View content) {
        ScrollView view = new ScrollView(activity);
        view.setFillViewport(true);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        view.addView(content);
        return view;
    }

    private int dp(float value) {
        return (int) (value * activity.getResources()
                .getDisplayMetrics().density + 0.5f);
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

    // ==============================
    // أدوات التاريخ
    // ==============================

    private void setStartOfDay(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    // ==============================
    // البحث
    // ==============================

    public void openSearchSchool() {
        EditText input = field("اسم المؤسسة");

        new AlertDialog.Builder(activity)
                .setTitle("البحث عن مؤسسة")
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("بحث", (dialog, which) -> {
                    String query = input.getText().toString().trim();

                    if (query.isEmpty()) {
                        toast("أدخل اسم المؤسسة");
                        return;
                    }

                    Cursor c = helper.getReadableDatabase().rawQuery(
                            "SELECT id FROM schools WHERE name LIKE ? LIMIT 1",
                            new String[]{"%" + query + "%"}
                    );

                    boolean found = c.moveToFirst();
                    c.close();

                    if (found) {
                        showSchools();
                        toast("تم العثور على المؤسسة");
                    } else {
                        toast("لم يتم العثور على المؤسسة");
                    }
                })
                .show();
    }

    public void openSearchLevel(long schoolId, String schoolName) {
        EditText input = field("اسم المستوى");

        new AlertDialog.Builder(activity)
                .setTitle("البحث عن مستوى")
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("بحث", (dialog, which) -> {
                    String query = input.getText().toString().trim();

                    Cursor c = helper.getReadableDatabase().rawQuery(
                            "SELECT name FROM school_levels " +
                            "WHERE school_id=? AND name LIKE ? LIMIT 1",
                            new String[]{
                                    String.valueOf(schoolId),
                                    "%" + query + "%"
                            }
                    );

                    if (c.moveToFirst()) {
                        String name = c.getString(0);
                        c.close();
                        showGroups(name, schoolId, schoolName);
                    } else {
                        c.close();
                        toast("لم يتم العثور على المستوى");
                    }
                })
                .show();
    }

    public void openSearchGroup(long levelId, String levelName,
                                long schoolId, String schoolName) {
        EditText input = field("اسم الفوج");

        new AlertDialog.Builder(activity)
                .setTitle("البحث عن فوج")
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("بحث", (dialog, which) -> {
                    String query = input.getText().toString().trim();

                    Cursor c = helper.getReadableDatabase().rawQuery(
                            "SELECT id,group_name FROM groups_table " +
                            "WHERE school_id=? AND level=? " +
                            "AND group_name LIKE ? LIMIT 1",
                            new String[]{
                                    String.valueOf(schoolId),
                                    levelName,
                                    "%" + query + "%"
                            }
                    );

                    if (c.moveToFirst()) {
                        long id = c.getLong(0);
                        String name = c.getString(1);
                        c.close();
                        openGroup(id, name);
                    } else {
                        c.close();
                        toast("لم يتم العثور على الفوج");
                    }
                })
                .show();
    }

    public void openSearchGroupSession(long groupId, String groupName) {
        EditText input = field("رقم الحصة أو تاريخها");

        new AlertDialog.Builder(activity)
                .setTitle("البحث عن حصة جماعية")
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("بحث", (dialog, which) -> {
                    String query = input.getText().toString().trim();

                    Cursor c = helper.getReadableDatabase().rawQuery(
                            "SELECT COUNT(*) FROM group_sessions " +
                            "WHERE group_id=? AND " +
                            "(CAST(session_number AS TEXT) LIKE ? " +
                            "OR session_date LIKE ?)",
                            new String[]{
                                    String.valueOf(groupId),
                                    "%" + query + "%",
                                    "%" + query + "%"
                            }
                    );

                    int count = 0;
                    if (c.moveToFirst()) count = c.getInt(0);
                    c.close();

                    if (count > 0) {
                        new AlertDialog.Builder(activity)
                                .setTitle("نتيجة البحث")
                                .setMessage("تم العثور على " + count +
                                        " حصة في الفوج " + groupName)
                                .setPositiveButton("فتح الفوج",
                                        (d, w) -> openGroup(groupId, groupName))
                                .show();
                    } else {
                        toast("لم يتم العثور على الحصة");
                    }
                })
                .show();
    }

    public void openSearchStudent(long schoolId, String schoolName) {
        EditText input = field("اسم التلميذ");

        new AlertDialog.Builder(activity)
                .setTitle("البحث عن تلميذ")
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("بحث", (dialog, which) -> {
                    String query = input.getText().toString().trim();

                    Cursor c = helper.getReadableDatabase().rawQuery(
                            "SELECT COUNT(*) FROM students " +
                            "WHERE school_id=? AND name LIKE ?",
                            new String[]{
                                    String.valueOf(schoolId),
                                    "%" + query + "%"
                            }
                    );

                    int count = 0;
                    if (c.moveToFirst()) count = c.getInt(0);
                    c.close();

                    if (count > 0) {
                        toast("تم العثور على " + count +
                                " تلميذ في " + schoolName);
                    } else {
                        toast("لم يتم العثور على التلميذ");
                    }
                })
                .show();
    }

    public void openSearchIndividualSession(long schoolId,
                                            String schoolName) {
        EditText input = field("اسم التلميذ أو تاريخ الحصة");

        new AlertDialog.Builder(activity)
                .setTitle("البحث عن حصة فردية")
                .setView(input)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("بحث", (dialog, which) -> {
                    String query = input.getText().toString().trim();

                    Cursor c = helper.getReadableDatabase().rawQuery(
                            "SELECT COUNT(*) " +
                            "FROM individual_sessions ins " +
                            "INNER JOIN students s ON s.id=ins.student_id " +
                            "WHERE s.school_id=? AND " +
                            "(s.name LIKE ? OR ins.session_date LIKE ?)",
                            new String[]{
                                    String.valueOf(schoolId),
                                    "%" + query + "%",
                                    "%" + query + "%"
                            }
                    );

                    int count = 0;
                    if (c.moveToFirst()) count = c.getInt(0);
                    c.close();

                    if (count > 0) {
                        toast("تم العثور على " + count +
                                " حصة فردية في " + schoolName);
                    } else {
                        toast("لم يتم العثور على الحصة");
                    }
                })
                .show();
    }

    // ==============================
    // التقارير
    // ==============================

    public void showReports() {
        new AlertDialog.Builder(activity)
                .setTitle("التقارير")
                .setMessage(
                        "يمكنك الوصول إلى الحصائل المالية " +
                        "من صفحة المؤسسة وإدارة الأفواج."
                )
                .setPositiveButton("حسناً", null)
                .show();
    }

}
