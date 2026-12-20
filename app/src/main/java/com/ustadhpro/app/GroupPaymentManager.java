
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

public class GroupPaymentManager {

    private final Context context;
    private final DatabaseHelper helper;
    private final long groupId;

    public GroupPaymentManager(Context c, long id) {
        context = c;
        groupId = id;
        helper = new DatabaseHelper(c);
    }

    private EditText field(String hint) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setSingleLine(true);
        return e;
    }

    private LinearLayout layout(EditText... fields) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(1);
        box.setPadding(25, 10, 25, 10);
        for (EditText e : fields) box.addView(e);
        return box;
    }

    public void showMenu() {
        Cursor c = helper.getReadableDatabase().query(
            "group_payments",
            new String[]{"id", "amount", "payment_date"},
            "group_id=?",
            new String[]{String.valueOf(groupId)},
            null, null, "payment_date DESC"
        );

        long[] ids = new long[c.getCount()];
        String[] names = new String[c.getCount()];
        int i = 0;

        while (c.moveToNext()) {
            ids[i] = c.getLong(0);
            names[i] = c.getString(2) +
                " - " + c.getDouble(1) + " دج";
            i++;
        }
        c.close();

        if (names.length == 0) {
            msg("لا توجد دفعات");
            return;
        }

        new AlertDialog.Builder(context)
            .setTitle("اختر الدفعة")
            .setItems(names, (d, w) -> options(ids[w]))
            .setNegativeButton("رجوع", null)
            .show();
    }

    private void options(long id) {
        String[] items = {"تعديل الدفعة", "حذف الدفعة"};

        new AlertDialog.Builder(context)
            .setTitle("إدارة الدفعة")
            .setItems(items, (d, w) -> {
                if (w == 0) edit(id);
                else delete(id);
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void edit(long id) {
        Cursor c = helper.getReadableDatabase().query(
            "group_payments",
            new String[]{"amount", "payment_date", "notes"},
            "id=? AND group_id=?",
            new String[]{String.valueOf(id),
                String.valueOf(groupId)},
            null, null, null
        );

        if (!c.moveToFirst()) {
            c.close();
            msg("الدفعة غير موجودة");
            return;
        }

        EditText amount = field("المبلغ");
        EditText date = field("التاريخ");
        EditText notes = field("ملاحظات");

        amount.setInputType(
            InputType.TYPE_CLASS_NUMBER |
            InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        amount.setText(String.valueOf(c.getDouble(0)));
        date.setText(c.getString(1));
        notes.setText(c.getString(2));
        c.close();

        new AlertDialog.Builder(context)
            .setTitle("تعديل الدفعة")
            .setView(layout(amount, date, notes))
            .setPositiveButton("حفظ", (d, w) -> {
                try {
                    double value = Double.parseDouble(
                        amount.getText().toString().trim()
                    );
                    String day = date.getText().toString().trim();

                    if (value <= 0 || day.isEmpty()) {
                        msg("تحقق من المبلغ والتاريخ");
                        return;
                    }

                    ContentValues v = new ContentValues();
                    v.put("amount", value);
                    v.put("payment_date", day);
                    v.put("notes", notes.getText().toString());

                    int result = helper.getWritableDatabase().update(
                        "group_payments", v,
                        "id=? AND group_id=?",
                        new String[]{String.valueOf(id),
                            String.valueOf(groupId)}
                    );

                    msg(result > 0 ? "تم تعديل الدفعة" :
                        "تعذر التعديل");

                } catch (Exception e) {
                    msg("المبلغ غير صحيح");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void delete(long id) {
        new AlertDialog.Builder(context)
            .setTitle("تأكيد الحذف")
            .setMessage("هل تريد حذف هذه الدفعة؟")
            .setPositiveButton("حذف", (d, w) -> {
                int result = helper.getWritableDatabase().delete(
                    "group_payments",
                    "id=? AND group_id=?",
                    new String[]{String.valueOf(id),
                        String.valueOf(groupId)}
                );
                msg(result > 0 ? "تم حذف الدفعة" :
                    "تعذر الحذف");
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void msg(String s) {
        new AlertDialog.Builder(context)
            .setMessage(s)
            .setPositiveButton("حسناً", null)
            .show();
    }
}
