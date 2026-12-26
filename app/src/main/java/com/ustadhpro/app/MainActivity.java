
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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

        WelcomeBackgroundView backgroundView =
                new WelcomeBackgroundView();

        root.addView(
                backgroundView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(Color.TRANSPARENT);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(25), dp(35), dp(25), dp(30));
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        scroll.addView(
                layout,
                new ScrollView.LayoutParams(
                        ScrollView.LayoutParams.MATCH_PARENT,
                        ScrollView.LayoutParams.MATCH_PARENT
                )
        );

        // قبعة التخرج

        GraduationCapView cap = new GraduationCapView();

        LinearLayout.LayoutParams capParams =
                new LinearLayout.LayoutParams(dp(125), dp(85));
        capParams.gravity = Gravity.CENTER;

        layout.addView(cap, capParams);

        addSpace(layout, 5);

        // الشعار

        TextView brand = text("USTADHPRO", 38, white, true);
        brand.setGravity(Gravity.CENTER);
        brand.setTypeface(
                Typeface.create("sans-serif", Typeface.BOLD)
        );
        brand.setLetterSpacing(0.025f);

        SpannableString brandText =
                new SpannableString("USTADHPRO");

        brandText.setSpan(
                new ForegroundColorSpan(gold),
                6,
                9,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        brand.setText(brandText);
        layout.addView(brand);

        addSpace(layout, 8);

        // الفاصل الذهبي

        addGoldDivider(layout, 1);

        addSpace(layout, 13);

        // العبارة المعتمدة

        TextView slogan = text(
                "إدارة تعليمية برؤية احترافية",
                17,
                gold,
                true
        );
        slogan.setGravity(Gravity.CENTER);
        layout.addView(slogan);

        addSpace(layout, 35);

        // الترحيب

        TextView welcome = text(
                "مرحباً بعودتك",
                29,
                white,
                true
        );
        welcome.setGravity(Gravity.CENTER);
        layout.addView(welcome);

        addSpace(layout, 12);

        TextView description = text(
                "سجّل الدخول للمتابعة",
                18,
                Color.rgb(210, 220, 237),
                false
        );
        description.setGravity(Gravity.CENTER);
        layout.addView(description);

        addSpace(layout, 75);

        // زر التحقق بالبصمة

        LinearLayout verifyButton = new LinearLayout(this);
        verifyButton.setOrientation(LinearLayout.HORIZONTAL);
        verifyButton.setGravity(Gravity.CENTER);
        verifyButton.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        verifyButton.setPadding(
                dp(18), dp(10), dp(18), dp(10)
        );
        verifyButton.setBackground(goldButtonBackground());
        verifyButton.setElevation(dp(7));
        verifyButton.setClickable(true);
        verifyButton.setFocusable(true);

        FingerprintView fingerprint = new FingerprintView();

        verifyButton.addView(
                fingerprint,
                new LinearLayout.LayoutParams(dp(65), dp(58))
        );

        View buttonDivider = new View(this);
        buttonDivider.setBackgroundColor(
                Color.rgb(90, 65, 25)
        );

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(dp(2), dp(43));
        dividerParams.setMargins(dp(13), 0, dp(13), 0);

        verifyButton.addView(buttonDivider, dividerParams);

        TextView verifyText = text(
                "التحقق بالبصمة",
                21,
                navy,
                true
        );
        verifyText.setGravity(Gravity.CENTER);

        verifyButton.addView(
                verifyText,
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        dp(285),
                        dp(76)
                );
        buttonParams.gravity = Gravity.CENTER;

        layout.addView(verifyButton, buttonParams);

        verifyButton.setOnClickListener(
                v -> startBiometricAuthentication()
        );

        addSpace(layout, 65);

        // الفاصل السفلي

        addGoldDivider(layout, 1);

        addSpace(layout, 13);

        TextView footer = text(
                "إدارة أسهل  •  نجاح أكبر",
                20,
                gold,
                true
        );
        footer.setGravity(Gravity.CENTER);
        layout.addView(footer);

        root.addView(
                scroll,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        setContentView(root);

        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
    }

    // خلفية الشاشة والزخارف المنحنية

    private class WelcomeBackgroundView extends View {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        WelcomeBackgroundView() {
            super(MainActivity.this);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float w = getWidth();
            float h = getHeight();

            paint.setShader(new LinearGradient(
                    0, 0, w, h,
                    new int[]{
                            Color.rgb(12, 48, 100),
                            Color.rgb(5, 22, 55),
                            Color.rgb(3, 17, 45)
                    },
                    null,
                    Shader.TileMode.CLAMP
            ));

            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);

            // الانحناء العلوي

            Path topCurve = new Path();
            topCurve.moveTo(0, h * 0.19f);
            topCurve.cubicTo(
                    w * 0.12f, h * 0.04f,
                    w * 0.42f, h * 0.01f,
                    w * 0.72f, 0
            );

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(12));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setShader(new LinearGradient(
                    0, 0, w * 0.55f, h * 0.16f,
                    gold,
                    Color.rgb(255, 224, 157),
                    Shader.TileMode.CLAMP
            ));
            canvas.drawPath(topCurve, paint);
            paint.setShader(null);

            Path blueCurve = new Path();
            blueCurve.moveTo(0, h * 0.29f);
            blueCurve.cubicTo(
                    w * 0.20f, h * 0.12f,
                    w * 0.62f, h * 0.18f,
                    w, h * 0.03f
            );

            paint.setStrokeWidth(dp(22));
            paint.setColor(Color.rgb(22, 66, 126));
            canvas.drawPath(blueCurve, paint);

            // الانحناء السفلي

            Path bottomCurve = new Path();
            bottomCurve.moveTo(w, h * 0.79f);
            bottomCurve.cubicTo(
                    w * 0.82f, h * 0.95f,
                    w * 0.35f, h * 0.96f,
                    0, h
            );

            paint.setStrokeWidth(dp(15));
            paint.setShader(new LinearGradient(
                    w, h * 0.8f, w * 0.25f, h,
                    gold,
                    Color.rgb(255, 225, 157),
                    Shader.TileMode.CLAMP
            ));
            canvas.drawPath(bottomCurve, paint);
            paint.setShader(null);

            Path lowerBlue = new Path();
            lowerBlue.moveTo(w, h * 0.72f);
            lowerBlue.cubicTo(
                    w * 0.75f, h * 0.91f,
                    w * 0.25f, h * 0.91f,
                    0, h * 0.98f
            );

            paint.setStrokeWidth(dp(23));
            paint.setColor(Color.rgb(15, 54, 108));
            canvas.drawPath(lowerBlue, paint);

            paint.setStyle(Paint.Style.FILL);
        }
    }

    // رسم قبعة التخرج

    private class GraduationCapView extends View {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        GraduationCapView() {
            super(MainActivity.this);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float w = getWidth();
            float h = getHeight();

            paint.setShader(new LinearGradient(
                    0, 0, w, h,
                    Color.rgb(255, 225, 157),
                    Color.rgb(211, 157, 65),
                    Shader.TileMode.CLAMP
            ));

            Path cap = new Path();
            cap.moveTo(w * 0.08f, h * 0.38f);
            cap.lineTo(w * 0.50f, h * 0.08f);
            cap.lineTo(w * 0.94f, h * 0.38f);
            cap.lineTo(w * 0.50f, h * 0.67f);
            cap.close();

            canvas.drawPath(cap, paint);

            paint.setShader(null);

            Path base = new Path();
            base.moveTo(w * 0.24f, h * 0.48f);
            base.lineTo(w * 0.24f, h * 0.78f);
            base.quadTo(
                    w * 0.50f, h * 0.91f,
                    w * 0.76f, h * 0.78f
            );
            base.lineTo(w * 0.76f, h * 0.48f);
            base.close();

            paint.setShader(new LinearGradient(
                    0, h * 0.45f, 0, h * 0.9f,
                    Color.rgb(245, 203, 119),
                    Color.rgb(190, 132, 49),
                    Shader.TileMode.CLAMP
            ));

            canvas.drawPath(base, paint);
            paint.setShader(null);

            // خيط القبعة

            paint.setColor(gold);
            paint.setStrokeWidth(dp(2.5f));
            paint.setStyle(Paint.Style.STROKE);

            canvas.drawLine(
                    w * 0.91f, h * 0.38f,
                    w * 0.91f, h * 0.83f,
                    paint
            );

            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(
                    w * 0.91f, h * 0.84f,
                    dp(3), paint
            );

            canvas.drawOval(
                    w * 0.885f, h * 0.84f,
                    w * 0.935f, h * 0.99f,
                    paint
            );
        }
    }

    // رسم رمز البصمة

    private class FingerprintView extends View {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        FingerprintView() {
            super(MainActivity.this);
        }

        private void drawArc(
                Canvas canvas,
                float cx,
                float cy,
                float rx,
                float ry,
                float start,
                float sweep) {

            RectF rect = new RectF(
                    cx - rx,
                    cy - ry,
                    cx + rx,
                    cy + ry
            );

            canvas.drawArc(rect, start, sweep, false, paint);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;

            paint.setColor(navy);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2.8f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);

            drawArc(canvas, cx, cy, dp(23), dp(25), 205, 265);
            drawArc(canvas, cx, cy, dp(18), dp(20), 205, 260);
            drawArc(canvas, cx, cy, dp(13), dp(15), 205, 260);
            drawArc(canvas, cx, cy, dp(8), dp(10), 205, 250);

            Path left = new Path();
            left.moveTo(cx - dp(23), cy + dp(2));
            left.cubicTo(
                    cx - dp(24), cy + dp(18),
                    cx - dp(15), cy + dp(25),
                    cx - dp(8), cy + dp(27)
            );
            canvas.drawPath(left, paint);

            Path right = new Path();
            right.moveTo(cx + dp(23), cy + dp(2));
            right.cubicTo(
                    cx + dp(24), cy + dp(17),
                    cx + dp(16), cy + dp(24),
                    cx + dp(10), cy + dp(27)
            );
            canvas.drawPath(right, paint);

            Path center = new Path();
            center.moveTo(cx, cy - dp(8));
            center.cubicTo(
                    cx + dp(8), cy + dp(1),
                    cx + dp(5), cy + dp(13),
                    cx - dp(1), cy + dp(21)
            );
            canvas.drawPath(center, paint);

            paint.setStyle(Paint.Style.FILL);
        }
    }

    private void addGoldDivider(
            LinearLayout parent,
            int height) {

        LinearLayout divider = new LinearLayout(this);
        divider.setOrientation(LinearLayout.HORIZONTAL);
        divider.setGravity(Gravity.CENTER);
        divider.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        View leftLine = new View(this);
        leftLine.setBackgroundColor(gold);

        divider.addView(
                leftLine,
                new LinearLayout.LayoutParams(0, dp(height), 1)
        );

        TextView diamond = text("◆", 17, gold, true);
        diamond.setGravity(Gravity.CENTER);

        divider.addView(
                diamond,
                new LinearLayout.LayoutParams(dp(36), dp(25))
        );

        View rightLine = new View(this);
        rightLine.setBackgroundColor(gold);

        divider.addView(
                rightLine,
                new LinearLayout.LayoutParams(0, dp(height), 1)
        );

        parent.addView(
                divider,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(25)
                )
        );
    }

    private GradientDrawable goldButtonBackground() {

        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        Color.rgb(255, 224, 151),
                        Color.rgb(225, 174, 82)
                }
        );

        drawable.setCornerRadius(dp(45));
        drawable.setStroke(dp(1), Color.rgb(255, 225, 158));

        return drawable;
    }

    // بدء التحقق عند الضغط فقط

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
