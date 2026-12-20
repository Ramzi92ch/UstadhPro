
package com.ustadhpro.app;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private final int navy = Color.rgb(18, 35, 65);
    private final int gold = Color.rgb(218, 180, 95);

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
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(35, 35, 35, 35);
        layout.setBackgroundColor(navy);

        TextView title = new TextView(this);
        title.setText("UstadhPro");
        title.setTextColor(gold);
        title.setTextSize(34);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);

        TextView subtitle = new TextView(this);
        subtitle.setText("نظام إدارة الأستاذ");
        subtitle.setTextColor(Color.WHITE);
        subtitle.setTextSize(18);
        subtitle.setGravity(Gravity.CENTER);

        Button enter = new Button(this);
        enter.setText("الدخول إلى التطبيق");
        enter.setOnClickListener(v -> enterApplication());

        Button security = new Button(this);
        security.setText("إعدادات الحماية");
        security.setOnClickListener(v -> showSecurity());

        layout.addView(title);
        layout.addView(subtitle);

        addSpace(layout, 35);

        layout.addView(enter);
        layout.addView(security);

        setContentView(layout);
    }

    private void enterApplication() {
        if (pinManager.hasPin()) {
            lockManager.showUnlockDialog(
                    () -> new AppNavigator(this).openSchools()
            );
        } else {
            new AppNavigator(this).openSchools();
        }
    }

    private void showSecurity() {
        if (pinManager.hasPin()) {
            lockManager.showChangePinDialog();
        } else {
            lockManager.showCreatePinDialog(this::showWelcome);
        }
    }

    private void addSpace(LinearLayout layout, int height) {
        TextView space = new TextView(this);
        space.setHeight(height);
        layout.addView(space);
    }

    @Override
    public void onBackPressed() {
        showWelcome();
    }
}
