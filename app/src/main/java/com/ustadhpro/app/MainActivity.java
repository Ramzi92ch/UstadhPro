
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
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

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(gradient(navy, blue));

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(25), dp(25), dp(25), dp(25));
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        scroll.addView(layout);

        // الشعار

        TextView logo = text("U", 38, gold, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(circleBackground());

        LinearLayout.LayoutParams logoParams =
                new LinearLayout.LayoutParams(dp(76), dp(76));
        logoParams.gravity = Gravity.CENTER;
        layout.addView(logo, logoParams);

        addSpace(layout, 12);

        TextView brand = text("USTADHPRO", 27, white, true);
        brand.setGravity(Gravity.CENTER);
        brand.setLetterSpacing(0.08f);
        layout.addView(brand);

        addSpace(layout, 38);

        // الترحيب

        TextView welcome = text(
                "مرحباً بعودتك",
                25,
                white,
                true
        );
        welcome.setGravity(Gravity.CENTER);
        layout.addView(welcome);

        addSpace(layout, 9);

        TextView description = text(
                "سجّل الدخول للمتابعة",
                15,
                Color.rgb(211, 220, 235),
                false
        );
        description.setGravity(Gravity.CENTER);
        layout.addView(description);

        addSpace(layout, 35);

        // رمز البصمة

        FingerprintIconView fingerprint =
                new FingerprintIconView(this);

        LinearLayout.LayoutParams fingerprintParams =
                new LinearLayout.LayoutParams(dp(112), dp(112));
        fingerprintParams.gravity = Gravity.CENTER;

        layout.addView(fingerprint, fingerprintParams);

        addSpace(layout, 22);

        // زر بدء التحقق

        TextView verifyButton = text(
                "التحقق بالبصمة",
                17,
                navy,
                true
        );

        verifyButton.setGravity(Gravity.CENTER);
        verifyButton.setPadding(
                dp(30), dp(16), dp(30), dp(16)
        );
        verifyButton.setBackground(shape(gold, 16));
        verifyButton.setElevation(dp(3));
        verifyButton.setClickable(true);
        verifyButton.setFocusable(true);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        dp(230),
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        buttonParams.gravity = Gravity.CENTER;

        layout.addView(verifyButton, buttonParams);

        verifyButton.setOnClickListener(
                v -> startBiometricAuthentication()
        );

        addSpace(layout, 13);

        TextView instruction = text(
                "اضغط على الزر لبدء التحقق",
                13,
                Color.rgb(211, 220, 235),
                false
        );
        instruction.setGravity(Gravity.CENTER);
        layout.addView(instruction);

        setContentView(scroll);

        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
    }

    // بدء التحقق عند ضغط المستخدم فقط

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

    // رسم رمز بصمة أكثر انسيابية

    private class FingerprintIconView extends View {

        private final Paint paint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        public FingerprintIconView(
                android.content.Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float size = Math.min(getWidth(), getHeight());
            float scale = size / 120f;

            canvas.save();
            canvas.translate(
                    (getWidth() - size) / 2f,
                    (getHeight() - size) / 2f
            );
            canvas.scale(scale, scale);

            // خلفية الرمز

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(24, 218, 180, 95));
            canvas.drawCircle(60, 60, 57, paint);

            // الإطار الخارجي

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(Color.argb(180, 218, 180, 95));
            canvas.drawCircle(60, 60, 56, paint);

            paint.setColor(Color.rgb(238, 205, 132));
            paint.setStrokeWidth(2.8f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);

            // خطوط البصمة

            drawCurve(canvas,
                    60, 22,
                    39, 22,
                    25, 38,
                    25, 57);

            drawCurve(canvas,
                    60, 22,
                    81, 22,
                    95, 38,
                    95, 57);

            drawCurve(canvas,
                    60, 31,
                    43, 31,
                    34, 43,
                    34, 59);

            drawCurve(canvas,
                    60, 31,
                    77, 31,
                    86, 43,
                    86, 59);

            drawCurve(canvas,
                    60, 40,
                    47, 40,
                    43, 49,
                    43, 62);

            drawCurve(canvas,
                    60, 40,
                    73, 40,
                    77, 49,
                    77, 62);

            drawCurve(canvas,
                    60, 40,
                    60, 50,
                    60, 66,
                    60, 83);

            drawCurve(canvas,
                    34, 67,
                    35, 83,
                    42, 94,
                    51, 100);

            drawCurve(canvas,
                    86, 67,
                    85, 83,
                    78, 94,
                    69, 100);

            drawCurve(canvas,
                    43, 72,
                    45, 86,
                    51, 94,
                    57, 99);

            drawCurve(canvas,
                    77, 72,
                    75, 86,
                    69, 94,
                    63, 99);

            drawCurve(canvas,
                    51, 60,
                    51, 73,
                    54, 85,
                    60, 94);

            drawCurve(canvas,
                    69, 60,
                    69, 73,
                    66, 85,
                    60, 94);

            canvas.restore();
        }

        private void drawCurve(
                Canvas canvas,
                float x1, float y1,
                float x2, float y2,
                float x3, float y3,
                float x4, float y4) {

            Path path = new Path();
            path.moveTo(x1, y1);
            path.cubicTo(
                    x2, y2,
                    x3, y3,
                    x4, y4
            );

            canvas.drawPath(path, paint);
        }
    }

    private GradientDrawable circleBackground() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(Color.argb(25, 218, 180, 95));
        drawable.setStroke(dp(2), gold);
        return drawable;
    }

    private void showDashboard() {

        View home = UstadhHomeBridge.create(
                this,
                () -> new SchoolManager(this).showSchools(),
                this::showSearch,
                this::showReports,
                this::showExportOptions,
                this::showBackupOptions,
                this::showSecurity
        );

        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
        setContentView(home);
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

    private void showSecurity() {

        if (!pinManager.hasPin()) {
            lockManager.showCreatePinDialog(this::showSecurity);
            return;
        }

        boolean enabled = pinManager.isLockEnabled();

        String[] options;

        if (enabled) {
            options = new String[]{
                    "تغيير رمز PIN",
                    "تعطيل الحماية بالبصمة"
            };
        } else {
            options = new String[]{
                    "تغيير رمز PIN",
                    "إعادة تفعيل الحماية بالبصمة"
            };
        }

        new AlertDialog.Builder(this)
                .setTitle("ضبط الحماية")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        lockManager.showChangePinDialog();
                    } else {
                        if (enabled) {
                            confirmDisableSecurity();
                        } else {
                            enableSecurity();
                        }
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
