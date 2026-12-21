
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper databaseHelper;

    private Dialog currentDialog;

    private final int BLUE = Color.rgb(5, 57, 135);
    private final int DARK_BLUE = Color.rgb(3, 39, 99);
    private final int GOLD = Color.rgb(224, 177, 39);
    private final int BACKGROUND = Color.rgb(239, 244, 255);
    private final int TEXT = Color.rgb(12, 43, 91);
    private final int RED = Color.rgb(190, 55, 55);

    public SchoolManager(Context context) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
    }

    // =========================================
    // شاشة المؤسسات التعليمية
    // =========================================

    public void showSchools() {

        closeCurrentDialog();

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name FROM schools ORDER BY id DESC",
                null
        );

        LinearLayout content = createVerticalLayout();

        TextView description = createText(
                "اختر المؤسسة لإدارة مستوياتها وأفواجها",
                14, TEXT, false
        );
        description.setGravity(Gravity.CENTER);
        description.setPadding(0, dp(8), 0, dp(18));
        content.addView(description);

        if (cursor.getCount() == 0) {
            TextView empty = createText(
                    "لا توجد مؤسسات مضافة حالياً",
                    17, TEXT, true
            );
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(35), 0, dp(35));
            content.addView(empty);
        }

        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            String name = cursor.getString(1);

            content.addView(createSchoolCard(id, name));
        }

        cursor.close();

        TextView add = createMainButton(
                "+ إضافة مؤسسة جديدة"
        );

        add.setOnClickListener(v -> showAddSchool());

        content.addView(add);

        showPage(
                "المؤسسات التعليمية",
                "🏫",
                content,
                null
        );
    }

    private LinearLayout createSchoolCard(long id, String name) {

        LinearLayout card = createCardContainer();

        TextView icon = createText("🏫", 35, BLUE, true);
        icon.setGravity(Gravity.CENTER);
        card.addView(icon);

        TextView title = createText(
                name, 21, BLUE, true
        );
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(8), 0, dp(4));
        card.addView(title);

        TextView subtitle = createText(
                "مؤسسة تعليمية",
                13, TEXT, false
        );
        subtitle.setGravity(Gravity.CENTER);
        card.addView(subtitle);

        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(0, dp(14), 0, 0);

        TextView open = createSmallButton(
                "فتح المؤسسة", BLUE
        );

        TextView edit = createSmallButton(
                "تعديل", GOLD
        );
        edit.setTextColor(DARK_BLUE);

        TextView delete = createSmallButton(
                "حذف", RED
        );

        open.setOnClickListener(v -> showLevels(id, name));
        edit.setOnClickListener(v -> showEditSchool(id, name));
        delete.setOnClickListener(v -> confirmDeleteSchool(id, name));

        actions.addView(open, new LinearLayout.LayoutParams(
                0, dp(45), 1
        ));

        addHorizontalGap(actions, 7);

        actions.addView(edit, new LinearLayout.LayoutParams(
                0, dp(45), 1
        ));

        addHorizontalGap(actions, 7);

        actions.addView(delete, new LinearLayout.LayoutParams(
                0, dp(45), 1
        ));

        card.addView(actions);

        card.setOnClickListener(v -> showLevels(id, name));

        return card;
    }

    // =========================================
    // إضافة مؤسسة
    // =========================================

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

                    String schoolName =
                            name.getText().toString().trim();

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

    // =========================================
    // تعديل مؤسسة
    // =========================================

    private void showEditSchool(long id, String oldName) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        String addressValue = "";
        String phoneValue = "";

        Cursor cursor = db.rawQuery(
                "SELECT address, phone FROM schools WHERE id=?",
                new String[]{String.valueOf(id)}
        );

        if (cursor.moveToFirst()) {
            addressValue = cursor.isNull(0)
                    ? "" : cursor.getString(0);

            phoneValue = cursor.isNull(1)
                    ? "" : cursor.getString(1);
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

                    String newName =
                            name.getText().toString().trim();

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

    // =========================================
    // حذف مؤسسة
    // =========================================

    private void confirmDeleteSchool(long id, String name) {

        new AlertDialog.Builder(context)
                .setTitle("تأكيد حذف المؤسسة")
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

    // =========================================
    // شاشة المستويات
    // =========================================

    public void showLevels(long schoolId, String schoolName) {

        closeCurrentDialog();

        LinearLayout content = createVerticalLayout();

        TextView info = createText(
                "المؤسسة: " + schoolName,
                17, BLUE, true
        );
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, dp(8), 0, dp(18));
        content.addView(info);

        LinearLayout row1 = new LinearLayout(context);
        row1.setOrientation(LinearLayout.HORIZONTAL);

        row1.addView(createMenuCard(
                "📘",
                "ثانية متوسط",
                "إدارة الأفواج الدراسية",
                () -> showGroups(
                        schoolId, schoolName, "ثانية متوسط"
                )
        ), new LinearLayout.LayoutParams(0, dp(175), 1));

        addHorizontalGap(row1, 10);

        row1.addView(createMenuCard(
                "📗",
                "ثالثة متوسط",
                "إدارة الأفواج الدراسية",
                () -> showGroups(
                        schoolId, schoolName, "ثالثة متوسط"
                )
        ), new LinearLayout.LayoutParams(0, dp(175), 1));

        content.addView(row1);

        LinearLayout row2 = new LinearLayout(context);
        row2.setOrientation(LinearLayout.HORIZONTAL);

        row2.addView(createMenuCard(
                "📕",
                "رابعة متوسط",
                "إدارة الأفواج الدراسية",
                () -> showGroups(
                        schoolId, schoolName, "رابعة متوسط"
                )
        ), new LinearLayout.LayoutParams(0, dp(175), 1));

        addHorizontalGap(row2, 10);

        row2.addView(createMenuCard(
                "👨‍🎓",
                "الحصص الفردية",
                "إدارة التلاميذ والحصص",
                () -> {
                    closeCurrentDialog();

                    new IndividualManager(
                            context,
                            schoolId,
                            schoolName
                    ).showMenu();
                }
        ), new LinearLayout.LayoutParams(0, dp(175), 1));

        LinearLayout.LayoutParams row2Params =
                new LinearLayout.LayoutParams(-1, -2);

        row2Params.setMargins(0, dp(12), 0, dp(12));

        content.addView(row2, row2Params);

        showPage(
                "المستويات الدراسية",
                "🎓",
                content,
                () -> showSchools()
        );
    }

    // =========================================
    // شاشة الأفواج
    // =========================================

    private void showGroups(
            long schoolId,
            String schoolName,
            String level
    ) {

        closeCurrentDialog();

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, group_name FROM groups_table " +
                "WHERE school_id=? AND level=? ORDER BY id DESC",
                new String[]{
                        String.valueOf(schoolId),
                        level
                }
        );

        LinearLayout content = createVerticalLayout();

        TextView info = createText(
                schoolName + "\n" + level,
                17, BLUE, true
        );
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, dp(8), 0, dp(18));
        content.addView(info);

        if (cursor.getCount() == 0) {
            TextView empty = createText(
                    "لا توجد أفواج في هذا المستوى",
                    16, TEXT, false
            );
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(25), 0, dp(25));
            content.addView(empty);
        }

        while (cursor.moveToNext()) {

            long groupId = cursor.getLong(0);
            String groupName = cursor.getString(1);

            content.addView(createGroupCard(
                    groupId,
                    groupName,
                    schoolId,
                    schoolName,
                    level
            ));
        }

        cursor.close();

        TextView add = createMainButton("+ إضافة فوج جديد");

        add.setOnClickListener(v ->
                showAddGroup(schoolId, schoolName, level));

        content.addView(add);

        showPage(
                "الأفواج الدراسية",
                "📚",
                content,
                () -> showLevels(schoolId, schoolName)
        );
    }

    private LinearLayout createGroupCard(
            long groupId,
            String groupName,
            long schoolId,
            String schoolName,
            String level
    ) {

        LinearLayout card = createCardContainer();

        TextView icon = createText("👥", 32, BLUE, true);
        icon.setGravity(Gravity.CENTER);
        card.addView(icon);

        TextView title = createText(
                groupName, 20, BLUE, true
        );
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(7), 0, dp(10));
        card.addView(title);

        TextView open = createSmallButton(
                "إدارة الفوج  ›", BLUE
        );

        open.setOnClickListener(v ->
                showGroupDetails(
                        groupId,
                        groupName,
                        schoolId,
                        schoolName,
                        level
                ));

        card.addView(open);

        card.setOnClickListener(v ->
                showGroupDetails(
                        groupId,
                        groupName,
                        schoolId,
                        schoolName,
                        level
                ));

        return card;
    }

    // =========================================
    // إضافة فوج
    // =========================================

    private void showAddGroup(
            long schoolId,
            String schoolName,
            String level
    ) {

        EditText input = createInput("اسم الفوج");

        new AlertDialog.Builder(context)
                .setTitle("إضافة فوج جديد")
                .setMessage(level + " - " + schoolName)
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

    // =========================================
    // تفاصيل الفوج
    // =========================================

    private void showGroupDetails(
            long groupId,
            String groupName,
            long schoolId,
            String schoolName,
            String level
    ) {

        closeCurrentDialog();

        LinearLayout content = createVerticalLayout();

        LinearLayout info = createCardContainer();
        info.setGravity(Gravity.CENTER);

        TextView icon = createText("👥", 42, BLUE, true);
        icon.setGravity(Gravity.CENTER);
        info.addView(icon);

        TextView name = createText(
                "الفوج: " + groupName,
                22, BLUE, true
        );
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(10), 0, dp(12));
        info.addView(name);

        TextView school = createText(
                "المؤسسة: " + schoolName,
                16, TEXT, false
        );
        school.setGravity(Gravity.CENTER);
        info.addView(school);

        TextView levelText = createText(
                "المستوى: " + level,
                16, TEXT, false
        );
        levelText.setGravity(Gravity.CENTER);
        levelText.setPadding(0, dp(7), 0, 0);
        info.addView(levelText);

        content.addView(info);

        TextView manage = createMainButton("إدارة الفوج");

        manage.setOnClickListener(v -> {
            closeCurrentDialog();

            GroupManager manager = new GroupManager(
                    context,
                    schoolId,
                    schoolName,
                    level
            );

            manager.showGroupMenu(groupId, groupName);
        });

        content.addView(manage);

        showPage(
                "تفاصيل الفوج",
                "👥",
                content,
                () -> showGroups(schoolId, schoolName, level)
        );
    }

    // =========================================
    // إنشاء شاشة كاملة
    // =========================================

    private void showPage(
            String title,
            String icon,
            LinearLayout content,
            Runnable backAction
    ) {

        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);

        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(12), dp(16), dp(20));
        page.setBackgroundColor(BACKGROUND);

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), dp(10), dp(8), dp(10));

        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{DARK_BLUE, BLUE}
        );
        headerBg.setCornerRadius(dp(18));
        header.setBackground(headerBg);

        TextView back = new TextView(context);
        back.setText("‹");
        back.setTextColor(Color.WHITE);
        back.setTextSize(38);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setGravity(Gravity.CENTER);

        header.addView(back, new LinearLayout.LayoutParams(
                dp(48), dp(52)
        ));

        TextView heading = createText(
                title, 22, Color.WHITE, true
        );
        heading.setGravity(Gravity.CENTER);

        header.addView(heading, new LinearLayout.LayoutParams(
                0, dp(52), 1
        ));

        TextView headerIcon = createText(
                icon, 29, Color.WHITE, true
        );
        headerIcon.setGravity(Gravity.CENTER);

        header.addView(headerIcon, new LinearLayout.LayoutParams(
                dp(48), dp(52)
        ));

        back.setOnClickListener(v -> {
            dialog.dismiss();

            if (currentDialog == dialog) {
                currentDialog = null;
            }

            if (backAction != null) {
                backAction.run();
            }
        });

        page.addView(header);

        LinearLayout.LayoutParams contentParams =
                new LinearLayout.LayoutParams(-1, -2);

        contentParams.setMargins(0, dp(15), 0, dp(12));

        page.addView(content, contentParams);

        scroll.addView(page);
        root.addView(scroll);

        dialog.setContentView(root);

        dialog.setOnDismissListener(d -> {
            if (currentDialog == dialog) {
                currentDialog = null;
            }
        });

        currentDialog = dialog;

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {
            window.setBackgroundDrawableResource(
                    android.R.color.transparent
            );

            window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
            );
        }
    }

    // =========================================
    // تصميم البطاقات
    // =========================================

    private LinearLayout createMenuCard(
            String icon,
            String title,
            String description,
            Runnable action
    ) {

        LinearLayout card = createCardContainer();

        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(8), dp(12), dp(8), dp(12));

        TextView iconView = createText(
                icon, 38, BLUE, true
        );
        iconView.setGravity(Gravity.CENTER);
        card.addView(iconView);

        TextView titleView = createText(
                title, 17, DARK_BLUE, true
        );
        titleView.setGravity(Gravity.CENTER);
        titleView.setPadding(0, dp(8), 0, dp(5));
        card.addView(titleView);

        TextView descriptionView = createText(
                description, 12, TEXT, false
        );
        descriptionView.setGravity(Gravity.CENTER);
        descriptionView.setMaxLines(2);
        card.addView(descriptionView);

        TextView enter = createSmallButton(
                "دخول  ›", BLUE
        );

        LinearLayout.LayoutParams enterParams =
                new LinearLayout.LayoutParams(-1, dp(40));

        enterParams.setMargins(0, dp(10), 0, 0);

        card.addView(enter, enterParams);

        card.setOnClickListener(v -> action.run());
        enter.setOnClickListener(v -> action.run());

        return card;
    }

    private LinearLayout createCardContainer() {

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(15), dp(15), dp(15));

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        Color.WHITE,
                        Color.rgb(239, 243, 255)
                }
        );

        bg.setCornerRadius(dp(24));
        bg.setStroke(dp(1), Color.rgb(190, 211, 250));

        card.setBackground(bg);
        card.setElevation(dp(5));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, dp(7), 0, dp(9));

        card.setLayoutParams(params);

        return card;
    }

    private TextView createMainButton(String text) {

        TextView button = new TextView(context);

        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(18);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), dp(13), dp(12), dp(13));

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{BLUE, DARK_BLUE}
        );

        bg.setCornerRadius(dp(30));
        button.setBackground(bg);
        button.setElevation(dp(4));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(55));

        params.setMargins(0, dp(14), 0, dp(10));

        button.setLayoutParams(params);

        return button;
    }

    private TextView createSmallButton(String text, int color) {

        TextView button = new TextView(context);

        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(5), dp(7), dp(5), dp(7));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(25));

        button.setBackground(bg);

        return button;
    }

    // =========================================
    // أدوات مساعدة
    // =========================================

    private LinearLayout createVerticalLayout() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(2), dp(2), dp(2), dp(8));

        return layout;
    }

    private TextView createText(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView text = new TextView(context);

        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return text;
    }

    private void addHorizontalGap(
            LinearLayout layout,
            int width
    ) {

        View gap = new View(context);

        layout.addView(gap, new LinearLayout.LayoutParams(
                dp(width), 1
        ));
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
        input.setTextColor(TEXT);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));

        return input;
    }

    private void closeCurrentDialog() {

        if (currentDialog != null &&
                currentDialog.isShowing()) {

            Dialog old = currentDialog;
            currentDialog = null;
            old.dismiss();
        }
    }

    private int dp(int value) {

        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private void toast(String message) {

        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
