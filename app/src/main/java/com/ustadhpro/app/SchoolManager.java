
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.widget.EditText;
import android.widget.Toast;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper helper;

    public SchoolManager(Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
    }

    public void showSchools() {

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT id, name FROM schools ORDER BY id",
                null
        );

        long[] ids = new long[cursor.getCount()];
        String[] names = new String[cursor.getCount()];

        int i = 0;
        while (cursor.moveToNext()) {
            ids[i] = cursor.getLong(0);
            names[i] = cursor.getString(1);
            i++;
        }
        cursor.close();

        if (names.length == 0) {
            Toast.makeText(context, "لا توجد مدارس",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(context)
                .setTitle("المدارس")
                .setItems(names, (dialog, which) ->
                        showLevels(ids[which], names[which]))
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showLevels(long schoolId, String school) {

        String[] levels = {
                "ثانية متوسط",
                "ثالثة متوسط",
                "رابعة متوسط",
                "الحصص الفردية"
        };

        new AlertDialog.Builder(context)
                .setTitle(school)
                .setItems(levels, (dialog, which) -> {

                    if (which == 3) {
                        IndividualManager manager =
                                new IndividualManager(
                                        context,
                                        schoolId,
                                        school
                                );
                        manager.showMenu();
                    } else {
                        showGroups(
                                schoolId,
                                school,
                                levels[which]
                        );
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void showGroups(
            long schoolId,
            String school,
            String level) {

        Cursor cursor = helper.getReadableDatabase().query(
                "groups_table",
                new String[]{"id", "group_name"},
                "school_id = ? AND level = ?",
                new String[]{
                        String.valueOf(schoolId),
                        level
                },
                null,
                null,
                "id"
        );

        long[] ids = new long[cursor.getCount()];
        String[] names = new String[cursor.getCount()];

        int i = 0;
        while (cursor.moveToNext()) {
            ids[i] = cursor.getLong(0);
            names[i] = cursor.getString(1);
            i++;
        }
        cursor.close();

        new AlertDialog.Builder(context)
                .setTitle(school + " - " + level)
                .setItems(names, (dialog, which) -> {

                    GroupManager manager =
                            new GroupManager(context);

                    manager.showGroupMenu(
                            ids[which],
                            names[which]
                    );
                })
                .setPositiveButton("إضافة فوج", (dialog, which) ->
                        addGroup(schoolId, school, level))
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void addGroup(
            long schoolId,
            String school,
            String level) {

        EditText input = new EditText(context);
        input.setHint("اسم الفوج");

        new AlertDialog.Builder(context)
                .setTitle("إضافة فوج")
                .setView(input)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String name = input.getText()
                            .toString().trim();

                    if (name.isEmpty()) {
                        Toast.makeText(context,
                                "أدخل اسم الفوج",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", level);
                    values.put("group_name", name);

                    long result = helper.getWritableDatabase()
                            .insert("groups_table", null, values);

                    if (result != -1) {
                        Toast.makeText(context,
                                "تم حفظ الفوج بنجاح",
                                Toast.LENGTH_SHORT).show();

                        showGroups(schoolId, school, level);
                    } else {
                        Toast.makeText(context,
                                "تعذر حفظ الفوج",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
