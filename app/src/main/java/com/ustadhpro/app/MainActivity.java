
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private PinManager pin;
    private boolean authenticated = false;
    private boolean lock = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pin = new PinManager(this);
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
        e.setInputType(2 | 16);
        e.setFilters(new android.text.InputFilter[]{
            new android.text.InputFilter.LengthFilter(6)
        });
        return e;
    }

    private void showPin() {
        if (pin.hasPin()) enterPin();
        else createPin();
    }

    private void createPin() {
        EditText a = field("رمز جديد من 6 أرقام");
        EditText b = field("تأكيد الرمز");

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(30, 10, 30, 10);
        box.addView(a);
        box.addView(b);

        new AlertDialog.Builder(this)
            .setTitle("إنشاء رمز الحماية")
            .setView(box)
            .setCancelable(false)
            .setPositiveButton("حفظ", (d, w) -> {
                String x = a.getText().toString();
                if (x.matches("[0-9]{6}") &&
                    x.equals(b.getText().toString()) &&
                    pin.setPin(x)) {
                    authenticated = true;
                    home();
                } else {
                    msg("الرمز غير صحيح أو غير متطابق");
                    createPin();
                }
            }).show();
    }

    private void enterPin() {
        EditText e = field("أدخل رمز PIN");

        new AlertDialog.Builder(this)
            .setTitle("Ustadh Pro")
            .setView(e)
            .setCancelable(false)
            .setPositiveButton("دخول", (d, w) -> {
                if (pin.verifyPin(e.getText().toString())) {
                    authenticated = true;
                    home();
                } else {
                    msg("رمز PIN غير صحيح");
                    enterPin();
                }
            }).show();
    }

    private void home() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(25, 25, 25, 25);

        Button schools = new Button(this);
        schools.setText("إدارة المدارس والحصص");
        schools.setOnClickListener(v ->
            new SchoolManager(this).showSchools()
        );
        box.addView(schools);

        Button change = new Button(this);
        change.setText("تغيير رمز PIN");
        change.setOnClickListener(v -> changePin());
        box.addView(change);

        setContentView(box);
    }

    private void changePin() {
        EditText old = field("الرمز الحالي");
        EditText n = field("الرمز الجديد");
        EditText c = field("تأكيد الرمز الجديد");

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(25, 10, 25, 10);
        box.addView(old);
        box.addView(n);
        box.addView(c);

        new AlertDialog.Builder(this)
            .setTitle("تغيير رمز الحماية")
            .setView(box)
            .setPositiveButton("حفظ", (d, w) -> {
                String x = n.getText().toString();
                if (x.matches("[0-9]{6}") &&
                    x.equals(c.getText().toString()) &&
                    pin.changePin(old.getText().toString(), x)) {
                    msg("تم تغيير الرمز");
                } else {
                    msg("تأكد من البيانات");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void msg(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
