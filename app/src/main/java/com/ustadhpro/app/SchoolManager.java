package com.ustadhpro.app;

import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper helper;
    private final PinManager pinManager;

    private final int navy = Color.rgb(18, 35, 65);
    private final int blue = Color.rgb(35, 95, 180);

    public SchoolManager(Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
        pinManager = new PinManager(context);
    }

    // القائمة الرئيسية
    public void showMenu() {
        showSchools();
    }

    // عرض المؤسسات
    private void showSchools() {
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor c = db.rawQuery(
            "SELECT id,name,address,phone FROM schools ORDER BY name",
            null
        );

        LinearLayout layout = page();

        Button add = button("＋ إضافة مؤسسة");
        add.setOnClickListener(v -> addSchool());
        layout.addView(add);

        while (c.moveToNext()) {
            long id = c.getLong(0);
            String name = c.getString(1);
            String address = c.getString(2);
            String phone = c.getString(3);

            TextView title = text("🏫 " + name, 19);
            layout.addView(title);

            Button levels = button("إدارة المستويات");
            levels.setOnClickListener(v -> showLevels(id, name));
            layout.addView(levels);

            Button individual = button("الدروس الفردية");
            individual.setOnClickListener(v ->
                new IndividualManager(context, id, name).showMenu()
            );
            layout.addView(individual);

            Button edit = button("تعديل بيانات المؤسسة");
            edit.setOnClickListener(v ->
                requirePin(() -> editSchool(id, name, address, phone))
            );
            layout.addView(edit);

            Button delete = button("حذف المؤسسة");
            delete.setOnClickListener(v ->
                requirePin(() -> confirmDelete(id, name))
            );
            layout.addView(delete);

            layout.addView(line());
        }

        c.close();
        showPage("إدارة المؤسسات", layout);
    }

    // إضافة مؤسسة
    private void addSchool() {
        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        LinearLayout box = page();
        box.addView(name);
        box.addView(address);
        box.addView(phone);

        new AlertDialog.Builder(context)
            .setTitle("إضافة مؤسسة")
            .setView(box)
            .setPositiveButton("حفظ", (d, w) -> {
                if (name.getText().toString().trim().isEmpty()) {
                    toast("أدخل اسم المؤسسة");
                    return;
                }

                ContentValues values = new ContentValues();
                values.put("name", name.getText().toString().trim());
                values.put("address", address.getText().toString());
                values.put("phone", phone.getText().toString());

                helper.getWritableDatabase().insert(
                    "schools", null, values
                );
                showSchools();
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // تعديل مؤسسة
    private void editSchool(long id, String oldName,
                            String oldAddress, String oldPhone) {

        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        name.setText(oldName);
        address.setText(oldAddress);
        phone.setText(oldPhone);

        LinearLayout box = page();
        box.addView(name);
        box.addView(address);
        box.addView(phone);

        new AlertDialog.Builder(context)
            .setTitle("تعديل المؤسسة")
            .setView(box)
            .setPositiveButton("حفظ", (d, w) -> {
                if (name.getText().toString().trim().isEmpty()) {
                    toast("اسم المؤسسة مطلوب");
                    return;
                }

                ContentValues values = new ContentValues();
                values.put("name", name.getText().toString().trim());
                values.put("address", address.getText().toString());
                values.put("phone", phone.getText().toString());

                helper.getWritableDatabase().update(
                    "schools", values, "id=?",
                    new String[]{String.valueOf(id)}
                );

                showSchools();
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // تأكيد الحذف النهائي
    private void confirmDelete(long id, String name) {
        new AlertDialog.Builder(context)
            .setTitle("تحذير: حذف نهائي")
            .setMessage(
                "هل تريد حذف المؤسسة: " + name +
                "؟\n\nسيتم حذف جميع بياناتها ومحتوياتها نهائياً، " +
                "ولا يمكن التراجع عن هذا الإجراء."
            )
            .setPositiveButton("حذف نهائياً", (d, w) -> {
                int result = helper.getWritableDatabase().delete(
                    "schools", "id=?",
                    new String[]{String.valueOf(id)}
                );

                if (result > 0) {
                    toast("تم حذف المؤسسة");
                    showSchools();
                } else {
                    toast("تعذر حذف المؤسسة");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // التحقق من PIN
    private void requirePin(Runnable action) {
        if (!pinManager.hasPin()) {
            toast("يجب إعداد رمز PIN من قسم الحماية أولاً");
            return;
        }

        EditText input = field("أدخل رمز PIN");

        input.setInputType(2);

        new AlertDialog.Builder(context)
            .setTitle("التحقق من الحماية")
            .setView(input)
            .setPositiveButton("تحقق", (d, w) -> {
                if (pinManager.verifyPin(
                    input.getText().toString()
                )) {
                    action.run();
                } else {
                    toast("رمز PIN غير صحيح");
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // عرض المستويات
    private void showLevels(long schoolId, String schoolName) {
        LinearLayout layout = page();

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,name FROM school_levels WHERE school_id=? ORDER BY id",
            new String[]{String.valueOf(schoolId)}
        );

        while (c.moveToNext()) {
            long levelId = c.getLong(0);
            String level = c.getString(1);

            Button b = button(level);
            b.setOnClickListener(v ->
                showGroups(schoolId, schoolName, level)
            );
            layout.addView(b);
        }
        c.close();

        Button add = button("＋ إضافة مستوى");
        add.setOnClickListener(v -> addLevel(schoolId, schoolName));
        layout.addView(add);

        showPage(schoolName, layout);
    }

    // إضافة مستوى
    private void addLevel(long schoolId, String schoolName) {
        EditText input = field("اسم المستوى");

        new AlertDialog.Builder(context)
            .setTitle("إضافة مستوى")
            .setView(input)
            .setPositiveButton("حفظ", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) return;

                ContentValues values = new ContentValues();
                values.put("school_id", schoolId);
                values.put("name", name);

                long result = helper.getWritableDatabase().insert(
                    "school_levels", null, values
                );

                if (result == -1) toast("المستوى موجود مسبقاً");
                showLevels(schoolId, schoolName);
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // عرض الأفواج
    private void showGroups(long schoolId, String schoolName,
                           String level) {

        LinearLayout layout = page();

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,group_name FROM groups_table " +
            "WHERE school_id=? AND level=? ORDER BY id",
            new String[]{
                String.valueOf(schoolId), level
            }
        );

        while (c.moveToNext()) {
            long groupId = c.getLong(0);
            String groupName = c.getString(1);

            Button b = button(groupName);
            b.setOnClickListener(v ->
                showGroupDetails(
                    groupId, schoolId, schoolName, level, groupName
                )
            );
            layout.addView(b);
        }
        c.close();

        Button add = button("＋ إضافة فوج");
        add.setOnClickListener(v ->
            addGroup(schoolId, schoolName, level)
        );
        layout.addView(add);

        showPage(level, layout);
    }

    // إضافة فوج
    private void addGroup(long schoolId, String schoolName,
                          String level) {

        EditText input = field("اسم الفوج");

        new AlertDialog.Builder(context)
            .setTitle("إضافة فوج")
            .setView(input)
            .setPositiveButton("حفظ", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) return;

                ContentValues values = new ContentValues();
                values.put("school_id", schoolId);
                values.put("level", level);
                values.put("group_name", name);

                helper.getWritableDatabase().insert(
                    "groups_table", null, values
                );

                showGroups(schoolId, schoolName, level);
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // تفاصيل الفوج
    private void showGroupDetails(
        long groupId, long schoolId, String schoolName,
        String level, String groupName
    ) {
        GroupManager manager = new GroupManager(
            context, schoolId, schoolName, level
        );

        manager.showGroupMenu(groupId, groupName);
    }

    // فتح التقارير
    public void showReports() {
        new ReportsHelper(context).showReports();
    }

    // أدوات الواجهة
    private LinearLayout page() {
        LinearLayout l = new LinearLayout(context);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(24, 20, 24, 20);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    private Button button(String value) {
        Button b = new Button(context);
        b.setText(value);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(blue)
        );

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 6, 0, 6);
        b.setLayoutParams(p);

        return b;
    }

    private EditText field(String hint) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(16);
        return e;
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(context);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(navy);
        t.setPadding(8, 12, 8, 12);
        return t;
    }

    private View line() {
        View v = new View(context);
        v.setBackgroundColor(Color.LTGRAY);
        v.setLayoutParams(
            new LinearLayout.LayoutParams(-1, 1)
        );
        return v;
    }

    private void showPage(String title, LinearLayout layout) {
        new AlertDialog.Builder(context)
            .setTitle(title)
            .setView(layout)
            .setNegativeButton("رجوع", null)
            .show();
    }

    private void toast(String message) {
        Toast.makeText(
            context, message, Toast.LENGTH_SHORT
        ).show();
    }
}
