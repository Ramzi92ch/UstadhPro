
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
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class GroupPaymentManager {

    private final Context context;
    private final DatabaseHelper helper;
    private final long groupId;
    private final String groupName;

    private final int navy = Color.rgb(20, 35, 65);
    private final int blue = Color.rgb(45, 95, 175);
    private final int background = Color.rgb(245, 247, 251);
    private final int dark = Color.rgb(45, 52, 65);

    public GroupPaymentManager(Context context,
                               long groupId,
                               String groupName) {
        this.context = context;
        this.groupId = groupId;
        this.groupName = groupName;
        this.helper = new DatabaseHelper(context);
    }

    public GroupPaymentManager(Context context, long groupId) {
        this(context, groupId, "الفوج");
    }

    public void showPayments() {
        LinearLayout content = layout();

        content.addView(button("＋ تسجيل دفعة جديدة",
                this::addPayment));

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT id, amount, payment_date, notes " +
                "FROM group_payments WHERE group_id=? " +
                "ORDER BY payment_date DESC, id DESC",
                new String[]{String.valueOf(groupId)});

        double total = 0;

        if (c.getCount() == 0) {
            content.addView(text(
                    "لا توجد مدفوعات مسجلة لهذا الفوج.",
                    15, dark, false));
        }

        while (c.moveToNext()) {
            long paymentId = c.getLong(0);
            double amount = c.getDouble(1);
            String date = c.getString(2);
            String notes = c.getString(3);

            total += amount;

            String details = "المبلغ: " + money(amount)
                    + "\nالتاريخ: " + safe(date);

            if (notes != null && !notes.trim().isEmpty()) {
                details += "\nملاحظات: " + notes;
            }

            final long selectedId = paymentId;

            card(content,
                    "دفعة رقم " + paymentId,
                    details,
                    () -> confirmDelete(selectedId));
        }

        c.close();

        content.addView(text(
                "إجمالي المدفوعات: " + money(total),
                20, navy, true));

        content.addView(button(
                "العودة إلى الفوج",
                () -> new GroupManager(
                        context,
                        getSchoolId(),
                        getSchoolName(),
                        getLevel()).showGroups()));

        showPage("مدفوعات " + groupName, content);
    }

    public void addPayment() {
        LinearLayout form = layout();

        EditText amount = field(
                "المبلغ بالدينار",
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_FLAG_DECIMAL);

        EditText date = field(
                "التاريخ: 2026-12-21",
                InputType.TYPE_CLASS_DATETIME);

        EditText notes = field(
                "ملاحظات (اختياري)",
                InputType.TYPE_CLASS_TEXT);

        date.setText(new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.getDefault()).format(new Date()));

        form.addView(amount);
        form.addView(date);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة")
                .setView(form)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    try {
                        String amountText =
                                amount.getText().toString().trim();

                        String dateText =
                                date.getText().toString().trim();

                        if (amountText.isEmpty() ||
                                dateText.isEmpty()) {
                            message("أدخل المبلغ والتاريخ");
                            return;
                        }

                        double value =
                                Double.parseDouble(amountText);

                        if (value <= 0) {
                            message("يجب أن يكون المبلغ أكبر من صفر");
                            return;
                        }

                        ContentValues cv = new ContentValues();
                        cv.put("group_id", groupId);
                        cv.put("amount", value);
                        cv.put("payment_date", dateText);
                        cv.put("notes",
                                notes.getText().toString().trim());
                        cv.put("created_at", now());

                        long result = helper.getWritableDatabase()
                                .insert("group_payments", null, cv);

                        if (result == -1) {
                            message("تعذّر حفظ الدفعة");
                        } else {
                            message("تم تسجيل الدفعة بنجاح");
                            showPayments();
                        }

                    } catch (Exception e) {
                        message("تحقق من صحة المبلغ المدخل");
                    }
                })
                .show();
    }

    private void confirmDelete(long paymentId) {
        new AlertDialog.Builder(context)
                .setTitle("حذف الدفعة")
                .setMessage("هل تريد حذف هذه الدفعة؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (dialog, which) -> {
                    int rows = helper.getWritableDatabase()
                            .delete(
                                    "group_payments",
                                    "id=? AND group_id=?",
                                    new String[]{
                                            String.valueOf(paymentId),
                                            String.valueOf(groupId)
                                    });

                    if (rows > 0) {
                        message("تم حذف الدفعة");
                    } else {
                        message("تعذّر حذف الدفعة");
                    }

                    showPayments();
                })
                .show();
    }

    public double getTotalPayments() {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(amount),0) " +
                "FROM group_payments WHERE group_id=?",
                new String[]{String.valueOf(groupId)});

        double total = 0;

        if (c.moveToFirst()) {
            total = c.getDouble(0);
        }

        c.close();
        return total;
    }

    private long getSchoolId() {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT school_id FROM groups_table WHERE id=?",
                new String[]{String.valueOf(groupId)});

        long id = -1;
        if (c.moveToFirst()) id = c.getLong(0);
        c.close();
        return id;
    }

    private String getSchoolName() {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT s.name FROM schools s " +
                "INNER JOIN groups_table g ON g.school_id=s.id " +
                "WHERE g.id=?",
                new String[]{String.valueOf(groupId)});

        String name = "";
        if (c.moveToFirst()) name = c.getString(0);
        c.close();
        return name;
    }

    private String getLevel() {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT level FROM groups_table WHERE id=?",
                new String[]{String.valueOf(groupId)});

        String value = "";
        if (c.moveToFirst()) value = c.getString(0);
        c.close();
        return value;
    }

    private void showPage(String title, LinearLayout content) {
        if (!(context instanceof Activity)) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(background);

        TextView header = text(title, 21, Color.WHITE, true);
        header.setGravity(Gravity.CENTER);
        header.setBackgroundColor(navy);
        header.setPadding(dp(16), dp(22), dp(16), dp(22));

        root.addView(header);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);

        root.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1));

        ((Activity) context).setContentView(root);
    }

    private LinearLayout layout() {
        LinearLayout l = new LinearLayout(context);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(16), dp(16), dp(24));
        return l;
    }

    private void card(LinearLayout parent,
                      String title,
                      String details,
                      Runnable action) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setBackground(shape(Color.WHITE));

        box.addView(text(title, 18, navy, true));
        box.addView(text(details, 14, dark, false));

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));

        parent.addView(box, p);

        box.setOnClickListener(v -> action.run());
    }

    private TextView button(String value, Runnable action) {
        TextView b = text(value, 16, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), dp(14), dp(14), dp(14));

        GradientDrawable d = new GradientDrawable();
        d.setColor(blue);
        d.setCornerRadius(dp(12));
        b.setBackground(d);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));

        b.setLayoutParams(p);
        b.setOnClickListener(v -> action.run());

        return b;
    }

    private TextView text(String value,
                          int size,
                          int color,
                          boolean bold) {
        TextView t = new TextView(context);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(dp(4), dp(5), dp(4), dp(5));

        if (bold) {
            t.setTypeface(null, Typeface.BOLD);
        }

        return t;
    }

    private EditText field(String hint, int inputType) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setInputType(inputType);
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        e.setBackground(shape(Color.WHITE));
        return e;
    }

    private GradientDrawable shape(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(13));
        d.setStroke(dp(1), Color.rgb(225, 230, 238));
        return d;
    }

    private String money(double value) {
        return String.format(
                Locale.getDefault(), "%,.2f دج", value);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String now() {
        return new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.getDefault()).format(new Date());
    }

    private int dp(int value) {
        return (int) (value * context.getResources()
                .getDisplayMetrics().density);
    }

    private void message(String value) {
        Toast.makeText(context, value,
                Toast.LENGTH_SHORT).show();
    }
}
