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

    private final int navy = Color.rgb(18, 35, 65);
    private final int blue = Color.rgb(42, 91, 160);
    private final int gold = Color.rgb(218, 180, 95);
    private final int background = Color.rgb(244, 247, 251);
    private final int dark = Color.rgb(40, 48, 62);
    private final int green = Color.rgb(35, 145, 105);

    private AppLockManager lockManager;
    private PinManager pinManager;
    private BackupHelper backupHelper;
    private ExportHelper exportHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        lockManager = new AppLockManager(this);
        pinManager = new PinManager(this);
        backupHelper = new BackupHelper(this);
        exportHelper = new ExportHelper(this);

        showWelcome();
    }

    private void showWelcome() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(30), dp(30), dp(30), dp(30));
        layout.setBackgroundColor(navy);

        TextView title = text(
                "UstadhPro",
                36,
                gold,
                true
        );
        title.setGravity(Gravity.CENTER);

        TextView subtitle = text(
                "نظام إدارة الأستاذ",
                19,
                Color.WHITE,
                false
        );
        subtitle.setGravity(Gravity.CENTER);

        TextView description = text(
                "إدارة تعليمية ومالية في مكان واحد",
                14,
                Color.LTGRAY,
                false
        );
        description.setGravity(Gravity.CENTER);

        layout.addView(title);
        addSpace(layout, 12);
        layout.addView(subtitle);
        addSpace(layout, 8);
        layout.addView(description);
        addSpace(layout, 45);

        layout.addView(actionButton(
                "الدخول إلى التطبيق",
                gold,
                navy,
                v -> enterApplication()
        ));

        addSpace(layout, 12);

        layout.addView(actionButton(
                "إعدادات الحماية",
                Color.WHITE,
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

    private void showDashboard() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(background);

        root.addView(createHeader());

        ScrollView scroll = new ScrollView(this);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(17), dp(18), dp(17), dp(25));

        content.addView(sectionTitle("إدارة التعليم"));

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
                "إدارة التلاميذ ومتابعة حصصهم",
                "👨‍🎓",
                navy,
                v -> showSchoolsForIndividual()
        );

        addSpace(content, 12);
        content.addView(sectionTitle("الإدارة المالية"));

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
                "حفظ البيانات في ملفات CSV",
                "📁",
                blue,
                v -> showExportOptions()
        );

        addSpace(content, 12);
        content.addView(sectionTitle("الحماية والنسخ الاحتياطي"));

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

        addSpace(content, 20);

        TextView footer = text(
                "UstadhPro  •  نظام إدارة الأستاذ",
                12,
                Color.GRAY,
                false
        );
        footer.setGravity(Gravity.CENTER);
        content.addView(footer);

        scroll.addView(content);
        root.addView(scroll);

        setContentView(root);
    }

    private View createHeader() {

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(22), dp(25), dp(22), dp(25));
        header.setBackgroundColor(navy);

        TextView brand = text(
                "UstadhPro",
                27,
                gold,
                true
        );

        TextView welcome = text(
                "مرحباً بك في فضائك الإداري",
                17,
                Color.WHITE,
                true
        );

        TextView subtitle = text(
                "كل أدواتك التعليمية والمالية في واجهة واحدة",
                12,
                Color.LTGRAY,
                false
        );

        header.addView(brand);
        addSpace(header, 9);
        header.addView(welcome);
        addSpace(header, 5);
        header.addView(subtitle);

        return header;
    }

    private TextView sectionTitle(String value) {

        TextView title = text(
                value,
                18,
                navy,
                true
        );

        title.setPadding(dp(3), dp(10), dp(3), dp(10));

        return title;
    }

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
        card.setPadding(dp(15), dp(17), dp(15), dp(17));
        card.setBackground(shape(Color.WHITE, 16));

        TextView symbol = text(
                icon,
                27,
                accent,
                true
        );

        symbol.setGravity(Gravity.CENTER);
        symbol.setBackground(shape(
                Color.rgb(239, 243, 249),
                13
        ));

        LinearLayout.LayoutParams symbolParams =
                new LinearLayout.LayoutParams(
                        dp(55),
                        dp(55)
                );

        card.addView(symbol, symbolParams);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(14), 0, dp(8), 0);

        TextView name = text(
                title,
                16,
                navy,
                true
        );

        TextView info = text(
                description,
                12,
                Color.GRAY,
                false
        );

        details.addView(name);
        addSpace(details, 6);
        details.addView(info);

        card.addView(
                details,
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1
                )
        );

        TextView arrow = text(
                "‹",
                27,
                gold,
                true
        );

        card.addView(arrow);

        card.setOnClickListener(listener);

        parent.addView(card);

        addSpace(parent, 10);
    }

    private void showSchoolsForIndividual() {

        new SchoolManager(this).showSchools();

        Toast.makeText(
                this,
                "اختر المؤسسة للوصول إلى الأقسام التعليمية",
                Toast.LENGTH_SHORT
        ).show();
    }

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

    private void showSecurity() {

        if (pinManager.hasPin()) {
            lockManager.showChangePinDialog();
        } else {
            lockManager.showCreatePinDialog(this::showDashboard);
        }
    }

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
        button.setBackground(shape(color, 14));
        button.setOnClickListener(listener);

        return button;
    }

    private GradientDrawable shape(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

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

    @Override
    public void onBackPressed() {
        showDashboard();
    }
}
