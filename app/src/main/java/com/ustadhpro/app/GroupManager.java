
package com.ustadhpro.app;

import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;

import java.text.*;
import java.util.*;

public class GroupManager {

    private final Context context;
    private final DatabaseHelper databaseHelper;

    private long groupId = -1;
    private long schoolId = -1;

    private String schoolName = "", level = "", groupName = "";
    private Dialog menuDialog;

    private final int BLUE = Color.rgb(5,57,135);
    private final int DARK_BLUE = Color.rgb(3,39,99);
    private final int GOLD = Color.rgb(224,177,39);
    private final int BACKGROUND = Color.rgb(239,244,255);
    private final int TEXT = Color.rgb(12,43,91);
    private final int GREEN = Color.rgb(35,145,85);
    private final int RED = Color.rgb(190,55,55);

    public GroupManager(Context context) {
        this.context = context;
        databaseHelper = new DatabaseHelper(context);
    }

    public GroupManager(Context context, long schoolId,
                        String schoolName, String level) {
        this(context);
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.level = level;
    }

    public void showGroupMenu(long id, String name) {
        groupId = id;
        groupName = name;
        showMenu();
    }

    // =========================================
    // فتح فوج من نتائج البحث الشامل
    // =========================================

    public void openSearchGroup(long id, String name) {

        if (schoolId <= 0 || id <= 0) {
            toast("بيانات المؤسسة أو الفوج غير صحيحة");
            return;
        }

        Cursor c = null;

        try {
            c = databaseHelper.getReadableDatabase().rawQuery(
                    "SELECT g.group_name, g.level, s.name " +
                    "FROM groups_table g " +
                    "JOIN schools s ON s.id = g.school_id " +
                    "WHERE g.id = ? AND g.school_id = ?",
                    new String[]{
                            String.valueOf(id),
                            String.valueOf(schoolId)
                    }
            );

            if (!c.moveToFirst()) {
                toast("الفوج غير موجود في هذه المؤسسة");
                return;
            }

            groupId = id;
            groupName = c.getString(0) == null ? "" : c.getString(0);
            level = c.getString(1) == null ? "" : c.getString(1);
            schoolName = c.getString(2) == null ? "" : c.getString(2);

        } catch (Exception e) {
            toast("تعذر فتح الفوج");
            return;

        } finally {
            if (c != null) c.close();
        }

        showMenu();
    }

    // =========================================
    // فتح حصة جماعية من نتائج البحث الشامل
    // =========================================

    public void openSearchSession(
            long groupIdValue,
            String groupNameValue,
            long sessionId
    ) {

        if (schoolId <= 0 || groupIdValue <= 0 || sessionId <= 0) {
            toast("بيانات الحصة غير صحيحة");
            return;
        }

        Cursor c = null;

        try {
            c = databaseHelper.getReadableDatabase().rawQuery(
                    "SELECT g.group_name, g.level, s.name " +
                    "FROM group_sessions gs " +
                    "JOIN groups_table g ON g.id = gs.group_id " +
                    "JOIN schools s ON s.id = g.school_id " +
                    "WHERE gs.id = ? " +
                    "AND gs.group_id = ? " +
                    "AND g.school_id = ?",
                    new String[]{
                            String.valueOf(sessionId),
                            String.valueOf(groupIdValue),
                            String.valueOf(schoolId)
                    }
            );

            if (!c.moveToFirst()) {
                toast("الحصة غير موجودة في هذه المؤسسة");
                return;
            }

            groupId = groupIdValue;
            groupName = c.getString(0) == null ? "" : c.getString(0);
            level = c.getString(1) == null ? "" : c.getString(1);
            schoolName = c.getString(2) == null ? "" : c.getString(2);

        } catch (Exception e) {
            toast("تعذر فتح الحصة");
            return;

        } finally {
            if (c != null) c.close();
        }

        showSessionDetails(sessionId);
    }

    public void showGroups() {
        showMenu();
    }

    // الشاشة الرئيسية
    private void showMenu() {
        if (groupId <= 0) {
            toast("يرجى اختيار فوج أولاً");
            return;
        }

        menuDialog = new Dialog(context);
        menuDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = vertical(BACKGROUND);
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);

        LinearLayout page = vertical(BACKGROUND);
        page.setPadding(dp(16),dp(12),dp(16),dp(20));

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8),dp(10),dp(8),dp(10));
        header.setBackground(gradient(DARK_BLUE,BLUE,18));

        TextView back = text("‹",38,Color.WHITE,true);
        back.setGravity(Gravity.CENTER);
        header.addView(back,size(52,52));

        TextView title = text("إدارة الفوج",24,Color.WHITE,true);
        title.setGravity(Gravity.CENTER);
        header.addView(title,new LinearLayout.LayoutParams(0,dp(55),1));

        TextView icon = text("🎓",28,Color.WHITE,true);
        icon.setGravity(Gravity.CENTER);
        header.addView(icon,size(48,52));

        back.setOnClickListener(v -> menuDialog.dismiss());
        page.addView(header);

        LinearLayout info = card();
        info.setGravity(Gravity.CENTER);
        info.setPadding(dp(16),dp(18),dp(16),dp(18));
        GradientDrawable infoBg = gradient(Color.WHITE,Color.rgb(231,239,255),24);
        infoBg.setStroke(dp(2),GOLD);
        info.setBackground(infoBg);

        addCentered(info,"الفوج: "+groupName,23,BLUE,true,0);
        addCentered(info,"المؤسسة: "+(schoolName.isEmpty()?"غير محددة":schoolName),15,TEXT,false,8);
        addCentered(info,"المستوى: "+(level.isEmpty()?"غير محدد":level),15,TEXT,false,5);

        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1,-2);
        ip.setMargins(0,dp(16),0,dp(15));
        page.addView(info,ip);

        addStatistics(page);

        LinearLayout row = new LinearLayout(context);
        row.addView(menuCard("▦","إدارة الحصص",
                "تسجيل الحصص ومتابعة السجل",this::showSessionsMenu),
                new LinearLayout.LayoutParams(0,dp(180),1));
        gap(row,10);
        row.addView(menuCard("↗","الملخص المالي",
                "حساب المداخيل حسب الفترة",this::showFinancialSummary),
                new LinearLayout.LayoutParams(0,dp(180),1));

        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1,-2);
        rp.setMargins(0,dp(12),0,dp(18));
        page.addView(row,rp);

        TextView close = outlineButton("‹    عودة");
        LinearLayout.LayoutParams cp = size(190,52);
        cp.gravity = Gravity.CENTER;
        page.addView(close,cp);
        close.setOnClickListener(v -> menuDialog.dismiss());

        scroll.addView(page);
        root.addView(scroll);
        menuDialog.setContentView(root);
        menuDialog.setCancelable(true);
        menuDialog.show();

        Window window = menuDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(-1,-1);
        }
    }

    // الإحصائيات
    private void addStatistics(LinearLayout page) {
        int count = 0;
        double average = 0, income = 0;

        Cursor c = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*),COALESCE(AVG(present_count),0)," +
                "COALESCE(SUM(present_count*price_per_student),0) " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)});

        try {
            if (c.moveToFirst()) {
                count = c.getInt(0);
                average = c.getDouble(1);
                income = c.getDouble(2);
            }
        } finally {
            c.close();
        }

        LinearLayout stats = new LinearLayout(context);
        stats.addView(statCard("متوسط الحضور",
                String.format(Locale.US,"%.2f",average),"👥",GREEN),
                new LinearLayout.LayoutParams(0,dp(112),1));
        gap(stats,8);
        stats.addView(statCard("إجمالي المداخيل",
                money(income)+" دج","💰",BLUE),
                new LinearLayout.LayoutParams(0,dp(112),1));

        page.addView(stats);
        addCentered(page,"عدد الحصص المسجلة: "+count,14,TEXT,true,12);
    }

    private LinearLayout statCard(String title,String value,String icon,int color) {
        LinearLayout c = card();
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(5),dp(10),dp(5),dp(10));
        addCentered(c,icon,22,color,true,0);
        addCentered(c,title,13,TEXT,true,4);
        addCentered(c,value,17,color,true,4);
        return c;
    }

    // بطاقات القائمة
    private LinearLayout menuCard(String icon,String title,String description,Runnable action) {
        LinearLayout c = card();
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(8),dp(12),dp(8),dp(10));

        addCentered(c,icon,40,BLUE,true,0);
        addCentered(c,title,17,DARK_BLUE,true,5);

        TextView desc = text(description,12,TEXT,false);
        desc.setGravity(Gravity.CENTER);
        desc.setMaxLines(2);
        c.addView(desc);

        TextView enter = primaryButton("دخول   ›");
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1,dp(40));
        ep.setMargins(0,dp(9),0,0);
        c.addView(enter,ep);

        c.setOnClickListener(v -> action.run());
        enter.setOnClickListener(v -> action.run());
        return c;
    }

    private LinearLayout card() {
        LinearLayout c = vertical(Color.WHITE);
        GradientDrawable bg = gradient(Color.WHITE,Color.rgb(239,243,255),25);
        bg.setStroke(dp(1),Color.rgb(190,211,250));
        c.setBackground(bg);
        c.setElevation(dp(5));
        return c;
    }

    // قائمة الحصص
    private void showSessionsMenu() {
        new AlertDialog.Builder(context)
                .setTitle("إدارة الحصص")
                .setItems(new String[]{"تسجيل حصة جديدة","سجل الحصص"},
                        (d,w) -> {
                            if (w == 0) showAddSession();
                            else showSessions();
                        })
                .setNegativeButton("عودة",null)
                .show();
    }

    // نموذج تسجيل وتعديل الحصة
    private void showAddSession() {
        showSessionForm(0);
    }

    private void showEditSession(long sessionId) {
        showSessionForm(sessionId);
    }

    private void showSessionForm(long sessionId) {
        boolean editing = sessionId > 0;
        String oldDate = today();
        int oldPresent = 0, oldAbsent = 0;
        double oldPrice = 0;

        if (editing) {
            Cursor c = databaseHelper.getReadableDatabase().rawQuery(
                    "SELECT session_date,present_count,absent_count,price_per_student " +
                    "FROM group_sessions WHERE id=? AND group_id=?",
                    new String[]{String.valueOf(sessionId),String.valueOf(groupId)});

            try {
                if (!c.moveToFirst()) {
                    toast("الحصة غير موجودة");
                    return;
                }
                oldDate = c.getString(0);
                oldPresent = c.getInt(1);
                oldAbsent = c.getInt(2);
                oldPrice = c.getDouble(3);
            } finally {
                c.close();
            }
        }

        LinearLayout form = createForm();
        EditText date = input("تاريخ الحصة yyyy-MM-dd");
        EditText present = numberInput("عدد الحاضرين",false);
        EditText absent = numberInput("عدد الغائبين",false);
        EditText price = numberInput("سعر التلميذ الواحد",true);

        date.setText(oldDate);
        present.setText(editing?String.valueOf(oldPresent):"");
        absent.setText(editing?String.valueOf(oldAbsent):"");
        price.setText(editing?String.valueOf(oldPrice):"");

        TextView total = text("إجمالي التلاميذ: "+(oldPresent+oldAbsent),16,BLUE,true);
        TextView preview = text("مداخيل الحصة: "+money(oldPresent*oldPrice)+" دج",17,GREEN,true);
        total.setGravity(Gravity.CENTER);
        preview.setGravity(Gravity.CENTER);

        form.addView(date);
        form.addView(present);
        form.addView(absent);
        form.addView(price);

        if (!editing) {
            View line = new View(context);
            line.setBackgroundColor(GOLD);
            LinearLayout.LayoutParams lp = size(-1,1);
            lp.setMargins(0,dp(12),0,dp(12));
            form.addView(line,lp);
        }

        form.addView(total);
        form.addView(preview);

        TextWatcher watcher = new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void afterTextChanged(Editable s) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {
                int p = parseInt(present.getText().toString());
                int a = parseInt(absent.getText().toString());
                double pr = parseDouble(price.getText().toString());
                total.setText("إجمالي التلاميذ: "+(p+a));
                preview.setText("مداخيل الحصة: "+money(p*pr)+" دج");
            }
        };

        present.addTextChangedListener(watcher);
        absent.addTextChangedListener(watcher);
        price.addTextChangedListener(watcher);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(editing?"تعديل بيانات الحصة":"تسجيل حصة جديدة")
                .setView(form)
                .setPositiveButton(editing?"حفظ التعديلات":"تسجيل الحصة",null)
                .setNegativeButton("إلغاء",null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    String dt = date.getText().toString().trim();
                    String ps = present.getText().toString().trim();
                    String as = absent.getText().toString().trim();
                    String prs = price.getText().toString().trim();

                    if (!isValidDate(dt)) {
                        toast("تحقق من تاريخ الحصة");
                        return;
                    }
                    if (ps.isEmpty() || as.isEmpty() || prs.isEmpty()) {
                        toast("جميع الحقول مطلوبة");
                        return;
                    }

                    try {
                        int p = Integer.parseInt(ps);
                        int a = Integer.parseInt(as);
                        double pr = Double.parseDouble(prs);

                        if (p<0 || a<0 || pr<0) {
                            toast("لا يمكن إدخال قيم سالبة");
                            return;
                        }

                        SQLiteDatabase db = databaseHelper.getWritableDatabase();
                        ContentValues values = new ContentValues();
                        values.put("session_date",dt);
                        values.put("present_count",p);
                        values.put("absent_count",a);
                        values.put("price_per_student",pr);

                        if (editing) {
                            int updated = db.update("group_sessions",values,
                                    "id=? AND group_id=?",
                                    new String[]{String.valueOf(sessionId),String.valueOf(groupId)});
                            if (updated <= 0) {
                                toast("تعذر تعديل الحصة");
                                return;
                            }
                            dialog.dismiss();
                            toast("تم تعديل الحصة بنجاح");
                            showSessions();
                        } else {
                            db.beginTransaction();
                            try {
                                int number = getNextSessionNumber(db);
                                values.put("group_id",groupId);
                                values.put("session_number",number);
                                values.put("start_time","");
                                values.put("end_time","");
                                values.put("notes","");

                                long result = db.insert("group_sessions",null,values);
                                if (result == -1) {
                                    toast("تعذر تسجيل الحصة");
                                    return;
                                }
                                db.setTransactionSuccessful();
                                dialog.dismiss();
                                toast("تم تسجيل الحصة رقم "+number+" بنجاح");
                            } finally {
                                db.endTransaction();
                            }
                        }
                    } catch (NumberFormatException e) {
                        toast("تحقق من الأعداد والسعر");
                    } catch (Exception e) {
                        toast(editing?"حدث خطأ أثناء تعديل الحصة":"حدث خطأ أثناء تسجيل الحصة");
                    }
                }));

        dialog.show();
    }

    // رقم الحصة التالي
    private int getNextSessionNumber(SQLiteDatabase db) {
        Cursor c = db.rawQuery(
                "SELECT COALESCE(MAX(session_number),0)+1 " +
                "FROM group_sessions WHERE group_id=?",
                new String[]{String.valueOf(groupId)});
        try {
            return c.moveToFirst()?c.getInt(0):1;
        } finally {
            c.close();
        }
    }

    // سجل الحصص
    private void showSessions() {
        Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT id,session_number,session_date,present_count,absent_count,price_per_student " +
                "FROM group_sessions WHERE group_id=? ORDER BY session_number ASC",
                new String[]{String.valueOf(groupId)});

        if (cursor.getCount()==0) {
            cursor.close();
            toast("لا توجد حصص مسجلة");
            return;
        }

        LinearLayout content = vertical(BACKGROUND);
        content.setPadding(dp(12),dp(12),dp(12),dp(12));
        addCentered(content,"اضغط على الحصة لعرض تفاصيلها وتعديلها",14,TEXT,false,0);

        LinearLayout table = vertical(Color.WHITE);
        GradientDrawable tb = new GradientDrawable();
        tb.setColor(Color.WHITE);
        tb.setCornerRadius(dp(18));
        tb.setStroke(dp(1),Color.rgb(205,218,240));
        table.setBackground(tb);
        table.setClipToOutline(true);

        String[] headings = {"الحصة","التاريخ","حضور","غياب","المداخيل"};
        float[] weights = {1f,1.25f,.7f,.7f,1.1f};

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER);
        header.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        header.setPadding(dp(4),dp(12),dp(4),dp(12));
        header.setBackground(gradient(DARK_BLUE,BLUE,0));

        for (int i=0;i<headings.length;i++) {
            TextView t = text(headings[i],10,Color.WHITE,true);
            t.setGravity(Gravity.CENTER);
            header.addView(t,new LinearLayout.LayoutParams(0,-2,weights[i]));
        }
        table.addView(header);

        double totalIncome = 0;
        try {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                int n = cursor.getInt(1);
                String dt = cursor.getString(2);
                int p = cursor.getInt(3), a = cursor.getInt(4);
                double income = p*cursor.getDouble(5);
                totalIncome += income;

                LinearLayout row = new LinearLayout(context);
                row.setGravity(Gravity.CENTER);
                row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                row.setPadding(dp(3),dp(14),dp(3),dp(14));
                row.setBackgroundColor(n%2==0?Color.rgb(239,244,255):Color.WHITE);

                String[] values = {"الحصة "+n,dt,String.valueOf(p),String.valueOf(a),money(income)};
                int[] colors = {BLUE,TEXT,GREEN,RED,DARK_BLUE};

                for (int i=0;i<values.length;i++) {
                    TextView t = text(values[i],10,colors[i],true);
                    t.setGravity(Gravity.CENTER);
                    row.addView(t,new LinearLayout.LayoutParams(0,-2,weights[i]));
                }

                row.setOnClickListener(v -> showSessionDetails(id));
                table.addView(row);
                View line = new View(context);
                line.setBackgroundColor(Color.rgb(225,232,245));
                table.addView(line,size(-1,1));
            }
        } finally {
            cursor.close();
        }

        content.addView(table);

        LinearLayout total = vertical(Color.WHITE);
        total.setBackground(gradient(DARK_BLUE, BLUE, 20));
        total.setGravity(Gravity.CENTER);
        total.setPadding(dp(15),dp(18),dp(15),dp(18));
        addCentered(total,"إجمالي مداخيل الحصص",15,Color.WHITE,true,0);
        addCentered(total,money(totalIncome)+" دج",24,GOLD,true,8);

        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1,-2);
        tp.setMargins(0,dp(15),0,dp(5));
        content.addView(total,tp);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.addView(content);

        new AlertDialog.Builder(context)
                .setTitle("سجل حصص "+groupName)
                .setView(scroll)
                .setPositiveButton("عودة",null)
                .show();
    }

    // تفاصيل الحصة
    private void showSessionDetails(long id) {
        Cursor c = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT session_number,session_date,present_count,absent_count,price_per_student " +
                "FROM group_sessions WHERE id=? AND group_id=?",
                new String[]{String.valueOf(id),String.valueOf(groupId)});

        if (!c.moveToFirst()) {
            c.close();
            toast("الحصة غير موجودة");
            return;
        }

        int n=c.getInt(0), p=c.getInt(2), a=c.getInt(3);
        String dt=c.getString(1);
        double price=c.getDouble(4);
        c.close();

        String details = "رقم الحصة: "+n+
                "\nالتاريخ: "+dt+
                "\nالحاضرون: "+p+
                "\nالغائبون: "+a+
                "\nإجمالي التلاميذ: "+(p+a)+
                "\nسعر التلميذ: "+money(price)+" دج"+
                "\nمداخيل الحصة: "+money(p*price)+" دج";

        new AlertDialog.Builder(context)
                .setTitle("تفاصيل الحصة")
                .setMessage(details)
                .setPositiveButton("تعديل الحصة",(d,w)->showEditSession(id))
                .setNegativeButton("حذف الحصة",(d,w)->confirmDeleteSession(id))
                .setNeutralButton("إغلاق",null)
                .show();
    }

    // حذف الحصة
    private void confirmDeleteSession(long id) {
        new AlertDialog.Builder(context)
                .setTitle("تأكيد حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة نهائياً؟\nلن يمكن استرجاع بياناتها بعد الحذف.")
                .setPositiveButton("حذف نهائياً",(d,w)->{
                    int deleted = databaseHelper.getWritableDatabase().delete(
                            "group_sessions","id=? AND group_id=?",
                            new String[]{String.valueOf(id),String.valueOf(groupId)});
                    toast(deleted>0?"تم حذف الحصة":"تعذر حذف الحصة");
                    if (deleted>0) showSessions();
                })
                .setNegativeButton("إلغاء",null)
                .show();
    }

    // الملخص المالي
    private void showFinancialSummary() {
        LinearLayout form = createForm();
        EditText from = input("من تاريخ yyyy-MM-dd");
        EditText to = input("إلى تاريخ yyyy-MM-dd");
        from.setText(today());
        to.setText(today());
        form.addView(from);
        form.addView(to);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("الملخص المالي")
                .setMessage("حدد الفترة التي تريد حساب مداخيلها")
                .setView(form)
                .setPositiveButton("عرض الملخص",null)
                .setNegativeButton("عودة",null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    String f=from.getText().toString().trim();
                    String t=to.getText().toString().trim();

                    if (!isValidDate(f)||!isValidDate(t)) {
                        toast("أدخل التاريخ بصيغة yyyy-MM-dd");
                        return;
                    }
                    if (f.compareTo(t)>0) {
                        toast("تاريخ البداية يجب أن يسبق النهاية");
                        return;
                    }
                    dialog.dismiss();
                    calculateFinancialSummary(f,t);
                }));
        dialog.show();
    }

    private void calculateFinancialSummary(String from,String to) {
        Cursor c = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT session_number,present_count,absent_count,price_per_student " +
                "FROM group_sessions WHERE group_id=? AND session_date>=? AND session_date<=? " +
                "ORDER BY session_date ASC,session_number ASC",
                new String[]{String.valueOf(groupId),from,to});

        int count=0,present=0,absent=0;
        double income=0;
        StringBuilder numbers = new StringBuilder();

        try {
            while (c.moveToNext()) {
                count++;
                int n=c.getInt(0), p=c.getInt(1), a=c.getInt(2);
                present+=p;
                absent+=a;
                income+=p*c.getDouble(3);
                if (numbers.length()>0) numbers.append("، ");
                numbers.append(n);
            }
        } finally {
            c.close();
        }

        showFinancialResult(from,to,count,present,absent,
                count==0?0:(double)present/count,income,numbers.toString());
    }

    private void showFinancialResult(String from,String to,int count,
            int present,int absent,double average,double income,String numbers) {

        LinearLayout content = vertical(BACKGROUND);
        content.setPadding(dp(18),dp(15),dp(18),dp(15));

        addCentered(content,"الفوج: "+groupName,20,BLUE,true,0);
        addCentered(content,"من "+from+" إلى "+to,13,TEXT,false,8);

        summaryRow(content,"عدد الحصص",String.valueOf(count),BLUE);
        summaryRow(content,"مجموع الحاضرين",String.valueOf(present),GREEN);
        summaryRow(content,"مجموع الغائبين",String.valueOf(absent),RED);
        summaryRow(content,"متوسط الحضور",String.format(Locale.US,"%.2f",average),BLUE);

        View line = new View(context);
        line.setBackgroundColor(GOLD);
        LinearLayout.LayoutParams lp = size(-1,2);
        lp.setMargins(0,dp(12),0,dp(12));
        content.addView(line,lp);

        addCentered(content,"أرقام الحصص المسجلة خلال الفترة",14,BLUE,true,0);
        String sessionText = count==0?"لا توجد حصص":
                "الحصة "+numbers.replace("، ","، الحصة ");
        addCentered(content,sessionText,15,TEXT,true,8);

        addCentered(content,"إجمالي المداخيل خلال الفترة",16,BLUE,true,8);
        addCentered(content,money(income)+" دج",27,GREEN,true,8);

        if (count>0)
            addCentered(content,"الحصص التي قدمها الفوج خلال الفترة المحددة هي: "+sessionText,
                    13,TEXT,false,8);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);

        new AlertDialog.Builder(context)
                .setTitle("نتيجة الملخص المالي")
                .setView(scroll)
                .setPositiveButton("عودة",null)
                .show();
    }

    private void summaryRow(LinearLayout content,String label,String value,int color) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0,dp(8),0,dp(8));

        TextView name = text(label,14,TEXT,false);
        row.addView(name,new LinearLayout.LayoutParams(0,-2,1));

        TextView amount = text(value,16,color,true);
        amount.setGravity(Gravity.CENTER);
        row.addView(amount);
        content.addView(row);
    }

    // أدوات النماذج
    private LinearLayout createForm() {
        LinearLayout l = vertical(Color.WHITE);
        l.setPadding(dp(20),dp(10),dp(20),dp(10));
        return l;
    }

    private EditText input(String hint) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setTextColor(TEXT);
        e.setPadding(dp(12),dp(9),dp(12),dp(9));
        return e;
    }

    private EditText numberInput(String hint,boolean decimal) {
        EditText e = input(hint);
        e.setInputType(decimal
                ? InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL
                : InputType.TYPE_CLASS_NUMBER);
        return e;
    }

    // أدوات مساعدة
    private int parseInt(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (Exception e) { return 0; }
    }

    private double parseDouble(String s) {
        try { return Double.parseDouble(s.trim()); }
        catch (Exception e) { return 0; }
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());
    }

    private boolean isValidDate(String date) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd",Locale.US);
        f.setLenient(false);
        try {
            Date d=f.parse(date);
            return d!=null && f.format(d).equals(date);
        } catch (ParseException e) {
            return false;
        }
    }

    private String money(double value) {
        return String.format(Locale.US,"%.2f",value);
    }

    private LinearLayout vertical(int background) {
        LinearLayout l = new LinearLayout(context);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(background);
        return l;
    }

    private TextView text(String value,int size,int color,boolean bold) {
        TextView t = new TextView(context);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }

    private void addCentered(LinearLayout parent,String value,int size,
                             int color,boolean bold,int top) {
        TextView t = text(value,size,color,bold);
        t.setGravity(Gravity.CENTER);
        if (top>0) t.setPadding(0,dp(top),0,0);
        parent.addView(t);
    }

    private GradientDrawable gradient(int start,int end,int radius) {
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{start,end});
        if (radius>0) bg.setCornerRadius(dp(radius));
        return bg;
    }

    private TextView primaryButton(String value) {
        TextView t = text(value,16,Color.WHITE,true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(gradient(BLUE,DARK_BLUE,30));
        return t;
    }

    private TextView outlineButton(String value) {
        TextView t = text(value,19,BLUE,true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12),dp(12),dp(12),dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(35));
        bg.setStroke(dp(2),BLUE);
        t.setBackground(bg);
        return t;
    }

    private void gap(LinearLayout row,int width) {
        row.addView(new View(context),new LinearLayout.LayoutParams(dp(width),1));
    }

    private LinearLayout.LayoutParams size(int width,int height) {
        return new LinearLayout.LayoutParams(
                width<0?width:dp(width),
                height<0?height:dp(height));
    }

    private int dp(float value) {
        return (int)(value*context.getResources()
                .getDisplayMetrics().density+0.5f);
    }

    private void toast(String message) {
        Toast.makeText(context,message,Toast.LENGTH_SHORT).show();
    }
}
