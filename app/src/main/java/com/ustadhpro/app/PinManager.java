
package com.ustadhpro.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.MessageDigest;
import java.security.SecureRandom;

public class PinManager {

    private static final String PREFS = "UstadhProSecurity";
    private static final String PIN_HASH = "pin_hash";
    private static final String PIN_SALT = "pin_salt";

    private final SharedPreferences preferences;

    public PinManager(Context context) {
        preferences = context.getSharedPreferences(
                PREFS,
                Context.MODE_PRIVATE
        );
    }

    // هل تم إنشاء رمز PIN؟
    public boolean hasPin() {
        return preferences.contains(PIN_HASH)
                && preferences.contains(PIN_SALT);
    }

    // إنشاء رمز PIN لأول مرة
    public boolean setPin(String pin) {

        if (!isValidPin(pin)) {
            return false;
        }

        String salt = generateSalt();
        String hash = hashPin(pin, salt);

        return preferences.edit()
                .putString(PIN_SALT, salt)
                .putString(PIN_HASH, hash)
                .commit();
    }

    // التحقق من الرمز
    public boolean verifyPin(String pin) {

        if (!isValidPin(pin) || !hasPin()) {
            return false;
        }

        String salt = preferences.getString(PIN_SALT, "");
        String savedHash = preferences.getString(PIN_HASH, "");

        String enteredHash = hashPin(pin, salt);

        return constantTimeEquals(savedHash, enteredHash);
    }

    // تغيير الرمز بعد التحقق من القديم
    public boolean changePin(String oldPin, String newPin) {

        if (!verifyPin(oldPin)) {
            return false;
        }

        if (!isValidPin(newPin)) {
            return false;
        }

        String newSalt = generateSalt();
        String newHash = hashPin(newPin, newSalt);

        return preferences.edit()
                .putString(PIN_SALT, newSalt)
                .putString(PIN_HASH, newHash)
                .commit();
    }

    // التحقق من أن الرمز مكون من ستة أرقام
    private boolean isValidPin(String pin) {
        return pin != null && pin.matches("[0-9]{6}");
    }

    // إنشاء قيمة عشوائية لحماية بصمة الرمز
    private String generateSalt() {

        byte[] bytes = new byte[16];

        new SecureRandom().nextBytes(bytes);

        StringBuilder result = new StringBuilder();

        for (byte b : bytes) {
            result.append(String.format("%02x", b & 0xff));
        }

        return result.toString();
    }

    // إنشاء بصمة الرمز
    private String hashPin(String pin, String salt) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            digest.update(salt.getBytes("UTF-8"));

            byte[] hash = digest.digest(
                    pin.getBytes("UTF-8")
            );

            StringBuilder result = new StringBuilder();

            for (byte b : hash) {
                result.append(
                        String.format("%02x", b & 0xff)
                );
            }

            return result.toString();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "تعذر إنشاء بصمة PIN",
                    e
            );
        }
    }

    // مقارنة آمنة للبصمتين
    private boolean constantTimeEquals(
            String first,
            String second) {

        if (first == null || second == null) {
            return false;
        }

        return MessageDigest.isEqual(
                first.getBytes(),
                second.getBytes()
        );
    }

    // حذف الرمز عند الحاجة لإعادة ضبط الحماية
    public void removePin() {
        preferences.edit()
                .remove(PIN_HASH)
                .remove(PIN_SALT)
                .apply();
    }
}
