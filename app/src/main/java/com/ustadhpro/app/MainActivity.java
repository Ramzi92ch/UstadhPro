
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private final int navy = Color.rgb(8, 27, 65);
    private final int blue = Color.rgb(20, 65, 125);
    private final int gold = Color.rgb(235, 190, 99);
    private final int background = Color.rgb(243, 246, 251);
    private final int green = Color.rgb(35, 145, 105);
    private final int purple = Color.rgb(119, 91, 170);
    private final int white = Color.WHITE;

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

        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);

        if (pinManager.hasPin() && pinManager.isLockEnabled()) {
            showWelcome();
        } else {
            showDashboard();
        }
    }

    // شاشة الترحيب

    private void showWelcome() {
        FrameLayout root = new FrameLayout(this);

        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.welcome_screen);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setContentDescription("شاشة الترحيب USTADHPRO");

        root.addView(image, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        View biometricButton = new View(this);
        biometricButton.setBackgroundColor(Color.TRANSPARENT);
        biometricButton.setClickable(true);
        biometricButton.setFocusable(true);
        biometricButton.setContentDescription("التحقق بالبصمة");
        biometricButton.setOnClickListener(
                v -> startBiometricAuthentication()
        );

        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                );

        root.addView(biometricButton, params);
        setContentView(root);

        root.post(() -> {
            int width = root.getWidth();
            int height = root.getHeight();

            FrameLayout.LayoutParams p =
                    (FrameLayout.LayoutParams)
                            biometricButton.getLayoutParams();

            p.width = (int) (width * 0.82f);
            p.height = (int) (height * 0.117f);
            p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            p.topMargin = (int) (height * 0.635f);

            biometricButton.setLayoutParams(p);
        });

        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
    }

    // التحقق بالبصمة

    private void startBiometricAuthentication() {
        if (!pinManager.hasPin() || !pinManager.isLockEnabled()) {
            showDashboard();
            return;
        }

        authenticateWithBiometric();
    }

    private void authenticateWithBiometric() {
        if (!pinManager.hasPin() || !pinManager.isLockEnabled()) {
            Toast.makeText(
                    this,
                    "يرجى ضبط الحماية أولاً",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        lockManager.showBiometricPrompt(this::showDashboard);
    }

    // الرئيسية

    private void showDashboard() {
        View home = UstadhHomeBridge.create(
                this,
                () -> new SchoolManager(this).showSchools(),
                this::showSearch,
                this::showReports,
                this::showExportOptions,
                this::showBackupOptions,
                this::showSecurity,
                this::showAgenda
        );

        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
        setContentView(home);
    }

    // اختيار الأجندة

    private void showAgenda() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setPadding(dp(18), dp(12), dp(18), dp(12));
        layout.setBackgroundColor(background);

        TextView subtitle = text(
                "اختر طريقة عرض وتنظيم مهامك",
                13,
                Color.GRAY,
                false
        );

        subtitle.setGravity(Gravity.CENTER);
        layout.addView(subtitle);

        addSpace(layout, 18);

        addAgendaOption(
                layout,
                "الأجندة اليومية",
                "إدارة المهام والمواعيد والإضافة والتعديل",
                "☷",
                blue,
                this::openDailyAgenda
        );

        addSpace(layout, 12);

        addAgendaOption(
                layout,
                "الجدول الأسبوعي",
                "عرض مهام سبعة أيام في لوحة أسبوعية منظمة",
                "▦",
                purple,
                this::openWeeklyAgenda
        );

        addSpace(layout, 10);

        new AlertDialog.Builder(this)
                .setTitle("الأجندة اليومية")
                .setView(layout)
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void addAgendaOption(
            LinearLayout parent,
            String title,
            String description,
            String symbol,
            int color,
            Runnable action) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(14), dp(16), dp(14), dp(16));
        card.setBackground(agendaCardBackground(color));
        card.setElevation(dp(3));
        card.setClickable(true);
        card.setFocusable(true);

        TextView icon = text(
                symbol,
                28,
                color,
                true
        );

        icon.setGravity(Gravity.CENTER);
        icon.setBackground(shape(Color.WHITE, 14));

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(
                        dp(55),
                        dp(55)
                );

        iconParams.setMargins(0, 0, dp(12), 0);
        card.addView(icon, iconParams);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setGravity(Gravity.CENTER_VERTICAL);

        TextView heading = text(
                title,
                16,
                navy,
                true
        );

        TextView descriptionView = text(
                description,
                11,
                Color.rgb(105, 115, 135),
                false
        );

        descriptionView.setPadding(0, dp(5), 0, 0);

        details.addView(heading);
        details.addView(descriptionView);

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
                28,
                color,
                true
        );

        arrow.setGravity(Gravity.CENTER);
        card.addView(arrow);

        card.setOnClickListener(v -> action.run());

        parent.addView(
                card,
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                )
        );
    }

    private GradientDrawable agendaCardBackground(int color) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(white);
        drawable.setCornerRadius(dp(18));
        drawable.setStroke(dp(1), color);

        return drawable;
    }

    private void openDailyAgenda() {
        new AgendaManager(this).showTasks();
    }

    private void openWeeklyAgenda() {
        startActivity(
                new android.content.Intent(
                        this,
                        AgendaWeeklyView.class
                )
        );
    }

    private void showSchoolsForIndividual() {
        new SchoolManager(this).showSchools();

        Toast.makeText(
                this,
                "اختر المؤسسة للوصول إلى الأقسام التعليمية",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void showSearch() {
        new SearchManager(this).showSearch();
    }

    private void showReports() {
        new ReportsHelper(this).showReports();
    }

    private void showExportOptions() {
        exportHelper.showPdfExportDialog();
    }

    // النسخ الاحتياطي

    private void showBackupOptions() {
        String[] options = {
                "إنشاء نسخة احتياطية",
                "استرجاع نسخة احتياطية"
        };

        new AlertDialog.Builder(this)
                .setTitle("النسخ الاحتياطي")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        confirmBackup();
                    } else {
                        confirmRestore();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmBackup() {
        confirmAction(
                "تأكيد النسخ الاحتياطي",
                "سيتم إنشاء ملف لحفظ بيانات التطبيق.",
                "متابعة",
                () -> backupHelper.createBackup()
        );
    }

    private void confirmRestore() {
        confirmAction(
                "تنبيه مهم",
                "استرجاع نسخة احتياطية يستبدل قاعدة البيانات الحالية. تأكد من اختيار ملف صحيح.",
                "متابعة",
                () -> backupHelper.restoreBackup()
        );
    }

    private void confirmAction(
            String title,
            String message,
            String positive,
            Runnable action) {

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(positive, (d, w) -> action.run())
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // الإعدادات

    private void showSettings() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout.setPadding(dp(20), dp(25), dp(20), dp(20));
        layout.setBackgroundColor(background);

        layout.addView(text("الإعدادات", 25, navy, true));
        addSpace(layout, 8);

        layout.addView(text(
                "إدارة إعدادات التطبيق ووظائفه",
                13, Color.GRAY, false
        ));

        addSpace(layout, 25);

        addSettingCard(layout, "التقارير",
                "عرض التقارير والحصائل", "📊", blue,
                this::showReports);

        addSettingCard(layout, "تصدير ملفات PDF",
                "إنشاء التقارير وحفظها في الهاتف", "📄", purple,
                this::showExportOptions);

        addSettingCard(layout, "النسخ الاحتياطي",
                "حفظ البيانات واسترجاعها", "💾", green,
                this::showBackupOptions);

        addSettingCard(layout, "الحماية وقفل PIN",
                "إدارة البصمة ورمز الحماية", "🔒", navy,
                this::showSecurity);

        addSpace(layout, 20);

        layout.addView(actionButton(
                "العودة إلى الرئيسية", navy, white,
                v -> showDashboard()
        ));

        setContentView(layout);
    }

    private void addSettingCard(
            LinearLayout parent,
            String title,
            String description,
            String icon,
            int color,
            Runnable action) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(14), dp(15), dp(14));
        card.setBackground(shape(white, 17));
        card.setElevation(dp(2));
        card.setClickable(true);
        card.setFocusable(true);

        card.addView(text(icon + "  " + title, 15, color, true));
        addSpace(card, 6);
        card.addView(text(description, 11, Color.GRAY, false));

        card.setOnClickListener(v -> action.run());

        parent.addView(card);
        addSpace(parent, 10);
    }

    // الحماية

    private void showSecurity() {
        if (!pinManager.hasPin()) {
            lockManager.showCreatePinDialog(this::showSecurity);
            return;
        }

        boolean enabled = pinManager.isLockEnabled();

        String[] options = enabled
                ? new String[]{
                        "تغيير رمز PIN",
                        "تعطيل الحماية بالبصمة"
                }
                : new String[]{
                        "تغيير رمز PIN",
                        "إعادة تفعيل الحماية بالبصمة"
                };

        new AlertDialog.Builder(this)
                .setTitle("ضبط الحماية")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        lockManager.showChangePinDialog();
                    } else if (enabled) {
                        confirmDisableSecurity();
                    } else {
                        enableSecurity();
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void enableSecurity() {
        if (!lockManager.isBiometricAvailable()) {
            Toast.makeText(
                    this,
                    "يجب تسجيل بصمة آمنة في الهاتف أولاً",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (pinManager.setLockEnabled(true)) {
            Toast.makeText(
                    this,
                    "تم تفعيل الحماية بالبصمة",
                    Toast.LENGTH_SHORT
            ).show();

            showWelcome();
        } else {
            Toast.makeText(
                    this,
                    "تعذر تفعيل الحماية",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void confirmDisableSecurity() {
        EditText pin = new EditText(this);
        pin.setHint("أدخل رمز PIN الحالي");
        pin.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(20), dp(10), dp(20), dp(5));
        box.addView(pin);

        new AlertDialog.Builder(this)
                .setTitle("تعطيل الحماية")
                .setMessage(
                        "أدخل رمز PIN الحالي لتعطيل التحقق بالبصمة. سيبقى الرمز محفوظاً ويمكنك إعادة تفعيل الحماية لاحقاً."
                )
                .setView(box)
                .setPositiveButton("تعطيل", (dialog, which) -> {
                    String enteredPin =
                            pin.getText().toString().trim();

                    if (!pinManager.verifyPin(enteredPin)) {
                        Toast.makeText(
                                this,
                                "رمز PIN غير صحيح",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    if (pinManager.setLockEnabled(false)) {
                        Toast.makeText(
                                this,
                                "تم تعطيل الحماية بنجاح",
                                Toast.LENGTH_SHORT
                        ).show();

                        showDashboard();
                    } else {
                        Toast.makeText(
                                this,
                                "تعذر تعطيل الحماية",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // أدوات الواجهات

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

    private GradientDrawable gradient(int first, int second) {
        return new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{first, second}
        );
    }

    private void addSpace(LinearLayout layout, int height) {
        layout.addView(
                new View(this),
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    private int dp(int value) {
        return (int) (
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    // نتائج عمليات النسخ والاسترجاع

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            android.content.Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        backupHelper.onActivityResult(
                requestCode, resultCode, data
        );
    }

    @Override
    public void onBackPressed() {
        if (pinManager != null && pinManager.isLockEnabled()) {
            finish();
        } else {
            showDashboard();
        }
    }
}
