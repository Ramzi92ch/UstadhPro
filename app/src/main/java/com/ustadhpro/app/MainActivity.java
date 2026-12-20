
package com.ustadhpro.app;

import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        databaseHelper = new DatabaseHelper(this);

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(30, 40, 30, 30);
        mainLayout.setBackgroundColor(Color.rgb(245, 247, 250));

        TextView title = new TextView(this);
        title.setText("Ustadh Pro");
        title.setTextSize(30);
        title.setTextColor(Color.rgb(25, 55, 95));
        title.setGravity(Gravity.CENTER);
        mainLayout.addView(title);

        TextView teacher = new TextView(this);
        teacher.setText("الأستاذ شرفاوي رمزي للرياضيات");
        teacher.setTextSize(19);
        teacher.setTextColor(Color.DKGRAY);
        teacher.setGravity(Gravity.CENTER);
        teacher.setPadding(0, 15, 0, 35);
        mainLayout.addView(teacher);

        addSchoolButton(mainLayout, "مدرسة الروسي");
        addSchoolButton(mainLayout, "مدرسة سارة");
        addSchoolButton(mainLayout, "مدرسة الأمير الصغير");

        setContentView(mainLayout);
    }

    private void addSchoolButton(LinearLayout layout, String schoolName) {

        TextView button = new TextView(this);
        button.setText(schoolName);
        button.setTextSize(20);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundColor(Color.rgb(35, 85, 135));
        button.setPadding(15, 25, 15, 25);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        params.setMargins(0, 12, 0, 12);

        layout.addView(button, params);

        button.setOnClickListener(v ->
                Toast.makeText(this,
                        schoolName,
                        Toast.LENGTH_SHORT).show());
    }
}
