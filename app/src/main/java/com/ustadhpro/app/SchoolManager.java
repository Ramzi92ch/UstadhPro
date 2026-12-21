
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper databaseHelper;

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
        options[names.length] = "+ إضافة مؤسسة جديدة";

        new AlertDialog.Builder(context)
                .setTitle("المؤسسات التعليمية")
                .setItems(options, (dialog, which) -> {
                    if (which == names.length) {
                        showAddSchool();
                    } else {
                        showLevels(ids[which], names[which]);
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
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

    private void showAddSchool() {
        EditText input = new EditText(context);
        input.setHint("اسم المؤسسة");
        input.setSingleLine(true);
        input.setPadding(30, 20, 30, 20);

        new AlertDialog.Builder(context)
                .setTitle("إضافة مؤسسة جديدة")
                .setView(input)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("أدخل اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", name);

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
        EditText input = new EditText(context);
        input.setHint("اسم الفوج");
        input.setSingleLine(true);
        input.setPadding(30, 20, 30, 20);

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

    private void toast(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
