
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;
import android.graphics.Typeface;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static boolean processAuthenticated = false;

    private PinManager pin;
    private DatabaseHelper db;

    private final int navy = Color.rgb(16, 31, 60);
    private final int gold = Color.rgb(210, 173, 101);

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        pin = new PinManager(this);
        db = new DatabaseHelper(this);

        showSplash();
    }

    private void showSplash() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(navy);

        TextView logo = new TextView(this);
        logo.setText("UstadhPro");
        logo.setTextColor(gold);
        logo.setTextSize(38);
        logo.setTypeface(null, Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);

        TextView subtitle = new TextView(this);
        subtitle.setText("EDUCATION MANAGEMENT");
        subtitle.setTextColor(Color.WHITE);
        subtitle.setTextSize(12);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 12, 0, 0);

        layout.addView(logo);
        layout.addView(subtitle);

        setContentView(layout);

        AlphaAnimation animation =
                new AlphaAnimation(0f, 1f);
        animation.setDuration(900);
        layout.startAnimation(animation);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {

            if (processAuthenticated) {
                openSchools();
            } else {
                showPin();
            }

        }, 1500);
    }

    private void showPin() {

        EditText input = new EditText(this);
        input.setHint("رمز PIN من 6 أرقام");
        input.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        new AlertDialog.Builder(this)
                .setTitle("UstadhPro")
                .setMessage(pin.hasPin()
                        ? "أدخل رمز الدخول"
                        : "أنشئ رمز PIN جديداً")
                .setView(input)
                .setCancelable(false)
                .setPositiveButton(
                        pin.hasPin() ? "دخول" : "إنشاء",
                        (dialog, which) -> {

                            String value =
                                    input.getText().toString();

                            if (!pin.hasPin()) {

                                if (value.matches("[0-9]{6}")
                                        && pin.setPin(value)) {
                                    processAuthenticated = true;
                                    openSchools();
                                } else {
                                    msg("أدخل 6 أرقام صحيحة");
                                    showPin();
                                }

                            } else if (pin.verifyPin(value)) {

                                processAuthenticated = true;
                                openSchools();

                            } else {
                                msg("رمز PIN غير صحيح");
                                showPin();
                            }
                        })
                .show();
    }

    private void openSchools() {

        new SchoolManager(this).showSchools();
    }

    private void msg(String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}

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
