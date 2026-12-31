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
        content.setPadding(dp(18),dp(18),dp(18),dp(25));

        Button add = mainButton("＋   إضافة مؤسسة");
        add.setOnClickListener(v -> addSchool());
        content.addView(add);

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,name,address,phone FROM schools ORDER BY name",null);

        try {
            while (c.moveToNext()) {
                content.addView(schoolCard(
                    c.getLong(0),c.getString(1),
                    c.getString(2),c.getString(3)));
            }
        } finally {
            c.close();
        }

        if (content.getChildCount()==1) {
            TextView empty = label("لا توجد مؤسسات مسجلة حالياً",16,dark,false);
            empty.setPadding(0,dp(35),0,dp(35));
            content.addView(empty);
        }

        root.addView(scroll(content),new LinearLayout.LayoutParams(-1,0,1));
        activity.setContentView(root);
    }

    private View schoolCard(long id,String name,String address,String phone) {
        LinearLayout card = premiumCard();
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = label("🏫   "+name,20,navy,true);
        title.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        row.addView(title,new LinearLayout.LayoutParams(0,dp(55),1));

        Button settings = settingsButton();
        row.addView(settings,new LinearLayout.LayoutParams(dp(52),dp(48)));
        settings.setOnClickListener(v ->
            showSchoolSettings(id,name,address,phone));

        card.addView(row);

        if (address!=null&&!address.isEmpty()) card.addView(info("📍",address));
        if (phone!=null&&!phone.isEmpty()) card.addView(info("☎",phone));

        card.addView(separator());

        card.addView(actionButton("📚","الحصص الجماعية",blue,
            () -> showLevels(id,name)));

        card.addView(actionButton("👤","الحصص الفردية",blue,
            () -> new IndividualManager(activity,id,name).showMenu()));

        card.addView(actionButton("💰","الحصيلة المالية للمؤسسة",green,
            () -> showSchoolFinancialSummary(id,name)));

        return card;
    }

    private void showSchoolSettings(long id,String name,String address,String phone) {
        String[] options={"✎   تعديل بيانات المؤسسة","⌫   حذف المؤسسة"};

        new AlertDialog.Builder(activity)
            .setTitle("إعدادات المؤسسة")
            .setItems(options,(d,w) -> {
                if (w==0) requirePin(() -> editSchool(id,name,address,phone));
                else requirePin(() -> confirmDelete(id,name));
            })
            .setNegativeButton("إغلاق",null)
            .show();
    }

    // =====================================
    // الحصيلة المالية للمؤسسة
    // =====================================

    private void showSchoolFinancialSummary(long schoolId,String schoolName) {
        String[] options = {
            "كل الأوقات",
            "اختيار فترة محددة"
        };

        new AlertDialog.Builder(activity)
            .setTitle("اختيار فترة الحصيلة")
            .setItems(options,(dialog,which) -> {
                if(which==0) {
                    displaySchoolFinancialSummary(
                        schoolId,schoolName,null,null);
                } else {
                    showSchoolFinancialPeriodPicker(schoolId,schoolName);
                }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void showSchoolFinancialPeriodPicker(
            long schoolId,String schoolName) {

        final Calendar from=Calendar.getInstance();
        final Calendar to=Calendar.getInstance();

        LinearLayout box=column();
        box.setPadding(dp(18),dp(12),dp(18),dp(12));

        TextView fromText=label(
            "من تاريخ: "+formatDate(from),16,navy,true);

        TextView toText=label(
            "إلى تاريخ: "+formatDate(to),16,navy,true);

        fromText.setPadding(0,dp(12),0,dp(12));
        toText.setPadding(0,dp(12),0,dp(12));

        box.addView(actionButton("📅","اختيار تاريخ البداية",blue,
            () -> chooseDate(from,fromText,"من تاريخ: ")));

        box.addView(fromText);

        box.addView(actionButton("📅","اختيار تاريخ النهاية",blue,
            () -> chooseDate(to,toText,"إلى تاريخ: ")));

        box.addView(toText);

        new AlertDialog.Builder(activity)
            .setTitle("تحديد فترة الحصيلة")
            .setView(box)
            .setPositiveButton("عرض الحصيلة",(d,w) -> {
                if(from.after(to)) {
                    toast("تاريخ البداية يجب أن يسبق تاريخ النهاية");
                    return;
                }

                displaySchoolFinancialSummary(
                    schoolId,schoolName,
                    formatDate(from),formatDate(to));
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }
        private void displaySchoolFinancialSummary(
            long schoolId,String schoolName,
            String from,String to) {

        try {
            SQLiteDatabase db=helper.getReadableDatabase();

            String sid=String.valueOf(schoolId);

            boolean period=from!=null && to!=null;

            String groupCondition=period
                ? " AND gs.session_date>=? AND gs.session_date<=? "
                : "";

            String[] groupArgs=period
                ? new String[]{sid,from,to}
                : new String[]{sid};

            // مستحقات الحصص الجماعية
            String groupSql=
                "SELECT COALESCE(SUM(gs.present_count * gs.price_per_student),0) "+
                "FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id "+
                "WHERE g.school_id=? "+groupCondition;

            double groupDue=queryMoney(db,groupSql,groupArgs);

            // مستحقات الحصص الفردية
            String individualCondition=period
                ? " AND ins.session_date>=? AND ins.session_date<=? "
                : "";

            String individualSql=
                "SELECT COALESCE(SUM(ins.amount),0) "+
                "FROM individual_sessions ins "+
                "INNER JOIN students st ON st.id=ins.student_id "+
                "WHERE st.school_id=? "+individualCondition;

            String[] individualArgs=period
                ? new String[]{sid,from,to}
                : new String[]{sid};

            double individualDue=queryMoney(
                db,individualSql,individualArgs);

            double totalDue=groupDue+individualDue;

            // عدد الحصص الجماعية
            String sessionsSql=
                "SELECT COUNT(*) FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id "+
                "WHERE g.school_id=? "+groupCondition;

            int groupSessions=queryCount(
                db,sessionsSql,groupArgs);

            // عدد الحصص الفردية
            String individualSessionsSql=
                "SELECT COUNT(*) "+
                "FROM individual_sessions ins "+
                "INNER JOIN students st ON st.id=ins.student_id "+
                "WHERE st.school_id=? "+individualCondition;

            int individualSessions=queryCount(
                db,individualSessionsSql,individualArgs);

            // إجمالي الحضور في الحصص الجماعية
            String attendanceSql=
                "SELECT COALESCE(SUM(gs.present_count),0) "+
                "FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id "+
                "WHERE g.school_id=? "+groupCondition;

            int totalAttendance=queryCount(
                db,attendanceSql,groupArgs);

            // =====================================
            // بناء واجهة التقرير
            // =====================================

            LinearLayout box=column();
            box.setPadding(dp(16),dp(12),dp(16),dp(16));
            box.setBackgroundColor(bg);

            TextView school=label(
                "🏫  "+schoolName,19,navy,true);

            school.setPadding(0,dp(8),0,dp(10));
            box.addView(school);

            TextView periodText=label(
                period
                    ? "📅 من "+from+" إلى "+to
                    : "📅 الحصيلة الإجمالية منذ بداية التسجيل",
                14,dark,true);

            periodText.setPadding(0,0,0,dp(12));
            box.addView(periodText);

            box.addView(separator());

            // المستحقات
            addFinancialItem(
                box,"إجمالي المستحقات",
                money(totalDue),blue);
            
            addFinancialItem(
                box,"مستحقات الحصص الفردية",
                money(individualDue),blue);

            addFinancialItem(
                box,"مستحقات الحصص الجماعية",
                money(groupDue),blue);

            box.addView(separator());

            // إحصائيات الحصص

            addFinancialItem(
                box,"عدد الحصص الفردية",
                String.valueOf(individualSessions),blue);
            
            addFinancialItem(
                box,"عدد الحصص الجماعية",
                String.valueOf(groupSessions),navy);

            addFinancialItem(
                box," إجمالي عدد الحضور في الحصص الجماعية",
                String.valueOf(totalAttendance),green);

            box.addView(separator());

            // =====================================
            // تفاصيل كل فوج
            // =====================================

            TextView groupsTitle=label(
                "👥 تفاصيل الحضور ومداخيل كل فوج",
                18,navy,true);

            groupsTitle.setGravity(Gravity.RIGHT);
            groupsTitle.setPadding(0,dp(10),0,dp(10));
            box.addView(groupsTitle);

            String groupDetailsSql=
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

            String[] detailsArgs=period
                ? new String[]{from,to,sid}
                : new String[]{sid};

            Cursor c=db.rawQuery(groupDetailsSql,detailsArgs);

            try {
                if(c.getCount()==0) {
                    TextView empty=label(
                        "لا توجد أفواج مسجلة في هذه المؤسسة",
                        15,dark,false);

                    empty.setPadding(0,dp(15),0,dp(15));
                    box.addView(empty);
                }

                while(c.moveToNext()) {
                    String groupName=c.getString(1);
                    int attendance=c.getInt(2);
                    double income=c.getDouble(3);

                    LinearLayout groupCard=column();
                    groupCard.setPadding(
                        dp(13),dp(12),dp(13),dp(12));

                    GradientDrawable shape=new GradientDrawable();
                    shape.setColor(Color.WHITE);
                    shape.setCornerRadius(dp(17));
                    shape.setStroke(dp(1),gold);

                    groupCard.setBackground(shape);
                    groupCard.setElevation(dp(2));

                    TextView name=label(
                        "👥  "+groupName,17,navy,true);

                    name.setGravity(Gravity.RIGHT);
                    groupCard.addView(name);

                    addFinancialItem(
                        groupCard,
                        "مجموع الحضور في جميع حصص الفوج",
                        String.valueOf(attendance),green);

                    addFinancialItem(
                        groupCard,
                        "مداخيل الفوج خلال الفترة",
                        money(income),blue);

                    LinearLayout.LayoutParams p=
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

        } catch(Exception e) {
            showError("تعذر عرض الحصيلة",e);
        }
    }    private double queryMoney(
            SQLiteDatabase db,String sql,String[] args) {

        Cursor c=db.rawQuery(sql,args);

        try {
            return c.moveToFirst()?c.getDouble(0):0;
        } finally {
            c.close();
        }
    }

    private int queryCount(
            SQLiteDatabase db,String sql,String[] args) {

        Cursor c=db.rawQuery(sql,args);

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

        LinearLayout item=column();
        item.setPadding(dp(13),dp(10),dp(13),dp(10));

        GradientDrawable shape=new GradientDrawable();
        shape.setColor(Color.WHITE);
        shape.setCornerRadius(dp(15));
        shape.setStroke(dp(1),Color.rgb(225,230,240));

        item.setBackground(shape);
        item.setElevation(dp(2));

        TextView t=label(title,14,dark,false);
        t.setGravity(Gravity.RIGHT);
        item.addView(t);

        TextView v=label(value,19,color,true);
        v.setGravity(Gravity.RIGHT);
        item.addView(v);

        LinearLayout.LayoutParams p=
            new LinearLayout.LayoutParams(-1,-2);

        p.setMargins(0,dp(5),0,dp(5));
        box.addView(item,p);
    }

    // =====================================
    // حوصلة الحصص الجماعية
    // =====================================

    private void showGroupSummary(long schoolId,String schoolName) {
        try {
            SQLiteDatabase db=helper.getReadableDatabase();
            String sid=String.valueOf(schoolId);

            int groups=queryCount(db,
                "SELECT COUNT(*) FROM groups_table WHERE school_id=?",
                new String[]{sid});

            int sessions=queryCount(db,
                "SELECT COUNT(*) FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id WHERE g.school_id=?",
                new String[]{sid});

            int attendance=queryCount(db,
                "SELECT COALESCE(SUM(gs.present_count),0) FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id WHERE g.school_id=?",
                new String[]{sid});

            LinearLayout box=column();
            box.setPadding(dp(16),dp(12),dp(16),dp(15));
            box.setBackgroundColor(bg);
            box.addView(label("🏫 "+schoolName,19,navy,true));
            box.addView(separator());

            addFinancialItem(box,"إجمالي الأفواج المسجلة",String.valueOf(groups),blue);
            addFinancialItem(box,"إجمالي الحصص الجماعية",String.valueOf(sessions),green);
            addFinancialItem(box,"إجمالي الحضور",String.valueOf(attendance),navy);

            box.addView(separator());

            TextView title=label("📅 حوصلة فترة محددة",18,navy,true);
            title.setPadding(0,dp(10),0,dp(10));
            box.addView(title);

            box.addView(actionButton("📊","اختيار الفترة وعرض الحوصلة",blue,
                () -> showGroupPeriodPicker(schoolId,schoolName)));

            new AlertDialog.Builder(activity)
                .setTitle("حوصلة الحصص الجماعية")
                .setView(scroll(box))
                .setPositiveButton("إغلاق",null)
                .show();

        } catch(Exception e) {
            showError("تعذر عرض الحوصلة",e);
        }
    }

    private void showGroupPeriodPicker(long schoolId,String schoolName) {
        Calendar from=Calendar.getInstance(),to=Calendar.getInstance();

        LinearLayout box=column();
        box.setPadding(dp(18),dp(12),dp(18),dp(12));

        TextView fromText=label("من تاريخ: "+formatDate(from),16,navy,true);
        TextView toText=label("إلى تاريخ: "+formatDate(to),16,navy,true);
        fromText.setPadding(0,dp(12),0,dp(12));
        toText.setPadding(0,dp(12),0,dp(12));

        box.addView(actionButton("📅","اختيار تاريخ البداية",blue,
            () -> chooseDate(from,fromText,"من تاريخ: ")));
        box.addView(fromText);
        box.addView(actionButton("📅","اختيار تاريخ النهاية",blue,
            () -> chooseDate(to,toText,"إلى تاريخ: ")));
        box.addView(toText);

        new AlertDialog.Builder(activity)
            .setTitle("تحديد فترة الحوصلة")
            .setView(box)
            .setPositiveButton("عرض الحوصلة",(d,w) -> {
                if(from.after(to)) {
                    toast("تاريخ البداية يجب أن يسبق تاريخ النهاية");
                    return;
                }
                showGroupPeriodSummary(schoolId,schoolName,
                    formatDate(from),formatDate(to));
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void chooseDate(Calendar calendar,TextView text,String prefix) {
        new DatePickerDialog(activity,(view,year,month,day) -> {
            calendar.set(year,month,day);
            text.setText(prefix+formatDate(calendar));
        },calendar.get(Calendar.YEAR),calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private String formatDate(Calendar calendar) {
        return new SimpleDateFormat("yyyy-MM-dd",Locale.US)
            .format(calendar.getTime());
    }

    private void showGroupPeriodSummary(long schoolId,String schoolName,
                                        String from,String to) {
        try {
            SQLiteDatabase db=helper.getReadableDatabase();
            String[] args={String.valueOf(schoolId),from,to};

            String base=" FROM group_sessions gs "+
                "INNER JOIN groups_table g ON g.id=gs.group_id "+
                "WHERE g.school_id=? AND gs.session_date>=? AND gs.session_date<=?";

            int groups=queryCount(db,"SELECT COUNT(DISTINCT gs.group_id)"+base,args);
            int sessions=queryCount(db,"SELECT COUNT(*)"+base,args);
            int attendance=queryCount(db,
                "SELECT COALESCE(SUM(gs.present_count),0)"+base,args);

            LinearLayout box=column();
            box.setPadding(dp(16),dp(12),dp(16),dp(15));
            box.setBackgroundColor(bg);
            box.addView(label("🏫 "+schoolName,19,navy,true));
            box.addView(label("من "+from+" إلى "+to,15,dark,true));
            box.addView(separator());

            addFinancialItem(box,"عدد الأفواج التي لديها حصص خلال الفترة",
                String.valueOf(groups),blue);
            addFinancialItem(box,"عدد الحصص خلال الفترة",
                String.valueOf(sessions),green);
            addFinancialItem(box,"عدد الحضور خلال الفترة",
                String.valueOf(attendance),navy);

            new AlertDialog.Builder(activity)
                .setTitle("نتائج الفترة المحددة")
                .setView(scroll(box))
                .setPositiveButton("إغلاق",null)
                .setNeutralButton("تغيير الفترة",(d,w) ->
                    showGroupPeriodPicker(schoolId,schoolName))
                .show();

        } catch(Exception e) {
            showError("تعذر عرض الحوصلة",e);
        }
    }

    // =====================================
    // إضافة وتعديل وحذف المؤسسات
    // =====================================

    private void addSchool() {
        EditText name=field("اسم المؤسسة");
        EditText address=field("العنوان");
        EditText phone=field("رقم الهاتف");

        LinearLayout box=formBox(name,address,phone);

        new AlertDialog.Builder(activity)
            .setTitle("إضافة مؤسسة")
            .setView(box)
            .setPositiveButton("حفظ",(d,w) -> {
                String n=name.getText().toString().trim();
                if(n.isEmpty()) { toast("أدخل اسم المؤسسة"); return; }

                ContentValues values=new ContentValues();
                values.put("name",n);
                values.put("address",address.getText().toString().trim());
                values.put("phone",phone.getText().toString().trim());

                long result=helper.getWritableDatabase().insert("schools",null,values);
                if(result!=-1) showSchools();
                else toast("تعذرت إضافة المؤسسة");
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void editSchool(long id,String oldName,String oldAddress,String oldPhone) {
        EditText name=field("اسم المؤسسة");
        EditText address=field("العنوان");
        EditText phone=field("رقم الهاتف");

        name.setText(oldName);
        address.setText(oldAddress);
        phone.setText(oldPhone);

        new AlertDialog.Builder(activity)
            .setTitle("تعديل المؤسسة")
            .setView(formBox(name,address,phone))
            .setPositiveButton("حفظ",(d,w) -> {
                String n=name.getText().toString().trim();
                if(n.isEmpty()) { toast("اسم المؤسسة مطلوب"); return; }

                ContentValues values=new ContentValues();
                values.put("name",n);
                values.put("address",address.getText().toString().trim());
                values.put("phone",phone.getText().toString().trim());

                int result=helper.getWritableDatabase().update(
                    "schools",values,"id=?",new String[]{String.valueOf(id)});

                if(result>0) showSchools();
                else toast("لم يتم تعديل البيانات");
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void confirmDelete(long id,String name) {
        new AlertDialog.Builder(activity)
            .setTitle("تحذير: حذف نهائي")
            .setMessage("هل تريد حذف مؤسسة "+name+"؟\n\n"+
                "سيتم حذف جميع المستويات والأفواج والتلاميذ "+
                "والحصص والمدفوعات التابعة لها نهائياً.")
            .setPositiveButton("حذف نهائياً",(d,w) -> {
                int result=helper.getWritableDatabase().delete(
                    "schools","id=?",new String[]{String.valueOf(id)});
                if(result>0) { toast("تم حذف المؤسسة"); showSchools(); }
                else toast("تعذر حذف المؤسسة");
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void requirePin(Runnable action) {
        if(!pinManager.hasPin()) {
            toast("يجب إعداد رمز PIN من قسم الحماية أولاً");
            return;
        }

        EditText input=field("أدخل رمز PIN");
        input.setInputType(2);

        new AlertDialog.Builder(activity)
            .setTitle("التحقق من الحماية")
            .setView(input)
            .setPositiveButton("تحقق",(d,w) -> {
                if(pinManager.verifyPin(input.getText().toString())) action.run();
                else toast("رمز PIN غير صحيح");
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    // =====================================
    // المستويات
    // =====================================

    private void showLevels(long schoolId,String schoolName) {
        LinearLayout root=screen();
        root.addView(header("الحصص الجماعية","📚"));

        LinearLayout content=column();
        content.setPadding(dp(18),dp(18),dp(18),dp(25));

        Button summary=mainButton("📊   حوصلة الحصص الجماعية");
        summary.setOnClickListener(v -> showGroupSummary(schoolId,schoolName));
        content.addView(summary);

        Cursor c=helper.getReadableDatabase().rawQuery(
            "SELECT id,name FROM school_levels WHERE school_id=? ORDER BY id",
            new String[]{String.valueOf(schoolId)});

        try {
            while(c.moveToNext()) {
                long id=c.getLong(0);
                String name=c.getString(1);
                content.addView(levelCard(id,name,schoolId,schoolName));
            }
        } finally { c.close(); }

        Button add=mainButton("＋   إضافة مستوى");
        add.setOnClickListener(v -> addLevel(schoolId,schoolName));
        content.addView(add);

        Button back=backButton();
        back.setOnClickListener(v -> showSchools());
        content.addView(back);

        root.addView(scroll(content),new LinearLayout.LayoutParams(-1,0,1));
        activity.setContentView(root);
    }

    private View levelCard(long id,String name,long schoolId,String schoolName) {
        LinearLayout card=premiumCard();
        LinearLayout row=new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title=label("📘   "+name,20,navy,true);
        title.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        row.addView(title,new LinearLayout.LayoutParams(0,dp(52),1));

        Button settings=settingsButton();
        row.addView(settings,new LinearLayout.LayoutParams(dp(48),dp(45)));
        settings.setOnClickListener(v -> showLevelSettings(id,name,schoolId,schoolName));

        card.addView(row);
        card.addView(actionButton("›","فتح المستوى",blue,
            () -> showGroups(schoolId,schoolName,name)));
        return card;
    }

    private void showLevelSettings(long id,String name,long schoolId,String schoolName) {
        String[] options={"✎   تعديل اسم المستوى","⌫   حذف المستوى"};

        new AlertDialog.Builder(activity)
            .setTitle("إعدادات المستوى")
            .setItems(options,(d,w) -> {
                if(w==0) editLevel(id,name,schoolId,schoolName);
                else confirmDeleteLevel(id,name,schoolId,schoolName);
            })
            .setNegativeButton("إغلاق",null)
            .show();
    }

    private void addLevel(long schoolId,String schoolName) {
        EditText input=field("اسم المستوى");

        new AlertDialog.Builder(activity)
            .setTitle("إضافة مستوى")
            .setView(input)
            .setPositiveButton("حفظ",(d,w) -> {
                String name=input.getText().toString().trim();
                if(name.isEmpty()) { toast("أدخل اسم المستوى"); return; }

                ContentValues values=new ContentValues();
                values.put("school_id",schoolId);
                values.put("name",name);

                long result=helper.getWritableDatabase().insert("school_levels",null,values);
                if(result==-1) toast("تعذرت إضافة المستوى أو أنه موجود مسبقاً");
                else showLevels(schoolId,schoolName);
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void editLevel(long id,String oldName,long schoolId,String schoolName) {
        EditText input=field("اسم المستوى الجديد");
        input.setText(oldName);

        new AlertDialog.Builder(activity)
            .setTitle("تعديل المستوى")
            .setView(input)
            .setPositiveButton("حفظ",(d,w) -> {
                String name=input.getText().toString().trim();
                if(name.isEmpty()) { toast("اسم المستوى مطلوب"); return; }

                SQLiteDatabase db=helper.getWritableDatabase();
                db.beginTransaction();
                try {
                    ContentValues level=new ContentValues();
                    level.put("name",name);
                    int changed=db.update("school_levels",level,"id=?",
                        new String[]{String.valueOf(id)});

                    ContentValues groups=new ContentValues();
                    groups.put("level",name);
                    db.update("groups_table",groups,
                        "school_id=? AND level=?",
                        new String[]{String.valueOf(schoolId),oldName});

                    db.setTransactionSuccessful();
                    if(changed>0) showLevels(schoolId,schoolName);
                    else toast("لم يتم تعديل المستوى");
                } catch(Exception e) {
                    toast("تعذر تعديل المستوى: "+e.getMessage());
                } finally { db.endTransaction(); }
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void confirmDeleteLevel(long id,String name,long schoolId,String schoolName) {
        new AlertDialog.Builder(activity)
            .setTitle("تأكيد حذف المستوى")
            .setMessage("هل تريد حذف المستوى «"+name+"»؟")
            .setPositiveButton("حذف",(d,w) -> {
                SQLiteDatabase db=helper.getWritableDatabase();
                int groups=queryCount(db,
                    "SELECT COUNT(*) FROM groups_table WHERE school_id=? AND level=?",
                    new String[]{String.valueOf(schoolId),name});

                if(groups>0) {
                    toast("لا يمكن حذف المستوى قبل حذف الأفواج التابعة له");
                    return;
                }

                int result=db.delete("school_levels","id=?",
                    new String[]{String.valueOf(id)});

                if(result>0) { toast("تم حذف المستوى"); showLevels(schoolId,schoolName); }
                else toast("تعذر حذف المستوى");
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    // =====================================
    // الأفواج
    // =====================================

    private void showGroups(long schoolId,String schoolName,String level) {
        LinearLayout root=screen();
        root.addView(header("أفواج "+level,"👥"));

        LinearLayout content=column();
        content.setPadding(dp(18),dp(18),dp(18),dp(25));

        Cursor c=helper.getReadableDatabase().rawQuery(
            "SELECT id,group_name FROM groups_table "+
            "WHERE school_id=? AND level=? ORDER BY id",
            new String[]{String.valueOf(schoolId),level});

        try {
            while(c.moveToNext()) {
                content.addView(groupCard(c.getLong(0),c.getString(1),
                    schoolId,schoolName,level));
            }
        } finally { c.close(); }

        Button add=mainButton("＋   إضافة فوج");
        add.setOnClickListener(v -> addGroup(schoolId,schoolName,level));
        content.addView(add);

        Button back=backButton();
        back.setOnClickListener(v -> showLevels(schoolId,schoolName));
        content.addView(back);

        root.addView(scroll(content),new LinearLayout.LayoutParams(-1,0,1));
        activity.setContentView(root);
    }

    private View groupCard(long id,String name,long schoolId,
                           String schoolName,String level) {
        LinearLayout card=premiumCard();
        LinearLayout row=new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title=label("👥   "+name,20,navy,true);
        title.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        row.addView(title,new LinearLayout.LayoutParams(0,dp(52),1));

        Button settings=settingsButton();
        row.addView(settings,new LinearLayout.LayoutParams(dp(48),dp(45)));
        settings.setOnClickListener(v ->
            showGroupSettings(id,name,schoolId,schoolName,level));

        card.addView(row);
        card.addView(actionButton("›","فتح الفوج",blue,
            () -> openGroup(id,schoolId,schoolName,level,name)));
        return card;
    }

    private void showGroupSettings(long id,String name,long schoolId,
                                   String schoolName,String level) {
        String[] options={"✎   تعديل اسم الفوج","⌫   حذف الفوج"};

        new AlertDialog.Builder(activity)
            .setTitle("إعدادات الفوج")
            .setItems(options,(d,w) -> {
                if(w==0) editGroup(id,name,schoolId,schoolName,level);
                else confirmDeleteGroup(id,name,schoolId,schoolName,level);
            })
            .setNegativeButton("إغلاق",null)
            .show();
    }

    private void addGroup(long schoolId,String schoolName,String level) {
        EditText input=field("اسم الفوج");

        new AlertDialog.Builder(activity)
            .setTitle("إضافة فوج")
            .setView(input)
        .setPositiveButton("حفظ",(d,w) -> {
                String name=input.getText().toString().trim();
                if(name.isEmpty()) { toast("أدخل اسم الفوج"); return; }

                ContentValues values=new ContentValues();
                values.put("school_id",schoolId);
                values.put("level",level);
                values.put("group_name",name);

                long result=helper.getWritableDatabase().insert("groups_table",null,values);
                if(result==-1) toast("تعذرت إضافة الفوج");
                else showGroups(schoolId,schoolName,level);
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void editGroup(long id,String oldName,long schoolId,
                           String schoolName,String level) {
        EditText input=field("اسم الفوج الجديد");
        input.setText(oldName);

        new AlertDialog.Builder(activity)
            .setTitle("تعديل اسم الفوج")
            .setView(input)
            .setPositiveButton("حفظ",(d,w) -> {
                String name=input.getText().toString().trim();
                if(name.isEmpty()) { toast("اسم الفوج مطلوب"); return; }

                ContentValues values=new ContentValues();
                values.put("group_name",name);

                int result=helper.getWritableDatabase().update(
                    "groups_table",values,"id=?",
                    new String[]{String.valueOf(id)});

                if(result>0) {
                    toast("تم تعديل اسم الفوج");
                    showGroups(schoolId,schoolName,level);
                } else toast("لم يتم تعديل اسم الفوج");
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }

    private void confirmDeleteGroup(long id,String name,long schoolId,
                                    String schoolName,String level) {
        new AlertDialog.Builder(activity)
            .setTitle("تأكيد حذف الفوج")
            .setMessage("هل تريد حذف الفوج «"+name+"»؟")
            .setPositiveButton("حذف",(d,w) -> {
                SQLiteDatabase db=helper.getWritableDatabase();
                String gid=String.valueOf(id);

                int sessions=queryCount(db,
                    "SELECT COUNT(*) FROM group_sessions WHERE group_id=?",
                    new String[]{gid});

                int payments=queryCount(db,
                    "SELECT COUNT(*) FROM group_payments WHERE group_id=?",
                    new String[]{gid});

                if(sessions>0||payments>0) {
                    toast("لا يمكن حذف الفوج لأنه يحتوي على حصص أو مدفوعات مسجلة");
                    return;
                }

                int result=db.delete("groups_table","id=?",new String[]{gid});
                if(result>0) {
                    toast("تم حذف الفوج");
                    showGroups(schoolId,schoolName,level);
                } else toast("تعذر حذف الفوج");
            })
            .setNegativeButton("إلغاء",null)
            .show();
    }
        private void openGroup(long groupId,long schoolId,String schoolName,
                           String level,String groupName) {
        new GroupManager(activity,schoolId,schoolName,level)
            .showGroupMenu(groupId,groupName);
    }

    // =====================================
    // أدوات الواجهة
    // =====================================

    private LinearLayout screen() {
        LinearLayout root=column();
        root.setBackgroundColor(bg);
        return root;
    }

    private LinearLayout column() {
        LinearLayout l=new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    private LinearLayout formBox(View... fields) {
        LinearLayout box=column();
        box.setPadding(dp(15),dp(8),dp(15),dp(8));
        for(View field:fields) box.addView(field);
        return box;
    }

    private View header(String title,String icon) {
        LinearLayout h=column();
        h.setGravity(Gravity.CENTER);
        h.setPadding(dp(15),dp(30),dp(15),dp(30));

        GradientDrawable gradient=new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,new int[]{navy,blue});
        gradient.setCornerRadius(dp(35));
        h.setBackground(gradient);
        h.setElevation(dp(5));
        h.addView(label(icon+"    "+title,25,Color.WHITE,true));

        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(dp(16),dp(18),dp(16),dp(8));
        h.setLayoutParams(p);
        return h;
    }

    private LinearLayout premiumCard() {
        LinearLayout card=column();
        card.setPadding(dp(16),dp(17),dp(16),dp(17));

        GradientDrawable d=new GradientDrawable();
        d.setColor(Color.WHITE);
        d.setCornerRadius(dp(27));
        d.setStroke(dp(1),gold);
        card.setBackground(d);
        card.setElevation(dp(5));

        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,dp(12),0,dp(12));
        card.setLayoutParams(p);
        return card;
    }

    private TextView info(String icon,String value) {
        TextView t=label(icon+"   "+value,15,dark,false);
        t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        return t;
    }

    private View separator() {
        View v=new View(activity);
        v.setBackgroundColor(Color.rgb(225,229,238));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(1));
        p.setMargins(0,dp(10),0,dp(10));
        v.setLayoutParams(p);
        return v;
    }

    private Button actionButton(String icon,String title,int color,Runnable action) {
        Button b=new Button(activity);
        b.setText(title+(icon.isEmpty()?"":"    "+icon));
        b.setTextSize(16);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setBackground(round(color,17));

        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(55));
        p.setMargins(0,dp(6),0,dp(6));
        b.setLayoutParams(p);
        b.setElevation(dp(3));
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private Button mainButton(String title) {
        return actionButton("",title,blue,() -> {});
    }

    private Button settingsButton() {
        Button b=new Button(activity);
        b.setText("⚙");
        b.setTextSize(22);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setPadding(0,0,0,0);
        b.setBackground(round(navy,15));
        b.setElevation(dp(3));
        return b;
    }

    private Button backButton() {
        Button b=new Button(activity);
        b.setText("‹    عودة");
        b.setTextSize(17);
        b.setTextColor(navy);
        b.setAllCaps(false);

        GradientDrawable d=round(Color.WHITE,17);
        d.setStroke(dp(2),blue);
        b.setBackground(d);

        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(55));
        p.setMargins(0,dp(12),0,dp(8));
        b.setLayoutParams(p);
        return b;
    }

    private EditText field(String hint) {
        EditText e=new EditText(activity);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        return e;
    }

    private TextView label(String value,int size,int color,boolean bold) {
        TextView t=new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if(bold) t.setTypeface(null,Typeface.BOLD);
        return t;
    }

    private GradientDrawable round(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private ScrollView scroll(View content) {
        ScrollView s=new ScrollView(activity);
        s.setFillViewport(true);
        s.addView(content);
        return s;
    }

    private int dp(int value) {
        return (int)(value*activity.getResources()
            .getDisplayMetrics().density+0.5f);
    }

    private void toast(String message) {
        Toast.makeText(activity,message,Toast.LENGTH_SHORT).show();
    }

    private void showError(String title,Exception e) {
        new AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(e.getMessage()==null?
                "حدث خطأ أثناء تحميل البيانات.":e.getMessage())
            .setPositiveButton("حسناً",null)
            .show();
    }

    // =====================================
    // فتح النتائج من البحث الشامل
    // =====================================

    public void openSearchSchool(long schoolId) {
        Cursor c = null;
        try {
            c = helper.getReadableDatabase().rawQuery(
                "SELECT name FROM schools WHERE id=?",
                new String[]{String.valueOf(schoolId)}
            );

            if (!c.moveToFirst()) {
                toast("المؤسسة غير موجودة");
                return;
            }

            showLevels(schoolId, c.getString(0));

        } catch (Exception e) {
            toast("تعذر فتح المؤسسة");
        } finally {
            if (c != null) c.close();
        }
    }

    public void openSearchLevel(long schoolId, String level) {
        Cursor c = null;
        try {
            c = helper.getReadableDatabase().rawQuery(
                "SELECT s.name FROM schools s " +
                "JOIN school_levels l ON l.school_id=s.id " +
                "WHERE s.id=? AND l.name=?",
                new String[]{
                    String.valueOf(schoolId),
                    level
                }
            );

            if (!c.moveToFirst()) {
                toast("المستوى غير موجود");
                return;
            }

            showGroups(schoolId, c.getString(0), level);

        } catch (Exception e) {
            toast("تعذر فتح المستوى");
        } finally {
            if (c != null) c.close();
        }
    }

    public void openSearchGroup(long schoolId, long groupId) {
        Cursor c = null;
        try {
            c = helper.getReadableDatabase().rawQuery(
                "SELECT s.name,g.level,g.group_name " +
                "FROM groups_table g " +
                "JOIN schools s ON s.id=g.school_id " +
                "WHERE g.id=? AND g.school_id=?",
                new String[]{
                    String.valueOf(groupId),
                    String.valueOf(schoolId)
                }
            );

            if (!c.moveToFirst()) {
                toast("الفوج غير موجود");
                return;
            }

            String school = c.getString(0);
            String level = c.getString(1);
            String name = c.getString(2);

            new GroupManager(activity, schoolId, school, level)
                .openSearchGroup(groupId, name);

        } catch (Exception e) {
            toast("تعذر فتح الفوج");
        } finally {
            if (c != null) c.close();
        }
    }

    public void openSearchGroupSession(
            long schoolId, long groupId, long sessionId) {

        Cursor c = null;
        try {
            c = helper.getReadableDatabase().rawQuery(
                "SELECT s.name,g.level,g.group_name " +
                "FROM group_sessions gs " +
                "JOIN groups_table g ON g.id=gs.group_id " +
                "JOIN schools s ON s.id=g.school_id " +
                "WHERE gs.id=? AND gs.group_id=? AND g.school_id=?",
                new String[]{
                    String.valueOf(sessionId),
                    String.valueOf(groupId),
                    String.valueOf(schoolId)
                }
            );

            if (!c.moveToFirst()) {
                toast("الحصة الجماعية غير موجودة");
                return;
            }

            String school = c.getString(0);
            String level = c.getString(1);
            String name = c.getString(2);

            new GroupManager(activity, schoolId, school, level)
                .openSearchSession(groupId, name, sessionId);

        } catch (Exception e) {
            toast("تعذر فتح الحصة الجماعية");
        } finally {
            if (c != null) c.close();
        }
    }

    public void openSearchStudent(
            long schoolId, long studentId) {

        Cursor c = null;
        try {
            c = helper.getReadableDatabase().rawQuery(
                "SELECT name FROM schools WHERE id=?",
                new String[]{String.valueOf(schoolId)}
            );

            if (!c.moveToFirst()) {
                toast("المؤسسة غير موجودة");
                return;
            }

            String school = c.getString(0);

            new IndividualManager(activity, schoolId, school)
                .openSearchStudent(studentId, "");

        } catch (Exception e) {
            toast("تعذر فتح التلميذ");
        } finally {
            if (c != null) c.close();
        }
    }

    public void openSearchIndividualSession(
            long schoolId, long studentId, String studentName,
            long sessionId) {

        Cursor c = null;
        try {
            c = helper.getReadableDatabase().rawQuery(
                "SELECT name FROM schools WHERE id=?",
                new String[]{String.valueOf(schoolId)}
            );

            if (!c.moveToFirst()) {
                toast("المؤسسة غير موجودة");
                return;
            }

            String school = c.getString(0);

            new IndividualManager(activity, schoolId, school)
                .openSearchSession(studentId, studentName, sessionId);

        } catch (Exception e) {
            toast("تعذر فتح الحصة الفردية");
        } finally {
            if (c != null) c.close();
        }
    }

    public void showReports() {
        new ReportsHelper(activity).showReports();
    }
}

    
