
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

import java.util.Locale;

public class GroupPaymentManager {

    private final Activity activity;
    private final DatabaseHelper helper;
    private final long groupId;
    private final String groupName;

    private final int navy = Color.rgb(20, 39, 68);
    private final int blue = Color.rgb(49, 91, 145);
    private final int gold = Color.rgb(211, 177, 105);
    private final int background = Color.rgb(244, 246, 250);
    private final int dark = Color.rgb(38, 48, 65);
    private final int green = Color.rgb(38, 125, 91);
    private final int red = Color.rgb(190, 65, 65);

    public GroupPaymentManager(Context context,
                               long groupId,
                               String groupName) {
        this.activity = (Activity) context;
        this.helper = new DatabaseHelper(context);
        this.groupId = groupId;
        this.groupName = groupName;
    }

    public GroupPaymentManager(Context context, long groupId) {
        this(context, groupId, "الفوج");
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private Button button(String value, int color) {
        Button b = new Button(activity);
        b.setText(value);
        b.setTextColor(Color.WHITE);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setBackground(shape(color, 18));
        return b;
    }

    private LinearLayout card() {
        LinearLayout c = vertical();
        c.setPadding(18, 16, 18, 16);
        c.setBackground(shape(Color.WHITE, 20));
        c.setElevation(3);
        return c;
    }

    private void header(LinearLayout root, String subtitle) {
        LinearLayout h = vertical();
        h.setPadding(22, 24, 22, 24);
        h.setBackground(shape(navy, 0));

        TextView title = text("UstadhPro", 26, gold);
        title.setTypeface(null, Typeface.BOLD);

        h.addView(title);
        h.addView(text(subtitle, 14, Color.WHITE));

        root.addView(h);
    }

    private void page(LinearLayout root) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);
        scroll.addView(root);
        activity.setContentView(scroll);
    }

    private void space(LinearLayout l, int height) {
        View v = new View(activity);
        l.addView(v, new LinearLayout.LayoutParams(-1, height));
    }

    private EditText field(String hint) {
        EditText e = new EditText(activity);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(15);
        return e;
    }

    private void message(String value) {
        Toast.makeText(activity, value, Toast.LENGTH_SHORT).show();
    }

    public void showPayments() {
        LinearLayout root = vertical();
        header(root, "المدفوعات • " + groupName);

        LinearLayout body = vertical();
        body.setPadding(18, 20, 18, 25);

        TextView title = text("سجل المدفوعات", 22, navy);
        title.setTypeface(null, Typeface.BOLD);
        body.addView(title);

        body.addView(text(
                "متابعة جميع المبالغ المدفوعة للفوج",
                13, Color.GRAY));

        space(body, 18);

        double total = getTotalPayments();

        LinearLayout summary = card();
        summary.addView(text("إجمالي المدفوعات", 14, Color.GRAY));

        TextView amount = text(
                formatMoney(total), 25, green);
        amount.setTypeface(null, Typeface.BOLD);
        summary.addView(amount);

        body.addView(summary);
        space(body, 18);

        Button add = button("+ تسجيل دفعة جديدة", blue);
        body.addView(add);
        add.setOnClickListener(v -> addPayment());

        space(body, 18);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT id, amount, payment_date, notes " +
                "FROM group_payments WHERE group_id=? " +
                "ORDER BY payment_date DESC, id DESC",
                new String[]{String.valueOf(groupId)});

        if (c.getCount() == 0) {
            TextView empty = text(
                    "لا توجد مدفوعات مسجلة لهذا الفوج.",
                    15, Color.GRAY);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(5, 35, 5, 35);
            body.addView(empty);
        }

        while (c.moveToNext()) {
            long paymentId = c.getLong(0);
            double value = c.getDouble(1);
            String date = c.getString(2);
            String notes = c.getString(3);

            LinearLayout item = card();

            TextView paymentTitle = text(
                    formatMoney(value), 20, green);
            paymentTitle.setTypeface(null, Typeface.BOLD);

            item.addView(paymentTitle);
            item.addView(text(
                    "تاريخ الدفع: " + date, 14, dark));

            if (notes != null && !notes.trim().isEmpty()) {
                item.addView(text(
                        "ملاحظات: " + notes, 13, Color.GRAY));
            }

            space(item, 12);

            Button delete = button("حذف الدفعة", red);
            item.addView(delete);

            delete.setOnClickListener(v ->
                    confirmDelete(paymentId));

            body.addView(item);
            space(body, 12);
        }

        c.close();
        db.close();

        Button back = button("العودة إلى القائمة السابقة", navy);
        body.addView(back);

        back.setOnClickListener(v -> showPayments());

        root.addView(body);
        page(root);
    }

    private void addPayment() {
        EditText amount = field("مبلغ الدفعة بالدينار");
        EditText date = field("تاريخ الدفع YYYY-MM-DD");
        EditText notes = field("ملاحظات");

        amount.setInputType(8194);

        LinearLayout box = vertical();
        box.setPadding(20, 8, 20, 5);

        TextView title = text(
                "بيانات الدفعة الجديدة", 17, navy);
        title.setTypeface(null, Typeface.BOLD);

        box.addView(title);
        box.addView(amount);
        box.addView(date);
        box.addView(notes);

        new AlertDialog.Builder(activity)
                .setTitle("تسجيل دفعة")
                .setView(box)
                .setPositiveButton("حفظ الدفعة", (dialog, which) -> {
                    try {
                        String amountText =
                                amount.getText().toString().trim();

                        String paymentDate =
                                date.getText().toString().trim();

                        double value =
                                Double.parseDouble(amountText);

                        if (value <= 0) {
                            message("يجب أن يكون المبلغ أكبر من صفر");
                            return;
                        }

                        if (!paymentDate.matches(
                                "\\d{4}-\\d{2}-\\d{2}")) {
                            message("أدخل التاريخ بصيغة YYYY-MM-DD");
                            return;
                        }

                        ContentValues cv = new ContentValues();
                        cv.put("group_id", groupId);
                        cv.put("amount", value);
                        cv.put("payment_date", paymentDate);
                        cv.put("notes",
                                notes.getText().toString().trim());

                        SQLiteDatabase db =
                                helper.getWritableDatabase();

                        long result = db.insert(
                                "group_payments", null, cv);

                        db.close();

                        if (result == -1) {
                            message("تعذر حفظ الدفعة");
                            return;
                        }

                        showPayments();
                        message("تم تسجيل الدفعة بنجاح");

                    } catch (Exception e) {
                        message("تحقق من المبلغ والتاريخ");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDelete(long paymentId) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف الدفعة")
                .setMessage(
                        "هل أنت متأكد من حذف هذه الدفعة؟")
                .setPositiveButton("حذف", (dialog, which) -> {
                    SQLiteDatabase db =
                            helper.getWritableDatabase();

                    int result = db.delete(
                            "group_payments",
                            "id=? AND group_id=?",
                            new String[]{
                                    String.valueOf(paymentId),
                                    String.valueOf(groupId)
                            });

                    db.close();

                    if (result > 0) {
                        showPayments();
                        message("تم حذف الدفعة");
                    } else {
                        message("تعذر حذف الدفعة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private double getTotalPayments() {
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM group_payments WHERE group_id=?",
                new String[]{String.valueOf(groupId)});

        double total = 0;

        if (c.moveToFirst()) {
            total = c.getDouble(0);
        }

        c.close();
        db.close();

        return total;
    }

    private String formatMoney(double amount) {
        return String.format(
                Locale.US, "%.2f دج", amount);
    }
}
