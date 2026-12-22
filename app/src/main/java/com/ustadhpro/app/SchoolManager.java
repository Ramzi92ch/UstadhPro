Java

package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.LinearGradient;
import android.graphics.RectF;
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
import android.widget.FrameLayout;

public class SchoolManager {

    private final Context context;
    private final DatabaseHelper databaseHelper;
    private final AppLockManager lockManager;
    private final PinManager pinManager;

    private Dialog currentDialog;

    private final int BLUE = Color.rgb(5, 57, 135);
    private final int DARK_BLUE = Color.rgb(3, 39, 99);
    private final int GOLD = Color.rgb(224, 177, 39);
    private final int BACKGROUND = Color.rgb(239, 244, 255);
    private final int TEXT = Color.rgb(12, 43, 91);
    private final int RED = Color.rgb(190, 55, 55);
    private final int GREEN = Color.rgb(20, 155, 91);
    private final int PURPLE = Color.rgb(112, 55, 190);

    public SchoolManager(Context context) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
        this.pinManager = new PinManager(context);
        this.lockManager = new AppLockManager((Activity) context);
    }

    // =========================================
    // التحقق من رمز الحماية قبل التعديل والحذف
    // =========================================

    private void requirePin(Runnable onSuccess) {

        if (pinManager.hasPin()) {

            lockManager.showUnlockDialog(onSuccess);

        } else {

            new AlertDialog.Builder(context)
                    .setTitle("الحماية مطلوبة")
                    .setMessage(
                            "يجب إنشاء رمز PIN أولاً لحماية تعديل المؤسسات وحذفها."
                    )
                    .setPositiveButton(
                            "إنشاء رمز PIN",
                            (dialog, which) ->
                                    lockManager.showCreatePinDialog(onSuccess)
                    )
                    .setNegativeButton("إلغاء", null)
                    .show();
        }
    }

    // =========================================
    // شاشة المؤسسات
    // =========================================

    public void showSchools() {

        closeCurrentDialog();

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name FROM schools ORDER BY id DESC",
                null
        );

        LinearLayout content = createVerticalLayout();

        boolean hasSchools = cursor.getCount() > 0;

        if (hasSchools) {

            TextView description = createText(
                    "اختر المؤسسة لإدارة مستوياتها وأفواجها",
                    14, TEXT, false
            );

            description.setGravity(Gravity.CENTER);
            description.setPadding(0, dp(8), 0, dp(18));

            content.addView(description);
        }

        while (cursor.moveToNext()) {

            long id = cursor.getLong(0);
            String name = cursor.getString(1);

            content.addView(createSchoolCard(id, name));
        }

        cursor.close();

        TextView add = createMainButton("+ إضافة مؤسسة");

        add.setOnClickListener(v -> showAddSchool());

        content.addView(add);

        showPage(
                "المؤسسات التعليمية",
                "🏫",
                content,
                null
        );
    }

    // =========================================
    // بطاقة المؤسسة
    // =========================================

    private LinearLayout createSchoolCard(
            long id,
            String name
    ) {

        LinearLayout card = createCardContainer();

        TextView icon = createText(
                "🏫", 35, BLUE, true
        );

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

        open.setOnClickListener(v ->
                showLevels(id, name)
        );

        edit.setOnClickListener(v ->
                requirePin(() -> showEditSchool(id, name))
        );

        delete.setOnClickListener(v ->
                confirmDeleteSchool(id, name)
        );

        actions.addView(
                open,
                new LinearLayout.LayoutParams(0, dp(45), 1)
        );

        addHorizontalGap(actions, 7);

        actions.addView(
                edit,
                new LinearLayout.LayoutParams(0, dp(45), 1)
        );

        addHorizontalGap(actions, 7);

        actions.addView(
                delete,
                new LinearLayout.LayoutParams(0, dp(45), 1)
        );

        card.addView(actions);

        card.setOnClickListener(v ->
                showLevels(id, name)
        );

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

                    values.put(
                            "address",
                            address.getText().toString().trim()
                    );

                    values.put(
                            "phone",
                            phone.getText().toString().trim()
                    );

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
    // تعديل المؤسسة
    // =========================================

    private void showEditSchool(
            long id,
            String oldName
    ) {

        SQLiteDatabase db =
                databaseHelper.getReadableDatabase();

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
                .setPositiveButton(
                        "حفظ التعديلات",
                        (dialog, which) -> {

                            String newName =
                                    name.getText().toString().trim();

                            if (newName.isEmpty()) {
                                toast("اسم المؤسسة مطلوب");
                                return;
                            }

                            ContentValues values =
                                    new ContentValues();

                            values.put("name", newName);

                            values.put(
                                    "address",
                                    address.getText().toString().trim()
                            );

                            values.put(
                                    "phone",
                                    phone.getText().toString().trim()
                            );

                            int updated = databaseHelper
                                    .getWritableDatabase()
                                    .update(
                                            "schools",
                                            values,
                                            "id=?",
                                            new String[]{
                                                    String.valueOf(id)
                                            }
                                    );

                            if (updated > 0) {

                                toast("تم تعديل بيانات المؤسسة");
                                showSchools();

                            } else {

                                toast("لم يتم تعديل البيانات");
                            }
                        }
                )
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // تأكيد حذف المؤسسة
    // =========================================

    private void confirmDeleteSchool(
            long id,
            String name
    ) {

        new AlertDialog.Builder(context)
                .setTitle("تحذير: حذف نهائي")
                .setMessage(
                        "هل تريد حذف المؤسسة:\n\n" + name +
                        "\n\nسيتم حذف المؤسسة نهائياً مع جميع البيانات المرتبطة بها، " +
                        "بما في ذلك المستويات والأفواج والتلاميذ والحصص والمدفوعات والتقارير المرتبطة.\n\n" +
                        "لا يمكن التراجع عن هذا الإجراء."
                )
                .setPositiveButton(
                        "متابعة الحذف",
                        (dialog, which) ->
                                requirePin(() -> deleteSchool(id))
                )
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // الحذف النهائي للمؤسسة
    // =========================================

    private void deleteSchool(long id) {

        SQLiteDatabase db =
                databaseHelper.getWritableDatabase();

        int deleted = 0;

        try {

            db.beginTransaction();

            Cursor check = db.rawQuery(
                    "SELECT id FROM schools WHERE id=?",
                    new String[]{String.valueOf(id)}
            );

            boolean exists = check.moveToFirst();
            check.close();

            if (exists) {

                deleted = db.delete(
                        "schools",
                        "id=?",
                        new String[]{String.valueOf(id)}
                );

                if (deleted > 0) {
                    db.setTransactionSuccessful();
                }
            }

        } catch (Exception e) {

            deleted = 0;

        } finally {

            db.endTransaction();
        }

        if (deleted > 0) {

            toast("تم حذف المؤسسة وجميع بياناتها المرتبطة نهائياً");
            showSchools();

        } else {

            toast("تعذر حذف المؤسسة أو أنها غير موجودة");
        }
    }

    // =========================================
    // لوحة المؤسسة الرئيسية
    // =========================================

    public void showLevels(long schoolId, String schoolName) {

        closeCurrentDialog();

        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(8), dp(8), dp(8));
        root.setBackground(createRoundedBackground(
                Color.WHITE, GOLD, 28
        ));

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);

        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(13), dp(13), dp(13), dp(13));
        panel.setBackground(createRoundedBackground(
                BACKGROUND, Color.rgb(205, 220, 248), 24
        ));

        FrameLayout header = new FrameLayout(context);

        header.setLayoutParams(new LinearLayout.LayoutParams(
                -1, dp(125)
        ));

        header.addView(new CurveDecorationView(context));

        LinearLayout headerContent = new LinearLayout(context);
        headerContent.setOrientation(LinearLayout.VERTICAL);
        headerContent.setGravity(Gravity.CENTER);

        TextView smallTitle = createText(
                "USTADHPRO", 12, GOLD, true
        );

        smallTitle.setGravity(Gravity.CENTER);

        TextView heading = createText(
                "إدارة المؤسسة", 26, Color.WHITE, true
        );

        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, dp(5), 0, dp(5));

        TextView schoolLabel = createText(
                schoolName, 15, Color.WHITE, true
        );

        schoolLabel.setGravity(Gravity.CENTER);

        headerContent.addView(smallTitle);
        headerContent.addView(heading);
        headerContent.addView(schoolLabel);

        header.addView(headerContent,
                new FrameLayout.LayoutParams(-1, -1));

        panel.addView(header);

        TextView subtitle = createText(
                "اختر القسم الذي تريد إدارته",
                16, TEXT, true
        );

        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(17), 0, dp(13));

        panel.addView(subtitle);

        panel.addView(createPremiumLevelCard(
                "👥",
                "الأفواج الجماعية",
                "إدارة المستويات والأفواج",
                BLUE,
                false,
                () -> {
                    dialog.dismiss();
                    showGroupLevels(schoolId, schoolName);
                }
        ));

        panel.addView(createPremiumLevelCard(
                "👨‍🎓",
                "الحصص الفردية",
                "إدارة التلاميذ والحصص الفردية",
                GREEN,
                false,
                () -> {
                    dialog.dismiss();

                    new IndividualManager(
                            context,
                            schoolId,
                            schoolName
                    ).showMenu();
                }
        ));

        LinearLayout incomeCard = createIncomeCard(() -> {
            dialog.dismiss();

            new ReportsHelper(context)
                    .showSchoolFinancialReport(
                            schoolId,
                            schoolName
                    );
        });

        panel.addView(incomeCard);

        TextView cancel = createText(
                "←   إغلاق", 18, Color.WHITE, true
        );

        cancel.setGravity(Gravity.CENTER);

        GradientDrawable cancelBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{BLUE, DARK_BLUE}
        );

        cancelBg.setCornerRadius(dp(30));

        cancel.setBackground(cancelBg);
        cancel.setElevation(dp(5));

        LinearLayout.LayoutParams cancelParams =
                new LinearLayout.LayoutParams(
                        dp(170), dp(50)
                );

        cancelParams.gravity = Gravity.CENTER;
        cancelParams.setMargins(0, dp(13), 0, dp(8));

        panel.addView(cancel, cancelParams);

        cancel.setOnClickListener(v -> dialog.dismiss());

        FrameLayout footer = new FrameLayout(context);

        footer.setLayoutParams(new LinearLayout.LayoutParams(
                -1, dp(35)
        ));

        footer.addView(new CurveDecorationView(context));
        panel.addView(footer);

        scroll.addView(panel);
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

            int screenHeight = context.getResources()
                    .getDisplayMetrics().heightPixels;

            window.setLayout(
                    context.getResources()
                            .getDisplayMetrics().widthPixels - dp(24),
                    Math.min(screenHeight - dp(70), dp(760))
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.gravity = Gravity.CENTER;
            params.dimAmount = 0.70f;

            window.setAttributes(params);

            window.addFlags(
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND
            );
        }
    }

    // =========================================
    // اختيار المستويات الجماعية من قاعدة البيانات
    // =========================================

    private void showGroupLevels(
            long schoolId,
            String schoolName
    ) {

        closeCurrentDialog();

        SQLiteDatabase db =
                databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, name FROM school_levels " +
                "WHERE school_id=? ORDER BY id ASC",
                new String[]{String.valueOf(schoolId)}
        );

        LinearLayout content = createVerticalLayout();

        boolean hasLevels = cursor.getCount() > 0;

        if (hasLevels) {

            TextView info = createText(
                    "🏫  " + schoolName,
                    16, BLUE, true
            );

            info.setGravity(Gravity.CENTER);
            info.setPadding(0, dp(8), 0, dp(15));

            content.addView(info);

            while (cursor.moveToNext()) {

                String levelName = cursor.getString(1);

                content.addView(createPremiumLevelCard(
                        "📘",
                        levelName,
                        "إدارة أفواج هذا المستوى",
                        BLUE,
                        false,
                        () -> showGroups(
                                schoolId,
                                schoolName,
                                levelName
                        )
                ));
            }
        }

        cursor.close();

        TextView add = createMainButton("+ إضافة مستوى");

        add.setOnClickListener(v ->
                showAddLevel(schoolId, schoolName)
        );

        content.addView(add);

        showPage(
                "الأفواج الجماعية",
                "👥",
                content,
                () -> showLevels(schoolId, schoolName)
        );
    }

    // =========================================
    // إضافة مستوى جماعي جديد
    // =========================================

    private void showAddLevel(
            long schoolId,
            String schoolName
    ) {

        EditText input = createInput("اكتب اسم المستوى");

        new AlertDialog.Builder(context)
                .setTitle("إضافة مستوى جديد")
                .setMessage(schoolName)
                .setView(input)
                .setPositiveButton("حفظ", (dialog, which) -> {

                    String levelName =
                            input.getText().toString().trim();

                    if (levelName.isEmpty()) {
                        toast("أدخل اسم المستوى");
                        return;
                    }

                    ContentValues values = new ContentValues();

                    values.put("school_id", schoolId);
                    values.put("name", levelName);

                    long result = databaseHelper
                            .getWritableDatabase()
                            .insertWithOnConflict(
                                    "school_levels",
                                    null,
                                    values,
                                    SQLiteDatabase.CONFLICT_IGNORE
                            );

                    if (result != -1) {

                        toast("تمت إضافة المستوى بنجاح");

                    } else {

                        toast("هذا المستوى موجود مسبقاً");
                    }

                    showGroupLevels(schoolId, schoolName);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
    
    // =========================================
    // بطاقة المستوى الاحترافية
    // =========================================

    private LinearLayout createPremiumLevelCard(
            String icon,
            String title,
            String subtitle,
            int color,
            boolean showArrow,
            Runnable action
    ) {

        LinearLayout card = createCardContainer();

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(13), dp(14), dp(13), dp(14));

        GradientDrawable iconBackground =
                createRoundedBackground(color, color, 18);

        TextView iconView = createText(
                icon, 29, Color.WHITE, true
        );

        iconView.setGravity(Gravity.CENTER);
        iconView.setBackground(iconBackground);

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(
                        dp(58), dp(58)
                );

        card.addView(iconView, iconParams);

        LinearLayout textContainer =
                new LinearLayout(context);

        textContainer.setOrientation(LinearLayout.VERTICAL);
        textContainer.setPadding(dp(12), 0, dp(8), 0);

        TextView titleView = createText(
                title, 17, color, true
        );

        TextView subtitleView = createText(
                subtitle, 12, TEXT, false
        );

        subtitleView.setPadding(0, dp(5), 0, 0);

        textContainer.addView(titleView);
        textContainer.addView(subtitleView);

        card.addView(
                textContainer,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        if (showArrow) {

            TextView arrow = createText(
                    "‹", 30, GOLD, true
            );

            arrow.setGravity(Gravity.CENTER);

            card.addView(
                    arrow,
                    new LinearLayout.LayoutParams(
                            dp(30), -2
                    )
            );
        }

        card.setOnClickListener(v -> {
            if (action != null) {
                action.run();
            }
        });

        return card;
    }

    // =========================================
    // بطاقة المداخيل
    // =========================================

    private LinearLayout createIncomeCard(Runnable action) {

        LinearLayout card = createCardContainer();

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(13), dp(14), dp(13), dp(14));

        TextView icon = createText(
                "💰", 30, GOLD, true
        );

        icon.setGravity(Gravity.CENTER);

        card.addView(
                icon,
                new LinearLayout.LayoutParams(
                        dp(58), dp(58)
                )
        );

        LinearLayout text = new LinearLayout(context);

        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(dp(12), 0, 0, 0);

        TextView title = createText(
                "مداخيل المدرسة",
                17, BLUE, true
        );

        TextView subtitle = createText(
                "متابعة الوضعية المالية للمؤسسة",
                12, TEXT, false
        );

        subtitle.setPadding(0, dp(5), 0, 0);

        text.addView(title);
        text.addView(subtitle);

        card.addView(
                text,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        TextView arrow = createText(
                "‹", 30, GOLD, true
        );

        arrow.setGravity(Gravity.CENTER);

        card.addView(
                arrow,
                new LinearLayout.LayoutParams(
                        dp(30), -2
                )
        );

        card.setOnClickListener(v -> {
            if (action != null) {
                action.run();
            }
        });

        return card;
    }

    // =========================================
    // عرض أفواج المستوى
    // =========================================

    private void showGroups(
            long schoolId,
            String schoolName,
            String level
    ) {

        closeCurrentDialog();

        SQLiteDatabase db =
                databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, group_name FROM groups_table " +
                "WHERE school_id=? AND level=? ORDER BY id DESC",
                new String[]{
                        String.valueOf(schoolId),
                        level
                }
        );

        LinearLayout content = createVerticalLayout();

        TextView heading = createText(
                "📘  " + level,
                19, BLUE, true
        );

        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, dp(8), 0, dp(15));

        content.addView(heading);

        while (cursor.moveToNext()) {

            long groupId = cursor.getLong(0);
            String groupName = cursor.getString(1);

            content.addView(createGroupCard(
                    groupId,
                    schoolId,
                    schoolName,
                    level,
                    groupName
            ));
        }

        cursor.close();

        TextView add = createMainButton("+ إضافة فوج جديد");

        add.setOnClickListener(v ->
                showAddGroup(schoolId, schoolName, level)
        );

        content.addView(add);

        showPage(
                "أفواج " + level,
                "👥",
                content,
                () -> showGroupLevels(schoolId, schoolName)
        );
    }

    // =========================================
    // بطاقة الفوج
    // =========================================

    private LinearLayout createGroupCard(
            long groupId,
            long schoolId,
            String schoolName,
            String level,
            String groupName
    ) {

        LinearLayout card = createCardContainer();

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(13), dp(13), dp(13), dp(13));

        TextView icon = createText(
                "👥", 28, BLUE, true
        );

        icon.setGravity(Gravity.CENTER);

        card.addView(
                icon,
                new LinearLayout.LayoutParams(
                        dp(55), dp(55)
                )
        );

        LinearLayout details = new LinearLayout(context);

        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(12), 0, 0, 0);

        TextView title = createText(
                groupName, 17, BLUE, true
        );

        TextView subtitle = createText(
                level, 13, TEXT, false
        );

        subtitle.setPadding(0, dp(5), 0, 0);

        details.addView(title);
        details.addView(subtitle);

        card.addView(
                details,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        TextView arrow = createText(
                "‹", 30, GOLD, true
        );

        arrow.setGravity(Gravity.CENTER);

        card.addView(
                arrow,
                new LinearLayout.LayoutParams(
                        dp(30), -2
                )
        );

        card.setOnClickListener(v ->
                showGroupDetails(
                        groupId,
                        schoolId,
                        schoolName,
                        level,
                        groupName
                )
        );

        return card;
    }

    // =========================================
    // إضافة فوج جديد
    // =========================================

    private void showAddGroup(
            long schoolId,
            String schoolName,
            String level
    ) {

        EditText input = createInput("اسم الفوج");

        new AlertDialog.Builder(context)
                .setTitle("إضافة فوج جديد")
                .setMessage(level)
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
                            .insert(
                                    "groups_table",
                                    null,
                                    values
                            );

                    if (result != -1) {

                        toast("تمت إضافة الفوج بنجاح");

                    } else {

                        toast("تعذرت إضافة الفوج");
                    }

                    showGroups(
                            schoolId,
                            schoolName,
                            level
                    );
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =========================================
    // تفاصيل الفوج الجماعي
    // =========================================

    private void showGroupDetails(
            long groupId,
            long schoolId,
            String schoolName,
            String level,
            String groupName
    ) {

        closeCurrentDialog();

        new GroupManager(
                context,
                groupId,
                schoolId,
                schoolName,
                level,
                groupName
        ).showGroupDetails();
    }

    // =========================================
    // عرض الصفحة العامة
    // =========================================

    private void showPage(
            String title,
            String icon,
            LinearLayout content,
            Runnable backAction
    ) {

        closeCurrentDialog();

        Dialog dialog = new Dialog(context);

        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(context);

        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));

        root.setBackground(createRoundedBackground(
                BACKGROUND,
                Color.rgb(210, 222, 245),
                25
        ));

        LinearLayout header = new LinearLayout(context);

        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10), dp(12), dp(10), dp(12));

        GradientDrawable headerBackground =
                new GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{DARK_BLUE, BLUE}
                );

        headerBackground.setCornerRadius(dp(18));

        header.setBackground(headerBackground);

        TextView headerIcon = createText(
                icon, 25, Color.WHITE, true
        );

        headerIcon.setGravity(Gravity.CENTER);

        header.addView(
                headerIcon,
                new LinearLayout.LayoutParams(
                        dp(45), dp(45)
                )
        );

        TextView headerTitle = createText(
                title, 19, Color.WHITE, true
        );

        headerTitle.setGravity(Gravity.CENTER);

        header.addView(
                headerTitle,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        TextView close = createText(
                "✕", 20, GOLD, true
        );

        close.setGravity(Gravity.CENTER);

        header.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(40), dp(45)
                )
        );

        close.setOnClickListener(v -> dialog.dismiss());

        root.addView(header);

        ScrollView scroll = new ScrollView(context);

        scroll.setFillViewport(false);

        LinearLayout body = new LinearLayout(context);

        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(3), dp(12), dp(3), dp(12));

        body.addView(content);

        scroll.addView(body);

        root.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        -1, 0, 1
                )
        );

        if (backAction != null) {

            TextView back = createMainButton("→ رجوع");

            back.setOnClickListener(v -> {
                dialog.dismiss();
                backAction.run();
            });

            root.addView(back);
        }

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

            int screenHeight = context.getResources()
                    .getDisplayMetrics().heightPixels;

            window.setLayout(
                    context.getResources()
                            .getDisplayMetrics().widthPixels - dp(28),
                    Math.min(screenHeight - dp(80), dp(720))
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.gravity = Gravity.CENTER;
            params.dimAmount = 0.65f;

            window.setAttributes(params);

            window.addFlags(
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND
            );
        }
    }
    
    // =========================================
    // بطاقة القائمة
    // =========================================

    private LinearLayout createMenuCard(
            String icon,
            String title,
            String subtitle,
            int color,
            Runnable action
    ) {

        return createPremiumLevelCard(
                icon,
                title,
                subtitle,
                color,
                true,
                action
        );
    }

    // =========================================
    // إنشاء حاوية البطاقات
    // =========================================

    private LinearLayout createCardContainer() {

        LinearLayout card = new LinearLayout(context);

        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(15), dp(15), dp(15));

        card.setBackground(createRoundedBackground(
                Color.WHITE,
                Color.rgb(225, 232, 245),
                20
        ));

        card.setElevation(dp(4));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1, -2
                );

        params.setMargins(0, dp(6), 0, dp(9));

        card.setLayoutParams(params);

        return card;
    }

    // =========================================
    // الزر الرئيسي
    // =========================================

    private TextView createMainButton(String text) {

        TextView button = createText(
                text, 17, Color.WHITE, true
        );

        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(15), dp(12), dp(15), dp(12));

        GradientDrawable background =
                new GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{BLUE, DARK_BLUE}
                );

        background.setCornerRadius(dp(16));
        background.setStroke(dp(1), GOLD);

        button.setBackground(background);
        button.setElevation(dp(4));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1, dp(54)
                );

        params.setMargins(0, dp(12), 0, dp(10));

        button.setLayoutParams(params);

        return button;
    }

    // =========================================
    // الأزرار الصغيرة
    // =========================================

    private TextView createSmallButton(
            String text,
            int color
    ) {

        TextView button = createText(
                text, 13, Color.WHITE, true
        );

        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(5), dp(5), dp(5), dp(5));

        GradientDrawable background =
                new GradientDrawable();

        background.setColor(color);
        background.setCornerRadius(dp(12));

        button.setBackground(background);
        button.setElevation(dp(2));

        return button;
    }

    // =========================================
    // إنشاء خلفية مستديرة
    // =========================================

    private GradientDrawable createRoundedBackground(
            int backgroundColor,
            int borderColor,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(backgroundColor);
        drawable.setCornerRadius(dp(radius));

        if (borderColor != Color.TRANSPARENT) {
            drawable.setStroke(dp(1), borderColor);
        }

        return drawable;
    }

    // =========================================
    // الزخرفة المنحنية
    // =========================================

    private class CurveDecorationView extends View {

        private final Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        private final Path path = new Path();

        public CurveDecorationView(Context context) {
            super(context);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        protected void onDraw(Canvas canvas) {

            super.onDraw(canvas);

            float width = getWidth();
            float height = getHeight();

            if (width <= 0 || height <= 0) {
                return;
            }

            paint.setStyle(Paint.Style.FILL);

            paint.setShader(new LinearGradient(
                    0, 0,
                    width, height,
                    new int[]{
                            DARK_BLUE,
                            BLUE,
                            Color.rgb(20, 83, 157)
                    },
                    null,
                    Shader.TileMode.CLAMP
            ));

            path.reset();

            path.moveTo(0, 0);
            path.lineTo(width, 0);
            path.lineTo(width, height * 0.72f);

            path.quadTo(
                    width * 0.55f,
                    height * 1.15f,
                    0,
                    height * 0.75f
            );

            path.close();

            canvas.drawPath(path, paint);

            paint.setShader(null);

            paint.setColor(GOLD);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));

            Path goldPath = new Path();

            goldPath.moveTo(0, height * 0.78f);

            goldPath.quadTo(
                    width * 0.55f,
                    height * 1.12f,
                    width,
                    height * 0.70f
            );

            canvas.drawPath(goldPath, paint);

            paint.setStyle(Paint.Style.FILL);
        }
    }

    // =========================================
    // إنشاء تخطيط عمودي
    // =========================================

    private LinearLayout createVerticalLayout() {

        LinearLayout layout = new LinearLayout(context);

        layout.setOrientation(LinearLayout.VERTICAL);

        layout.setPadding(
                dp(5),
                dp(5),
                dp(5),
                dp(10)
        );

        return layout;
    }

    // =========================================
    // إنشاء تخطيط النموذج
    // =========================================

    private LinearLayout createForm() {

        LinearLayout form = new LinearLayout(context);

        form.setOrientation(LinearLayout.VERTICAL);

        form.setPadding(
                dp(10),
                dp(8),
                dp(10),
                dp(8)
        );

        return form;
    }

    // =========================================
    // إنشاء حقل إدخال
    // =========================================

    private EditText createInput(String hint) {

        EditText input = new EditText(context);

        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setTextColor(TEXT);
        input.setHintTextColor(
                Color.rgb(135, 145, 160)
        );

        input.setGravity(
                Gravity.CENTER_VERTICAL | Gravity.RIGHT
        );

        input.setPadding(
                dp(12),
                dp(8),
                dp(12),
                dp(8)
        );

        input.setBackground(createRoundedBackground(
                Color.WHITE,
                Color.rgb(205, 215, 235),
                12
        ));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1, dp(52)
                );

        params.setMargins(0, dp(6), 0, dp(6));

        input.setLayoutParams(params);

        return input;
    }

    // =========================================
    // إنشاء نص
    // =========================================

    private TextView createText(
            String value,
            float size,
            int color,
            boolean bold
    ) {

        TextView text = new TextView(context);

        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        text.setTypeface(
                Typeface.DEFAULT,
                bold ? Typeface.BOLD : Typeface.NORMAL
        );

        text.setGravity(Gravity.CENTER_VERTICAL);

        return text;
    }

    // =========================================
    // إضافة مسافة أفقية
    // =========================================

    private void addHorizontalGap(
            LinearLayout layout,
            int size
    ) {

        View gap = new View(context);

        layout.addView(
                gap,
                new LinearLayout.LayoutParams(
                        dp(size), 1
                )
        );
    }

    // =========================================
    // تحويل وحدات القياس
    // =========================================

    private int dp(float value) {

        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density
                + 0.5f
        );
    }

    // =========================================
    // إظهار رسالة
    // =========================================

    private void toast(String message) {

        Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    // =========================================
    // إغلاق النافذة الحالية
    // =========================================

    private void closeCurrentDialog() {

        if (currentDialog != null &&
                currentDialog.isShowing()) {

            currentDialog.dismiss();
        }

        currentDialog = null;
    }

}
