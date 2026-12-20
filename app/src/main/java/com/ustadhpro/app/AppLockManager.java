

package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

public class AppLockManager {

    private final Activity activity;
    private final PinManager pinManager;

    private boolean locked = false;

    public AppLockManager(Activity activity) {
        this.activity = activity;
        pinManager = new PinManager(activity);
    }

    public boolean isLocked() {
        return locked;
    }

    public void lock() {
        if (pinManager.hasPin()) {
            locked = true;
            showUnlockDialog();
        }
    }

    public void unlock() {
        locked = false;
    }

    public void showUnlockDialog() {
        if (!pinManager.hasPin()) {
            locked = false;
            return;
        }

        EditText pin = new EditText(activity);
        pin.setHint("أدخل رمز PIN");
        pin.setInputType(
                android.text.InputType.TYPE_CLASS_NUMBER |
                android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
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

        dialog.setOnShowListener(v -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(view -> {
                        String value = pin.getText()
                                .toString().trim();

                        if (pinManager.verifyPin(value)) {
                            locked = false;
                            dialog.dismiss();
                        } else {
                            pin.setError("الرمز غير صحيح");
                            Toast.makeText(
                                    activity,
                                    "رمز PIN غير صحيح",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    });
        });

        dialog.show();
    }

    public void showCreatePinDialog(Runnable onSuccess) {
        if (pinManager.hasPin()) {
            Toast.makeText(activity,
                    "يوجد رمز حماية بالفعل",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        EditText first = new EditText(activity);
        first.setHint("رمز PIN من 4 إلى 8 أرقام");
        first.setInputType(2);

        EditText second = new EditText(activity);
        second.setHint("تأكيد رمز PIN");
        second.setInputType(2);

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
                        Toast.makeText(activity,
                                "الرمزان غير متطابقين",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (pinManager.setPin(a)) {
                        Toast.makeText(activity,
                                "تم إنشاء رمز الحماية",
                                Toast.LENGTH_SHORT).show();

                        if (onSuccess != null) {
                            onSuccess.run();
                        }
                    } else {
                        Toast.makeText(activity,
                                "الرمز يجب أن يكون من 4 إلى 8 أرقام",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public void showChangePinDialog() {
        EditText oldPin = new EditText(activity);
        oldPin.setHint("الرمز الحالي");
        oldPin.setInputType(2);

        EditText newPin = new EditText(activity);
        newPin.setHint("الرمز الجديد");
        newPin.setInputType(2);

        EditText confirm = new EditText(activity);
        confirm.setHint("تأكيد الرمز الجديد");
        confirm.setInputType(2);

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
                        Toast.makeText(activity,
                                "تأكيد الرمز غير مطابق",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (pinManager.changePin(oldValue, newValue)) {
                        Toast.makeText(activity,
                                "تم تغيير رمز الحماية",
                                Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(activity,
                                "تعذر التغيير، تحقق من الرمز",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
