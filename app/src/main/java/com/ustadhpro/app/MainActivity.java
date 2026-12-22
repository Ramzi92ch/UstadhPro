package com.ustadhpro.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private final int navy = Color.rgb(15, 31, 58);
    private final int blue = Color.rgb(43, 91, 166);
    private final int gold = Color.rgb(218, 180, 95);
    private final int background = Color.rgb(243, 246, 251);
    private final int dark = Color.rgb(40, 48, 62);
    private final int green = Color.rgb(35, 145, 105);
    private final int purple = Color.rgb(119, 91, 170);
    private final int white = Color.WHITE;

    private AppLockManager lockManager;
    private PinManager pinManager;
    private BackupHelper backupHelper;
    private ExportHelper exportHelper;

    private ScrollView dashboardScroll;
    private View educationSection;
    private View financeSection;
    private View securitySection;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        lockManager = new AppLockManager(this);
        pinManager = new PinManager(this);
        backupHelper = new BackupHelper(this);
        exportHelper = new ExportHelper(this);

        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);

        showWelcome();
    }

    // =====================================
    // شاشة الترحيب
    // =====================================

    private void showWelcome() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(28), dp(30), dp(28), dp(30));
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setBackground(gradient(navy, blue, 135));

        TextView logo = text("UstadhPro", 38, gold, true);
        logo.setGravity(Gravity.CENTER);

        TextView subtitle = text(
                "نظام إدارة الأستاذ",
                21,
                white,
                true
        );
        subtitle.setGravity(Gravity.CENTER);

        TextView description = text(
                "إدارة تعليمية ومالية في مكان واحد",
                14,
                Color.rgb(220, 227, 239),
                false
        );
        description.setGravity(Gravity.CENTER);

        TextView version = text(
                "YOUR EDUCATIONAL MANAGEMENT SPACE",
                10,
                gold,
                true
        );
        version.setGravity(Gravity.CENTER);

        layout.addView(logo);
        addSpace(layout, 12);
        layout.addView(subtitle);
        addSpace(layout, 8);
        layout.addView(description);
        addSpace(layout, 15);
        layout.addView(version);
        addSpace(layout, 55);

        layout.addView(actionButton(
                "الدخول إلى التطبيق  ←",
                gold,
                navy,
                v -> enterApplication()
        ));

        addSpace(layout, 14);

        layout.addView(actionButton(
                "إعدادات الحماية",
                Color.rgb(235, 240, 248),
                navy,
                v -> showSecurity()
        ));

        setContentView(layout);
    }

    private void enterApplication() {

        if (pinManager.hasPin()) {
            lockManager.showUnlockDialog(this::showDashboard);
        } else {
            showDashboard();
        }
    }

    // =====================================
    // الواجهة الرئيسية Premium
    // =====================================

    private void showDashboard() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(background);

        root.addView(createHeader());

        dashboardScroll = new ScrollView(this);
        dashboardScroll.setFillViewport(false);
        dashboardScroll.setClipToPadding(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        content.setPadding(dp(17), dp(18), dp(17), dp(25));

        // بطاقة الترحيب
        content.addView(createWelcomeCard());
        addSpace(content, 22);

        // قسم التعليم
        educationSection = createSectionHeader(
                "إدارة التعليم",
                "كل ما يتعلق بمؤسساتك وتلاميذك",
                "01"
        );
        content.addView(educationSection);
        addSpace(content, 10);

        addDashboardCard(
                content,
                "المؤسسات والمستويات",
                "إدارة المؤسسات والأقسام التعليمية",
                "🏫",
                blue,
                v -> new SchoolManager(this).showSchools()
        );

        addDashboardCard(
                content,
                "التلاميذ والحصص الفردية",
                "قائمة التلاميذ ومتابعة الحصص",
                "👨‍🎓",
                purple,
                v -> showSchoolsForIndividual()
        );

        addSpace(content, 15);

        // قسم المالية
        financeSection = createSectionHeader(
                "الإدارة المالية",
                "التقارير والتصدير ومتابعة النشاط",
                "02"
        );
        content.addView(financeSection);
        addSpace(content, 10);

        addDashboardCard(
                content,
                "التقارير والإحصائيات",
                "متابعة النشاط والمداخيل والمدفوعات",
                "📊",
                green,
                v -> new ReportsHelper(this).showReports()
        );

        addDashboardCard(
                content,
                "تصدير البيانات",
                "حفظ بياناتك في ملفات CSV",
                "📁",
                blue,
                v -> showExportOptions()
        );

        addSpace(content, 15);

        // قسم الحماية
        securitySection = createSectionHeader(
                "الحماية والنسخ الاحتياطي",
                "حافظ على بياناتك وإعداداتك",
                "03"
        );
        content.addView(securitySection);
        addSpace(content, 10);

        addDashboardCard(
                content,
                "النسخ الاحتياطي",
                "حفظ البيانات واسترجاع نسخة سابقة",
                "💾",
                navy,
                v -> showBackupOptions()
        );

        addDashboardCard(
                content,
                "إعدادات الحماية",
                "إنشاء أو تغيير رمز الدخول",
                "🔐",
                gold,
                v -> showSecurity()
        );

        addSpace(content, 22);
        content.addView(createFooter());

        dashboardScroll.addView(content);

        root.addView(
                dashboardScroll,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1
                )
        );

        root.addView(createBottomNavigation());

        setContentView(root);
    }

    // =====================================
    // رأس الصفحة
    // =====================================

    private View createHeader() {

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        header.setPadding(dp(21), dp(19), dp(21), dp(22));
        header.setBackground(gradient(navy, blue, 135));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout brandColumn = new LinearLayout(this);
        brandColumn.setOrientation(LinearLayout.VERTICAL);

        TextView brand = text(
                "UstadhPro",
                27,
                gold,
                true
        );

        TextView brandSubtitle = text(
                "EDUCATIONAL MANAGEMENT",
                9,
                Color.rgb(210, 220, 235),
                true
        );

        brandColumn.addView(brand);
        addSpace(brandColumn, 3);
        brandColumn.addView(brandSubtitle);

        View spacer = new View(this);

        TextView badge = text(
                "PRO",
                12,
                navy,
                true
        );
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(shape(gold, 20));
        badge.setPadding(dp(13), dp(7), dp(13), dp(7));

        top.addView(
                brandColumn,
                new LinearLayout.LayoutParams(0, -2, 1)
        );
        top.addView(badge);

        header.addView(top);
        addSpace(header, 19);

        TextView welcome = text(
                "مرحباً بك في فضائك الإداري",
                19,
                white,
                true
        );

        TextView subtitle = text(
                "كل أدواتك التعليمية والمالية في واجهة واحدة",
                12,
                Color.rgb(220, 228, 240),
                false
        );

        header.addView(welcome);
        addSpace(header, 6);
        header.addView(subtitle);

        return header;
    }

    // =====================================
    // بطاقة الترحيب
    // =====================================

    private View createWelcomeCard() {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(17), dp(17), dp(17), dp(17));
        card.setBackground(shape(white, 18));
        card.setElevation(dp(3));

        TextView label = text(
                "مساحتك التعليمية",
                12,
                blue,
                true
        );

        TextView title = text(
                "كل أعمالك في مكان واحد",
                19,
                navy,
                true
        );

        TextView description = text(
                "نظّم مؤسساتك، تابع تلاميذك، وأدر نشاطك المالي بسهولة.",
                12,
                Color.GRAY,
                false
        );

        card.addView(label);
        addSpace(card, 8);
        card.addView(title);
        addSpace(card, 7);
        card.addView(description);

        return card;
    }

    // =====================================
    // عنوان الأقسام
    // =====================================

    private View createSectionHeader(
            String titleValue,
            String subtitleValue,
            String number) {

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);

        TextView title = text(
                titleValue,
                17,
                navy,
                true
        );

        TextView subtitle = text(
                subtitleValue,
                11,
                Color.GRAY,
                false
        );

        titles.addView(title);
        addSpace(titles, 4);
        titles.addView(subtitle);

        TextView numberView = text(
                number,
                12,
                gold,
                true
        );
        numberView.setGravity(Gravity.CENTER);
        numberView.setBackground(shape(navy, 10));
        numberView.setPadding(dp(11), dp(8), dp(11), dp(8));

        row.addView(
                titles,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        row.addView(numberView);

        return row;
    }
        // =====================================
    // بطاقات لوحة التحكم
    // =====================================

    private void addDashboardCard(
            LinearLayout parent,
            String title,
            String description,
            String icon,
            int accent,
            View.OnClickListener listener) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(13), dp(14), dp(13), dp(14));
        card.setBackground(shape(white, 17));
        card.setElevation(dp(2));

        TextView symbol = text(
                icon,
                25,
                accent,
                true
        );

        symbol.setGravity(Gravity.CENTER);
        symbol.setBackground(shape(
                Color.rgb(241, 244, 250),
                14
        ));

        LinearLayout.LayoutParams symbolParams =
                new LinearLayout.LayoutParams(dp(54), dp(54));

        card.addView(symbol, symbolParams);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(13), 0, dp(8), 0);

        TextView name = text(
                title,
                15,
                navy,
                true
        );

        TextView info = text(
                description,
                11,
                Color.GRAY,
                false
        );

        details.addView(name);
        addSpace(details, 6);
        details.addView(info);

        card.addView(
                details,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        TextView arrow = text(
                "‹",
                26,
                gold,
                true
        );
        arrow.setGravity(Gravity.CENTER);

        card.addView(
                arrow,
                new LinearLayout.LayoutParams(dp(25), -2)
        );

        card.setOnClickListener(listener);

        parent.addView(card);
        addSpace(parent, 10);
    }

    // =====================================
    // شريط التنقل السفلي
    // =====================================

    private View createBottomNavigation() {

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setPadding(dp(5), dp(9), dp(5), dp(9));
        bar.setBackgroundColor(white);
        bar.setElevation(dp(8));

        addNavigationItem(
                bar,
                "⌂",
                "الرئيسية",
                true,
                v -> dashboardScroll.smoothScrollTo(0, 0)
        );

        addNavigationItem(
                bar,
                "▣",
                "التعليم",
                false,
                v -> scrollToSection(educationSection)
        );

        addNavigationItem(
                bar,
                "▤",
                "المالية",
                false,
                v -> scrollToSection(financeSection)
        );

        addNavigationItem(
                bar,
                "⚙",
                "الحماية",
                false,
                v -> showSecurity()
        );

        return bar;
    }

    private void addNavigationItem(
            LinearLayout bar,
            String icon,
            String label,
            boolean selected,
            View.OnClickListener listener) {

        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(5), dp(3), dp(5), dp(3));
        item.setClickable(true);
        item.setFocusable(true);

        int color = selected ? blue : Color.GRAY;

        TextView iconView = text(
                icon,
                22,
                color,
                true
        );
        iconView.setGravity(Gravity.CENTER);

        TextView labelView = text(
                label,
                10,
                color,
                selected
        );
        labelView.setGravity(Gravity.CENTER);

        item.addView(iconView);
        addSpace(item, 3);
        item.addView(labelView);

        item.setOnClickListener(listener);

        bar.addView(
                item,
                new LinearLayout.LayoutParams(0, -2, 1)
        );
    }

    private void scrollToSection(View section) {

        if (section == null || dashboardScroll == null) {
            return;
        }

        dashboardScroll.post(() -> {
            int y = section.getTop();
            dashboardScroll.smoothScrollTo(0, y);
        });
    }

    // =====================================
    // تذييل الصفحة
    // =====================================

    private View createFooter() {

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setGravity(Gravity.CENTER);

        TextView brand = text(
                "UstadhPro",
                16,
                navy,
                true
        );
        brand.setGravity(Gravity.CENTER);

        TextView slogan = text(
                "نظام إدارة الأستاذ",
                11,
                Color.GRAY,
                false
        );
        slogan.setGravity(Gravity.CENTER);

        footer.addView(brand);
        addSpace(footer, 4);
        footer.addView(slogan);

        return footer;
    }

    // =====================================
    // المؤسسات والدروس الفردية
    // =====================================

    private void showSchoolsForIndividual() {

        new SchoolManager(this).showSchools();

        Toast.makeText(
                this,
                "اختر المؤسسة للوصول إلى الأقسام التعليمية",
                Toast.LENGTH_SHORT
        ).show();
    }

    // =====================================
    // خيارات تصدير البيانات
    // =====================================

    private void showExportOptions() {

        String[] options = {
                "تصدير جميع البيانات",
                "تصدير المؤسسات",
                "تصدير الأفواج",
                "تصدير التلاميذ",
                "تصدير الحصص الجماعية",
                "تصدير مدفوعات الأفواج",
                "تصدير الحصص الفردية",
                "تصدير المدفوعات الفردية"
        };

        new AlertDialog.Builder(this)
                .setTitle("تصدير البيانات")
                .setItems(options, (dialog, which) -> {

                    switch (which) {

                        case 0:
                            exportHelper.exportAll();
                            break;

                        case 1:
                            exportHelper.exportSchools();
                            break;

                        case 2:
                            exportHelper.exportGroups();
                            break;

                        case 3:
                            exportHelper.exportStudents();
                            break;

                        case 4:
                            exportHelper.exportGroupSessions();
                            break;

                        case 5:
                            exportHelper.exportGroupPayments();
                            break;

                        case 6:
                            exportHelper.exportIndividualSessions();
                            break;

                        case 7:
                            exportHelper.exportIndividualPayments();
                            break;
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =====================================
    // النسخ الاحتياطي
    // =====================================

    private void showBackupOptions() {

        String[] options = {
                "إنشاء نسخة احتياطية",
                "استرجاع نسخة احتياطية"
        };

        new AlertDialog.Builder(this)
                .setTitle("النسخ الاحتياطي")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {

                        new AlertDialog.Builder(this)
                                .setTitle("تأكيد النسخ الاحتياطي")
                                .setMessage(
                                        "سيتم إنشاء ملف لحفظ بيانات التطبيق."
                                )
                                .setPositiveButton(
                                        "متابعة",
                                        (d, w) -> backupHelper.createBackup()
                                )
                                .setNegativeButton("إلغاء", null)
                                .show();

                    } else {

                        new AlertDialog.Builder(this)
                                .setTitle("تنبيه مهم")
                                .setMessage(
                                        "استرجاع نسخة احتياطية يستبدل قاعدة البيانات الحالية. تأكد من اختيار ملف صحيح."
                                )
                                .setPositiveButton(
                                        "متابعة",
                                        (d, w) -> backupHelper.restoreBackup()
                                )
                                .setNegativeButton("إلغاء", null)
                                .show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =====================================
    // إعدادات الحماية
    // =====================================

    private void showSecurity() {

        if (pinManager.hasPin()) {
            lockManager.showChangePinDialog();
        } else {
            lockManager.showCreatePinDialog(this::showDashboard);
        }
    }

    // =====================================
    // أدوات التصميم
    // =====================================

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold) {

        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.RIGHT);
        view.setIncludeFontPadding(true);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private View actionButton(
            String title,
            int color,
            int textColor,
            View.OnClickListener listener) {

        TextView button = text(title, 16, textColor, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(15), dp(16), dp(15), dp(16));
        button.setBackground(shape(color, 15));
        button.setOnClickListener(listener);

        return button;
    }

    private GradientDrawable shape(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private GradientDrawable gradient(
            int firstColor,
            int secondColor,
            int angle) {

        GradientDrawable.Orientation orientation =
                GradientDrawable.Orientation.TL_BR;

        GradientDrawable drawable = new GradientDrawable(
                orientation,
                new int[]{firstColor, secondColor}
        );

        drawable.setCornerRadius(dp(18));

        return drawable;
    }

    private void addSpace(LinearLayout layout, int height) {

        View space = new View(this);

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
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    // =====================================
    // نتائج التصدير والنسخ الاحتياطي
    // =====================================

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            android.content.Intent data) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        exportHelper.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        backupHelper.onActivityResult(
                requestCode,
                resultCode,
                data
        );
    }

    // =====================================
    // زر الرجوع
    // =====================================

    @Override
    public void onBackPressed() {
        showDashboard();
    }
}
