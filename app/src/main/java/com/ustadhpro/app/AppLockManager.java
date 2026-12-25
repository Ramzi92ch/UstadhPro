
package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

public class AppLockManager {

    private final Activity activity;
    private final PinManager pinManager;

    public AppLockManager(Activity activity) {
        this.activity = activity;
        pinManager = new PinManager(activity);
    }

    public boolean isBiometricAvailable() {
        BiometricManager manager =
                BiometricManager.from(activity);

        return manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void showBiometricPrompt(Runnable onSuccess) {

        BiometricManager manager =
                BiometricManager.from(activity);

        int result = manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
        );

        if (result != BiometricManager.BIOMETRIC_SUCCESS) {

            String message;

            if (result == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE) {
                message = "الهاتف لا يدعم التحقق بالبصمة";
            } else if (result ==
                    BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE) {
                message = "البصمة غير متاحة حالياً";
            } else if (result ==
                    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
                message = "لم يتم تسجيل بصمة آمنة في الهاتف";
            } else {
                message = "تعذر استخدام التحقق البيومتري";
            }

            Toast.makeText(
                    activity,
                    message,
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        BiometricPrompt prompt = new BiometricPrompt(
                (androidx.fragment.app.FragmentActivity) activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {

                    @Override
                    public void onAuthenticationSucceeded(
                            BiometricPrompt.AuthenticationResult result) {

                        super.onAuthenticationSucceeded(result);

                        if (onSuccess != null) {
                            onSuccess.run();
                        }
                    }

                    @Override
                    public void onAuthenticationError(
                            int errorCode,
                            CharSequence errString) {

                        super.onAuthenticationError(
                                errorCode, errString);

                        Toast.makeText(
                                activity,
                                errString,
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();

                        Toast.makeText(
                                activity,
                                "لم يتم التعرف على البصمة",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );

        BiometricPrompt.PromptInfo promptInfo =
                new BiometricPrompt.PromptInfo.Builder()
                        .setTitle("حماية UstadhPro")
                        .setSubtitle("تحقق من هويتك للدخول إلى التطبيق")
                        .setNegativeButtonText("إلغاء")
                        .setAllowedAuthenticators(
                                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        )
                        .build();

        prompt.authenticate(promptInfo);
    }

    public void showUnlockDialog(Runnable onSuccess) {
        if (!pinManager.hasPin()) {
            if (onSuccess != null) onSuccess.run();
            return;
        }

        EditText pin = new EditText(activity);
        pin.setHint("أدخل رمز PIN");
        pin.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        LinearLayout box = new LinearLayout(activity);
        box.setPadding(35, 15, 35, 5);
        box.addView(pin);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("حماية UstadhPro")
                .setMessage("أدخل الرمز للمتابعة")
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("دخول", null)
                .create();

        dialog.setOnShowListener(v ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(view -> {
                            if (pinManager.verifyPin(
                                    pin.getText().toString().trim())) {

                                dialog.dismiss();

                                if (onSuccess != null) {
                                    onSuccess.run();
                                }

                            } else {
                                pin.setError("الرمز غير صحيح");

                                Toast.makeText(
                                        activity,
                                        "رمز PIN غير صحيح",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        })
        );

        dialog.show();
    }

    public void showCreatePinDialog(Runnable onSuccess) {
        if (pinManager.hasPin()) {
            Toast.makeText(
                    activity,
                    "يوجد رمز حماية بالفعل",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        EditText first = new EditText(activity);
        first.setHint("رمز PIN من 4 إلى 8 أرقام");
        first.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        EditText second = new EditText(activity);
        second.setHint("تأكيد رمز PIN");
        second.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(30, 10, 30, 10);
        box.addView(first);
        box.addView(second);

        new AlertDialog.Builder(activity)
                .setTitle("إنشاء رمز الحماية")
                .setView(box)
                .setPositiveButton("حفظ", (d, w) -> {

                    String a = first.getText().toString();
                    String b = second.getText().toString();

                    if (!a.equals(b)) {
                        Toast.makeText(
                                activity,
                                "الرمزان غير متطابقين",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    if (pinManager.setPin(a)) {

                        Toast.makeText(
                                activity,
                                "تم إنشاء رمز الحماية",
                                Toast.LENGTH_SHORT
                        ).show();

                        if (onSuccess != null) {
                            onSuccess.run();
                        }

                    } else {
                        Toast.makeText(
                                activity,
                                "الرمز يجب أن يكون من 4 إلى 8 أرقام",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public void showChangePinDialog() {

        EditText oldPin = new EditText(activity);
        oldPin.setHint("الرمز الحالي");
        oldPin.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        EditText newPin = new EditText(activity);
        newPin.setHint("الرمز الجديد");
        newPin.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        EditText confirm = new EditText(activity);
        confirm.setHint("تأكيد الرمز الجديد");
        confirm.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(30, 10, 30, 10);
        box.addView(oldPin);
        box.addView(newPin);
        box.addView(confirm);

        new AlertDialog.Builder(activity)
                .setTitle("تغيير رمز الحماية")
                .setView(box)
                .setPositiveButton("تغيير", (d, w) -> {

                    String oldValue = oldPin.getText().toString();
                    String newValue = newPin.getText().toString();

                    if (!newValue.equals(
                            confirm.getText().toString())) {

                        Toast.makeText(
                                activity,
                                "تأكيد الرمز غير مطابق",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    if (pinManager.changePin(oldValue, newValue)) {

                        Toast.makeText(
                                activity,
                                "تم تغيير رمز الحماية",
                                Toast.LENGTH_SHORT
                        ).show();

                    } else {
                        Toast.makeText(
                                activity,
                                "تعذر التغيير، تحقق من الرمز",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
