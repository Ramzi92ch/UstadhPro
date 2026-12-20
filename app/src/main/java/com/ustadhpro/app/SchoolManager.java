
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.widget.EditText;
import android.widget.Toast;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper helper;

    public SchoolManager(Context context) {
        this.context = context;
        this.helper = new DatabaseHelper(context);
    }

    public void showSchools() {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT id, name FROM schools ORDER BY id",
                null
        );

        long[] ids = new long[c.getCount()];
        String[] names = new String[c.getCount()];

        int i = 0;

        while (c.moveToNext()) {
            ids[i] = c.getLong(0);
            names[i] = c.getString(1);
            i++;
        }

        c.close();

        new AlertDialog.Builder(context)
                .setTitle("المؤسسات التعليمية")
                .setItems(names, (dialog, which) ->
                        showLevels(ids[which], names[which]))
                .setPositiveButton("إضافة مؤسسة", (dialog, which) ->
                        addSchool())
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void addSchool() {

        EditText input = new EditText(context);
        input.setHint("اسم المؤسسة");

        new AlertDialog.Builder(context)
                .setTitle("إضافة مؤسسة جديدة")
                .setView(input)
                .setPositiveButton("حفظ", (dialog, which) -> {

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
                        msg("المؤسسة موجودة أو تعذر حفظها");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showLevels(long schoolId, String schoolName) {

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
                .setNegativeButton("رجوع", (dialog, which) ->
                        showSchools())
                .show();
    }

    private void showGroups(
            long schoolId,
            String schoolName,
            String level) {

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id, group_name FROM groups_table " +
                "WHERE school_id=? AND level=? ORDER BY id",
                new String[]{
                        String.valueOf(schoolId),
                        level
                }
        );

        long[] ids = new long[c.getCount()];
        String[] names = new String[c.getCount()];

        int i = 0;

        while (c.moveToNext()) {
            ids[i] = c.getLong(0);
            names[i] = c.getString(1);
            i++;
        }

        c.close();

        new AlertDialog.Builder(context)
                .setTitle(level + " - " + schoolName)
                .setItems(names, (dialog, which) ->
                        new GroupManager(context)
                                .showGroupMenu(ids[which], names[which]))
                .setPositiveButton("إضافة فوج", (dialog, which) ->
                        addGroup(schoolId, schoolName, level))
                .setNegativeButton("رجوع", (dialog, which) ->
                        showLevels(schoolId, schoolName))
                .show();
    }

    private void addGroup(
            long schoolId,
            String schoolName,
            String level) {

        EditText input = new EditText(context);
        input.setHint("اسم الفوج");

        new AlertDialog.Builder(context)
                .setTitle("إضافة فوج جديد")
                .setView(input)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String name = input.getText()
                            .toString().trim();

                    if (name.isEmpty()) {
                        msg("أدخل اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", level);
                    values.put("group_name", name);

                    long result = helper.getWritableDatabase()
                            .insert("groups_table", null, values);

                    if (result != -1) {
                        msg("تمت إضافة الفوج");

                        showGroups(
                                schoolId,
                                schoolName,
                                level
                        );
                    } else {
                        msg("تعذر إضافة الفوج");
                    }
                })
                .setNegativeButton("إلغاء", (dialog, which) ->
                        showGroups(schoolId, schoolName, level))
                .show();
    }

    private void msg(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
