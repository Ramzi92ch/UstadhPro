
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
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

        AlphaAnimation animation = new AlphaAnimation(0f, 1f);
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

                            String value = input.getText().toString();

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
