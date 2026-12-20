package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.Context;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class GroupManager {

    private final Context context;

    public GroupManager(Context context) {
        this.context = context;
    }

    public void showGroupMenu(String school, String level) {

        String[] options = {
                "إضافة فوج جديد",
                "تسجيل حصة جماعية",
                "سجل الحصص والمداخيل",
                "المدفوعات",
                "ملخص المدرسة"
        };

        new AlertDialog.Builder(context)
                .setTitle(school + " - " + level)
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            addGroup();
                            break;
                        case 1:
                            showMessage("تسجيل حصة جماعية");
                            break;
                        case 2:
                            showMessage("سجل الحصص والمداخيل");
                            break;
                        case 3:
                            showMessage("المدفوعات");
                            break;
                        case 4:
                            showMessage("ملخص المدرسة");
                            break;
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void addGroup() {
        EditText input = new EditText(context);
        input.setHint("اسم الفوج");

        new AlertDialog.Builder(context)
                .setTitle("إضافة فوج")
                .setView(input)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        Toast.makeText(context,
                                "أدخل اسم الفوج",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Toast.makeText(context,
                            "تم إدخال اسم الفوج: " + name,
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showMessage(String message) {
        new AlertDialog.Builder(context)
                .setMessage(message + "\nسيتم ربط هذه الوظيفة بقاعدة البيانات لاحقاً.")
                .setPositiveButton("حسناً", null)
                .show();
    }
}
