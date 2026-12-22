package com.ustadhpro.app;

import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

public class SchoolManager {

    private final Activity activity;
    private final DatabaseHelper helper;
    private final PinManager pinManager;

    private final int navy = Color.rgb(10, 42, 91);
    private final int blue = Color.rgb(24, 83, 158);
    private final int gold = Color.rgb(218, 179, 55);
    private final int bg = Color.rgb(241, 245, 255);
    private final int dark = Color.rgb(25, 48, 82);

    public SchoolManager(Context context) {
        activity = (Activity) context;
        helper = new DatabaseHelper(context);
        pinManager = new PinManager(context);
    }

    // =====================================
    // الصفحة الرئيسية لإدارة المؤسسات
    // =====================================

    public void showSchools() {
        LinearLayout root = screen();

        root.addView(header("إدارة المؤسسات", "🏫"));

        ScrollView scroll = new ScrollView(activity);
        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(25));

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,name,address,phone FROM schools ORDER BY name",
            null
        );

        if (c.getCount() == 0) {
            Button add = mainButton("＋   إضافة مؤسسة");
            add.setOnClickListener(v -> addSchool());
            content.addView(add);
        } else {
            Button add = mainButton("＋   إضافة مؤسسة");
            add.setOnClickListener(v -> addSchool());
            content.addView(add);

            while (c.moveToNext()) {
                long id = c.getLong(0);
                String name = c.getString(1);
                String address = c.getString(2);
                String phone = c.getString(3);

                content.addView(schoolCard(
                    id, name, address, phone
                ));
            }
        }

        c.close();
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
            -1, 0, 1
        ));

        activity.setContentView(root);
    }

    // =====================================
    // بطاقة المؤسسة
    // =====================================

    private View schoolCard(
        long id, String name, String address, String phone
    ) {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(shape(Color.WHITE, gold, 22));

        TextView title = label("🏫  " + name, 21, navy, true);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        if (address != null && !address.isEmpty())
            card.addView(label("العنوان: " + address, 15, dark, false));

        if (phone != null && !phone.isEmpty())
            card.addView(label("الهاتف: " + phone, 15, dark, false));

        Button levels = mainButton("إدارة المستويات");
        levels.setOnClickListener(v -> showLevels(id, name));
        card.addView(levels);

        Button individual = mainButton("الدروس الفردية");
        individual.setOnClickListener(v ->
            new IndividualManager(activity, id, name).showMenu()
        );
        card.addView(individual);

        Button edit = secondaryButton("تعديل بيانات المؤسسة");
        edit.setOnClickListener(v ->
            requirePin(() -> editSchool(id, name, address, phone))
        );
        card.addView(edit);

        Button delete = deleteButton("حذف المؤسسة");
        delete.setOnClickListener(v ->
            requirePin(() -> confirmDelete(id, name))
        );
        card.addView(delete);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            -1, -2
        );
        p.setMargins(0, dp(14), 0, dp(8));
        card.setLayoutParams(p);

        return card;
    }

    // =====================================
    // إضافة مؤسسة
    // =====================================

    private void addSchool() {
        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        LinearLayout box = column();
        box.setPadding(dp(18), dp(8), dp(18), dp(8));
        box.addView(name);
        box.addView(address);
        box.addView(phone);

        new AlertDialog.Builder(activity)
            .setTitle("إضافة مؤسسة")
            .setView(box)
            .setPositiveButton("حفظ", (d, w) -> {
                String n = name.getText().toString().trim();

                if (n.isEmpty()) {
                    toast("أدخل اسم المؤسسة");
                    return;
                }

                ContentValues values = new ContentValues();
                values.put("name", n);
                values.put("address", address.getText().toString().trim());
                values.put("phone", phone.getText().toString().trim());

                long result = helper.getWritableDatabase().insert(
                    "schools", null, values
                );

                if (result != -1) showSchools();
                else toast("تعذرت إضافة المؤسسة");
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // =====================================
    // تعديل المؤسسة
    // =====================================

    private void editSchool(
        long id, String oldName, String oldAddress, String oldPhone
    ) {
        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        name.setText(oldName);
        address.setText(oldAddress);
        phone.setText(oldPhone);

        LinearLayout box = column();
        box.setPadding(dp(18), dp(8), dp(18), dp(8));
        box.addView(name);
        box.addView(address);
        box.addView(phone);

        new AlertDialog.Builder(activity)
            .setTitle("تعديل المؤسسة")
            .setView(box)
            .setPositiveButton("حفظ", (d, w) -> {
                String n = name.getText().toString().trim();

                if (n.isEmpty()) {
                    toast("اسم المؤسسة مطلوب");
                    return;
                }

                ContentValues values = new ContentValues();
                values.put("name", n);
                values.put("address", address.getText().toString().trim());
                values.put("phone", phone.getText().toString().trim());

                int result = helper.getWritableDatabase().update(
                    "schools", values, "id=?",
                    new String[]{String.valueOf(id)}
                );

                if (result > 0) showSchools();
                else toast("لم يتم تعديل البيانات");
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // =====================================
    // حذف المؤسسة
    // =====================================

    private void confirmDelete(long id, String name) {
        new AlertDialog.Builder(activity)
            .setTitle("تحذير: حذف نهائي")
            .setMessage(
                "هل تريد حذف مؤسسة " + name + "؟\n\n" +
                "سيتم حذف جميع المستويات والأفواج والتلاميذ " +
                "والحصص والمدفوعات المرتبطة بها نهائياً."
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

    // =====================================
    // حماية PIN
    // =====================================

    private void requirePin(Runnable action) {
        if (!pinManager.hasPin()) {
            toast("يجب إعداد رمز PIN من قسم الحماية أولاً");
            return;
        }

        EditText input = field("أدخل رمز PIN");
        input.setInputType(2);

        new AlertDialog.Builder(activity)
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

    // =====================================
    // إدارة المستويات
    // =====================================

    private void showLevels(long schoolId, String schoolName) {
        LinearLayout root = screen();
        root.addView(header("إدارة المستويات", "📚"));

        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(18));

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,name FROM school_levels " +
            "WHERE school_id=? ORDER BY id",
            new String[]{String.valueOf(schoolId)}
        );

        while (c.moveToNext()) {
            String level = c.getString(1);

            Button b = mainButton("📘   " + level);
            b.setOnClickListener(v ->
                showGroups(schoolId, schoolName, level)
            );
            content.addView(b);
        }
        c.close();

        Button add = mainButton("＋   إضافة مستوى");
        add.setOnClickListener(v -> addLevel(schoolId, schoolName));
        content.addView(add);

        Button back = backButton("عودة");
        back.setOnClickListener(v -> showSchools());
        content.addView(back);

        ScrollView scroll = new ScrollView(activity);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        activity.setContentView(root);
    }

    private void addLevel(long schoolId, String schoolName) {
        EditText input = field("اسم المستوى");

        new AlertDialog.Builder(activity)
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

    // =====================================
    // إدارة الأفواج
    // =====================================

    private void showGroups(
        long schoolId, String schoolName, String level
    ) {
        LinearLayout root = screen();
        root.addView(header("أفواج " + level, "👥"));

        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(18));

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,group_name FROM groups_table " +
            "WHERE school_id=? AND level=? ORDER BY id",
            new String[]{String.valueOf(schoolId), level}
        );

        while (c.moveToNext()) {
            long groupId = c.getLong(0);
            String groupName = c.getString(1);

            Button b = mainButton("👥   " + groupName);
            b.setOnClickListener(v ->
                openGroup(groupId, schoolId, schoolName, level, groupName)
            );
            content.addView(b);
        }
        c.close();

        Button add = mainButton("＋   إضافة فوج");
        add.setOnClickListener(v ->
            addGroup(schoolId, schoolName, level)
        );
        content.addView(add);

        Button back = backButton("عودة");
        back.setOnClickListener(v -> showLevels(schoolId, schoolName));
        content.addView(back);

        ScrollView scroll = new ScrollView(activity);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        activity.setContentView(root);
    }

    private void addGroup(
        long schoolId, String schoolName, String level
    ) {
        EditText input = field("اسم الفوج");

        new AlertDialog.Builder(activity)
            .setTitle("إضافة فوج")
            .setView(input)
            .setPositiveButton("حفظ", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) return;

                ContentValues values = new ContentValues();
                values.put("school_id", schoolId);
                values.put("level", level);
                values.put("group_name", name);

                long result = helper.getWritableDatabase().insert(
                    "groups_table", null, values
                );

                if (result == -1) toast("تعذرت إضافة الفوج");
                showGroups(schoolId, schoolName, level);
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void openGroup(
        long groupId, long schoolId, String schoolName,
        String level, String groupName
    ) {
        GroupManager manager = new GroupManager(
            activity, schoolId, schoolName, level
        );
        manager.showGroupMenu(groupId, groupName);
    }

    // =====================================
    // عناصر التصميم
    // =====================================

    private LinearLayout screen() {
        LinearLayout l = column();
        l.setBackgroundColor(bg);
        return l;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    private View header(String title, String emoji) {
        LinearLayout h = new LinearLayout(activity);
        h.setGravity(Gravity.CENTER);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setPadding(dp(15), dp(22), dp(15), dp(22));
        h.setBackground(shape(navy, navy, 25));

        TextView t = label(emoji + "   " + title, 23, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        h.addView(t, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            -1, -2
        );
        p.setMargins(dp(16), dp(16), dp(16), dp(4));
        h.setLayoutParams(p);
        return h;
    }

    private Button mainButton(String title) {
        Button b = new Button(activity);
        b.setText(title);
        b.setTextSize(16);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setBackground(shape(blue, blue, 14));

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            -1, dp(52)
        );
        p.setMargins(0, dp(7), 0, dp(7));
        b.setLayoutParams(p);
        return b;
    }

    private Button secondaryButton(String title) {
        Button b = mainButton(title);
        b.setBackground(shape(Color.WHITE, blue, 14));
        b.setTextColor(navy);
        return b;
    }

    private Button deleteButton(String title) {
        Button b = mainButton(title);
        b.setBackground(shape(Color.rgb(170, 48, 48), Color.rgb(170, 48, 48), 14));
        return b;
    }

    private Button backButton(String title) {
        Button b = secondaryButton("‹   " + title);
        b.setTextSize(17);
        return b;
    }

    private TextView label(
        String value, int size, int color, boolean bold
    ) {
        TextView t = new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(5), dp(9), dp(5), dp(9));
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private EditText field(String hint) {
        EditText e = new EditText(activity);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        return e;
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), stroke);
        return d;
    }

    private int dp(int value) {
        return (int) (value *
            activity.getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
}
