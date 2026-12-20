
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper helper;

    private final int navy = Color.rgb(16, 31, 60);
    private final int gold = Color.rgb(210, 173, 101);
    private final int background = Color.rgb(245, 247, 251);

    public SchoolManager(Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
    }

    public void showSchools() {

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        root.setBackgroundColor(background);

        TextView title = new TextView(context);
        title.setText("المؤسسات التعليمية");
        title.setTextSize(25);
        title.setTextColor(navy);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 15, 0, 25);
        root.addView(title);

        Cursor cursor = helper.getReadableDatabase().query(
                "schools",
                new String[]{"id", "name"},
                null, null, null, null, "id DESC"
        );

        while (cursor.moveToNext()) {

            long id = cursor.getLong(0);
            String name = cursor.getString(1);

            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(18, 15, 18, 15);

            GradientDrawable shape = new GradientDrawable();
            shape.setColor(Color.WHITE);
            shape.setCornerRadius(22);
            shape.setStroke(2, Color.rgb(225, 229, 237));
            card.setBackground(shape);

            TextView schoolName = new TextView(context);
            schoolName.setText(name);
            schoolName.setTextSize(20);
            schoolName.setTextColor(navy);
            schoolName.setTypeface(null, Typeface.BOLD);
            card.addView(schoolName);

            Button enter = new Button(context);
            enter.setText("الدخول إلى المؤسسة");
            enter.setOnClickListener(v -> showLevels(id, name));
            card.addView(enter);

            Button edit = new Button(context);
            edit.setText("تعديل الاسم");
            edit.setOnClickListener(v -> editSchool(id, name));
            card.addView(edit);

            Button delete = new Button(context);
            delete.setText("حذف المؤسسة");
            delete.setTextColor(Color.RED);
            delete.setOnClickListener(v -> deleteSchool(id, name));
            card.addView(delete);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            params.bottomMargin = 18;
            root.addView(card, params);
        }

        cursor.close();

        Button add = new Button(context);
        add.setText("+ إضافة مؤسسة جديدة");
        add.setTextColor(Color.WHITE);
        add.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(navy)
        );
        add.setOnClickListener(v -> addSchool());
        root.addView(add);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(root);

        ((android.app.Activity) context).setContentView(scroll);
    }

    private void addSchool() {

        EditText input = new EditText(context);
        input.setHint("اسم المؤسسة");

        new AlertDialog.Builder(context)
                .setTitle("إضافة مؤسسة")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {

                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        message("أدخل اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", name);

                    long result = helper.getWritableDatabase()
                            .insert("schools", null, values);

                    message(result != -1
                            ? "تمت إضافة المؤسسة"
                            : "تعذرت الإضافة");

                    showSchools();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void editSchool(long id, String oldName) {

        EditText input = new EditText(context);
        input.setText(oldName);

        new AlertDialog.Builder(context)
                .setTitle("تعديل المؤسسة")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {

                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        message("اسم المؤسسة مطلوب");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", name);

                    helper.getWritableDatabase().update(
                            "schools", values, "id=?",
                            new String[]{String.valueOf(id)}
                    );

                    message("تم تعديل المؤسسة");
                    showSchools();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void deleteSchool(long id, String name) {

        new AlertDialog.Builder(context)
                .setTitle("تأكيد الحذف")
                .setMessage("هل تريد حذف المؤسسة: " + name + "؟ سيتم حذف بياناتها المرتبطة أيضاً.")
                .setPositiveButton("حذف", (d, w) -> {

                    helper.getWritableDatabase().delete(
                            "schools", "id=?",
                            new String[]{String.valueOf(id)}
                    );

                    message("تم حذف المؤسسة");
                    showSchools();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showLevels(long schoolId, String schoolName) {

        String[] levels = {
                "السنة الثانية متوسط",
                "السنة الثالثة متوسط",
                "السنة الرابعة متوسط",
                "الحصص الفردية"
        };

        new AlertDialog.Builder(context)
                .setTitle(schoolName)
                .setItems(levels, (d, position) -> {

                    if (position == 3) {
                        new AppNavigator((android.app.Activity) context)
                                .openIndividual(schoolId, schoolName);
                    } else {
                        new AppNavigator((android.app.Activity) context)
                                .openGroups(
                                        schoolId,
                                        schoolName,
                                        levels[position]
                                );
                    }
                })
                .setNegativeButton("رجوع", (d, w) -> showSchools())
                .show();
    }

    private void message(String text) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show();
    }
}

