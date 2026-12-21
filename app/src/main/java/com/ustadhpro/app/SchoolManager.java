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
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SchoolManager {

    private final Context activity;
    private final DatabaseHelper helper;

    private final int navy = Color.rgb(18, 35, 65);
    private final int blue = Color.rgb(42, 91, 160);
    private final int gold = Color.rgb(218, 180, 95);
    private final int background = Color.rgb(244, 247, 251);
    private final int gray = Color.rgb(120, 130, 145);
    private final int green = Color.rgb(35, 145, 105);
    private final int red = Color.rgb(190, 65, 65);

    public SchoolManager(Context context) {
        activity = context;
        helper = new DatabaseHelper(context);
    }

    // =========================
    // المؤسسات
    // =========================

    public void showSchools() {

        LinearLayout content = vertical();
        content.addView(sectionTitle("المؤسسات التعليمية"));

        content.addView(button(
                "+ إضافة مؤسسة جديدة",
                gold,
                navy,
                v -> addSchool()
        ));

        addSpace(content, 15);

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id, name, address, phone " +
                    "FROM schools ORDER BY id DESC",
                    null
            );

            if (cursor.getCount() == 0) {
                content.addView(emptyMessage(
                        "لا توجد مؤسسات حالياً",
                        "ابدأ بإضافة مؤسستك الأولى"
                ));
            }

            while (cursor.moveToNext()) {

                final long id = cursor.getLong(0);
                final String name = cursor.getString(1);
                final String address = cursor.getString(2);
                final String phone = cursor.getString(3);

                addSchoolCard(
                        content,
                        id,
                        name,
                        address,
                        phone
                );
            }

        } catch (Exception e) {
            message("تعذر تحميل المؤسسات: " + e.getMessage());

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        showPage("المؤسسات", content);
    }

    private void addSchoolCard(
            LinearLayout parent,
            long id,
            String name,
            String address,
            String phone) {

        LinearLayout card = card();

        card.addView(text(name, 18, navy, true));

        if (address != null && !address.isEmpty()) {
            addSpace(card, 6);
            card.addView(text(
                    "العنوان: " + address,
                    13,
                    gray,
                    false
            ));
        }

        if (phone != null && !phone.isEmpty()) {
            addSpace(card, 4);
            card.addView(text(
                    "الهاتف: " + phone,
                    13,
                    gray,
                    false
            ));
        }

        addSpace(card, 12);

        card.addView(button(
                "فتح المؤسسة",
                navy,
                Color.WHITE,
                v -> showLevels(id, name)
        ));

        addSpace(card, 7);

        LinearLayout actions = horizontal();

        actions.addView(button(
                "تعديل",
                blue,
                Color.WHITE,
                v -> editSchool(id, name, address, phone)
        ), weightParams());

        actions.addView(button(
                "حذف",
                red,
                Color.WHITE,
                v -> confirmDelete(id, name)
        ), weightParams());

        card.addView(actions);

        parent.addView(card);
        addSpace(parent, 10);
    }

    private void addSchool() {

        LinearLayout form = vertical();
        form.setPadding(dp(10), dp(5), dp(10), dp(5));

        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        form.addView(name);
        form.addView(address);
        form.addView(phone);

        new AlertDialog.Builder(activity)
                .setTitle("إضافة مؤسسة")
                .setView(form)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String schoolName =
                            name.getText().toString().trim();

                    if (schoolName.isEmpty()) {
                        message("يرجى إدخال اسم المؤسسة");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", schoolName);
                    values.put(
                            "address",
                            address.getText().toString().trim()
                    );
                    values.put(
                            "phone",
                            phone.getText().toString().trim()
                    );
                    values.put("created_at", System.currentTimeMillis());

                    long result = helper.getWritableDatabase()
                            .insert("schools", null, values);

                    if (result != -1) {
                        message("تمت إضافة المؤسسة بنجاح");
                    } else {
                        message("تعذرت إضافة المؤسسة");
                    }

                    showSchools();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void editSchool(
            long id,
            String oldName,
            String oldAddress,
            String oldPhone) {

        LinearLayout form = vertical();
        form.setPadding(dp(10), dp(5), dp(10), dp(5));

        EditText name = field("اسم المؤسسة");
        EditText address = field("العنوان");
        EditText phone = field("رقم الهاتف");

        name.setText(oldName);
        address.setText(oldAddress == null ? "" : oldAddress);
        phone.setText(oldPhone == null ? "" : oldPhone);

        form.addView(name);
        form.addView(address);
        form.addView(phone);

        new AlertDialog.Builder(activity)
                .setTitle("تعديل المؤسسة")
                .setView(form)
                .setPositiveButton("حفظ التعديلات", (dialog, which) -> {

                    String newName =
                            name.getText().toString().trim();

                    if (newName.isEmpty()) {
                        message("اسم المؤسسة مطلوب");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", newName);
                    values.put(
                            "address",
                            address.getText().toString().trim()
                    );
                    values.put(
                            "phone",
                            phone.getText().toString().trim()
                    );

                    int result = helper.getWritableDatabase()
                            .update(
                                    "schools",
                                    values,
                                    "id=?",
                                    new String[]{String.valueOf(id)}
                            );

                    if (result > 0) {
                        message("تم تعديل المؤسسة");
                    }

                    showSchools();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDelete(long id, String name) {

        new AlertDialog.Builder(activity)
                .setTitle("حذف المؤسسة")
                .setMessage(
                        "هل تريد حذف مؤسسة " + name +
                        "؟ سيتم حذف البيانات المرتبطة بها أيضاً."
                )
                .setPositiveButton("حذف", (dialog, which) -> {

                    int result = helper.getWritableDatabase()
                            .delete(
                                    "schools",
                                    "id=?",
                                    new String[]{String.valueOf(id)}
                            );

                    if (result > 0) {
                        message("تم حذف المؤسسة");
                    }

                    showSchools();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================
    // المستويات التعليمية
    // =========================

    public void showLevels(long schoolId, String schoolName) {

        LinearLayout content = vertical();

        content.addView(sectionTitle(schoolName));

        content.addView(text(
                "اختر المستوى التعليمي",
                14,
                gray,
                false
        ));

        addSpace(content, 15);

        addLevelCard(
                content,
                "السنة الثانية متوسط",
                "إدارة أفواج السنة الثانية",
                "2",
                schoolId,
                schoolName
        );

        addLevelCard(
                content,
                "السنة الثالثة متوسط",
                "إدارة أفواج السنة الثالثة",
                "3",
                schoolId,
                schoolName
        );

        addLevelCard(
                content,
                "السنة الرابعة متوسط",
                "إدارة أفواج السنة الرابعة",
                "4",
                schoolId,
                schoolName
        );

        addSpace(content, 12);

        content.addView(button(
                "التلاميذ والحصص الفردية",
                green,
                Color.WHITE,
                v -> new IndividualManager(
                        activity,
                        schoolId,
                        schoolName
                ).showMenu()
        ));

        addSpace(content, 10);

        content.addView(button(
                "العودة إلى المؤسسات",
                navy,
                Color.WHITE,
                v -> showSchools()
        ));

        showPage("المستويات التعليمية", content);
    }

    private void addLevelCard(
            LinearLayout parent,
            String title,
            String description,
            String level,
            long schoolId,
            String schoolName) {

        LinearLayout item = card();

        item.addView(text(title, 17, navy, true));

        addSpace(item, 5);

        item.addView(text(
                description,
                13,
                gray,
                false
        ));

        addSpace(item, 12);

        item.addView(button(
                "فتح الأفواج",
                blue,
                Color.WHITE,
                v -> new GroupManager(
                        activity,
                        schoolId,
                        schoolName,
                        level
                ).showGroups()
        ));

        parent.addView(item);
        addSpace(parent, 10);
    }

    // =========================
    // عناصر الواجهة
    // =========================

    private void showPage(
            String title,
            LinearLayout content) {

        LinearLayout root = vertical();
        root.setBackgroundColor(background);

        LinearLayout header = vertical();
        header.setPadding(
                dp(20),
                dp(22),
                dp(20),
                dp(22)
        );
        header.setBackground(shape(navy, 0));

        header.addView(text(
                "UstadhPro",
                25,
                gold,
                true
        ));

        addSpace(header, 7);

        header.addView(text(
                title,
                17,
                Color.WHITE,
                true
        ));

        root.addView(header);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.addView(content);

        root.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1
                )
        );

        if (activity instanceof android.app.Activity) {
            ((android.app.Activity) activity).setContentView(root);
        }
    }

    private LinearLayout vertical() {

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(17), dp(17), dp(17), dp(22));

        return layout;
    }

    private LinearLayout horizontal() {

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);

        return layout;
    }

    private LinearLayout card() {

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        layout.setBackground(shape(Color.WHITE, 15));

        return layout;
    }

    private TextView sectionTitle(String value) {

        TextView view = text(value, 21, navy, true);
        view.setPadding(0, dp(5), 0, dp(10));

        return view;
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold) {

        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.RIGHT);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private EditText field(String hint) {

        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        input.setBackground(shape(
                Color.rgb(245, 247, 250),
                10
        ));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.bottomMargin = dp(10);
        input.setLayoutParams(params);

        return input;
    }

    private TextView button(
            String title,
            int color,
            int textColor,
            View.OnClickListener listener) {

        TextView view = text(title, 14, textColor, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(13), dp(12), dp(13));
        view.setBackground(shape(color, 11));
        view.setOnClickListener(listener);

        return view;
    }

    private TextView emptyMessage(
            String title,
            String description) {

        TextView view = text(
                title + "\n" + description,
                15,
                gray,
                false
        );

        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(15), dp(30), dp(15), dp(30));

        return view;
    }

    private GradientDrawable shape(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private LinearLayout.LayoutParams weightParams() {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1
                );

        params.setMargins(dp(3), 0, dp(3), 0);

        return params;
    }

    private void addSpace(
            LinearLayout layout,
            int height) {

        View space = new View(activity);

        layout.addView(
                space,
                new LinearLayout.LayoutParams(
                        1,
                        dp(height)
                )
        );
    }

    private int dp(int value) {

        return (int) (
                value * activity.getResources()
                        .getDisplayMetrics().density
        );
    }

    private void message(String value) {

        Toast.makeText(
                activity,
                value,
                Toast.LENGTH_SHORT
        ).show();
    }
}
