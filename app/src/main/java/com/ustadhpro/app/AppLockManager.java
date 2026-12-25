
package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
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

    private AlertDialog passwordDialog;
    private StringBuilder enteredPassword = new StringBuilder();

    private Runnable unlockCallback;

    private final int navy = Color.rgb(15, 31, 58);
    private final int blue = Color.rgb(43, 91, 166);
    private final int gold = Color.rgb(218, 180, 95);
    private final int white = Color.WHITE;

    private static final String WARNING =
            "محاولة أخرى خاطئة تعني محاولة اختراق، سنرسل رسالة إلى Gmail صاحب الحساب.";

    public AppLockManager(Activity activity) {
        this.activity = activity;
        passwordManager = new PinManager(activity);
    }

    public boolean isBiometricAvailable() {

        return BiometricManager.from(activity).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void showBiometricPrompt(Runnable onSuccess) {

        unlockCallback = onSuccess;

        if (!passwordManager.hasPassword()) {
            Toast.makeText(
                    activity,
                    "يجب إنشاء كلمة المرور السرية أولاً",
                    Toast.LENGTH_LONG
            ).show();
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

        BiometricPrompt prompt = new BiometricPrompt(
                (FragmentActivity) activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {

                    @Override
                    public void onAuthenticationSucceeded(
                            BiometricPrompt.AuthenticationResult result) {

                        super.onAuthenticationSucceeded(result);

                        passwordManager.resetBiometricAttempts();

                        if (unlockCallback != null) {
                            unlockCallback.run();
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {

                        super.onAuthenticationFailed();

                        int attempts =
                                passwordManager.increaseBiometricAttempts();

                        Toast.makeText(
                                activity,
                                "لم يتم التعرف على البصمة",
                                Toast.LENGTH_SHORT
                        ).show();

                        if (attempts >= 3) {
                            promptCancelAndWarn();
                        }
                    }

                    @Override
                    public void onAuthenticationError(
                            int errorCode,
                            CharSequence errString) {

                        super.onAuthenticationError(
                                errorCode, errString
                        );

                        if (errorCode ==
                                BiometricPrompt.ERROR_LOCKOUT
                                || errorCode ==
                                BiometricPrompt.ERROR_LOCKOUT_PERMANENT) {

                            passwordManager.increaseBiometricAttempts();
                            showWarningAndPassword();

                        } else if (errorCode !=
                                BiometricPrompt.ERROR_USER_CANCELED
                                && errorCode !=
                                BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                && errorCode !=
                                BiometricPrompt.ERROR_CANCELED) {

                            Toast.makeText(
                                    activity,
                                    errString,
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    private void promptCancelAndWarn() {
                        prompt.cancelAuthentication();
                        showWarningAndPassword();
                    }
                }
        );

        BiometricPrompt.PromptInfo info =
                new BiometricPrompt.PromptInfo.Builder()
                        .setTitle("حماية UstadhPro")
                        .setSubtitle("تحقق من هويتك للدخول")
                        .setNegativeButtonText("إلغاء")
                        .setAllowedAuthenticators(
                                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        )
                        .build();

        prompt.authenticate(info);
    }

    private void showWarningAndPassword() {

        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        new AlertDialog.Builder(activity)
                .setTitle("تحذير أمني")
                .setMessage(WARNING)
                .setCancelable(false)
                .setPositiveButton("متابعة", (dialog, which) ->
                        showPasswordKeyboard()
                )
                .show();
    }

    public void showPasswordKeyboard() {

        enteredPassword.setLength(0);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 20);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.rgb(243, 246, 251));

        TextView title = new TextView(activity);
        title.setText("كلمة المرور السرية");
        title.setTextSize(21);
        title.setTextColor(navy);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);

        root.addView(title);

        TextView instruction = new TextView(activity);
        instruction.setText("أدخل كلمة المرور ثم اضغط دخول");
        instruction.setTextSize(13);
        instruction.setTextColor(Color.GRAY);
        instruction.setGravity(Gravity.CENTER);
        instruction.setPadding(0, 10, 0, 20);

        root.addView(instruction);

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
            row.setOrientation(LinearLayout.HORIZONTAL);

            int end = Math.min(start + 5, keys.size());

            for (int i = start; i < end; i++) {

                String letter = keys.get(i);

                TextView key = new TextView(activity);
                key.setText(letter);
                key.setTextSize(19);
                key.setTextColor(navy);
                key.setGravity(Gravity.CENTER);
                key.setTypeface(null, Typeface.BOLD);
                key.setBackground(makeShape(white, 10));
                key.setElevation(2);

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                0, 48, 1
                        );

                params.setMargins(3, 3, 3, 3);
                row.addView(key, params);

                key.setOnClickListener(v -> {
                    enteredPassword.append(letter);
                });
            }

            root.addView(row);
        }

        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.CENTER);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button delete = new Button(activity);
        delete.setText("مسح");
        delete.setOnClickListener(v -> {
            if (enteredPassword.length() > 0) {
                enteredPassword.deleteCharAt(
                        enteredPassword.length() - 1
                );
            }
        });

        Button clear = new Button(activity);
        clear.setText("إعادة");
        clear.setOnClickListener(v ->
                enteredPassword.setLength(0)
        );

        Button enter = new Button(activity);
        enter.setText("دخول");
        enter.setTextColor(navy);
        enter.setBackgroundColor(gold);

        enter.setOnClickListener(v -> {

            String value = enteredPassword.toString();

            if (passwordManager.verifyPassword(value)) {

                passwordDialog.dismiss();
                enteredPassword.setLength(0);

                passwordManager.resetBiometricAttempts();

                if (unlockCallback != null) {
                    unlockCallback.run();
                }

            } else {

                enteredPassword.setLength(0);

                Toast.makeText(
                        activity,
                        "كلمة المرور غير صحيحة",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        actions.addView(delete);
        actions.addView(clear);
        actions.addView(enter);

        root.addView(actions);

        passwordDialog = new AlertDialog.Builder(activity)
                .setView(root)
                .setCancelable(false)
                .setNegativeButton("إغلاق", (d, w) -> {
                    enteredPassword.setLength(0);
                    activity.finish();
                })
                .create();

        passwordDialog.show();
    }

    public void showCreatePasswordDialog(Runnable onSuccess) {

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(25, 20, 25, 10);

        TextView info = new TextView(activity);
        info.setText(
                "أنشئ كلمة مرور سرية من 4 إلى 32 حرفاً عربياً."
        );
        info.setTextSize(15);
        root.addView(info);

        final StringBuilder first = new StringBuilder();
        final StringBuilder second = new StringBuilder();

        TextView firstLabel = new TextView(activity);
        firstLabel.setText("كلمة المرور الأولى");
        root.addView(firstLabel);

        TextView firstValue = new TextView(activity);
        firstValue.setText("••••••••");
        root.addView(firstValue);

        TextView secondLabel = new TextView(activity);
        secondLabel.setText("تأكيد كلمة المرور");
        root.addView(secondLabel);

        TextView secondValue = new TextView(activity);
        secondValue.setText("••••••••");
        root.addView(secondValue);

        new AlertDialog.Builder(activity)
                .setTitle("إنشاء الحماية")
                .setView(root)
                .setMessage("سيتم إعداد كلمة المرور في الخطوة التالية.")
                .setPositiveButton("متابعة", (d, w) -> {

                    Toast.makeText(
                            activity,
                            "سنكمل إعداد كلمة المرور من لوحة الحروف",
                            Toast.LENGTH_LONG
                    ).show();

                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public void showChangePasswordDialog() {
        Toast.makeText(
                activity,
                "تغيير كلمة المرور سيُتاح من إعدادات الحماية",
                Toast.LENGTH_LONG
        ).show();
    }

    private GradientDrawable makeShape(
            int color, int radius) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(radius);

        return drawable;
    }
}
