
package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AppLockManager {

    private final Activity activity;
    private final PinManager passwordManager;

    private BiometricPrompt currentPrompt;
    private AlertDialog passwordDialog;

    private StringBuilder entered = new StringBuilder();
    private Runnable unlockCallback;

    private boolean finishOnPasswordCancel = true;

    private final int navy = Color.rgb(15, 31, 58);
    private final int gold = Color.rgb(218, 180, 95);
    private final int white = Color.WHITE;

    private static final String WARNING =
            "محاولة اخرى خاطئة تعني محاولة احتراق سنرسل رسالة الى gmail صاحب الحساب ..";

    public AppLockManager(Activity activity) {
        this.activity = activity;
        passwordManager = new PinManager(activity);
    }

    public boolean isBiometricAvailable() {
        return BiometricManager.from(activity).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public boolean hasPassword() {
        return passwordManager.hasPassword();
    }

    public void showBiometricPrompt(Runnable onSuccess) {
        showBiometricPrompt(onSuccess, true);
    }

    public void showBiometricPrompt(
            Runnable onSuccess,
            boolean finishOnCancel) {

        unlockCallback = onSuccess;
        finishOnPasswordCancel = finishOnCancel;

        if (!hasPassword()) {
            Toast.makeText(activity,
                    "أنشئ كلمة المرور السرية أولاً",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (passwordManager.getBiometricAttempts() >= 3) {
            showWarningAndPassword();
            return;
        }

        int result = BiometricManager.from(activity).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
        );

        if (result != BiometricManager.BIOMETRIC_SUCCESS) {
            showWarningAndPassword();
            return;
        }

        currentPrompt = new BiometricPrompt(
                (FragmentActivity) activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {

                    @Override
                    public void onAuthenticationSucceeded(
                            BiometricPrompt.AuthenticationResult result) {

                        passwordManager.resetBiometricAttempts();

                        if (unlockCallback != null) {
                            unlockCallback.run();
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        int attempts =
                                passwordManager.increaseBiometricAttempts();

                        Toast.makeText(activity,
                                "لم يتم التعرف على البصمة",
                                Toast.LENGTH_SHORT).show();

                        if (attempts >= 3) {
                            cancelPrompt();
                            showWarningAndPassword();
                        }
                    }

                    @Override
                    public void onAuthenticationError(
                            int errorCode, CharSequence errString) {

                        if (errorCode == BiometricPrompt.ERROR_LOCKOUT
                                || errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT) {

                            passwordManager.increaseBiometricAttempts();
                            showWarningAndPassword();

                        } else if (errorCode != BiometricPrompt.ERROR_USER_CANCELED
                                && errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                && errorCode != BiometricPrompt.ERROR_CANCELED) {

                            Toast.makeText(activity,
                                    errString,
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );

        BiometricPrompt.PromptInfo info =
                new BiometricPrompt.PromptInfo.Builder()
                        .setTitle("حماية UstadhPro")
                        .setSubtitle("تحقق من هويتك للمتابعة")
                        .setNegativeButtonText("إلغاء")
                        .setAllowedAuthenticators(
                                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        )
                        .build();

        currentPrompt.authenticate(info);
    }

    private void cancelPrompt() {
        if (currentPrompt != null) {
            currentPrompt.cancelAuthentication();
            currentPrompt = null;
        }
    }

    private void showWarningAndPassword() {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        new AlertDialog.Builder(activity)
                .setTitle("تحذير أمني")
                .setMessage(WARNING)
                .setCancelable(false)
                .setPositiveButton("متابعة",
                        (d, w) -> showPasswordKeyboard())
                .show();
    }

    public void showPasswordKeyboard() {
        showKeyboard(false, null);
    }

    public void showCreatePasswordDialog(Runnable onSuccess) {
        showKeyboard(true, onSuccess);
    }

    private void showKeyboard(
            boolean creating,
            Runnable onSuccess) {

        entered.setLength(0);

        final StringBuilder first = new StringBuilder();
        final StringBuilder second = new StringBuilder();

        final int[] stage = {0};

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 16, 16, 16);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.rgb(243, 246, 251));

        TextView title = new TextView(activity);
        title.setText(creating
                ? "إنشاء كلمة المرور السرية"
                : "أدخل كلمة المرور السرية");
        title.setTextSize(20);
        title.setTextColor(navy);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView status = new TextView(activity);
        status.setText(creating
                ? "أدخل كلمة المرور الجديدة"
                : "استخدم لوحة الحروف للدخول");
        status.setTextSize(13);
        status.setTextColor(Color.GRAY);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 12, 0, 18);
        root.addView(status);

        TextView hidden = new TextView(activity);
        hidden.setText("الإدخال مخفي");
        hidden.setTextSize(14);
        hidden.setTextColor(gold);
        hidden.setGravity(Gravity.CENTER);
        root.addView(hidden);

        LinearLayout keyboard = new LinearLayout(activity);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        root.addView(keyboard);

        Runnable refreshKeyboard = () -> {
            keyboard.removeAllViews();

            String[] letters = {
                    "ا", "ب", "ت", "ث", "ج", "ح",
                    "خ", "د", "ذ", "ر", "ز", "س",
                    "ش", "ص", "ض", "ط", "ظ", "ع",
                    "غ", "ف", "ق", "ك", "ل", "م",
                    "ن", "ه", "و", "ي", "ء", "أ",
                    "إ", "آ", "ة", "ى"
            };

            List<String> keys = new ArrayList<>();
            Collections.addAll(keys, letters);
            Collections.shuffle(keys);

            for (int start = 0; start < keys.size(); start += 5) {
                LinearLayout row = new LinearLayout(activity);
                row.setGravity(Gravity.CENTER);

                int end = Math.min(start + 5, keys.size());

                for (int i = start; i < end; i++) {
                    String letter = keys.get(i);

                    TextView key = new TextView(activity);
                    key.setText(letter);
                    key.setTextSize(18);
                    key.setTextColor(navy);
                    key.setTypeface(null, Typeface.BOLD);
                    key.setGravity(Gravity.CENTER);
                    key.setBackground(makeShape(white, 10));

                    LinearLayout.LayoutParams lp =
                            new LinearLayout.LayoutParams(0, 46, 1);
                    lp.setMargins(3, 3, 3, 3);
                    row.addView(key, lp);

                    key.setOnClickListener(v -> {
                        if (entered.length() < 32) {
                            entered.append(letter);
                        }
                    });
                }

                keyboard.addView(row);
            }
        };

        refreshKeyboard.run();

        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.CENTER);

        Button delete = new Button(activity);
        delete.setText("مسح");
        delete.setOnClickListener(v -> {
            if (entered.length() > 0) {
                entered.deleteCharAt(entered.length() - 1);
            }
        });

        Button clear = new Button(activity);
        clear.setText("إعادة");
        clear.setOnClickListener(v -> entered.setLength(0));

        Button enter = new Button(activity);
        enter.setText(creating ? "التالي" : "دخول");
        enter.setTextColor(navy);
        enter.setBackgroundColor(gold);

        enter.setOnClickListener(v -> {
            String value = entered.toString();

            if (creating) {
                if (!passwordManager.validPassword(value)) {
                    entered.setLength(0);
                    Toast.makeText(activity,
                            "كلمة المرور يجب أن تكون من 4 إلى 32 حرفاً عربياً",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                if (stage[0] == 0) {
                    first.setLength(0);
                    first.append(value);
                    entered.setLength(0);
                    stage[0] = 1;
                    status.setText("أعد إدخال كلمة المرور للتأكيد");
                    enter.setText("حفظ");
                    return;
                }

                second.setLength(0);
                second.append(value);

                if (!first.toString().equals(second.toString())) {
                    first.setLength(0);
                    second.setLength(0);
                    entered.setLength(0);
                    stage[0] = 0;
                    status.setText("الكلمتان غير متطابقتين. ابدأ من جديد");
                    enter.setText("التالي");
                    return;
                }

                if (passwordManager.setPassword(value)) {
                    passwordDialog.dismiss();
                    entered.setLength(0);
                    Toast.makeText(activity,
                            "تم إنشاء كلمة المرور السرية",
                            Toast.LENGTH_SHORT).show();

                    if (onSuccess != null) onSuccess.run();
                }

            } else {
                if (passwordManager.verifyPassword(value)) {
                    passwordDialog.dismiss();
                    entered.setLength(0);
                    passwordManager.resetBiometricAttempts();

                    if (unlockCallback != null) {
                        unlockCallback.run();
                    }
                } else {
                    entered.setLength(0);
                    Toast.makeText(activity,
                            "كلمة المرور غير صحيحة",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });

        actions.addView(delete);
        actions.addView(clear);
        actions.addView(enter);
        root.addView(actions);

        passwordDialog = new AlertDialog.Builder(activity)
                .setView(root)
                .setCancelable(false)
                .setNegativeButton("إلغاء", (d, w) -> {
                    entered.setLength(0);
                    first.setLength(0);
                    second.setLength(0);

                    if (!creating && finishOnPasswordCancel) {
                        activity.finish();
                    }
                })
                .create();

        passwordDialog.show();
    }

    public void showChangePasswordDialog() {
        Toast.makeText(activity,
                "سيتم إعداد تغيير كلمة المرور في إعدادات الحماية",
                Toast.LENGTH_SHORT).show();
    }

    private GradientDrawable makeShape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }
}
