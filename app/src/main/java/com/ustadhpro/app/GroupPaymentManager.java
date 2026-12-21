
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class GroupPaymentManager {

    private final Context context;
    private final long groupId;
    private final DatabaseHelper dbHelper;

    public GroupPaymentManager(Context context, long groupId) {
        this.context = context;
        this.groupId = groupId;
        this.dbHelper = new DatabaseHelper(context);
    }

    public GroupPaymentManager(Context context, long groupId, String groupName) {
        this(context, groupId);
    }

    public void showMenu() {
        String[] options = {
                "إضافة دفعة جديدة",
                "سجل الدفعات",
                "إجمالي المدفوعات"
        };

        new AlertDialog.Builder(context)
                .setTitle("إدارة مدفوعات الفوج")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        addPayment();
                    } else if (which == 1) {
                        showPayments();
                    } else {
                        showTotalPayments();
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    public void addPayment() {
        LinearLayout layout = createLayout();

        EditText amountInput = createInput("مبلغ الدفعة");
        amountInput.setInputType(
                android.text.InputType.TYPE_CLASS_NUMBER
                        | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        EditText dateInput = createInput("تاريخ الدفع");
        dateInput.setText(new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date()));

        EditText notesInput = createInput("ملاحظات (اختياري)");

        layout.addView(amountInput);
        layout.addView(dateInput);
        layout.addView(notesInput);

        new AlertDialog.Builder(context)
                .setTitle("تسجيل دفعة")
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String amountText = amountInput.getText().toString().trim();
                    String date = dateInput.getText().toString().trim();
                    String notes = notesInput.getText().toString().trim();

                    if (amountText.isEmpty() || date.isEmpty()) {
                        Toast.makeText(context,
                                "يرجى إدخال المبلغ والتاريخ",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        double amount = Double.parseDouble(amountText);

                        if (amount <= 0) {
                            Toast.makeText(context,
                                    "يجب أن يكون المبلغ أكبر من صفر",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }

                        SQLiteDatabase db = dbHelper.getWritableDatabase();

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("amount", amount);
                        values.put("payment_date", date);
                        values.put("notes", notes);

                        long result = db.insert(
                                "group_payments", null, values
                        );

                        db.close();

                        if (result != -1) {
                            Toast.makeText(context,
                                    "تم تسجيل الدفعة بنجاح",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(context,
                                    "تعذر تسجيل الدفعة",
                                    Toast.LENGTH_SHORT).show();
                        }

                    } catch (NumberFormatException e) {
                        Toast.makeText(context,
                                "المبلغ غير صحيح",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public void showPayments() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, amount, payment_date, notes " +
                        "FROM group_payments " +
                        "WHERE group_id=? ORDER BY payment_date DESC, id DESC",
                new String[]{String.valueOf(groupId)}
        );

        if (cursor.getCount() == 0) {
            cursor.close();
            db.close();

            new AlertDialog.Builder(context)
                    .setTitle("سجل الدفعات")
                    .setMessage("لا توجد دفعات مسجلة لهذا الفوج.")
                    .setPositiveButton("موافق", null)
                    .show();
            return;
        }

        String[] items = new String[cursor.getCount()];
        long[] paymentIds = new long[cursor.getCount()];

        int index = 0;

        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            double amount = cursor.getDouble(1);
            String date = cursor.getString(2);
            String notes = cursor.getString(3);

            paymentIds[index] = id;

            items[index] = "المبلغ: " + amount +
                    " دج\nالتاريخ: " + date +
                    (notes == null || notes.isEmpty()
                            ? ""
                            : "\nملاحظات: " + notes);

            index++;
        }

        cursor.close();
        db.close();

        new AlertDialog.Builder(context)
                .setTitle("سجل الدفعات - اضغط على دفعة لحذفها")
                .setItems(items, (dialog, which) ->
                        confirmDelete(paymentIds[which]))
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void confirmDelete(long paymentId) {
        new AlertDialog.Builder(context)
                .setTitle("حذف الدفعة")
                .setMessage("هل تريد حذف هذه الدفعة؟")
                .setPositiveButton("حذف", (dialog, which) -> {
                    SQLiteDatabase db = dbHelper.getWritableDatabase();

                    int deleted = db.delete(
                            "group_payments",
                            "id=? AND group_id=?",
                            new String[]{
                                    String.valueOf(paymentId),
                                    String.valueOf(groupId)
                            }
                    );

                    db.close();

                    if (deleted > 0) {
                        Toast.makeText(context,
                                "تم حذف الدفعة",
                                Toast.LENGTH_SHORT).show();
                        showPayments();
                    } else {
                        Toast.makeText(context,
                                "تعذر حذف الدفعة",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public double getTotalPayments() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) " +
                        "FROM group_payments WHERE group_id=?",
                new String[]{String.valueOf(groupId)}
        );

        double total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }

        cursor.close();
        db.close();

        return total;
    }

    private void showTotalPayments() {
        double total = getTotalPayments();

        new AlertDialog.Builder(context)
                .setTitle("إجمالي المدفوعات")
                .setMessage("مجموع الدفعات المسجلة: " +
                        total + " دج")
                .setPositiveButton("موافق", null)
                .show();
    }

    private LinearLayout createLayout() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 15, 35, 5);
        return layout;
    }

    private EditText createInput(String hint) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setSingleLine(true);
        input.setTextSize(16);
        return input;
    }
}
