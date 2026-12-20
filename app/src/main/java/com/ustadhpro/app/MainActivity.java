
package com.ustadhpro.app;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private final int navy = Color.rgb(16, 31, 60);
    private final int gold = Color.rgb(210, 173, 101);
    private final int white = Color.WHITE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showWelcomeScreen();
    }

    private void showWelcomeScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(35, 40, 35, 40);
        root.setBackgroundColor(navy);

        TextView logo = new TextView(this);
        logo.setText("UstadhPro");
        logo.setTextSize(38);
        logo.setTextColor(gold);
        logo.setTypeface(null, Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);

        TextView subtitle = new TextView(this);
        subtitle.setText("EDUCATION MANAGEMENT");
        subtitle.setTextSize(12);
        subtitle.setTextColor(white);
        subtitle.setGravity(Gravity.CENTER);

        TextView description = new TextView(this);
        description.setText("إدارة تعليمية ومالية متكاملة");
        description.setTextSize(19);
        description.setTextColor(white);
        description.setGravity(Gravity.CENTER);
        description.setPadding(0, 35, 0, 35);

        Button enter = new Button(this);
        enter.setText("الدخول إلى التطبيق");
        enter.setTextSize(17);
        enter.setTextColor(navy);
        enter.setTypeface(null, Typeface.BOLD);

        GradientDrawable buttonBackground = new GradientDrawable();
        buttonBackground.setColor(gold);
        buttonBackground.setCornerRadius(24);
        enter.setBackground(buttonBackground);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        60
                );

        buttonParams.setMargins(15, 15, 15, 0);

        root.addView(logo);
        root.addView(subtitle);
        root.addView(description);
        root.addView(enter, buttonParams);

        TextView footer = new TextView(this);
        footer.setText("UstadhPro © 2026");
        footer.setTextColor(Color.LTGRAY);
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams footerParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        footerParams.topMargin = 55;
        root.addView(footer, footerParams);

        enter.setOnClickListener(v ->
                new AppNavigator(this).openSchools()
        );

        setContentView(root);
    }
}

