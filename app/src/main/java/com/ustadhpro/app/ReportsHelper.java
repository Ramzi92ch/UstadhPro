
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class ReportsHelper {

    private final Context context;
    private final DatabaseHelper helper;

    private final int navy = Color.rgb(18, 35, 65);
    private final int blue = Color.rgb(42, 91, 160);
    private final int green = Color.rgb(35, 145, 105);
    private final int gold = Color.rgb(218, 180, 95);

    public ReportsHelper(Context context) {
        this.context = context;
        this.helper = new DatabaseHelper(context);
    }

    public static class FinancialReport {
        public double totalDue;
        public double totalPaid;
        public double remaining;
        public int sessionsCount;

        public FinancialReport(double due, double paid, int count) {
            totalDue = due;
            totalPaid = paid;
            remaining = due - paid;
            sessionsCount = count;
        }
    }

    private double getTotal(
            SQLiteDatabase db,
            String sql) {

        Cursor cursor = db.rawQuery(sql, null);
        double result = 0;

        try {
            if (cursor.moveToFirst()) {
                result = cursor.getDouble(0);
            }
        } finally {
            cursor.close();
        }

        return result;
    }

    private int getCount(
            SQLiteDatabase db,
            String table) {

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + table,
                null
        );

        int count = 0;

        try {
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
        } finally {
            cursor.close();
        }

        return count;
    }

    public FinancialReport getOverallReport() {

        SQLiteDatabase db = helper.getReadableDatabase();

        double groupDue = getTotal(
                db,
                "SELECT IFNULL(SUM(present_count * price_per_student),0) " +
                "FROM group_sessions"
        );

        double individualDue = getTotal(
                db,
                "SELECT IFNULL(SUM(amount),0) " +
                "FROM individual_sessions"
        );

        double groupPaid = getTotal(
                db,
                "SELECT IFNULL(SUM(amount),0) " +
                "FROM group_payments"
        );

        double individualPaid = getTotal(
                db,
                "SELECT IFNULL(SUM(amount),0) " +
                "FROM individual_payments"
        );

        int groupSessions = getCount(db, "group_sessions");
        int individualSessions = getCount(db, "individual_sessions");

        return new FinancialReport(
                groupDue + individualDue,
                groupPaid + individualPaid,
                groupSessions + individualSessions
        );
    }

    private String money(double amount) {
        return String.format(
                Locale.US,
                "%,.2f دج",
                amount
        );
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

        if (bold) {
            view.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );
        }

        return view;
    }

    private void addReportItem(
            LinearLayout layout,
            String title,
            String value,
            int color) {

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(18, 14, 18, 14);

        row.addView(createText(
                title,
                14,
                Color.GRAY,
                false
        ));

        TextView amount = createText(
                value,
                19,
                color,
                true
        );

        row.addView(amount);
        layout.addView(row);

        ViewDivider divider = new ViewDivider(context);
        layout.addView(divider);
    }

    private class ViewDivider extends android.view.View {

        public ViewDivider(Context context) {
            super(context);
            setBackgroundColor(Color.rgb(230, 234, 240));

            setLayoutParams(
                    new LinearLayout.LayoutParams(
                            -1,
                            1
                    )
            );
        }
    }

    public void showReports() {

        try {

            FinancialReport report = getOverallReport();

            SQLiteDatabase db = helper.getReadableDatabase();

            int schools = getCount(db, "schools");
            int groups = getCount(db, "groups_table");
            int students = getCount(db, "students");

            LinearLayout layout = new LinearLayout(context);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(18, 15, 18, 15);

            layout.addView(createText(
                    "UstadhPro",
                    24,
                    navy,
                    true
            ));

            TextView subtitle = createText(
                    "التقرير المالي والإحصائي الشامل",
                    14,
                    Color.GRAY,
                    false
            );

            layout.addView(subtitle);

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

            addReportItem(
                    layout,
                    "المبلغ المتبقي",
                    money(report.remaining),
                    report.remaining > 0 ? gold : green
            );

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

            TextView footer = createText(
                    "UstadhPro • نظام إدارة الأستاذ",
                    11,
                    Color.GRAY,
                    false
            );

            footer.setGravity(Gravity.CENTER);
            layout.addView(footer);

            android.widget.ScrollView scroll =
                    new android.widget.ScrollView(context);

            scroll.addView(layout);

            new AlertDialog.Builder(context)
                    .setTitle("التقارير والإحصائيات")
                    .setView(scroll)
                    .setPositiveButton("إغلاق", null)
                    .show();

        } catch (Exception e) {

            new AlertDialog.Builder(context)
                    .setTitle("خطأ في التقارير")
                    .setMessage(
                            "تعذر تحميل التقارير:\n" +
                            e.getMessage()
                    )
                    .setPositiveButton("حسناً", null)
                    .show();
        }
    }
}
