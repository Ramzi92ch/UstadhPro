package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SchoolManager {

    private final Context context;

    public SchoolManager(Context context) {
        this.context = context;
    }

    public void showSchools() {
        String[] schools = {
                "مدرسة الروسي",
                "مدرسة سارة",
                "مدرسة الأمير الصغير"
        };

        new AlertDialog.Builder(context)
                .setTitle("المدارس")
                .setItems(schools, (dialog, which) -> {
                    showLevels(schools[which]);
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showLevels(String school) {
        String[] levels = {
                "ثانية متوسط",
                "ثالثة متوسط",
                "رابعة متوسط",
                "الحصص الفردية"
        };

        new AlertDialog.Builder(context)
                .setTitle(school)
                .setItems(levels, (dialog, which) -> {
                    new AlertDialog.Builder(context)
                            .setTitle(levels[which])
                            .setMessage("المدرسة: " + school)
                            .setPositiveButton("حسناً", null)
                            .show();
                })
                .setNegativeButton("رجوع", null)
                .show();
    }
}
