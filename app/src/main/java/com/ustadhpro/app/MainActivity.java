
package com.ustadhpro.app;

import android.os.Bundle;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private final int navy = Color.rgb(20, 35, 62);
    private final int gold = Color.rgb(210, 174, 91);

    private AppLockManager lockManager;
    private PinManager pinManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        lockManager = new AppLockManager(this);
        pinManager = new PinManager(this);

        showWelcome();
    }

    private void showWelcome() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(35, 35, 35, 35);
        root.setBackgroundColor(navy);

        TextView logo = new TextView(this);
        logo.setText("UstadhPro");
        logo.setTextSize(36);
        logo.setTextColor(gold);
        logo.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);

        TextView subtitle = new TextView(this);
        subtitle.setText("نظام احترافي لإدارة التعليم");
        subtitle.setTextSize(17);
        subtitle.setTextColor(Color.WHITE);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 12, 0, 45);

        Button enter = new Button(this);
        enter.setText("الدخول إلى التطبيق");

        enter.setOnClickListener(v -> enterApplication());

        Button security = new Button(this);
        security.setText("إعدادات الحماية");
        security.setOnClickListener(v -> showSecurity());

        root.addView(logo);
        root.addView(subtitle);
        root.addView(enter);
        root.addView(security);

        setContentView(root);
    }

    private void enterApplication() {
        if (pinManager.hasPin()) {
            lockManager.showUnlockDialog();

            if (!lockManager.isLocked()) {
                // يتم الانتقال بعد التحقق داخل نافذة PIN
                return;
            }
        } else {
            new AppNavigator(this).openSchools();
        }
    }

    private void showSecurity() {
        String[] options = {
                "إنشاء رمز PIN",
                "تغيير رمز PIN"
        };

        new AlertDialog.Builder(this)
                .setTitle("حماية التطبيق")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        lockManager.showCreatePinDialog(
                                this::showWelcome
                        );
                    } else {
                        if (pinManager.hasPin()) {
                            lockManager.showChangePinDialog();
                        } else {
                            lockManager.showCreatePinDialog(
                                    this::showWelcome
                            );
                        }
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
