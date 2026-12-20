
package com.ustadhpro.app;

import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private LinearLayout mainLayout;
    private int blue = Color.rgb(35, 85, 135);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showSchools();
    }

    private void prepareScreen(String titleText) {
        mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(30, 40, 30, 30);
        mainLayout.setBackgroundColor(Color.rgb(245, 247, 250));

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextSize(25);
        title.setTextColor(blue);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 10, 0, 30);
        mainLayout.addView(title);

        setContentView(mainLayout);
    }

    private void addButton(String text, Runnable action) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextSize(20);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundColor(blue);
        button.setPadding(15, 25, 15, 25);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        params.setMargins(0, 12, 0, 12);
        mainLayout.addView(button, params);

        button.setOnClickListener(v -> action.run());
    }

    private void showSchools() {
        prepareScreen("Ustadh Pro");

        TextView teacher = new TextView(this);
        teacher.setText("الأستاذ شرفاوي رمزي للرياضيات");
        teacher.setTextSize(19);
        teacher.setTextColor(Color.DKGRAY);
        teacher.setGravity(Gravity.CENTER);
        teacher.setPadding(0, 10, 0, 30);
        mainLayout.addView(teacher);

        addButton("مدرسة الروسي", () -> showSections("مدرسة الروسي"));
        addButton("مدرسة سارة", () -> showSections("مدرسة سارة"));
        addButton("مدرسة الأمير الصغير", () -> showSections("مدرسة الأمير الصغير"));
    }

    private void showSections(String schoolName) {
        prepareScreen(schoolName);

        addButton("ثانية متوسط", () -> showMessage("ثانية متوسط"));
        addButton("ثالثة متوسط", () -> showMessage("ثالثة متوسط"));
        addButton("رابعة متوسط", () -> showMessage("رابعة متوسط"));
        addButton("الحصص الفردية", () -> showMessage("الحصص الفردية"));

        addButton("العودة إلى المدارس", this::showSchools);
    }

    private void showMessage(String section) {
        Toast.makeText(this,
                section + " - " + "سيتم إعداد هذا القسم في الخطوة القادمة",
                Toast.LENGTH_SHORT).show();
    }
}
