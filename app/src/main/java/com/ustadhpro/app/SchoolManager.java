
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
    // المؤسسات
    // =====================================

    public void showSchools() {
        LinearLayout root = screen();
        root.addView(header("إدارة المؤسسات", "🏫"));

        LinearLayout content = column();
        content.setPadding(dp(18),dp(18),dp(18),dp(25));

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

        if (content.getChildCount()==1) {
            TextView empty = label(
                "لا توجد مؤسسات مسجلة حالياً",
                16,dark,false
            );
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

        TextView title = label("🏫   "+name,20,navy,true);
        title.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);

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

        if (address!=null&&!address.isEmpty()) {
            card.addView(info("📍",address));
        }

        if (phone!=null&&!phone.isEmpty()) {
            card.addView(info("☎",phone));
        }

        card.addView(separator());

        card.addView(actionButton(
            "📚","الحصص الجماعية",blue,
            () -> showLevels(id,name)
        ));

        card.addView(actionButton(
            "👤","الحصص الفردية",blue,
            () -> new IndividualManager(activity,id,name).showMenu()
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
            toast("يجب إنشاء كلمة المرور السرية من إعدادات الحماية أولاً");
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
                    toast("تاريخ البداية يجب أن يسبق تاريخ النهاية");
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
                "SELECT COALESCE(SUM(gs.present_count * gs.price_per_student),0) "+
                "FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id "+
                "WHERE g.school_id=? "+groupCondition;

            double groupDue = queryMoney(
                db,groupSql,groupArgs
            );

            String individualCondition = period
                ? " AND ins.session_date>=? AND ins.session_date<=? "
                : "";

            String individualSql =
                "SELECT COALESCE(SUM(ins.amount),0) "+
                "FROM individual_sessions ins "+
                "INNER JOIN students st ON st.id=ins.student_id "+
                "WHERE st.school_id=? "+individualCondition;

            String[] individualArgs = period
                ? new String[]{sid,from,to}
                : new String[]{sid};

            double individualDue = queryMoney(
                db,individualSql,individualArgs
            );

            double totalDue = groupDue+individualDue;

            String sessionsSql =
                "SELECT COUNT(*) FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id "+
                "WHERE g.school_id=? "+groupCondition;

            int groupSessions = queryCount(
                db,sessionsSql,groupArgs
            );

            String attendanceSql =
                "SELECT COALESCE(SUM(gs.present_count),0) "+
                "FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id "+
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
                "SELECT g.id,g.group_name,"+
                "COALESCE(SUM(gs.present_count),0),"+
                "COALESCE(SUM(gs.present_count * gs.price_per_student),0) "+
                "FROM groups_table g "+
                "LEFT JOIN group_sessions gs ON gs.group_id=g.id "+
                (period
                    ? "AND gs.session_date>=? AND gs.session_date<=? "
                    : "")+
                "WHERE g.school_id=? "+
                "GROUP BY g.id,g.group_name "+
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
                    showSchoolFinancialSummary(schoolId,schoolName))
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
        return String.format(Locale.US,"%,.2f دج",value);
    }

    private void addFinancialItem(
            LinearLayout box,String title,String value,int color) {

        LinearLayout item = column();
        item.setPadding(dp(13),dp(10),dp(13),dp(10));

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.WHITE);
        shape.setCornerRadius(dp(15));
        shape.setStroke(dp(1),Color.rgb(225,230,240));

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
        // =====================================
    // حوصلة الحصص الجماعية
    // =====================================

    private void showGroupSummary(long schoolId,String schoolName) {
        String[] options = {
            "كل الأوقات",
            "اختيار فترة محددة"
        };

        new AlertDialog.Builder(activity)
            .setTitle("حوصلة الحصص الجماعية")
            .setItems(options,(d,w) -> {
                if (w==0) {
                    showGroupPeriodSummary(
                        schoolId,schoolName,null,null
                    );
                } else {
                    showGroupPeriodPicker(schoolId,schoolName);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void showGroupPeriodPicker(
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
            .setTitle("تحديد فترة الحصص")
            .setView(box)
            .setPositiveButton("عرض الحصيلة",(d,w) -> {
                if (from.after(to)) {
                    toast("تاريخ البداية يجب أن يسبق تاريخ النهاية");
                    return;
                }

                showGroupPeriodSummary(
                    schoolId,
                    schoolName,
                    formatDate(from),
                    formatDate(to)
                );
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void chooseDate(
            Calendar calendar,TextView target,String prefix) {

        DatePickerDialog picker = new DatePickerDialog(
            activity,
            (view,year,month,day) -> {
                calendar.set(year,month,day);
                setStartOfDay(calendar);

                target.setText(
                    prefix+formatDate(calendar)
                );
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }

    private String formatDate(Calendar calendar) {
        SimpleDateFormat sdf =
            new SimpleDateFormat("yyyy-MM-dd",Locale.US);

        return sdf.format(calendar.getTime());
    }

    private void showGroupPeriodSummary(
            long schoolId,String schoolName,
            String from,String to) {

        try {
            SQLiteDatabase db = helper.getReadableDatabase();

            boolean period = from!=null && to!=null;

            String condition = period
                ? " AND gs.session_date>=? AND gs.session_date<=? "
                : "";

            String sql =
                "SELECT COUNT(*),"+
                "COALESCE(SUM(gs.present_count),0),"+
                "COALESCE(SUM(gs.absent_count),0),"+
                "COALESCE(SUM(gs.present_count * gs.price_per_student),0) "+
                "FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id "+
                "WHERE g.school_id=? "+condition;

            String[] args = period
                ? new String[]{
                    String.valueOf(schoolId),from,to
                }
                : new String[]{
                    String.valueOf(schoolId)
                };

            Cursor c = db.rawQuery(sql,args);

            int sessions = 0;
            int present = 0;
            int absent = 0;
            double income = 0;

            try {
                if (c.moveToFirst()) {
                    sessions = c.getInt(0);
                    present = c.getInt(1);
                    absent = c.getInt(2);
                    income = c.getDouble(3);
                }
            } finally {
                c.close();
            }

            LinearLayout box = column();
            box.setPadding(dp(16),dp(12),dp(16),dp(16));
            box.setBackgroundColor(bg);

            TextView title = label(
                "🏫  "+schoolName,19,navy,true
            );

            title.setPadding(0,dp(8),0,dp(10));
            box.addView(title);

            box.addView(label(
                period
                    ? "📅 من "+from+" إلى "+to
                    : "📅 منذ بداية التسجيل",
                14,dark,true
            ));

            box.addView(separator());

            addFinancialItem(
                box,"عدد الحصص الجماعية",
                String.valueOf(sessions),blue
            );

            addFinancialItem(
                box,"إجمالي الحضور",
                String.valueOf(present),green
            );

            addFinancialItem(
                box,"إجمالي الغياب",
                String.valueOf(absent),red
            );

            addFinancialItem(
                box,"إجمالي المداخيل",
                money(income),blue
            );

            new AlertDialog.Builder(activity)
                .setTitle("حوصلة الحصص الجماعية")
                .setView(scroll(box))
                .setPositiveButton("إغلاق",null)
                .setNeutralButton("تغيير الفترة",(d,w) ->
                    showGroupSummary(schoolId,schoolName))
                .show();

        } catch (Exception e) {
            showError("تعذر عرض حوصلة الحصص",e);
        }
    }

    // =====================================
    // إضافة مؤسسة
    // =====================================

    private void addSchool() {
        LinearLayout box = formBox();

        EditText name = field("اسم المؤسسة");
        EditText address = field("عنوان المؤسسة");
        EditText phone = field("رقم الهاتف");

        box.addView(label("اسم المؤسسة",14,dark,true));
        box.addView(name);

        box.addView(label("العنوان",14,dark,true));
        box.addView(address);

        box.addView(label("رقم الهاتف",14,dark,true));
        box.addView(phone);

        new AlertDialog.Builder(activity)
            .setTitle("إضافة مؤسسة جديدة")
            .setView(box)
            .setPositiveButton("حفظ",(d,w) -> {
                String n = name.getText().toString().trim();
                String a = address.getText().toString().trim();
                String p = phone.getText().toString().trim();

                if (n.isEmpty()) {
                    toast("يرجى إدخال اسم المؤسسة");
                    return;
                }

                try {
                    ContentValues values = new ContentValues();
                    values.put("name",n);
                    values.put("address",a);
                    values.put("phone",p);

                    long result = helper.getWritableDatabase()
                        .insert("schools",null,values);

                    if (result==-1) {
                        toast("تعذرت إضافة المؤسسة");
                    } else {
                        toast("تمت إضافة المؤسسة بنجاح");
                        showSchools();
                    }

                } catch (Exception e) {
                    showError("تعذرت إضافة المؤسسة",e);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    // =====================================
    // تعديل مؤسسة
    // =====================================

    private void editSchool(
            long id,String oldName,
            String oldAddress,String oldPhone) {

        LinearLayout box = formBox();

        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        name.setText(oldName);
        address.setText(oldAddress==null?"":oldAddress);
        phone.setText(oldPhone==null?"":oldPhone);

        box.addView(label("اسم المؤسسة",14,dark,true));
        box.addView(name);

        box.addView(label("العنوان",14,dark,true));
        box.addView(address);

        box.addView(label("رقم الهاتف",14,dark,true));
        box.addView(phone);

        new AlertDialog.Builder(activity)
            .setTitle("تعديل بيانات المؤسسة")
            .setView(box)
            .setPositiveButton("حفظ التعديلات",(d,w) -> {
                String n = name.getText().toString().trim();

                if (n.isEmpty()) {
                    toast("اسم المؤسسة مطلوب");
                    return;
                }

                try {
                    ContentValues values = new ContentValues();
                    values.put("name",n);
                    values.put(
                        "address",
                        address.getText().toString().trim()
                    );
                    values.put(
                        "phone",
                        phone.getText().toString().trim()
                    );

                    int changed = helper.getWritableDatabase()
                        .update(
                            "schools",
                            values,
                            "id=?",
                            new String[]{String.valueOf(id)}
                        );

                    if (changed>0) {
                        toast("تم تحديث بيانات المؤسسة");
                        showSchools();
                    } else {
                        toast("لم يتم العثور على المؤسسة");
                    }

                } catch (Exception e) {
                    showError("تعذر تعديل المؤسسة",e);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    // =====================================
    // تأكيد حذف مؤسسة
    // =====================================

    private void confirmDelete(long id,String name) {
        new AlertDialog.Builder(activity)
            .setTitle("حذف المؤسسة")
            .setMessage(
                "هل أنت متأكد من حذف المؤسسة:\n"+
                name+
                "\n\nسيؤدي ذلك إلى حذف البيانات المرتبطة بها، "+
                "بما فيها المستويات والأفواج والطلاب والحصص "+
                "والسجلات المالية.\n\nهذا الإجراء نهائي."
            )
            .setPositiveButton("حذف نهائياً",(d,w) -> {
                try {
                    int deleted = helper.getWritableDatabase()
                        .delete(
                            "schools",
                            "id=?",
                            new String[]{String.valueOf(id)}
                        );

                    if (deleted>0) {
                        toast("تم حذف المؤسسة");
                        showSchools();
                    } else {
                        toast("تعذر العثور على المؤسسة");
                    }

                } catch (Exception e) {
                    showError("تعذر حذف المؤسسة",e);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }
        // =====================================
    // إدارة المستويات
    // =====================================

    private void showLevels(long schoolId,String schoolName) {
        LinearLayout root = screen();

        root.addView(header("المستويات الدراسية", "📚"));

        LinearLayout content = column();
        content.setPadding(dp(18),dp(18),dp(18),dp(25));

        TextView school = label(
            "🏫  "+schoolName,18,navy,true
        );
        school.setPadding(0,0,0,dp(12));
        content.addView(school);

        Button add = mainButton("＋   إضافة مستوى");
        add.setOnClickListener(v -> addLevel(schoolId,schoolName));
        content.addView(add);

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,name FROM levels WHERE school_id=? ORDER BY name",
            new String[]{String.valueOf(schoolId)}
        );

        try {
            while (c.moveToNext()) {
                content.addView(levelCard(
                    c.getLong(0),
                    c.getString(1),
                    schoolId,
                    schoolName
                ));
            }
        } finally {
            c.close();
        }

        if (content.getChildCount()==2) {
            TextView empty = label(
                "لا توجد مستويات مسجلة",
                15,dark,false
            );
            empty.setPadding(0,dp(30),0,dp(30));
            content.addView(empty);
        }

        root.addView(
            scroll(content),
            new LinearLayout.LayoutParams(-1,0,1)
        );

        root.addView(backButton("العودة إلى المؤسسات",this::showSchools));

        activity.setContentView(root);
    }

    private View levelCard(
            long levelId,String levelName,
            long schoolId,String schoolName) {

        LinearLayout card = premiumCard();

        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = label(
            "📚  "+levelName,19,navy,true
        );
        title.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);

        row.addView(
            title,
            new LinearLayout.LayoutParams(0,dp(52),1)
        );

        Button settings = settingsButton();
        row.addView(
            settings,
            new LinearLayout.LayoutParams(dp(52),dp(48))
        );

        settings.setOnClickListener(v ->
            showLevelSettings(
                levelId,levelName,schoolId,schoolName
            )
        );

        card.addView(row);
        card.addView(separator());

        card.addView(actionButton(
            "👥","إدارة الأفواج",blue,
            () -> showGroups(
                levelId,levelName,schoolId,schoolName
            )
        ));

        return card;
    }

    private void showLevelSettings(
            long levelId,String levelName,
            long schoolId,String schoolName) {

        String[] options = {
            "✎   تعديل اسم المستوى",
            "⌫   حذف المستوى"
        };

        new AlertDialog.Builder(activity)
            .setTitle("إعدادات المستوى")
            .setItems(options,(d,w) -> {
                if (w==0) {
                    editLevel(
                        levelId,levelName,schoolId,schoolName
                    );
                } else {
                    confirmDeleteLevel(
                        levelId,levelName,schoolId,schoolName
                    );
                }
            })
            .setNegativeButton("إغلاق",null)
            .show();
    }

    private void addLevel(long schoolId,String schoolName) {
        EditText input = field("اسم المستوى");

        new AlertDialog.Builder(activity)
            .setTitle("إضافة مستوى جديد")
            .setView(input)
            .setPositiveButton("حفظ",(d,w) -> {
                String name = input.getText().toString().trim();

                if (name.isEmpty()) {
                    toast("يرجى إدخال اسم المستوى");
                    return;
                }

                try {
                    ContentValues values = new ContentValues();
                    values.put("school_id",schoolId);
                    values.put("name",name);

                    long result = helper.getWritableDatabase()
                        .insert("levels",null,values);

                    if (result==-1) {
                        toast("تعذرت إضافة المستوى");
                    } else {
                        toast("تمت إضافة المستوى");
                        showLevels(schoolId,schoolName);
                    }

                } catch (Exception e) {
                    showError("تعذرت إضافة المستوى",e);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void editLevel(
            long levelId,String oldName,
            long schoolId,String schoolName) {

        EditText input = field("اسم المستوى");
        input.setText(oldName);

        new AlertDialog.Builder(activity)
            .setTitle("تعديل المستوى")
            .setView(input)
            .setPositiveButton("حفظ",(d,w) -> {
                String name = input.getText().toString().trim();

                if (name.isEmpty()) {
                    toast("اسم المستوى مطلوب");
                    return;
                }

                try {
                    ContentValues values = new ContentValues();
                    values.put("name",name);

                    helper.getWritableDatabase().update(
                        "levels",
                        values,
                        "id=?",
                        new String[]{String.valueOf(levelId)}
                    );

                    toast("تم تعديل المستوى");
                    showLevels(schoolId,schoolName);

                } catch (Exception e) {
                    showError("تعذر تعديل المستوى",e);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void confirmDeleteLevel(
            long levelId,String levelName,
            long schoolId,String schoolName) {

        new AlertDialog.Builder(activity)
            .setTitle("حذف المستوى")
            .setMessage(
                "هل تريد حذف المستوى: "+levelName+
                "؟\n\nقد يؤدي ذلك إلى حذف الأفواج والبيانات المرتبطة به."
            )
            .setPositiveButton("حذف",(d,w) -> {
                try {
                    helper.getWritableDatabase().delete(
                        "levels",
                        "id=?",
                        new String[]{String.valueOf(levelId)}
                    );

                    toast("تم حذف المستوى");
                    showLevels(schoolId,schoolName);

                } catch (Exception e) {
                    showError("تعذر حذف المستوى",e);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    // =====================================
    // إدارة الأفواج
    // =====================================

    private void showGroups(
            long levelId,String levelName,
            long schoolId,String schoolName) {

        LinearLayout root = screen();

        root.addView(header("إدارة الأفواج", "👥"));

        LinearLayout content = column();
        content.setPadding(dp(18),dp(18),dp(18),dp(25));

        TextView info = label(
            "🏫 "+schoolName+"\n📚 "+levelName,
            16,navy,true
        );
        info.setPadding(0,0,0,dp(15));
        content.addView(info);

        Button add = mainButton("＋   إضافة فوج");
        add.setOnClickListener(v ->
            addGroup(levelId,levelName,schoolId,schoolName)
        );
        content.addView(add);

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,group_name FROM groups_table "+
            "WHERE level_id=? ORDER BY group_name",
            new String[]{String.valueOf(levelId)}
        );

        try {
            while (c.moveToNext()) {
                content.addView(groupCard(
                    c.getLong(0),
                    c.getString(1),
                    levelId,levelName,
                    schoolId,schoolName
                ));
            }
        } finally {
            c.close();
        }

        if (content.getChildCount()==2) {
            TextView empty = label(
                "لا توجد أفواج في هذا المستوى",
                15,dark,false
            );
            empty.setPadding(0,dp(30),0,dp(30));
            content.addView(empty);
        }

        root.addView(
            scroll(content),
            new LinearLayout.LayoutParams(-1,0,1)
        );

        root.addView(backButton(
            "العودة إلى المستويات",
            () -> showLevels(schoolId,schoolName)
        ));

        activity.setContentView(root);
    }

    private View groupCard(
            long groupId,String groupName,
            long levelId,String levelName,
            long schoolId,String schoolName) {

        LinearLayout card = premiumCard();

        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = label(
            "👥  "+groupName,19,navy,true
        );
        title.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);

        row.addView(
            title,
            new LinearLayout.LayoutParams(0,dp(52),1)
        );

        Button settings = settingsButton();

        row.addView(
            settings,
            new LinearLayout.LayoutParams(dp(52),dp(48))
        );

        settings.setOnClickListener(v ->
            showGroupSettings(
                groupId,groupName,
                levelId,levelName,
                schoolId,schoolName
            )
        );

        card.addView(row);
        card.addView(separator());

        card.addView(actionButton(
            "📖","إدارة الحصص",blue,
            () -> openGroup(groupId,groupName)
        ));

        return card;
    }

    private void showGroupSettings(
            long groupId,String groupName,
            long levelId,String levelName,
            long schoolId,String schoolName) {

        String[] options = {
            "✎   تعديل اسم الفوج",
            "⌫   حذف الفوج"
        };

        new AlertDialog.Builder(activity)
            .setTitle("إعدادات الفوج")
            .setItems(options,(d,w) -> {
                if (w==0) {
                    editGroup(
                        groupId,groupName,
                        levelId,levelName,
                        schoolId,schoolName
                    );
                } else {
                    confirmDeleteGroup(
                        groupId,groupName,
                        levelId,levelName,
                        schoolId,schoolName
                    );
                }
            })
            .setNegativeButton("إغلاق",null)
            .show();
    }

    private void addGroup(
            long levelId,String levelName,
            long schoolId,String schoolName) {

        EditText input = field("اسم الفوج");

        new AlertDialog.Builder(activity)
            .setTitle("إضافة فوج جديد")
            .setView(input)
            .setPositiveButton("حفظ",(d,w) -> {
                String name = input.getText().toString().trim();

                if (name.isEmpty()) {
                    toast("يرجى إدخال اسم الفوج");
                    return;
                }

                try {
                    ContentValues values = new ContentValues();
                    values.put("level_id",levelId);
                    values.put("school_id",schoolId);
                    values.put("group_name",name);

                    long result = helper.getWritableDatabase()
                        .insert("groups_table",null,values);

                    if (result==-1) {
                        toast("تعذرت إضافة الفوج");
                    } else {
                        toast("تمت إضافة الفوج");
                        showGroups(
                            levelId,levelName,schoolId,schoolName
                        );
                    }

                } catch (Exception e) {
                    showError("تعذرت إضافة الفوج",e);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void editGroup(
            long groupId,String oldName,
            long levelId,String levelName,
            long schoolId,String schoolName) {

        EditText input = field("اسم الفوج");
        input.setText(oldName);

        new AlertDialog.Builder(activity)
            .setTitle("تعديل الفوج")
            .setView(input)
            .setPositiveButton("حفظ",(d,w) -> {
                String name = input.getText().toString().trim();

                if (name.isEmpty()) {
                    toast("اسم الفوج مطلوب");
                    return;
                }

                try {
                    ContentValues values = new ContentValues();
                    values.put("group_name",name);

                    helper.getWritableDatabase().update(
                        "groups_table",
                        values,
                        "id=?",
                        new String[]{String.valueOf(groupId)}
                    );

                    toast("تم تعديل الفوج");
                    showGroups(
                        levelId,levelName,schoolId,schoolName
                    );

                } catch (Exception e) {
                    showError("تعذر تعديل الفوج",e);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void confirmDeleteGroup(
            long groupId,String groupName,
            long levelId,String levelName,
            long schoolId,String schoolName) {

        new AlertDialog.Builder(activity)
            .setTitle("حذف الفوج")
            .setMessage(
                "هل تريد حذف الفوج: "+groupName+
                "؟\n\nسيتم حذف الحصص والسجلات المرتبطة به."
            )
            .setPositiveButton("حذف",(d,w) -> {
                try {
                    helper.getWritableDatabase().delete(
                        "groups_table",
                        "id=?",
                        new String[]{String.valueOf(groupId)}
                    );

                    toast("تم حذف الفوج");
                    showGroups(
                        levelId,levelName,schoolId,schoolName
                    );

                } catch (Exception e) {
                    showError("تعذر حذف الفوج",e);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void openGroup(long groupId,String groupName) {
        new GroupManager(
            activity,
            groupId,
            groupName
        ).showMenu();
    }
        // =====================================
    // أدوات بناء الواجهة
    // =====================================

    private LinearLayout screen() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(bg);
        return root;
    }

    private LinearLayout column() {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return box;
    }

    private LinearLayout formBox() {
        LinearLayout box = column();
        box.setPadding(dp(18),dp(12),dp(18),dp(12));
        return box;
    }

    private View header(String title,String icon) {
        LinearLayout box = column();
        box.setPadding(dp(20),dp(20),dp(20),dp(20));
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(round(navy,0,0));

        TextView text = label(
            icon+"   "+title,22,Color.WHITE,true
        );
        text.setGravity(Gravity.CENTER);
        box.addView(text);

        return box;
    }

    private LinearLayout premiumCard() {
        LinearLayout card = column();
        card.setPadding(dp(15),dp(12),dp(15),dp(12));
        card.setBackground(round(Color.WHITE,20,gold));
        card.setElevation(dp(3));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1,-2);

        p.setMargins(0,0,0,dp(14));
        card.setLayoutParams(p);

        return card;
    }

    private TextView info(String icon,String value) {
        TextView text = label(
            icon+"  "+value,14,dark,false
        );
        text.setGravity(Gravity.RIGHT);
        text.setPadding(0,dp(4),0,dp(4));
        return text;
    }

    private View separator() {
        View line = new View(activity);
        line.setBackgroundColor(
            Color.rgb(225,230,240)
        );

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1,dp(1));

        p.setMargins(0,dp(9),0,dp(9));
        line.setLayoutParams(p);

        return line;
    }

    private View actionButton(
            String icon,String title,int color,Runnable action) {

        LinearLayout button = new LinearLayout(activity);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setOrientation(LinearLayout.HORIZONTAL);
        button.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        button.setPadding(dp(13),dp(12),dp(13),dp(12));
        button.setBackground(round(
            Color.rgb(245,247,252),14,Color.rgb(230,235,245)
        ));

        TextView symbol = label(icon,20,color,true);
        button.addView(symbol);

        TextView text = label(title,15,color,true);
        text.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams textParams =
            new LinearLayout.LayoutParams(0,-2,1);

        textParams.setMargins(dp(10),0,0,0);
        button.addView(text,textParams);

        TextView arrow = label("‹",25,color,true);
        button.addView(arrow);

        button.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1,-2);

        p.setMargins(0,dp(4),0,dp(4));
        button.setLayoutParams(p);

        return button;
    }

    private Button mainButton(String text) {
        Button button = new Button(activity);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(16);
        button.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        button.setAllCaps(false);
        button.setBackground(round(blue,15,blue));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1,dp(52));

        p.setMargins(0,0,0,dp(15));
        button.setLayoutParams(p);

        return button;
    }

    private Button settingsButton() {
        Button button = new Button(activity);
        button.setText("⚙");
        button.setTextSize(21);
        button.setTextColor(navy);
        button.setAllCaps(false);
        button.setPadding(0,0,0,0);
        button.setBackground(round(
            Color.rgb(241,245,252),14,gold
        ));
        return button;
    }

    private Button backButton(String text,Runnable action) {
        Button button = new Button(activity);
        button.setText("‹   "+text);
        button.setTextColor(navy);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setBackgroundColor(Color.WHITE);
        button.setOnClickListener(v -> action.run());

        return button;
    }

    private EditText field(String hint) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setTextColor(dark);
        input.setHintTextColor(
            Color.rgb(145,153,168)
        );
        input.setPadding(
            dp(12),dp(10),dp(12),dp(10)
        );
        input.setBackground(round(
            Color.WHITE,12,Color.rgb(215,222,235)
        ));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1,dp(52));

        p.setMargins(0,dp(5),0,dp(12));
        input.setLayoutParams(p);

        return input;
    }

    private TextView label(
            String text,int size,int color,boolean bold) {

        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);

        if (bold) {
            view.setTypeface(
                Typeface.DEFAULT,Typeface.BOLD
            );
        }

        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return view;
    }

    private GradientDrawable round(
            int color,int radius,int strokeColor) {

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));

        if (strokeColor!=0) {
            shape.setStroke(dp(1),strokeColor);
        }

        return shape;
    }

    private ScrollView scroll(View child) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(child);
        return scroll;
    }

    private int dp(float value) {
        return (int)(
            value*activity.getResources()
                .getDisplayMetrics().density+0.5f
        );
    }

    private void toast(String message) {
        Toast.makeText(
            activity,message,Toast.LENGTH_SHORT
        ).show();
    }

    private void showError(String message,Exception error) {
        error.printStackTrace();

        new AlertDialog.Builder(activity)
            .setTitle("تنبيه")
            .setMessage(
                message+"\n\n"+error.getMessage()
            )
            .setPositiveButton("حسناً",null)
            .show();
    }

    // =====================================
    // البحث
    // =====================================

    public void openSearchSchool() {
        showSchools();
    }

    public void openSearchLevel(
            long schoolId,String schoolName) {
        showLevels(schoolId,schoolName);
    }

    public void openSearchGroup(
            long levelId,String levelName,
            long schoolId,String schoolName) {

        showGroups(
            levelId,levelName,schoolId,schoolName
        );
    }

    public void openSearchGroupSession(
            long groupId,String groupName) {

        openGroup(groupId,groupName);
    }

    public void openSearchStudent(
            long schoolId,String schoolName) {

        new IndividualManager(
            activity,schoolId,schoolName
        ).showMenu();
    }

    public void openSearchIndividualSession(
            long schoolId,String schoolName) {

        new IndividualManager(
            activity,schoolId,schoolName
        ).showMenu();
    }

    // =====================================
    // التقارير
    // =====================================

    public void showReports() {
        new AlertDialog.Builder(activity)
            .setTitle("التقارير")
            .setMessage(
                "يمكنك الوصول إلى التقارير والتصدير "+
                "من إعدادات التطبيق."
            )
            .setPositiveButton("حسناً",null)
            .show();
    }

    // =====================================
    // أدوات التاريخ
    // =====================================

    private void setStartOfDay(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY,0);
        calendar.set(Calendar.MINUTE,0);
        calendar.set(Calendar.SECOND,0);
        calendar.set(Calendar.MILLISECOND,0);
    }

}
