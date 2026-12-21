package com.ustadhpro.app;

import android.app.Activity;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

public class ReportsHelper {

    private final Context context;
    private final DatabaseHelper helper;

    private final int navy = Color.rgb(18, 35, 65);
    private final int blue = Color.rgb(42, 91, 160);
    private final int gold = Color.rgb(218, 180, 95);
    private final int background = Color.rgb(244, 247, 251);
    private final int dark = Color.rgb(40, 48, 62);
    private final int gray = Color.rgb(120, 130, 145);
    private final int green = Color.rgb(35, 145, 105);

    public ReportsHelper(Context context) {
        this.context = context;
        this.helper = new DatabaseHelper(context);
    }

    public void showReports() {

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(background);

        root.addView(header());

        ScrollView scroll = new ScrollView(context);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(18), dp(18), dp(25));

        content.addView(sectionTitle("الإحصائيات العامة"));

        addStatCard(content, "عدد المؤسسات",
                String.valueOf(count("schools")), blue);

        addStatCard(content, "عدد الأفواج",
                String.valueOf(count("groups_table")), navy);

        addStatCard(content, "عدد التلاميذ",
                String.valueOf(count("students")), green);

        addSpace(content, 15);

        content.addView(sectionTitle("الحصص التعليمية"));

        addStatCard(content, "الحصص الجماعية",
                String.valueOf(count("group_sessions")), blue);

        addStatCard(content, "الحصص الفردية",
                String.valueOf(count("individual_sessions")), navy);

        addSpace(content, 15);

        content.addView(sectionTitle("الوضعية المالية"));

        double groupIncome = getGroupIncome();
        double individualIncome = getIndividualIncome();
        double groupPayments = getGroupPayments();
        double individualPayments = getIndividualPayments();

        addMoneyCard(content, "مداخيل الحصص الجماعية",
                groupIncome, blue);

        addMoneyCard(content, "مداخيل الحصص الفردية",
                individualIncome, navy);

        addMoneyCard(content, "مدفوعات الأفواج",
                groupPayments, green);

        addMoneyCard(content, "مدفوعات التلاميذ الفرديين",
                individualPayments, green);

        addSpace(content, 12);

        double totalIncome = groupIncome + individualIncome;
        double totalPayments = groupPayments + individualPayments;

        addTotalCard(content, "إجمالي المداخيل",
                totalIncome);

        addTotalCard(content, "إجمالي المدفوعات",
                totalPayments);

        addSpace(content, 20);

        TextView note = text(
                "UstadhPro | نظام إدارة الأستاذ",
                13, gray, false);

        note.setGravity(Gravity.CENTER);
        content.addView(note);

        scroll.addView(content);
        root.addView(scroll);

        if (context instanceof Activity) {
            ((Activity) context).setContentView(root);
        }
    }

    private View header() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(25), dp(20), dp(25));
        layout.setBackgroundColor(navy);

        TextView title = text(
                "التقارير والإحصائيات",
                23, Color.WHITE, true);

        TextView subtitle = text(
                "نظرة شاملة على نشاطك التعليمي",
                14, gold, false);

        layout.addView(title);
        addSpace(layout, 7);
        layout.addView(subtitle);

        return layout;
    }

    private TextView sectionTitle(String value) {

        TextView view = text(value, 18, navy, true);
        view.setPadding(dp(3), dp(8), dp(3), dp(10));

        return view;
    }

    private void addStatCard(
            LinearLayout parent,
            String title,
            String value,
            int accent) {

        LinearLayout card = createCard();

        LinearLayout line = new LinearLayout(context);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setOrientation(LinearLayout.HORIZONTAL);

        View indicator = new View(context);
        indicator.setBackgroundColor(accent);

        LinearLayout.LayoutParams indicatorParams =
                new LinearLayout.LayoutParams(dp(5), dp(42));

        line.addView(indicator, indicatorParams);

        LinearLayout details = new LinearLayout(context);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(13), 0, 0, 0);

        details.addView(text(title, 14, gray, false));
        addSpace(details, 5);
        details.addView(text(value, 23, navy, true));

        line.addView(details);
        card.addView(line);

        parent.addView(card);
        addSpace(parent, 9);
    }

    private void addMoneyCard(
            LinearLayout parent,
            String title,
            double amount,
            int accent) {

        LinearLayout card = createCard();

        TextView name = text(title, 14, gray, false);
        TextView value = text(
                money(amount),
                20, accent, true);

        card.addView(name);
        addSpace(card, 7);
        card.addView(value);

        parent.addView(card);
        addSpace(parent, 9);
    }

    private void addTotalCard(
            LinearLayout parent,
            String title,
            double amount) {

        LinearLayout card = createCard();
        card.setBackground(shape(navy, 16));

        TextView name = text(title, 14, gold, false);
        TextView value = text(
                money(amount),
                23, Color.WHITE, true);

        card.addView(name);
        addSpace(card, 8);
        card.addView(value);

        parent.addView(card);
        addSpace(parent, 10);
    }

    private LinearLayout createCard() {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(16), dp(17), dp(16));
        card.setBackground(shape(Color.WHITE, 15));

        return card;
    }

    private long count(String table) {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT COUNT(*) FROM " + table,
                    null);

            if (cursor.moveToFirst()) {
                return cursor.getLong(0);
            }

        } catch (Exception e) {
            return 0;

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return 0;
    }

    private double getGroupIncome() {

        return queryDouble(
                "SELECT COALESCE(SUM(present_count * price_per_student),0) " +
                "FROM group_sessions");
    }

    private double getIndividualIncome() {

        return queryDouble(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM individual_sessions");
    }

    private double getGroupPayments() {

        return queryDouble(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM group_payments");
    }

    private double getIndividualPayments() {

        return queryDouble(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM individual_payments");
    }

    private double queryDouble(String sql) {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(sql, null);

            if (cursor.moveToFirst()) {
                return cursor.getDouble(0);
            }

        } catch (Exception e) {
            return 0;

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return 0;
    }

    private String money(double amount) {

        return String.format(
                Locale.FRANCE,
                "%,.2f دج",
                amount);
    }

    private TextView text(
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
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private GradientDrawable shape(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private void addSpace(LinearLayout layout, int height) {

        View space = new View(context);

        layout.addView(
                space,
                new LinearLayout.LayoutParams(
                        1, dp(height)));
    }

    private int dp(int value) {

        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density);
    }
}
