
package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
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

    private final Activity activity;
    private final DatabaseHelper helper;

    private final int navy = Color.rgb(20, 39, 68);
    private final int blue = Color.rgb(49, 91, 145);
    private final int gold = Color.rgb(211, 177, 105);
    private final int background = Color.rgb(244, 246, 250);
    private final int dark = Color.rgb(38, 48, 65);

    public SchoolManager(android.content.Context context) {
        activity = (Activity) context;
        helper = new DatabaseHelper(context);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private Button button(String value, int color) {
        Button b = new Button(activity);
        b.setText(value);
        b.setTextColor(Color.WHITE);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setBackground(shape(color, 18));
        return b;
    }

    private void header(LinearLayout root, String subtitle) {
        LinearLayout h = vertical();
        h.setPadding(22, 25, 22, 25);
        h.setBackground(shape(navy, 0));

        TextView title = text("UstadhPro", 27, gold);
        title.setTypeface(null, Typeface.BOLD);

        TextView sub = text(subtitle, 15, Color.WHITE);

        h.addView(title);
        h.addView(sub);
        root.addView(h);
    }

    private LinearLayout card() {
        LinearLayout c = vertical();
        c.setPadding(18, 16, 18, 16);
        c.setBackground(shape(Color.WHITE, 22));

        c.setElevation(3);
        return c;
    }

    private void showPage(LinearLayout content) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);
        scroll.addView(content);
        activity.setContentView(scroll);
    }

    public void showSchools() {
        LinearLayout root = vertical();
        root.setBackgroundColor(background);

        header(root, "إدارة المؤسسات التعليمية");

        LinearLayout body = vertical();
        body.setPadding(18, 20, 18, 25);

        TextView title = text("مؤسساتي التعليمية", 21, navy);
        title.setTypeface(null, Typeface.BOLD);
        body.addView(title);

        TextView description = text(
                "اختر المؤسسة للانتقال إلى أقسامها",
                13, Color.GRAY);
        body.addView(description);

        addSpace(body, 18);

        Button add = button("+ إضافة مؤسسة جديدة", blue);
        body.addView(add);
        add.setOnClickListener(v -> addSchool());

        addSpace(body, 20);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id,name,address,phone FROM schools ORDER BY id DESC",
                null);

        if (cursor.getCount() == 0) {
            TextView empty = text(
                    "لا توجد مؤسسات بعد.\nابدأ بإضافة مؤسستك الأولى.",
                    15, Color.GRAY);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(10, 35, 10, 35);
            body.addView(empty);
        }

        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            String name = cursor.getString(1);
            String address = cursor.getString(2);
            String phone = cursor.getString(3);

            LinearLayout c = card();

            TextView school = text(name, 19, navy);
            school.setTypeface(null, Typeface.BOLD);
            c.addView(school);

            if (address != null && !address.isEmpty()) {
                c.addView(text("العنوان: " + address, 13, Color.GRAY));
            }

            if (phone != null && !phone.isEmpty()) {
                c.addView(text("الهاتف: " + phone, 13, Color.GRAY));
            }

            addSpace(c, 12);

            Button open = button("فتح المؤسسة", navy);
            c.addView(open);
            open.setOnClickListener(v -> showLevels(id, name));

            addSpace(c, 7);

            LinearLayout actions = new LinearLayout(activity);
            actions.setOrientation(LinearLayout.HORIZONTAL);

            Button edit = button("تعديل", blue);
            Button delete = button("حذف", Color.rgb(190, 65, 65));

            actions.addView(edit, new LinearLayout.LayoutParams(
                    0, -2, 1));

            actions.addView(delete, new LinearLayout.LayoutParams(
                    0, -2, 1));

            c.addView(actions);

            edit.setOnClickListener(v ->
                    editSchool(id, name, address, phone));

            delete.setOnClickListener(v ->
                    deleteSchool(id, name));

            body.addView(c);
            addSpace(body, 13);
        }

        cursor.close();
        db.close();

        root.addView(body);
        showPage(root);
    }

    private void addSchool() {
        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        LinearLayout box = vertical();
        box.setPadding(20, 10, 20, 5);
        box.addView(name);
        box.addView(address);
        box.addView(phone);

        new AlertDialog.Builder(activity)
                .setTitle("إضافة مؤسسة")
                .setView(box)
                .setPositiveButton("حفظ", (d, w) -> {
                    String n = name.getText().toString().trim();

                    if (n.isEmpty()) {
                        message("أدخل اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", n);
                    values.put("address",
                            address.getText().toString().trim());
                    values.put("phone",
                            phone.getText().toString().trim());

                    SQLiteDatabase db = helper.getWritableDatabase();
                    db.insert("schools", null, values);
                    db.close();

                    showSchools();
                    message("تمت إضافة المؤسسة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void editSchool(long id, String oldName,
                            String oldAddress, String oldPhone) {

        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        name.setText(oldName);
        address.setText(oldAddress);
        phone.setText(oldPhone);

        LinearLayout box = vertical();
        box.setPadding(20, 10, 20, 5);
        box.addView(name);
        box.addView(address);
        box.addView(phone);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل المؤسسة")
                .setView(box)
                .setPositiveButton("حفظ التعديلات", (d, w) -> {
                    String n = name.getText().toString().trim();

                    if (n.isEmpty()) {
                        message("اسم المؤسسة مطلوب");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", n);
                    values.put("address",
                            address.getText().toString().trim());
                    values.put("phone",
                            phone.getText().toString().trim());

                    SQLiteDatabase db = helper.getWritableDatabase();
                    db.update("schools", values, "id=?",
                            new String[]{String.valueOf(id)});
                    db.close();

                    showSchools();
                    message("تم تعديل المؤسسة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void deleteSchool(long id, String name) {
        new AlertDialog.Builder(activity)
                .setTitle("حذف المؤسسة")
                .setMessage("هل تريد حذف " + name +
                        "؟ سيتم حذف البيانات المرتبطة بها أيضاً.")
                .setPositiveButton("حذف", (d, w) -> {
                    SQLiteDatabase db = helper.getWritableDatabase();
                    db.delete("schools", "id=?",
                            new String[]{String.valueOf(id)});
                    db.close();

                    showSchools();
                    message("تم حذف المؤسسة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showLevels(long schoolId, String schoolName) {
        LinearLayout root = vertical();
        root.setBackgroundColor(background);

        header(root, schoolName);

        LinearLayout body = vertical();
        body.setPadding(20, 25, 20, 25);

        TextView title = text("الأقسام التعليمية", 22, navy);
        title.setTypeface(null, Typeface.BOLD);
        body.addView(title);

        TextView desc = text(
                "اختر المستوى الذي تريد إدارته",
                14, Color.GRAY);
        body.addView(desc);

        addSpace(body, 22);

        addLevel(body, schoolId, schoolName,
                "الثانية متوسط", "إدارة أفواج السنة الثانية");

        addLevel(body, schoolId, schoolName,
                "الثالثة متوسط", "إدارة أفواج السنة الثالثة");

        addLevel(body, schoolId, schoolName,
                "الرابعة متوسط", "إدارة أفواج السنة الرابعة");

        addSpace(body, 15);

        LinearLayout individual = card();
        TextView individualTitle =
                text("الحصص الفردية", 19, navy);
        individualTitle.setTypeface(null, Typeface.BOLD);

        individual.addView(individualTitle);
        individual.addView(text(
                "إدارة التلاميذ والحصص الفردية",
                13, Color.GRAY));

        addSpace(individual, 10);

        Button openIndividual = button("فتح القسم", blue);
        individual.addView(openIndividual);

        openIndividual.setOnClickListener(v ->
                new AppNavigator(activity)
                        .openIndividual(schoolId, schoolName));

        body.addView(individual);

        addSpace(body, 20);

        Button back = button("العودة إلى المؤسسات", navy);
        body.addView(back);
        back.setOnClickListener(v -> showSchools());

        root.addView(body);
        showPage(root);
    }

    private void addLevel(LinearLayout body,
                          long schoolId,
                          String schoolName,
                          String level,
                          String description) {

        LinearLayout c = card();

        TextView title = text(level, 19, navy);
        title.setTypeface(null, Typeface.BOLD);

        c.addView(title);
        c.addView(text(description, 13, Color.GRAY));

        addSpace(c, 10);

        Button open = button("عرض الأفواج", blue);
        c.addView(open);

        open.setOnClickListener(v ->
                new AppNavigator(activity)
                        .openGroups(schoolId, schoolName, level));

        body.addView(c);
        addSpace(body, 14);
    }

    private EditText field(String hint) {
        EditText e = new EditText(activity);
        e.setHint(hint);
        e.setTextSize(15);
        e.setSingleLine(true);
        return e;
    }

    private void addSpace(LinearLayout layout, int height) {
        View space = new View(activity);
        layout.addView(space,
                new LinearLayout.LayoutParams(-1, height));
    }

    private void message(String value) {
        Toast.makeText(activity, value,
                Toast.LENGTH_SHORT).show();
    }
}
