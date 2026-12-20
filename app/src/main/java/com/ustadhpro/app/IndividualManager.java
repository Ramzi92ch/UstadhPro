package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.Context;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

public class IndividualManager {

    private final Context context;

    public IndividualManager(Context context) {
        this.context = context;
    }

    public void showMenu() {
        String[] options = {
                "إضافة تلميذ",
                "تسجيل حصة فردية",
                "السجل المالي"
        };

        new AlertDialog.Builder(context)
                .setTitle("الحصص الفردية")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            addStudent();
                            break;
                        case 1:
                            showMessage("تسجيل حصة فردية");
                            break;
                        case 2:
                            showMessage("السجل المالي");
                            break;
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void addStudent() {
        EditText nameInput = new EditText(context);
        nameInput.setHint("اسم التلميذ");

        new AlertDialog.Builder(context)
                .setTitle("إضافة تلميذ")
                .setView(nameInput)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = nameInput.getText()
                            .toString().trim();

                    if (name.isEmpty()) {
                        Toast.makeText(context,
                                "أدخل اسم التلميذ",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Toast.makeText(context,
                            "تم إدخال: " + name,
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showMessage(String message) {
        new AlertDialog.Builder(context)
                .setTitle(message)
                .setMessage("سيتم ربط هذه الوظيفة بقاعدة البيانات لاحقاً.")
                .setPositiveButton("حسناً", null)
                .show();
    }
}

