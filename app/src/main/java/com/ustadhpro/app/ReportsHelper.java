
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

public class ReportsHelper {

    private final Context context;
    private final DatabaseHelper helper;

    private final int navy = Color.rgb(18, 35, 65);
    private final int blue = Color.rgb(42, 91, 160);
    private final int green = Color.rgb(35, 145, 105);
    private final int red = Color.rgb(190, 55, 55);
    private final int gold = Color.rgb(218, 180, 95);
    private final int background = Color.rgb(239, 244, 255);

    public ReportsHelper(Context context) {
        this.context = context;
        this.helper = new DatabaseHelper(context);
    }

    public static class FinancialReport {
        public double totalDue;
        public double totalPaid;
        public double remaining;
        public int sessionsCount;

        public FinancialReport(
                double due,
                double paid,
                int count) {

            totalDue = due;
            totalPaid = paid;
            remaining = due - paid;
            sessionsCount = count;
        }
    }

    private double queryDouble(
            SQLiteDatabase db,
            String sql,
            String[] args) {

        Cursor cursor = db.rawQuery(sql, args);

        try {
            return cursor.moveToFirst()
                    ? cursor.getDouble(0) : 0;
        } finally {
            cursor.close();
        }
    }

    private int queryInt(
            SQLiteDatabase db,
            String sql,
            String[] args) {

        Cursor cursor = db.rawQuery(sql, args);

        try {
            return cursor.moveToFirst()
                    ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    private String[] dateArgs(
            String schoolId,
            String from,
            String to) {

        ArrayList<String> args = new ArrayList<>();

        if (schoolId != null) {
            args.add(schoolId);
        }

        if (from != null && !from.trim().isEmpty()) {
            args.add(from);
        }

        if (to != null && !to.trim().isEmpty()) {
            args.add(to);
        }

        return args.toArray(new String[0]);
    }

    private String dateCondition(
            String column,
            String from,
            String to) {

        String condition = "";

        if (from != null && !from.trim().isEmpty()) {
            condition += " AND " + column + " >= ?";
        }

        if (to != null && !to.trim().isEmpty()) {
            condition += " AND " + column + " <= ?";
        }

        return condition;
    }

    public FinancialReport getOverallReport() {
        return getReport(null, null, null);
    }

    private FinancialReport getReport(
            String schoolId,
            String from,
            String to) {

        SQLiteDatabase db = helper.getReadableDatabase();

        String groupJoin =
                " FROM group_sessions gs " +
                "INNER JOIN groups_table g " +
                "ON g.id = gs.group_id WHERE 1=1";

        String individualJoin =
                " FROM individual_sessions ins " +
                "INNER JOIN students st " +
                "ON st.id = ins.student_id WHERE 1=1";

        String groupPaymentJoin =
                " FROM group_payments gp " +
                "INNER JOIN groups_table g " +
                "ON g.id = gp.group_id WHERE 1=1";

        String individualPaymentJoin =
                " FROM individual_payments ip " +
                "INNER JOIN students st " +
                "ON st.id = ip.student_id WHERE 1=1";

        String schoolGroup = schoolId == null
                ? "" : " AND g.school_id = ?";

        String schoolIndividual = schoolId == null
                ? "" : " AND st.school_id = ?";

        double groupDue = queryDouble(
                db,
                "SELECT COALESCE(SUM(" +
                        "gs.present_count * gs.price_per_student),0)" +
                        groupJoin +
                        schoolGroup +
                        dateCondition("gs.session_date", from, to),
                dateArgs(schoolId, from, to)
        );

        double individualDue = queryDouble(
                db,
                "SELECT COALESCE(SUM(ins.amount),0)" +
                        individualJoin +
                        schoolIndividual +
                        dateCondition("ins.session_date", from, to),
                dateArgs(schoolId, from, to)
        );

        double groupPaid = queryDouble(
                db,
                "SELECT COALESCE(SUM(gp.amount),0)" +
                        groupPaymentJoin +
                        schoolGroup +
                        dateCondition("gp.payment_date", from, to),
                dateArgs(schoolId, from, to)
        );

        double individualPaid = queryDouble(
                db,
                "SELECT COALESCE(SUM(ip.amount),0)" +
                        individualPaymentJoin +
                        schoolIndividual +
                        dateCondition("ip.payment_date", from, to),
                dateArgs(schoolId, from, to)
        );

        int groupSessions = queryInt(
                db,
                "SELECT COUNT(*)" +
                        groupJoin +
                        schoolGroup +
                        dateCondition("gs.session_date", from, to),
                dateArgs(schoolId, from, to)
        );

        int individualSessions = queryInt(
                db,
                "SELECT COUNT(*)" +
                        individualJoin +
                        schoolIndividual +
                        dateCondition("ins.session_date", from, to),
                dateArgs(schoolId, from, to)
        );

        return new FinancialReport(
                groupDue + individualDue,
                groupPaid + individualPaid,
                groupSessions + individualSessions
        );
    }
    
    private int getCount(
            SQLiteDatabase db,
            String table,
            String schoolId) {

        String sql;
        String[] args;

        if (schoolId == null) {
            sql = "SELECT COUNT(*) FROM " + table;
            args = null;

        } else if ("groups_table".equals(table)) {
            sql = "SELECT COUNT(*) FROM groups_table WHERE school_id=?";
            args = new String[]{schoolId};

        } else if ("students".equals(table)) {
            sql = "SELECT COUNT(*) FROM students WHERE school_id=?";
            args = new String[]{schoolId};

        } else {
            sql = "SELECT COUNT(*) FROM " + table;
            args = null;
        }

        return queryInt(db, sql, args);
    }

    private String money(double amount) {
        return String.format(Locale.US, "%,.2f دج", amount);
    }

    private int dp(float value) {
        return (int) (value * context.getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable roundedBackground(
            int color,
            int strokeColor,
            int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        if (strokeColor != Color.TRANSPARENT) {
            drawable.setStroke(dp(1), strokeColor);
        }

        return drawable;
    }

    private TextView createText(
            String value,
            int size,
            int color,
            boolean bold) {

        TextView view = new TextView(context);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.RIGHT);
        view.setPadding(dp(4), dp(3), dp(4), dp(3));

        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return view;
    }

    private void addReportItem(
            LinearLayout layout,
            String title,
            String value,
            int color) {

        LinearLayout card = new LinearLayout(context);

        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(
                dp(15), dp(11), dp(15), dp(11));

        card.setBackground(roundedBackground(
                Color.WHITE,
                Color.rgb(224, 232, 245),
                14
        ));

        TextView titleView = createText(
                title,
                13,
                Color.rgb(115, 125, 145),
                false
        );

        TextView valueView = createText(
                value,
                19,
                color,
                true
        );

        card.addView(titleView);
        card.addView(valueView);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, dp(5), 0, dp(5));

        layout.addView(card, params);
    }

    public void showReports() {
        try {
            showSchoolPicker();
        } catch (Exception e) {
            showError(e);
        }
    }

    // دعم استدعاء SchoolManager عندما يكون schoolId من النوع long.
    public void showSchoolFinancialReport(
            long schoolId,
            String schoolName) {

        showSchoolFinancialReport(
                String.valueOf(schoolId),
                schoolName
        );
    }

    // دعم استدعاء الدالة عندما يكون schoolId من النوع String.
    public void showSchoolFinancialReport(
            String schoolId,
            String schoolName) {

        try {
            if (schoolId == null ||
                    schoolId.trim().isEmpty()) {

                Toast.makeText(
                        context,
                        "معرّف المؤسسة غير صالح",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            showDateFilter(schoolId, schoolName);

        } catch (Exception e) {
            showError(e);
        }
    }

    private void showSchoolPicker() {

        SQLiteDatabase db = helper.getReadableDatabase();

        ArrayList<String> names = new ArrayList<>();
        ArrayList<String> ids = new ArrayList<>();

        names.add("جميع المؤسسات");
        ids.add(null);

        Cursor cursor = db.rawQuery(
                "SELECT id, name FROM schools ORDER BY name",
                null
        );

        try {
            while (cursor.moveToNext()) {
                ids.add(String.valueOf(cursor.getLong(0)));
                names.add(cursor.getString(1));
            }
        } finally {
            cursor.close();
        }

        String[] options = names.toArray(new String[0]);

        new AlertDialog.Builder(context)
                .setTitle("اختر المؤسسة")
                .setItems(options, (dialog, which) -> {

                    showDateFilter(
                            ids.get(which),
                            names.get(which)
                    );

                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showDateFilter(
            String schoolId,
            String schoolName) {

        LinearLayout form = new LinearLayout(context);

        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(
                dp(18), dp(10), dp(18), dp(10));

        TextView hint = createText(
                "اترك التاريخ فارغاً لعرض كل الفترات.\n" +
                "استخدم الصيغة: yyyy-MM-dd",
                13,
                navy,
                false
        );

        form.addView(hint);

        EditText from = new EditText(context);
        from.setSingleLine(true);
        from.setTextSize(14);
        from.setHint("من تاريخ (مثال 2026-01-01)");

        form.addView(from);

        EditText to = new EditText(context);
        to.setSingleLine(true);
        to.setTextSize(14);
        to.setHint("إلى تاريخ (مثال 2026-12-31)");

        form.addView(to);

        new AlertDialog.Builder(context)
                .setTitle("تحديد فترة التقرير")
                .setView(form)
                .setPositiveButton(
                        "عرض التقرير",
                        (dialog, which) -> {

                    String start =
                            from.getText().toString().trim();

                    String end =
                            to.getText().toString().trim();

                    if ((!start.isEmpty() &&
                            !isValidDate(start)) ||
                            (!end.isEmpty() &&
                            !isValidDate(end))) {

                        Toast.makeText(
                                context,
                                "أدخل التاريخ بصيغة yyyy-MM-dd",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    if (!start.isEmpty() &&
                            !end.isEmpty() &&
                            start.compareTo(end) > 0) {

                        Toast.makeText(
                                context,
                                "تاريخ البداية يجب أن يسبق تاريخ النهاية",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    showReportResult(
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

        if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }

        try {
            java.text.SimpleDateFormat format =
                    new java.text.SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.US
                    );

            format.setLenient(false);
            format.parse(value);

            return true;

        } catch (Exception e) {
            return false;
        }
    }
    
    private void showReportResult(
            String schoolId,
            String schoolName,
            String from,
            String to) {

        try {
            FinancialReport report =
                    getReport(schoolId, from, to);

            SQLiteDatabase db =
                    helper.getReadableDatabase();

            int schools = schoolId == null
                    ? getCount(db, "schools", null)
                    : 1;

            int groups =
                    getCount(db, "groups_table", schoolId);

            int students =
                    getCount(db, "students", schoolId);

            LinearLayout layout = new LinearLayout(context);

            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(
                    dp(16), dp(14), dp(16), dp(16));

            layout.setBackgroundColor(background);

            // عنوان التقرير
            TextView heading = createText(
                    "UstadhPro",
                    26,
                    navy,
                    true
            );

            heading.setGravity(Gravity.CENTER);
            layout.addView(heading);

            TextView goldLine = createText(
                    "━━━━━━━━━━━━━━━━━━━━",
                    13,
                    gold,
                    true
            );

            goldLine.setGravity(Gravity.CENTER);
            layout.addView(goldLine);

            TextView subtitle = createText(
                    "التقرير المالي والإحصائي",
                    15,
                    blue,
                    true
            );

            subtitle.setGravity(Gravity.CENTER);
            layout.addView(subtitle);

            // معلومات التقرير
            addReportItem(
                    layout,
                    "المؤسسة",
                    schoolId == null
                            ? "جميع المؤسسات"
                            : schoolName,
                    blue
            );

            String period =
                    (from.isEmpty() ? "كل الفترات" : from) +
                    "  —  " +
                    (to.isEmpty() ? "حتى الآن" : to);

            addReportItem(
                    layout,
                    "الفترة المحددة",
                    period,
                    navy
            );

            // المعلومات المالية
            addReportItem(
                    layout,
                    "إجمالي المستحقات",
                    money(report.totalDue),
                    blue
            );

            addReportItem(
                    layout,
                    "إجمالي المدفوعات",
                    money(report.totalPaid),
                    green
            );

            int remainingColor;
            String remainingTitle;

            if (report.remaining > 0) {
                remainingColor = red;
                remainingTitle = "المبلغ المتبقي";

            } else if (report.remaining < 0) {
                remainingColor = green;
                remainingTitle = "الدفعات الزائدة";

            } else {
                remainingColor = navy;
                remainingTitle = "الحساب متوازن";
            }

            addReportItem(
                    layout,
                    remainingTitle,
                    money(Math.abs(report.remaining)),
                    remainingColor
            );

            // الإحصائيات
            addReportItem(
                    layout,
                    "عدد الحصص المسجلة",
                    String.valueOf(report.sessionsCount),
                    navy
            );

            addReportItem(
                    layout,
                    "عدد المؤسسات",
                    String.valueOf(schools),
                    blue
            );

            addReportItem(
                    layout,
                    "عدد الأفواج",
                    String.valueOf(groups),
                    blue
            );

            addReportItem(
                    layout,
                    "عدد التلاميذ",
                    String.valueOf(students),
                    blue
            );

            // التذييل
            TextView footer = createText(
                    "UstadhPro • نظام إدارة الأستاذ",
                    11,
                    Color.GRAY,
                    false
            );

            footer.setGravity(Gravity.CENTER);
            footer.setPadding(
                    0, dp(14), 0, dp(5));

            layout.addView(footer);

            ScrollView scroll = new ScrollView(context);
            scroll.setFillViewport(false);
            scroll.addView(layout);

            new AlertDialog.Builder(context)
                    .setTitle("التقارير والإحصائيات")
                    .setView(scroll)
                    .setNeutralButton(
                            "تقرير آخر",
                            (dialog, which) -> showSchoolPicker()
                    )
                    .setPositiveButton("إغلاق", null)
                    .show();

        } catch (Exception e) {
            showError(e);
        }
    }

    private void showError(Exception e) {

        String message = e.getMessage();

        new AlertDialog.Builder(context)
                .setTitle("خطأ في التقارير")
                .setMessage(
                        "تعذر تحميل التقارير:\n" +
                        (message == null
                                ? "خطأ غير معروف"
                                : message)
                )
                .setPositiveButton("حسناً", null)
                .show();
    }
}
