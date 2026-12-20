
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
import android.database.Cursor;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private PinManager pin;
    private DatabaseHelper db;
    private boolean authenticated = false;
    private boolean lock = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pin = new PinManager(this);
        db = new DatabaseHelper(this);
        showPin();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (authenticated) lock = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lock && authenticated) {
            lock = false;
            authenticated = false;
            showPin();
        }
    }

    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        return e;
    }

    private void showPin() {
        EditText e = field("رمز PIN من 6 أرقام");
        e.setInputType(2 | 16);

        new AlertDialog.Builder(this)
            .setTitle("Ustadh Pro")
            .setView(e)
            .setCancelable(false)
            .setPositiveButton(
                pin.hasPin() ? "دخول" : "إنشاء",
                (d,w) -> {
                    String value = e.getText().toString();

                    if (!pin.hasPin()) {
                        if (value.matches("[0-9]{6}")
                                && pin.setPin(value)) {
                            authenticated = true;
                            home();
                        } else {
                            msg("أدخل 6 أرقام صحيحة");
                            showPin();
                        }
                    } else if (pin.verifyPin(value)) {
                        authenticated = true;
                        home();
                    } else {
                        msg("رمز PIN غير صحيح");
                        showPin();
                    }
                }).show();
    }

    private void home() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(25,25,25,25);

        add(box, "إدارة المدارس والحصص",
            () -> new SchoolManager(this).showSchools());

        add(box, "التقارير المالية",
            () -> reportSchools());

        add(box, "تغيير رمز PIN",
            () -> changePin());

        setContentView(box);
    }

    private void add(LinearLayout box, String title,
                     Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
    }

    private void reportSchools() {
        Cursor c = db.getReadableDatabase().rawQuery(
            "SELECT id,name FROM schools", null);

        long[] ids = new long[c.getCount()];
        String[] names = new String[c.getCount()];

        int i = 0;
        while (c.moveToNext()) {
            ids[i] = c.getLong(0);
            names[i] = c.getString(1);
            i++;
        }
        c.close();

        if (names.length == 0) {
            msg("لا توجد مدارس");
            return;
        }

        new AlertDialog.Builder(this)
            .setTitle("اختر المدرسة")
            .setItems(names, (d,w) ->
                reportDates(ids[w], names[w]))
            .setNegativeButton("رجوع",
                (d,w) -> home())
            .show();
    }

    private void reportDates(long id, String name) {
        EditText from = field("من تاريخ yyyy-MM-dd");
        EditText to = field("إلى تاريخ yyyy-MM-dd");

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(25,10,25,10);
        box.addView(from);
        box.addView(to);

        new AlertDialog.Builder(this)
            .setTitle("فترة التقرير")
            .setView(box)
            .setPositiveButton("عرض", (d,w) -> {
                String a = from.getText().toString().trim();
                String b = to.getText().toString().trim();

                if (!a.matches("\\d{4}-\\d{2}-\\d{2}")
                    || !b.matches("\\d{4}-\\d{2}-\\d{2}")
                    || a.compareTo(b) > 0) {
                    msg("تحقق من التاريخين");
                    return;
                }

                showReport(id, name, a, b);
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void showReport(long id, String name,
                            String from, String to) {

        ReportsHelper r = new ReportsHelper(this);

        ReportsHelper.FinancialReport g =
            r.getSchoolGroupReport(id, from, to);

        ReportsHelper.FinancialReport p =
            r.getSchoolIndividualReport(id, from, to);

        String result =
            "المدرسة: " + name +
            "\nالفترة: " + from + " إلى " + to +
            "\n\nالحصص الجماعية:\n" + g +
            "\n\nالحصص الفردية:\n" + p +
            "\n\nالإجمالي:" +
            "\nالمستحق: " + (g.totalDue + p.totalDue) +
            "\nالمدفوع: " + (g.totalPaid + p.totalPaid) +
            "\nالمتبقي: " + (g.remaining + p.remaining)
            + " دج";

        TextView text = new TextView(this);
        text.setText(result);
        text.setTextSize(17);
        text.setPadding(25,20,25,20);

        new AlertDialog.Builder(this)
            .setTitle("التقرير المالي")
            .setView(text)
            .setPositiveButton("المدارس",
                (d,w) -> reportSchools())
            .setNegativeButton("الرئيسية",
                (d,w) -> home())
            .show();
    }

    private void changePin() {
        EditText old = field("الرمز الحالي");
        EditText n = field("الرمز الجديد");
        EditText confirm = field("تأكيد الرمز");

        old.setInputType(2 | 16);
        n.setInputType(2 | 16);
        confirm.setInputType(2 | 16);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.addView(old);
        box.addView(n);
        box.addView(confirm);

        new AlertDialog.Builder(this)
            .setTitle("تغيير PIN")
            .setView(box)
            .setPositiveButton("حفظ", (d,w) -> {
                String value = n.getText().toString();

                if (value.matches("[0-9]{6}")
                    && value.equals(confirm.getText().toString())
                    && pin.changePin(
                        old.getText().toString(), value)) {
                    msg("تم تغيير الرمز");
                } else {
                    msg("تحقق من البيانات");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void msg(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
