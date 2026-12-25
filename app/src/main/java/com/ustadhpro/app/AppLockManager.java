
package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.LocaleList;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.Locale;

public class AppLockManager {

    private final Activity activity;
    private final PinManager passwordManager;

    private BiometricPrompt currentPrompt;
    private AlertDialog passwordDialog;

    private Runnable unlockCallback;

    private boolean finishOnPasswordCancel = true;

    private final int navy = Color.rgb(15, 31, 58);
    private final int gold = Color.rgb(218, 180, 95);
    private final int white = Color.WHITE;
    private final int muted = Color.rgb(137, 147, 165);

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
            boolean finishOnCancel
    ) {

        unlockCallback = onSuccess;
        finishOnPasswordCancel = finishOnCancel;

        if (!hasPassword()) {
            Toast.makeText(
                    activity,
                    "أنشئ كلمة المرور السرية أولاً",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (passwordManager.getBiometricAttempts() >= 3) {
            showWarningAndPassword();
            return;
        }

        if (!(activity instanceof FragmentActivity)) {
            showPasswordKeyboard();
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
                            BiometricPrompt.AuthenticationResult result
                    ) {
                        passwordManager.resetBiometricAttempts();

                        if (unlockCallback != null) {
                            unlockCallback.run();
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {

                        int attempts =
                                passwordManager.increaseBiometricAttempts();

                        Toast.makeText(
                                activity,
                                "لم يتم التعرف على البصمة",
                                Toast.LENGTH_SHORT
                        ).show();

                        if (attempts >= 3) {
                            cancelPrompt();
                            showWarningAndPassword();
                        }
                    }

                    @Override
                    public void onAuthenticationError(
                            int errorCode,
                            CharSequence errString
                    ) {

                        if (errorCode == BiometricPrompt.ERROR_LOCKOUT
                                || errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT) {

                            passwordManager.increaseBiometricAttempts();
                            showWarningAndPassword();

                        } else if (
                                errorCode != BiometricPrompt.ERROR_USER_CANCELED
                                && errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                && errorCode != BiometricPrompt.ERROR_CANCELED
                        ) {

                            Toast.makeText(
                                    activity,
                                    errString,
                                    Toast.LENGTH_SHORT
                            ).show();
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

        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        new AlertDialog.Builder(activity)
                .setTitle("تحذير أمني")
                .setMessage(WARNING)
                .setCancelable(false)
                .setPositiveButton(
                        "متابعة",
                        (dialog, which) -> showPasswordKeyboard()
                )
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
            Runnable onSuccess
    ) {

        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        if (passwordDialog != null && passwordDialog.isShowing()) {
            passwordDialog.dismiss();
        }

        final StringBuilder first = new StringBuilder();
        final int[] stage = {0};

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(16));
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.rgb(243, 246, 251));

        TextView title = new TextView(activity);
        title.setText(
                creating
                        ? "إنشاء كلمة المرور السرية"
                        : "أدخل كلمة المرور السرية"
        );
        title.setTextSize(20);
        title.setTextColor(navy);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView status = new TextView(activity);
        status.setText(
                creating
                        ? "أدخل كلمة المرور الجديدة"
                        : "اكتب كلمة المرور للمتابعة"
        );
        status.setTextSize(14);
        status.setTextColor(muted);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(12), 0, dp(16));
        root.addView(status);

        EditText passwordInput = new EditText(activity);
        passwordInput.setSingleLine(true);
        passwordInput.setTextSize(18);
        passwordInput.setTextColor(navy);
        passwordInput.setHintTextColor(muted);
        passwordInput.setGravity(Gravity.CENTER);
        passwordInput.setTextDirection(View.TEXT_DIRECTION_RTL);
        passwordInput.setHint("كلمة المرور السرية");
        passwordInput.setPadding(
                dp(14), dp(12), dp(14), dp(12)
        );

        passwordInput.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        passwordInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        passwordInput.setBackground(makeShape(white, gold, 12));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            passwordInput.setImeHintLocales(
                    new LocaleList(new Locale("ar"))
            );
        }

        root.addView(
                passwordInput,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(55)
                )
        );

        TextView hidden = new TextView(activity);
        hidden.setText("كلمة المرور مخفية أثناء الإدخال");
        hidden.setTextSize(12);
        hidden.setTextColor(gold);
        hidden.setGravity(Gravity.CENTER);
        hidden.setPadding(0, dp(10), 0, dp(12));
        root.addView(hidden);

        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(0, dp(8), 0, 0);

        Button delete = new Button(activity);
        delete.setText("مسح");
        delete.setAllCaps(false);

        delete.setOnClickListener(v -> {
            int length = passwordInput.length();

            if (length > 0) {
                passwordInput.getText().delete(length - 1, length);
            }

            passwordInput.requestFocus();
        });

        Button clear = new Button(activity);
        clear.setText("إعادة");
        clear.setAllCaps(false);

        clear.setOnClickListener(v -> {
            passwordInput.setText("");
            passwordInput.requestFocus();
        });

        Button enter = new Button(activity);
        enter.setText(creating ? "التالي" : "دخول");
        enter.setAllCaps(false);
        enter.setTextColor(navy);
        enter.setTypeface(null, Typeface.BOLD);
        enter.setBackground(makeShape(gold, gold, 10));

        actions.addView(
                delete,
                new LinearLayout.LayoutParams(0, dp(48), 1)
        );

        actions.addView(
                clear,
                new LinearLayout.LayoutParams(0, dp(48), 1)
        );

        actions.addView(
                enter,
                new LinearLayout.LayoutParams(0, dp(48), 1)
        );

        root.addView(actions);

        passwordDialog = new AlertDialog.Builder(activity)
                .setView(root)
                .setCancelable(false)
                .setNegativeButton("إلغاء", (dialog, which) -> {

                    passwordInput.setText("");
                    first.setLength(0);

                    if (!creating && finishOnPasswordCancel) {
                        activity.finish();
                    }
                })
                .create();

        enter.setOnClickListener(v -> {

            String value = passwordInput.getText()
                    .toString();

            if (creating) {

                if (!passwordManager.validPassword(value)) {

                    passwordInput.setText("");

                    Toast.makeText(
                            activity,
                            "كلمة المرور يجب أن تكون من 4 إلى 32 حرفاً عربياً",
                            Toast.LENGTH_LONG
                    ).show();

                    passwordInput.requestFocus();
                    return;
                }

                if (stage[0] == 0) {

                    first.setLength(0);
                    first.append(value);

                    passwordInput.setText("");
                    passwordInput.setHint("أعد كتابة كلمة المرور");

                    stage[0] = 1;

                    status.setText(
                            "أعد إدخال كلمة المرور للتأكيد"
                    );

                    enter.setText("حفظ");

                    passwordInput.requestFocus();
                    return;
                }

                if (!first.toString().equals(value)) {

                    first.setLength(0);
                    passwordInput.setText("");
                    passwordInput.setHint("كلمة المرور السرية");

                    stage[0] = 0;

                    status.setText(
                            "الكلمتان غير متطابقتين. ابدأ من جديد"
                    );

                    enter.setText("التالي");

                    passwordInput.requestFocus();

                    Toast.makeText(
                            activity,
                            "كلمتا المرور غير متطابقتين",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                if (passwordManager.setPassword(value)) {

                    passwordInput.setText("");
                    hideKeyboard(passwordInput);

                    passwordDialog.dismiss();

                    Toast.makeText(
                            activity,
                            "تم إنشاء كلمة المرور السرية",
                            Toast.LENGTH_SHORT
                    ).show();

                    if (onSuccess != null) {
                        onSuccess.run();
                    }

                } else {
                    Toast.makeText(
                            activity,
                            "تعذر حفظ كلمة المرور",
                            Toast.LENGTH_LONG
                    ).show();
                }

            } else {

                if (passwordManager.verifyPassword(value)) {

                    passwordInput.setText("");
                    hideKeyboard(passwordInput);

                    passwordDialog.dismiss();

                    passwordManager.resetBiometricAttempts();

                    if (unlockCallback != null) {
                        unlockCallback.run();
                    }

                } else {

                    passwordInput.setText("");
                    passwordInput.requestFocus();

                    Toast.makeText(
                            activity,
                            "كلمة المرور غير صحيحة",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }
        });

        passwordInput.setOnEditorActionListener(
                (view, actionId, event) -> {

                    if (actionId == EditorInfo.IME_ACTION_DONE) {
                        enter.performClick();
                        return true;
                    }

                    return false;
                }
        );

        passwordDialog.setOnShowListener(dialog -> {

            passwordInput.requestFocus();

            passwordDialog.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
            );

            passwordInput.postDelayed(() -> {

                if (passwordDialog != null
                        && passwordDialog.isShowing()) {

                    InputMethodManager imm =
                            (InputMethodManager) activity.getSystemService(
                                    Context.INPUT_METHOD_SERVICE
                            );

                    if (imm != null) {
                        imm.showSoftInput(
                                passwordInput,
                                InputMethodManager.SHOW_IMPLICIT
                        );
                    }
                }

            }, 250);
        });

        passwordDialog.show();
    }

    private void hideKeyboard(View view) {

        InputMethodManager imm =
                (InputMethodManager) activity.getSystemService(
                        Context.INPUT_METHOD_SERVICE
                );

        if (imm != null) {
            imm.hideSoftInputFromWindow(
                    view.getWindowToken(),
                    0
            );
        }
    }

    public void showChangePasswordDialog() {

        Toast.makeText(
                activity,
                "سيتم إعداد تغيير كلمة المرور في إعدادات الحماية",
                Toast.LENGTH_SHORT
        ).show();
    }

    private GradientDrawable makeShape(
            int color,
            int strokeColor,
            int radius
    ) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        if (strokeColor != 0) {
            drawable.setStroke(dp(1), strokeColor);
        }

        return drawable;
    }

    private int dp(float value) {

        return (int) (
                value * activity.getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }
}
