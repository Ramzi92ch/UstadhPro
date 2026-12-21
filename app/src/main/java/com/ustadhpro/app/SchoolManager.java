
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper databaseHelper;

    private final int navy = Color.rgb(20, 39, 68);
    private final int green = Color.rgb(35, 145, 105);
    private final int background = Color.rgb(245, 248, 252);

    public SchoolManager(Context context) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
        ensureDefaultSchools();
    }

    private void ensureDefaultSchools() {

        SQLiteDatabase db = databaseHelper.getWritableDatabase();

        String[] defaults = {
                "مدرسة الروسي",
                "مدرسة سارة",
                "مدرسة الأمير الصغير"
        };

        for (String name : defaults) {

            Cursor cursor = db.rawQuery(
                    "SELECT id FROM schools WHERE name=?",
                    new String[]{name}
            );

            boolean exists;

            try {
                exists = cursor.moveToFirst();
            } finally {
                cursor.close();
            }

            if (!exists) {
                ContentValues values = new ContentValues();
                values.put("name", name);
                db.insert("schools", null, values);
            }
        }
    }

    private GradientDrawable roundedBackground(
            int color,
            int radius
    ) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private TextView createText(
            String text,
            int size,
            int color,
            boolean bold
    ) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private TextView createButton(
            String title,
            String subtitle,
            String icon,
            int color,
            Runnable action
    ) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(20, 16, 20, 16);
        card.setBackground(
                roundedBackground(Color.WHITE, 22)
        );
        card.setElevation(3);

        TextView heading = createText(
                icon + "  " + title,
                17,
                color,
                true
        );

        card.addView(heading);

        TextView description = createText(
                subtitle,
                12,
                Color.GRAY,
                false
        );

        LinearLayout.LayoutParams descriptionParams =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        descriptionParams.topMargin = 7;
        card.addView(description, descriptionParams);

        card.setOnClickListener(v -> action.run());

        return wrapCard(card);
    }

    private TextView wrapCard(LinearLayout card) {
        TextView holder = new TextView(context);
        holder.setVisibility(TextView.GONE);
        return holder;
    }

    private void addCard(
            LinearLayout layout,
            String title,
            String subtitle,
            String icon,
            Runnable action
    ) {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(20, 17, 20, 17);
        card.setBackground(
                roundedBackground(Color.WHITE, 20)
        );
        card.setElevation(3);

        TextView heading = createText(
                icon + "  " + title,
                17,
                navy,
                true
        );

        card.addView(heading);

        TextView description = createText(
                subtitle,
                12,
                Color.GRAY,
                false
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        params.topMargin = 6;
        card.addView(description, params);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        cardParams.bottomMargin = 12;

        layout.addView(card, cardParams);

        card.setOnClickListener(v -> action.run());
    }

    public void showSchools() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(18, 18, 18, 18);
        layout.setBackgroundColor(background);

        TextView header = createText(
                "UstadhPro",
                25,
                navy,
                true
        );

        layout.addView(header);

        TextView subtitle = createText(
                "إدارة المؤسسات التعليمية",
                14,
                Color.GRAY,
                false
        );

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(-1, -2);

        subtitleParams.bottomMargin = 20;
        layout.addView(subtitle, subtitleParams);

        addCard(
                layout,
                "إضافة مؤسسة جديدة",
                "إنشاء مؤسسة وإدارة أفواجها",
                "＋",
                this::showAddSchool
        );

        SQLiteDatabase db =
                databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name FROM schools ORDER BY id ASC",
                null
        );

        try {

            while (cursor.moveToNext()) {

                long schoolId = cursor.getLong(0);
                String schoolName = cursor.getString(1);

                addCard(
                        layout,
                        schoolName,
                        "فتح مستويات وأفواج المؤسسة",
                        "🏫",
                        () -> showLevels(schoolId, schoolName)
                );
            }

        } finally {
            cursor.close();
        }

        ScrollView scroll = new ScrollView(context);
        scroll.addView(layout);

        new AlertDialog.Builder(context)
                .setTitle("المؤسسات")
                .setView(scroll)
                .setPositiveButton("إغلاق", null)
                .show();
    }

    private void showAddSchool() {

        EditText nameInput = new EditText(context);
        nameInput.setHint("اسم المؤسسة");
        nameInput.setSingleLine(true);

        LinearLayout container = new LinearLayout(context);
        container.setPadding(20, 10, 20, 10);
        container.addView(nameInput);

        new AlertDialog.Builder(context)
                .setTitle("إضافة مؤسسة جديدة")
                .setView(container)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String name = nameInput.getText()
                            .toString()
                            .trim();

                    if (name.isEmpty()) {
                        toast("يرجى إدخال اسم المؤسسة");
                        return;
                    }

                    SQLiteDatabase db =
                            databaseHelper.getWritableDatabase();

                    Cursor cursor = db.rawQuery(
                            "SELECT id FROM schools WHERE name=?",
                            new String[]{name}
                    );

                    boolean exists;

                    try {
                        exists = cursor.moveToFirst();
                    } finally {
                        cursor.close();
                    }

                    if (exists) {
                        toast("هذه المؤسسة موجودة مسبقاً");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("name", name);

                    long result = db.insert(
                            "schools",
                            null,
                            values
                    );

                    if (result != -1) {
                        toast("تمت إضافة المؤسسة بنجاح");
                        showSchools();
                    } else {
                        toast("تعذرت إضافة المؤسسة");
                    }
                })
                .show();
    }

    private void showLevels(
            long schoolId,
            String schoolName
    ) {

        String[] levels = {
                "ثانية متوسط",
                "ثالثة متوسط",
                "رابعة متوسط"
        };

        new AlertDialog.Builder(context)
                .setTitle(schoolName)
                .setItems(levels, (dialog, which) -> {

                    showGroups(
                            schoolId,
                            schoolName,
                            levels[which]
                    );

                })
                .setNeutralButton(
                        "الحصص الفردية",
                        (dialog, which) -> {
                            new IndividualManager(context).showMenu();
                        }
                )
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void showGroups(
            long schoolId,
            String schoolName,
            String level
    ) {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(18, 18, 18, 18);
        layout.setBackgroundColor(background);

        addCard(
                layout,
                "إضافة فوج جديد",
                "إنشاء فوج تابع لهذا المستوى والمؤسسة",
                "＋",
                () -> showAddGroup(
                        schoolId,
                        schoolName,
                        level
                )
        );

        SQLiteDatabase db =
                databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, group_name FROM groups_table " +
                "WHERE school_id=? AND level=? ORDER BY id ASC",
                new String[]{
                        String.valueOf(schoolId),
                        level
                }
        );

        try {

            while (cursor.moveToNext()) {

                long groupId = cursor.getLong(0);
                String groupName = cursor.getString(1);

                addCard(
                        layout,
                        groupName,
                        schoolName + " • " + level,
                        "👥",
                        () -> new GroupManager(context)
                                .showGroupMenu(groupId, groupName)
                );
            }

        } finally {
            cursor.close();
        }

        ScrollView scroll = new ScrollView(context);
        scroll.addView(layout);

        new AlertDialog.Builder(context)
                .setTitle(level + " - " + schoolName)
                .setView(scroll)
                .setPositiveButton("إغلاق", null)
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

        LinearLayout container = new LinearLayout(context);
        container.setPadding(20, 10, 20, 10);
        container.addView(input);

        new AlertDialog.Builder(context)
                .setTitle("إضافة فوج")
                .setMessage(schoolName + " • " + level)
                .setView(container)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String groupName = input.getText()
                            .toString()
                            .trim();

                    if (groupName.isEmpty()) {
                        toast("يرجى إدخال اسم الفوج");
                        return;
                    }

                    SQLiteDatabase db =
                            databaseHelper.getWritableDatabase();

                    ContentValues values = new ContentValues();

                    values.put("school_id", schoolId);
                    values.put("level", level);
                    values.put("group_name", groupName);

                    long result = db.insert(
                            "groups_table",
                            null,
                            values
                    );

                    if (result != -1) {
                        toast("تم إنشاء الفوج بنجاح");

                        showGroups(
                                schoolId,
                                schoolName,
                                level
                        );

                    } else {
                        toast("تعذر إنشاء الفوج");
                    }
                })
                .show();
    }

    private void toast(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}
