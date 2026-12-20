
package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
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

    public GroupPaymentManager(Context context, long groupId,
                               String groupName) {
        this.context = context;
        this.groupId = groupId;
        this.groupName = groupName;
        helper = new DatabaseHelper(context);
    }

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date());
    }

    private LinearLayout layout() {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 20, 24, 20);
        box.setBackgroundColor(Color.rgb(245, 247, 250));
        return box;
    }

    private void screen(String heading, LinearLayout box) {
        TextView title = new TextView(context);
        title.setText(heading);
        title.setTextSize(22);
        title.setTextColor(Color.rgb(22, 38, 65));
        title.setGravity(Gravity.CENTER);
        title.setPadding(5, 20, 5, 20);
        title.setTypeface(null, 1);
        box.addView(title);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(box);
        ((Activity) context).setContentView(scroll);
    }

    private Button button(String text, LinearLayout box,
                          Runnable action) {
        Button b = new Button(context);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.rgb(22, 38, 65)
                )
        );
        box.addView(b);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private EditText field(String hint) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setSingleLine(true);
        return e;
    }

    private void message(String text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }

    public void showPayments() {
        LinearLayout box = layout();

        button("تسجيل دفعة جديدة", box, this::addPayment);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,amount,payment_date,notes " +
                "FROM group_payments WHERE group_id=? " +
                "ORDER BY id DESC",
                new String[]{String.valueOf(groupId)}
        );

        double total = 0;

        while (c.moveToNext()) {
            long id = c.getLong(0);
            double amount = c.getDouble(1);
            String date = c.getString(2);
            String notes = c.getString(3);

            total += amount;

            Button item = new Button(context);
            item.setText(date + "\nالمبلغ: " + amount +
                    (notes == null || notes.isEmpty()
                            ? "" : "\n" + notes));
            box.addView(item);

            item.setOnClickListener(v -> {
                new AlertDialog.Builder(context)
                        .setTitle("حذف الدفعة")
                        .setMessage("هل تريد حذف هذه الدفعة؟")
                        .setPositiveButton("حذف", (d, w) -> {
                            helper.getWritableDatabase().delete(
                                    "group_payments", "id=?",
                                    new String[]{String.valueOf(id)}
                            );
                            showPayments();
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            });
        }

        c.close();

        TextView summary = new TextView(context);
        summary.setText("مجموع الدفعات: " + total);
        summary.setTextSize(19);
        summary.setTextColor(Color.rgb(22, 38, 65));
        summary.setPadding(8, 20, 8, 20);
        box.addView(summary);

        button("رجوع", box, () -> showPayments());

        screen("مدفوعات " + groupName, box);
    }

    private void addPayment() {
        EditText amount = field("مبلغ الدفعة");
        EditText date = field("تاريخ الدفعة YYYY-MM-DD");
        EditText notes = field("ملاحظات");

        date.setText(today());

        LinearLayout form = layout();
        form.addView(amount);
        form.addView(date);
        form.addView(notes);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة")
                .setView(form)
                .setPositiveButton("حفظ", (d, w) -> {
                    try {
                        double value = Double.parseDouble(
                                amount.getText().toString().trim()
                        );

                        String paymentDate =
                                date.getText().toString().trim();

                        if (value <= 0 || paymentDate.isEmpty()) {
                            message("تحقق من المبلغ والتاريخ");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("amount", value);
                        values.put("payment_date", paymentDate);
                        values.put("notes",
                                notes.getText().toString().trim());
                        values.put("created_at", today());

                        long result = helper.getWritableDatabase()
                                .insert("group_payments", null, values);

                        if (result != -1) {
                            message("تم تسجيل الدفعة");
                            showPayments();
                        } else {
                            message("تعذر تسجيل الدفعة");
                        }

                    } catch (Exception e) {
                        message("أدخل مبلغاً صحيحاً");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}

