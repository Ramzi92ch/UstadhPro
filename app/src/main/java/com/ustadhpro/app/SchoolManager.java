
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper helper;

    private final int navy = Color.rgb(16, 31, 60);
    private final int gold = Color.rgb(210, 173, 101);

    public SchoolManager(Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
    }

    public void showSchools() {

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(1);
        root.setPadding(25, 30, 25, 25);
        root.setBackgroundColor(Color.rgb(245, 247, 251));

        TextView title = new TextView(context);
        title.setText("المؤسسات التعليمية");
        title.setTextSize(25);
        title.setTextColor(navy);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 10, 0, 25);
        root.addView(title);

        Cursor c = helper.getReadableDatabase().query(
                "schools",
                new String[]{"id", "name"},
                null, null, null, null, "id DESC"
        );

        while (c.moveToNext()) {

            long id = c.getLong(0);
            String name = c.getString(1);

            LinearLayout card = new LinearLayout(context);
            card.setOrientation(1);
            card.setPadding(20, 15, 20, 15);

            GradientDrawable shape = new GradientDrawable();
            shape.setColor(Color.WHITE);
            shape.setCornerRadius(22);
            shape.setStroke(2, Color.rgb(225, 225, 230));
            card.setBackground(shape);

            TextView schoolName = new TextView(context);
            schoolName.setText(name);
            schoolName.setTextSize(20);
            schoolName.setTextColor(navy);
            schoolName.setTypeface(null, Typeface.BOLD);
            schoolName.setGravity(Gravity.CENTER);
            card.addView(schoolName);

            Button enter = new Button(context);
            enter.setText("دخول المؤسسة");
            enter.setOnClickListener(v -> showLevels(id, name));
            card.addView(enter);

            Button delete = new Button(context);
            delete.setText("حذف المؤسسة");
            delete.setTextColor(Color.RED);
            delete.setOnClickListener(v -> confirmDelete(id, name));
            card.addView(delete);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            -1, -2
                    );
            params.setMargins(0, 0, 0, 18);

            root.addView(card, params);
        }

        c.close();

        Button add = new Button(context);
        add.setText("＋ إضافة مؤسسة جديدة");
        add.setTextColor(Color.WHITE);
        add.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(navy)
        );
        add.setOnClickListener(v -> addSchool());

        root.addView(add);

        TextView footer = new TextView(context);
        footer.setText("UstadhPro");
        footer.setTextColor(gold);
        footer.setTextSize(15);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 25, 0, 5);
        root.addView(footer);

        android.widget.ScrollView scroll =
                new android.widget.ScrollView(context);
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

                    String name = input.getText()
                            .toString().trim();

                    if (name.isEmpty()) {
                        msg("أدخل اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", name);

                    long result = helper.getWritableDatabase()
                            .insert("schools", null, values);

                    if (result != -1) {
                        msg("تمت إضافة المؤسسة");
                        showSchools();
                    } else {
                        msg("تعذر إضافة المؤسسة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDelete(long id, String name) {

        new AlertDialog.Builder(context)
                .setTitle("حذف المؤسسة")
                .setMessage("هل تريد حذف المؤسسة: " + name + " ؟")
                .setPositiveButton("حذف", (d, w) -> {

                    int result = helper.getWritableDatabase()
                            .delete(
                                    "schools",
                                    "id=?",
                                    new String[]{String.valueOf(id)}
                            );

                    msg(result > 0
                            ? "تم حذف المؤسسة"
                            : "تعذر الحذف");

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
                .setItems(levels, (d, w) -> {

                    if (w == 3) {
                        new IndividualManager(context, schoolId, schoolName)
                                .showMenu();
                    } else {
                        new GroupManager(context, schoolId, levels[w])
                                .showGroups();
                    }
                })
                .setNegativeButton("رجوع", (d, w) -> showSchools())
                .show();
    }

    private void msg(String text) {
        Toast.makeText(
                context,
                text,
                Toast.LENGTH_SHORT
        ).show();
    }
}
