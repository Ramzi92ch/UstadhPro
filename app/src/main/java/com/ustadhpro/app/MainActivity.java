
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.text.InputType;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static boolean authenticated = false;

    private final int navy = Color.rgb(16, 31, 60);
    private final int gold = Color.rgb(210, 173, 101);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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
        logo.setTextSize(40);
        logo.setTypeface(null, Typeface.BOLD);

        TextView subtitle = new TextView(this);
        subtitle.setText("EDUCATION MANAGEMENT");
        subtitle.setTextColor(Color.WHITE);
        subtitle.setTextSize(13);

        layout.addView(logo);
        layout.addView(subtitle);

        setContentView(layout);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (authenticated) {
                openSchools();
            } else {
                showPin();
            }
        }, 1600);
    }

    private void showPin() {

        EditText input = new EditText(this);
        input.setHint("أدخل 6 أرقام");
        input.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        new AlertDialog.Builder(this)
                .setTitle("UstadhPro")
                .setMessage(authenticated
                        ? "أهلاً بك"
                        : "أنشئ رمز الدخول")
                .setView(input)
                .setCancelable(false)
                .setPositiveButton("دخول", (d, w) -> {

                    String value = input.getText().toString();

                    if (value.matches("[0-9]{6}")) {
                        authenticated = true;
                        openSchools();
                    } else {
                        Toast.makeText(this,
                                "أدخل 6 أرقام صحيحة",
                                Toast.LENGTH_SHORT).show();
                        showPin();
                    }
                })
                .show();
    }

    private void openSchools() {
        new SchoolManager(this).showSchools();
    }
}
