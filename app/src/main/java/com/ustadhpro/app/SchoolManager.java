
package com.ustadhpro.app;

import android.app.*;
import android.content.*;
import android.database.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

public class SchoolManager {

    private final Activity activity;
    private final DatabaseHelper helper;
    private final PinManager pinManager;

    private final int navy = Color.rgb(12, 43, 88);
    private final int blue = Color.rgb(25, 91, 170);
    private final int gold = Color.rgb(218, 181, 65);
    private final int bg = Color.rgb(241, 245, 255);
    private final int dark = Color.rgb(25, 48, 82);
    private final int green = Color.rgb(35, 135, 100);
    private final int red = Color.rgb(175, 48, 48);

    public SchoolManager(Context context) {
        activity = (Activity) context;
        helper = new DatabaseHelper(context);
        pinManager = new PinManager(context);
    }

    public void showMenu() {
        showSchools();
    }

    // =====================================
    // المؤسسات
    // =====================================

    public void showSchools() {
        LinearLayout root = screen();
        root.addView(header("إدارة المؤسسات", "🏫"));

        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(25));

        Button add = mainButton("＋   إضافة مؤسسة");
        add.setOnClickListener(v -> addSchool());
        content.addView(add);

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,name,address,phone FROM schools ORDER BY name",
            null
        );

        while (c.moveToNext()) {
            content.addView(schoolCard(
                c.getLong(0),
                c.getString(1),
                c.getString(2),
                c.getString(3)
            ));
        }
        c.close();

        ScrollView scroll = scroll(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        activity.setContentView(root);
    }

    private View schoolCard(
        long id, String name, String address, String phone
    ) {
        LinearLayout card = premiumCard();

        card.addView(cardTitle("🏫", name));

        if (address != null && !address.isEmpty())
            card.addView(info("📍", address));

        if (phone != null && !phone.isEmpty())
            card.addView(info("☎", phone));

        card.addView(separator());

        card.addView(actionButton(
            "📚", "إدارة المستويات",
            blue, () -> showLevels(id, name)
        ));

        card.addView(actionButton(
            "👤", "الدروس الفردية",
            blue, () ->
                new IndividualManager(activity, id, name).showMenu()
        ));

        card.addView(actionButton(
            "✎", "تعديل بيانات المؤسسة",
            navy, () ->
                requirePin(() -> editSchool(id, name, address, phone))
        ));

        card.addView(actionButton(
            "⌫", "حذف المؤسسة",
            red, () -> requirePin(() -> confirmDelete(id, name))
        ));

        return card;
    }

    // =====================================
    // إضافة وتعديل المؤسسة
    // =====================================

    private void addSchool() {
        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        LinearLayout box = column();
        box.setPadding(dp(15), dp(8), dp(15), dp(8));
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
        box.setPadding(dp(15), dp(8), dp(15), dp(8));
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

    private void confirmDelete(long id, String name) {
        new AlertDialog.Builder(activity)
            .setTitle("تحذير: حذف نهائي")
            .setMessage(
                "هل تريد حذف مؤسسة " + name + "؟\n\n" +
                "سيتم حذف جميع المستويات والأفواج والتلاميذ " +
                "والحصص والمدفوعات التابعة لها نهائياً."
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
                if (pinManager.verifyPin(input.getText().toString()))
                    action.run();
                else
                    toast("رمز PIN غير صحيح");
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // =====================================
    // المستويات
    // =====================================

    private void showLevels(long schoolId, String schoolName) {
        LinearLayout root = screen();
        root.addView(header("إدارة المستويات", "📚"));

        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(25));

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,name FROM school_levels " +
            "WHERE school_id=? ORDER BY id",
            new String[]{String.valueOf(schoolId)}
        );

        while (c.moveToNext()) {
            String level = c.getString(1);

            content.addView(levelCard(
                level,
                () -> showGroups(schoolId, schoolName, level)
            ));
        }
        c.close();

        Button add = mainButton("＋   إضافة مستوى");
        add.setOnClickListener(v -> addLevel(schoolId, schoolName));
        content.addView(add);

        Button back = backButton();
        back.setOnClickListener(v -> showSchools());
        content.addView(back);

        root.addView(scroll(content),
            new LinearLayout.LayoutParams(-1, 0, 1));

        activity.setContentView(root);
    }

    private View levelCard(String level, Runnable click) {
        LinearLayout card = premiumCard();

        card.addView(cardTitle("📘", level));

        Button open = actionButton(
            "›", "فتح المستوى", blue, click
        );
        card.addView(open);

        return card;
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
                else showLevels(schoolId, schoolName);
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    // =====================================
    // الأفواج
    // =====================================

    private void showGroups(
        long schoolId, String schoolName, String level
    ) {
        LinearLayout root = screen();
        root.addView(header("أفواج " + level, "👥"));

        LinearLayout content = column();
        content.setPadding(dp(18), dp(18), dp(18), dp(25));

        Cursor c = helper.getReadableDatabase().rawQuery(
            "SELECT id,group_name FROM groups_table " +
            "WHERE school_id=? AND level=? ORDER BY id",
            new String[]{String.valueOf(schoolId), level}
        );

        while (c.moveToNext()) {
            long groupId = c.getLong(0);
            String groupName = c.getString(1);

            content.addView(groupCard(
                groupName,
                () -> openGroup(
                    groupId, schoolId, schoolName, level, groupName
                )
            ));
        }
        c.close();

        Button add = mainButton("＋   إضافة فوج");
        add.setOnClickListener(v ->
            addGroup(schoolId, schoolName, level)
        );
        content.addView(add);

        Button back = backButton();
        back.setOnClickListener(v -> showLevels(schoolId, schoolName));
        content.addView(back);

        root.addView(scroll(content),
            new LinearLayout.LayoutParams(-1, 0, 1));

        activity.setContentView(root);
    }

    private View groupCard(String name, Runnable click) {
        LinearLayout card = premiumCard();

        card.addView(cardTitle("👥", name));

        card.addView(actionButton(
            "›", "فتح الفوج", blue, click
        ));

        return card;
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
                else showGroups(schoolId, schoolName, level);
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
        LinearLayout root = column();
        root.setBackgroundColor(bg);
        return root;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    private View header(String title, String icon) {
        LinearLayout h = column();
        h.setGravity(Gravity.CENTER);
        h.setPadding(dp(15), dp(30), dp(15), dp(30));

        GradientDrawable gradient = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{navy, blue}
        );
        gradient.setCornerRadius(dp(35));
        h.setBackground(gradient);
        h.setElevation(dp(5));

        TextView t = label(icon + "    " + title, 25, Color.WHITE, true);
        h.addView(t);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(16), dp(18), dp(16), dp(8));
        h.setLayoutParams(p);

        return h;
    }

    private LinearLayout premiumCard() {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(17), dp(16), dp(17));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(27));
        background.setStroke(dp(1), gold);

        card.setBackground(background);
        card.setElevation(dp(5));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(12), 0, dp(12));
        card.setLayoutParams(p);

        return card;
    }

    private TextView cardTitle(
        String icon, String title
    ) {
        TextView t = label(icon + "   " + title, 21, navy, true);
        t.setPadding(dp(5), dp(10), dp(5), dp(15));
        return t;
    }

    private TextView info(String icon, String value) {
        TextView t = label(icon + "   " + value, 15, dark, false);
        t.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        return t;
    }

    private View separator() {
        View v = new View(activity);
        v.setBackgroundColor(Color.rgb(225, 229, 238));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, dp(1));
        p.setMargins(0, dp(10), 0, dp(10));
        v.setLayoutParams(p);

        return v;
    }

    private Button actionButton(
        String icon, String title, int color, Runnable action
    ) {
        Button b = new Button(activity);
        b.setText(title + "    " + icon);
        b.setTextSize(16);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setBackground(round(color, 17));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, dp(55));
        p.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(p);
        b.setElevation(dp(3));
        b.setOnClickListener(v -> action.run());

        return b;
    }

    private Button mainButton(String title) {
        Button b = actionButton(
            "", title, blue, () -> {}
        );
        return b;
    }

    private Button backButton() {
        Button b = new Button(activity);
        b.setText("‹    عودة");
        b.setTextSize(17);
        b.setTextColor(navy);
        b.setAllCaps(false);
        b.setBackground(round(Color.WHITE, 17));

        GradientDrawable d = round(Color.WHITE, 17);
        d.setStroke(dp(2), blue);
        b.setBackground(d);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, dp(55));
        p.setMargins(0, dp(12), 0, dp(8));
        b.setLayoutParams(p);

        return b;
    }

    private EditText field(String hint) {
        EditText e = new EditText(activity);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        return e;
    }

    private TextView label(
        String value, int size, int color, boolean bold
    ) {
        TextView t = new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);

        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private ScrollView scroll(View content) {
        ScrollView s = new ScrollView(activity);
        s.setFillViewport(true);
        s.addView(content);
        return s;
    }

    private int dp(int value) {
        return (int) (value *
            activity.getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(
            activity, message, Toast.LENGTH_SHORT
        ).show();
    }

    public void showReports() {
        new ReportsHelper(activity).showReports();
    }
}
