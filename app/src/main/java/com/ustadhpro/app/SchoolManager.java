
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
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper databaseHelper;

    private final int blue = Color.rgb(24, 54, 105);
    private final int gold = Color.rgb(205, 165, 75);
    private final int light = Color.rgb(245, 248, 253);
    private final int dark = Color.rgb(35, 45, 65);

    public SchoolManager(Context context) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
    }

    public void showSchools() {
        ensureDefaultSchools();

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name FROM schools ORDER BY id DESC",
                null
        );

        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), dp(10), dp(12), dp(10));
        list.setBackgroundColor(light);

        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            String name = cursor.getString(1);
            list.addView(createSchoolCard(id, name));
        }
        cursor.close();

        ScrollView scroll = new ScrollView(context);
        scroll.addView(list);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(8));
        root.setBackgroundColor(light);

        TextView header = new TextView(context);
        header.setText("المؤسسات التعليمية");
        header.setTextColor(Color.WHITE);
        header.setTextSize(21);
        header.setTypeface(null, Typeface.BOLD);
        header.setGravity(Gravity.CENTER);
        header.setPadding(dp(12), dp(20), dp(12), dp(20));
        header.setBackground(round(blue, 18));

        root.addView(header);

        TextView hint = new TextView(context);
        hint.setText("اختر المؤسسة لفتح مستوياتها وإدارة نشاطها");
        hint.setTextColor(dark);
        hint.setTextSize(13);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(5), dp(14), dp(5), dp(14));
        root.addView(hint);

        root.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1
        ));

        Button add = makeButton("+ إضافة مؤسسة جديدة", gold);
        add.setTextColor(blue);
        add.setOnClickListener(v -> showAddSchool());

        root.addView(add);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(root)
                .setNegativeButton("إغلاق", null)
                .create();

        dialog.show();
    }

    private LinearLayout createSchoolCard(long id, String name) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(14), dp(15), dp(14));
        card.setBackground(round(Color.WHITE, 16));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);
        cardParams.setMargins(0, dp(6), 0, dp(8));
        card.setElevation(dp(3));

        TextView title = new TextView(context);
        title.setText("🏫  " + name);
        title.setTextColor(blue);
        title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.RIGHT);
        card.addView(title);

        TextView subtitle = new TextView(context);
        subtitle.setText("مؤسسة تعليمية");
        subtitle.setTextColor(Color.GRAY);
        subtitle.setTextSize(12);
        subtitle.setGravity(Gravity.RIGHT);
        subtitle.setPadding(0, dp(5), 0, dp(10));
        card.addView(subtitle);

        LinearLayout actions = new LinearLayout(context);
        actions.setGravity(Gravity.CENTER);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button open = makeButton("فتح المؤسسة", blue);
        open.setOnClickListener(v -> showLevels(id, name));

        Button edit = makeButton("تعديل", gold);
        edit.setTextColor(blue);
        edit.setOnClickListener(v -> showEditSchool(id, name));

        Button delete = makeButton("حذف", Color.rgb(180, 55, 55));
        delete.setOnClickListener(v -> confirmDeleteSchool(id, name));

        actions.addView(open, new LinearLayout.LayoutParams(
                0, dp(44), 1
        ));
        actions.addView(edit, new LinearLayout.LayoutParams(
                0, dp(44), 1
        ));
        actions.addView(delete, new LinearLayout.LayoutParams(
                0, dp(44), 1
        ));

        card.addView(actions);
        card.setOnClickListener(v -> showLevels(id, name));

        card.setTag(cardParams);
        return card;
    }

    private void showAddSchool() {
        LinearLayout form = createForm();

        EditText name = createInput("اسم المؤسسة");
        EditText address = createInput("عنوان المؤسسة");
        EditText phone = createInput("رقم الهاتف");

        form.addView(name);
        form.addView(address);
        form.addView(phone);

        new AlertDialog.Builder(context)
                .setTitle("إضافة مؤسسة جديدة")
                .setView(form)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String schoolName = name.getText().toString().trim();

                    if (schoolName.isEmpty()) {
                        toast("أدخل اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", schoolName);
                    values.put("address",
                            address.getText().toString().trim());
                    values.put("phone",
                            phone.getText().toString().trim());

                    long result = databaseHelper
                            .getWritableDatabase()
                            .insert("schools", null, values);

                    if (result != -1) {
                        toast("تمت إضافة المؤسسة بنجاح");
                        showSchools();
                    } else {
                        toast("تعذرت إضافة المؤسسة");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showEditSchool(long id, String oldName) {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        String addressValue = "";
        String phoneValue = "";

        Cursor cursor = db.rawQuery(
                "SELECT address, phone FROM schools WHERE id=?",
                new String[]{String.valueOf(id)}
        );

        if (cursor.moveToFirst()) {
            addressValue = cursor.isNull(0) ? "" : cursor.getString(0);
            phoneValue = cursor.isNull(1) ? "" : cursor.getString(1);
        }
        cursor.close();

        LinearLayout form = createForm();

        EditText name = createInput("اسم المؤسسة");
        EditText address = createInput("العنوان");
        EditText phone = createInput("رقم الهاتف");

        name.setText(oldName);
        address.setText(addressValue);
        phone.setText(phoneValue);

        form.addView(name);
        form.addView(address);
        form.addView(phone);

        new AlertDialog.Builder(context)
                .setTitle("تعديل بيانات المؤسسة")
                .setView(form)
                .setPositiveButton("حفظ التعديلات", (dialog, which) -> {
                    String newName = name.getText().toString().trim();

                    if (newName.isEmpty()) {
                        toast("اسم المؤسسة مطلوب");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", newName);
                    values.put("address",
                            address.getText().toString().trim());
                    values.put("phone",
                            phone.getText().toString().trim());

                    int updated = databaseHelper
                            .getWritableDatabase()
                            .update(
                                    "schools",
                                    values,
                                    "id=?",
                                    new String[]{String.valueOf(id)}
                            );

                    if (updated > 0) {
                        toast("تم تعديل بيانات المؤسسة");
                        showSchools();
                    } else {
                        toast("لم يتم تعديل البيانات");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDeleteSchool(long id, String name) {
        new AlertDialog.Builder(context)
                .setTitle("تأكيد الحذف")
                .setMessage(
                        "هل تريد حذف المؤسسة:\n" + name +
                        "\n\nلن يتم الحذف إذا كانت مرتبطة بأفواج أو تلاميذ."
                )
                .setPositiveButton("حذف", (dialog, which) ->
                        deleteSchool(id))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void deleteSchool(long id) {
        SQLiteDatabase db = databaseHelper.getWritableDatabase();

        Cursor groups = db.rawQuery(
                "SELECT COUNT(*) FROM groups_table WHERE school_id=?",
                new String[]{String.valueOf(id)}
        );

        groups.moveToFirst();
        int groupCount = groups.getInt(0);
        groups.close();

        Cursor students = db.rawQuery(
                "SELECT COUNT(*) FROM students WHERE school_id=?",
                new String[]{String.valueOf(id)}
        );

        students.moveToFirst();
        int studentCount = students.getInt(0);
        students.close();

        if (groupCount > 0 || studentCount > 0) {
            toast("لا يمكن حذف المؤسسة لأنها تحتوي على بيانات مرتبطة");
            return;
        }

        int deleted = db.delete(
                "schools",
                "id=?",
                new String[]{String.valueOf(id)}
        );

        if (deleted > 0) {
            toast("تم حذف المؤسسة");
            showSchools();
        } else {
            toast("تعذر حذف المؤسسة");
        }
    }

    private void ensureDefaultSchools() {
        String[] defaults = {
                "مدرسة الروسي",
                "مدرسة سارة",
                "مدرسة الأمير الصغير"
        };

        SQLiteDatabase db = databaseHelper.getWritableDatabase();

        for (String name : defaults) {
            Cursor cursor = db.rawQuery(
                    "SELECT id FROM schools WHERE name=?",
                    new String[]{name}
            );

            boolean exists = cursor.moveToFirst();
            cursor.close();

            if (!exists) {
                ContentValues values = new ContentValues();
                values.put("name", name);
                db.insert("schools", null, values);
            }
        }
    }

    public void showLevels(long schoolId, String schoolName) {
        String[] levels = {
                "ثانية متوسط",
                "ثالثة متوسط",
                "رابعة متوسط",
                "الحصص الفردية"
        };

        new AlertDialog.Builder(context)
                .setTitle(schoolName)
                .setItems(levels, (dialog, which) -> {
                    if (which == 3) {
                        new IndividualManager(
                                context,
                                schoolId,
                                schoolName
                        ).showMenu();
                    } else {
                        showGroups(
                                schoolId,
                                schoolName,
                                levels[which]
                        );
                    }
                })
                .setNegativeButton("عودة", (dialog, which) ->
                        showSchools())
                .show();
    }

    private void showGroups(
            long schoolId,
            String schoolName,
            String level
    ) {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, group_name FROM groups_table " +
                "WHERE school_id=? AND level=? ORDER BY id DESC",
                new String[]{
                        String.valueOf(schoolId),
                        level
                }
        );

        String[] names = new String[cursor.getCount()];
        long[] ids = new long[cursor.getCount()];

        int index = 0;
        while (cursor.moveToNext()) {
            ids[index] = cursor.getLong(0);
            names[index] = cursor.getString(1);
            index++;
        }
        cursor.close();

        String[] options = new String[names.length + 1];
        System.arraycopy(names, 0, options, 0, names.length);
        options[names.length] = "+ إضافة فوج جديد";

        new AlertDialog.Builder(context)
                .setTitle(level + " - " + schoolName)
                .setItems(options, (dialog, which) -> {
                    if (which == names.length) {
                        showAddGroup(schoolId, schoolName, level);
                    } else {
                        showGroupDetails(
                                ids[which],
                                names[which],
                                schoolId,
                                schoolName,
                                level
                        );
                    }
                })
                .setNegativeButton("عودة", (dialog, which) ->
                        showLevels(schoolId, schoolName))
                .show();
    }

    private void showAddGroup(
            long schoolId,
            String schoolName,
            String level
    ) {
        EditText input = createInput("اسم الفوج");

        new AlertDialog.Builder(context)
                .setTitle("إضافة فوج جديد")
                .setView(input)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String groupName =
                            input.getText().toString().trim();

                    if (groupName.isEmpty()) {
                        toast("أدخل اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", level);
                    values.put("group_name", groupName);

                    long result = databaseHelper
                            .getWritableDatabase()
                            .insert("groups_table", null, values);

                    if (result != -1) {
                        toast("تمت إضافة الفوج بنجاح");
                        showGroups(schoolId, schoolName, level);
                    } else {
                        toast("تعذرت إضافة الفوج");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showGroupDetails(
            long groupId,
            String groupName,
            long schoolId,
            String schoolName,
            String level
    ) {
        new AlertDialog.Builder(context)
                .setTitle("الفوج: " + groupName)
                .setMessage(
                        "المؤسسة: " + schoolName +
                        "\nالمستوى: " + level
                )
                .setPositiveButton("إدارة الفوج", (dialog, which) -> {
                    GroupManager manager = new GroupManager(
                            context,
                            schoolId,
                            schoolName,
                            level
                    );

                    manager.showGroupMenu(groupId, groupName);
                })
                .setNegativeButton("عودة", (dialog, which) ->
                        showGroups(schoolId, schoolName, level))
                .show();
    }

    private LinearLayout createForm() {
        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(8), dp(18), dp(8));
        return form;
    }

    private EditText createInput(String hint) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setTextColor(dark);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        return input;
    }

    private Button makeButton(String text, int color) {
        Button button = new Button(context);
        button.setText(text);
        button.setTextSize(11);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setBackground(round(color, 12));
        return button;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return (int) (value * context.getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
