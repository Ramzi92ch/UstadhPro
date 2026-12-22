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

        // عند وجود مؤسسات فقط نظهر الوصف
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

        // في حالة عدم وجود مؤسسات، يظهر هذا الزر فقط داخل المحتوى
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

        // فتح المؤسسة
        open.setOnClickListener(v ->
                showLevels(id, name)
        );

        // لا يسمح بالتعديل إلا بعد التحقق من PIN
        edit.setOnClickListener(v ->
                requirePin(() -> showEditSchool(id, name))
        );

        // تأكيد الحذف ثم التحقق من PIN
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

        // الضغط على البطاقة يفتح المؤسسة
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

                // الحذف يتم داخل معاملة واحدة.
                // المفاتيح الخارجية ON DELETE CASCADE
                // تتولى حذف البيانات التابعة لهذه المؤسسة فقط.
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
    // لوحة المؤسسة الرئيسية - التصميم Premium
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

        // الرأس المزخرف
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

        // بطاقة الأفواج الجماعية
        panel.addView(createPremiumLevelCard(
                "👥",
                "الأفواج الجماعية",
                "إدارة المستويات والأفواج والتلاميذ",
                BLUE,
                false,
                () -> {
                    dialog.dismiss();
                    showGroupLevels(schoolId, schoolName);
                }
        ));

        // بطاقة الحصص الفردية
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

        // بطاقة المداخيل
        LinearLayout incomeCard = createIncomeCard(() -> {
            dialog.dismiss();

            new ReportsHelper(context)
                    .showSchoolFinancialReport(
                            schoolId,
                            schoolName
                    );
        });

        panel.addView(incomeCard);

        // زر الإغلاق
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

        // الزخرفة السفلية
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
    // اختيار المستويات الجماعية
    // =========================================

    private void showGroupLevels(
            long schoolId,
            String schoolName
    ) {

        closeCurrentDialog();

        LinearLayout content = createVerticalLayout();

        TextView info = createText(
                "🏫  " + schoolName,
                16, BLUE, true
        );

        info.setGravity(Gravity.CENTER);
        info.setPadding(0, dp(8), 0, dp(15));

        content.addView(info);

        content.addView(createPremiumLevelCard(
                "📘",
                "ثانية متوسط",
                "إدارة أفواج السنة الثانية",
                BLUE,
                false,
                () -> showGroups(
                        schoolId, schoolName, "ثانية متوسط"
                )
        ));

        content.addView(createPremiumLevelCard(
                "📗",
                "ثالثة متوسط",
                "إدارة أفواج السنة الثالثة",
                GREEN,
                false,
                () -> showGroups(
                        schoolId, schoolName, "ثالثة متوسط"
                )
        ));

        content.addView(createPremiumLevelCard(
                "📕",
                "رابعة متوسط",
                "إدارة أفواج السنة الرابعة",
                PURPLE,
                false,
                () -> showGroups(
                        schoolId, schoolName, "رابعة متوسط"
                )
        ));

        showPage(
                "الأفواج الجماعية",
                "👥",
                content,
                () -> showLevels(schoolId, schoolName)
        );
    }

    // =========================================
    // بطاقة احترافية عامة
    // =========================================

    private LinearLayout createPremiumLevelCard(
            String icon,
            String title,
            String subtitle,
            int accent,
            boolean iconOnly,
            Runnable action
    ) {

        LinearLayout card = new LinearLayout(context);

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(13), dp(12), dp(13), dp(12));

        GradientDrawable cardBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        Color.WHITE,
                        Color.rgb(244, 248, 255)
                }
        );

        cardBg.setCornerRadius(dp(24));
        cardBg.setStroke(dp(1), Color.rgb(218, 226, 245));

        card.setBackground(cardBg);
        card.setElevation(dp(5));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, dp(105));

        cardParams.setMargins(0, dp(7), 0, dp(9));

        card.setLayoutParams(cardParams);

        // دائرة الأيقونة
        TextView iconView = createText(
                icon, 35, accent, true
        );

        iconView.setGravity(Gravity.CENTER);

        GradientDrawable iconBg = new GradientDrawable();

        iconBg.setShape(GradientDrawable.OVAL);
        iconBg.setColor(Color.rgb(239, 244, 255));
        iconBg.setStroke(dp(2), accent);

        iconView.setBackground(iconBg);
        iconView.setElevation(dp(3));

        card.addView(iconView,
                new LinearLayout.LayoutParams(dp(66), dp(66)));

        // العنوان والوصف
        LinearLayout texts = new LinearLayout(context);

        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(Gravity.CENTER_VERTICAL);
        texts.setPadding(dp(12), 0, dp(7), 0);

        TextView titleView = createText(
                title, 18, DARK_BLUE, true
        );

        titleView.setGravity(Gravity.RIGHT);

        TextView subtitleView = createText(
                subtitle, 12, TEXT, false
        );

        subtitleView.setGravity(Gravity.RIGHT);
        subtitleView.setPadding(0, dp(6), 0, 0);

        texts.addView(titleView);
        texts.addView(subtitleView);

        card.addView(texts,
                new LinearLayout.LayoutParams(0, -1, 1));

        // سهم الدخول
        TextView arrow = createText(
                "‹", 30, Color.WHITE, true
        );

        arrow.setGravity(Gravity.CENTER);

        GradientDrawable arrowBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BLUE, DARK_BLUE}
        );

        arrowBg.setShape(GradientDrawable.OVAL);
        arrow.setBackground(arrowBg);

        card.addView(arrow,
                new LinearLayout.LayoutParams(dp(43), dp(43)));

        if (iconOnly) {

            iconView.setOnClickListener(v -> action.run());

        } else {

            card.setOnClickListener(v -> action.run());
            iconView.setOnClickListener(v -> action.run());
            arrow.setOnClickListener(v -> action.run());
        }

        return card;
    }

    // =========================================
    // بطاقة مداخيل المدرسة
    // =========================================

    private LinearLayout createIncomeCard(Runnable action) {

        LinearLayout card = new LinearLayout(context);

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(14), dp(13), dp(14), dp(13));

        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        Color.rgb(255, 255, 255),
                        Color.rgb(255, 248, 224)
                }
        );

        background.setCornerRadius(dp(25));
        background.setStroke(dp(2), GOLD);

        card.setBackground(background);
        card.setElevation(dp(6));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(112));

        params.setMargins(0, dp(10), 0, dp(10));

        card.setLayoutParams(params);

        TextView icon = createText(
                "💰", 38, GOLD, true
        );

        icon.setGravity(Gravity.CENTER);

        GradientDrawable iconBg = new GradientDrawable();

        iconBg.setShape(GradientDrawable.OVAL);
        iconBg.setColor(Color.rgb(255, 249, 226));
        iconBg.setStroke(dp(2), GOLD);

        icon.setBackground(iconBg);
        icon.setElevation(dp(3));

        card.addView(icon,
                new LinearLayout.LayoutParams(dp(70), dp(70)));

        LinearLayout texts = new LinearLayout(context);

        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(Gravity.CENTER_VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);

        TextView title = createText(
                "مداخيل المدرسة",
                19, DARK_BLUE, true
        );

        TextView subtitle = createText(
                "التقرير المالي للأفواج والحصص الفردية",
                12, TEXT, false
        );

        subtitle.setPadding(0, dp(7), 0, 0);

        texts.addView(title);
        texts.addView(subtitle);

        card.addView(texts,
                new LinearLayout.LayoutParams(0, -1, 1));

        // جعل البطاقة كاملة قابلة للضغط
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> action.run());

        icon.setOnClickListener(v -> action.run());
        texts.setOnClickListener(v -> action.run());

        return card;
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
                () -> showGroupLevels(schoolId, schoolName)
        );
    }

    // =========================================
    // بطاقة الفوج
    // =========================================

    private LinearLayout createGroupCard(
            long groupId,
            String groupName,
            long schoolId,
            String schoolName,
            String level
    ) {

        LinearLayout card = createCardContainer();

        TextView icon = createText(
                "👥", 32, BLUE, true
        );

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

                        showGroups(
                                schoolId,
                                schoolName,
                                level
                        );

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

        TextView icon = createText(
                "👥", 42, BLUE, true
        );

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
                () -> showGroups(
                        schoolId,
                        schoolName,
                        level
                )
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

        // رأس الشاشة
        FrameLayout headerFrame = new FrameLayout(context);

        headerFrame.setLayoutParams(
                new LinearLayout.LayoutParams(-1, dp(78))
        );

        headerFrame.addView(new CurveDecorationView(context));

        LinearLayout header = new LinearLayout(context);

        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), dp(8), dp(8), dp(8));
        header.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView back = new TextView(context);

        back.setText("‹");
        back.setTextColor(Color.WHITE);
        back.setTextSize(38);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setGravity(Gravity.CENTER);

        header.addView(
                back,
                new LinearLayout.LayoutParams(dp(48), dp(52))
        );

        TextView heading = createText(
                title, 21, Color.WHITE, true
        );

        heading.setGravity(Gravity.CENTER);

        header.addView(
                heading,
                new LinearLayout.LayoutParams(0, dp(52), 1)
        );

        TextView headerIcon = createText(
                icon, 29, Color.WHITE, true
        );

        headerIcon.setGravity(Gravity.CENTER);

        header.addView(
                headerIcon,
                new LinearLayout.LayoutParams(dp(48), dp(52))
        );

        headerFrame.addView(
                header,
                new FrameLayout.LayoutParams(-1, -1)
        );

        back.setOnClickListener(v -> {

            dialog.dismiss();

            if (currentDialog == dialog) {
                currentDialog = null;
            }

            if (backAction != null) {
                backAction.run();
            }
        });

        page.addView(headerFrame);

        LinearLayout.LayoutParams contentParams =
                new LinearLayout.LayoutParams(-1, -2);

        contentParams.setMargins(
                0, dp(15), 0, dp(12)
        );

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
    // تصميم البطاقات القديمة
    // =========================================

    private LinearLayout createMenuCard(
            String icon,
            String title,
            String description,
            Runnable action
    ) {

        LinearLayout card = createCardContainer();

        card.setGravity(Gravity.CENTER);
        card.setPadding(
                dp(8), dp(12), dp(8), dp(12)
        );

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

    // =========================================
    // البطاقة الأساسية
    // =========================================

    private LinearLayout createCardContainer() {

        LinearLayout card = new LinearLayout(context);

        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(15), dp(15), dp(15), dp(15)
        );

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

    // =========================================
    // الزر الرئيسي
    // =========================================

    private TextView createMainButton(String text) {

        TextView button = new TextView(context);

        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(18);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);

        button.setPadding(
                dp(12), dp(13), dp(12), dp(13)
        );

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{BLUE, DARK_BLUE}
        );

        bg.setCornerRadius(dp(30));
        bg.setStroke(
                dp(1), Color.rgb(80, 125, 205)
        );

        button.setBackground(bg);
        button.setElevation(dp(5));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(55));

        params.setMargins(0, dp(14), 0, dp(10));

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

        TextView button = new TextView(context);

        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);

        button.setPadding(
                dp(5), dp(7), dp(5), dp(7)
        );

        GradientDrawable bg = new GradientDrawable();

        bg.setColor(color);
        bg.setCornerRadius(dp(25));

        button.setBackground(bg);
        button.setElevation(dp(2));

        return button;
    }

    // =========================================
    // خلفيات مستديرة
    // =========================================

    private GradientDrawable createRoundedBackground(
            int color,
            int stroke,
            int radius
    ) {

        GradientDrawable bg = new GradientDrawable();

        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        bg.setStroke(dp(1), stroke);

        return bg;
    }

    // =========================================
    // الزخارف المنحنية الذهبية والزرقاء
    // =========================================

    private class CurveDecorationView extends View {

        private final Paint paint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        public CurveDecorationView(Context context) {
            super(context);

            setLayerType(
                    View.LAYER_TYPE_SOFTWARE,
                    null
            );
        }

        @Override
        protected void onDraw(Canvas canvas) {

            super.onDraw(canvas);

            float w = getWidth();
            float h = getHeight();

            // الخلفية المتدرجة
            paint.setShader(new LinearGradient(
                    0, 0, w, h,
                    new int[]{
                            DARK_BLUE,
                            BLUE,
                            Color.rgb(12, 91, 180)
                    },
                    null,
                    Shader.TileMode.CLAMP
            ));

            canvas.drawRoundRect(
                    new RectF(0, 0, w, h),
                    dp(22),
                    dp(22),
                    paint
            );

            paint.setShader(null);

            // المنحنى الذهبي
            paint.setColor(GOLD);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(4));

            Path goldPath = new Path();

            goldPath.moveTo(0, h * 0.68f);

            goldPath.cubicTo(
                    w * 0.25f, h * 0.95f,
                    w * 0.55f, h * 0.25f,
                    w, h * 0.65f
            );

            canvas.drawPath(goldPath, paint);

            // المنحنى الأزرق الفاتح
            paint.setColor(
                    Color.rgb(105, 170, 255)
            );

            paint.setStrokeWidth(dp(2));

            Path bluePath = new Path();

            bluePath.moveTo(0, h * 0.78f);

            bluePath.cubicTo(
                    w * 0.30f, h * 0.98f,
                    w * 0.65f, h * 0.35f,
                    w, h * 0.75f
            );

            canvas.drawPath(bluePath, paint);

            paint.setStyle(Paint.Style.FILL);
        }
    }

    // =========================================
    // أدوات مساعدة
    // =========================================

    private LinearLayout createVerticalLayout() {

        LinearLayout layout = new LinearLayout(context);

        layout.setOrientation(LinearLayout.VERTICAL);

        layout.setPadding(
                dp(2), dp(2), dp(2), dp(8)
        );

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
            text.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        return text;
    }

    private void addHorizontalGap(
            LinearLayout layout,
            int width
    ) {

        View gap = new View(context);

        layout.addView(
                gap,
                new LinearLayout.LayoutParams(dp(width), 1)
        );
    }

    private LinearLayout createForm() {

        LinearLayout form = new LinearLayout(context);

        form.setOrientation(LinearLayout.VERTICAL);

        form.setPadding(
                dp(18), dp(8), dp(18), dp(8)
        );

        return form;
    }

    private EditText createInput(String hint) {

        EditText input = new EditText(context);

        input.setHint(hint);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setTextColor(TEXT);

        input.setPadding(
                dp(12), dp(10), dp(12), dp(10)
        );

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
