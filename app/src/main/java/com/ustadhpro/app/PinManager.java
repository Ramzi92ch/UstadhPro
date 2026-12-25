
package com.ustadhpro.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PinManager {

    private static final String PREFS = "UstadhProSecurity";

    // كلمة المرور العربية
    private static final String PASSWORD_SALT = "password_salt";
    private static final String PASSWORD_HASH = "password_hash";
    private static final String ATTEMPTS_KEY = "biometric_attempts";

    // رمز PIN الرقمي
    private static final String PIN_SALT = "pin_salt";
    private static final String PIN_HASH = "pin_hash";
    private static final String PIN_ENABLED = "lock_enabled";

    private static final int ITERATIONS = 150000;
    private static final int HASH_BITS = 256;

    private final SharedPreferences prefs;

    public PinManager(Context context) {
        prefs = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE
        );
    }

    // =====================================
    // كلمة المرور العربية
    // =====================================

    public boolean hasPassword() {
        return prefs.contains(PASSWORD_HASH)
                && prefs.contains(PASSWORD_SALT);
    }

    public boolean validPassword(String password) {
        return password != null
                && password.matches("[\\p{IsArabic}]{4,32}");
    }

    public boolean setPassword(String password) {

        if (!validPassword(password)) return false;

        byte[] salt = createSalt();
        byte[] hash = hashValue(password, salt);

        if (hash == null) return false;

        return prefs.edit()
                .putString(PASSWORD_SALT, toHex(salt))
                .putString(PASSWORD_HASH, toHex(hash))
                .putInt(ATTEMPTS_KEY, 0)
                .commit();
    }

    public boolean verifyPassword(String password) {

        return verifyValue(
                password,
                PASSWORD_SALT,
                PASSWORD_HASH
        );
    }

    public boolean changePassword(
            String oldPassword,
            String newPassword) {

        if (!verifyPassword(oldPassword)) return false;

        return setPassword(newPassword);
    }

    public void removePassword() {
        prefs.edit()
                .remove(PASSWORD_SALT)
                .remove(PASSWORD_HASH)
                .putInt(ATTEMPTS_KEY, 0)
                .apply();
    }

    public int getBiometricAttempts() {
        return prefs.getInt(ATTEMPTS_KEY, 0);
    }

    public int increaseBiometricAttempts() {
        int attempts = getBiometricAttempts() + 1;

        prefs.edit()
                .putInt(ATTEMPTS_KEY, attempts)
                .commit();

        return attempts;
    }

    public void resetBiometricAttempts() {
        prefs.edit()
                .putInt(ATTEMPTS_KEY, 0)
                .apply();
    }

    // =====================================
    // PIN الرقمي
    // =====================================

    public boolean hasPin() {
        return prefs.contains(PIN_HASH)
                && prefs.contains(PIN_SALT);
    }

    public boolean validPin(String pin) {
        return pin != null
                && pin.matches("[0-9]{4,8}");
    }

    public boolean setPin(String pin) {

        if (!validPin(pin)) return false;

        byte[] salt = createSalt();
        byte[] hash = hashValue(pin, salt);

        if (hash == null) return false;

        return prefs.edit()
                .putString(PIN_SALT, toHex(salt))
                .putString(PIN_HASH, toHex(hash))
                .putBoolean(PIN_ENABLED, true)
                .commit();
    }

    public boolean verifyPin(String pin) {

        return verifyValue(pin, PIN_SALT, PIN_HASH);
    }

    public boolean changePin(
            String oldPin,
            String newPin) {

        if (!verifyPin(oldPin)) return false;

        return setPin(newPin);
    }

    public void removePin() {
        prefs.edit()
                .remove(PIN_SALT)
                .remove(PIN_HASH)
                .remove(PIN_ENABLED)
                .apply();
    }

    public boolean isLockEnabled() {
        return hasPin()
                && prefs.getBoolean(PIN_ENABLED, true);
    }

    public void setLockEnabled(boolean enabled) {
        prefs.edit()
                .putBoolean(PIN_ENABLED, enabled && hasPin())
                .apply();
    }

    // =====================================
    // وظائف التشفير المشتركة
    // =====================================

    private byte[] createSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    private boolean verifyValue(
            String value,
            String saltKey,
            String hashKey) {

        if (value == null
                || !prefs.contains(saltKey)
                || !prefs.contains(hashKey)) {
            return false;
        }

        try {
            byte[] salt = fromHex(
                    prefs.getString(saltKey, "")
            );

            byte[] savedHash = fromHex(
                    prefs.getString(hashKey, "")
            );

            byte[] enteredHash = hashValue(value, salt);

            return enteredHash != null
                    && MessageDigest.isEqual(
                    savedHash, enteredHash
            );

        } catch (Exception e) {
            return false;
        }
    }

    private byte[] hashValue(
            String value,
            byte[] salt) {

        PBEKeySpec spec = new PBEKeySpec(
                value.toCharArray(),
                salt,
                ITERATIONS,
                HASH_BITS
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256"
                    );

            return factory.generateSecret(spec).getEncoded();

        } catch (Exception e) {
            return null;

        } finally {
            spec.clearPassword();
        }
    }

    private String toHex(byte[] data) {
        StringBuilder result = new StringBuilder();

        for (byte b : data) {
            result.append(
                    String.format("%02x", b & 0xff)
            );
        }

        return result.toString();
    }

    private byte[] fromHex(String value) {

        if (value == null
                || value.isEmpty()
                || value.length() % 2 != 0) {
            throw new IllegalArgumentException("Invalid data");
        }

        byte[] result = new byte[value.length() / 2];

        for (int i = 0; i < result.length; i++) {
            int index = i * 2;

            result[i] = (byte) Integer.parseInt(
                    value.substring(index, index + 2), 16
            );
        }

        return result;
    }
}
