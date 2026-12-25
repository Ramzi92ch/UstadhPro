
package com.ustadhpro.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PinManager {

    private static final String PREFS = "UstadhProSecurity";

    private static final String SALT_KEY = "password_salt";
    private static final String HASH_KEY = "password_hash";
    private static final String ATTEMPTS_KEY = "biometric_attempts";

    private static final int ITERATIONS = 150000;
    private static final int HASH_BITS = 256;

    private final SharedPreferences prefs;

    public PinManager(Context context) {
        prefs = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE
        );

        // حذف بيانات PIN القديمة
        prefs.edit()
                .remove("pin_salt")
                .remove("pin_hash")
                .remove("lock_enabled")
                .apply();
    }

    public boolean hasPassword() {
        return prefs.contains(HASH_KEY)
                && prefs.contains(SALT_KEY);
    }

    public boolean setPassword(String password) {

        if (!validPassword(password)) {
            return false;
        }

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        byte[] hash = hashPassword(password, salt);

        if (hash == null) {
            return false;
        }

        return prefs.edit()
                .putString(SALT_KEY, toHex(salt))
                .putString(HASH_KEY, toHex(hash))
                .putInt(ATTEMPTS_KEY, 0)
                .commit();
    }

    public boolean verifyPassword(String password) {

        if (!hasPassword() || password == null) {
            return false;
        }

        try {
            byte[] salt = fromHex(
                    prefs.getString(SALT_KEY, "")
            );

            byte[] savedHash = fromHex(
                    prefs.getString(HASH_KEY, "")
            );

            byte[] enteredHash = hashPassword(
                    password, salt
            );

            if (enteredHash == null) {
                return false;
            }

            return MessageDigest.isEqual(
                    savedHash, enteredHash
            );

        } catch (Exception e) {
            return false;
        }
    }

    public boolean changePassword(
            String oldPassword,
            String newPassword) {

        if (!verifyPassword(oldPassword)) {
            return false;
        }

        return setPassword(newPassword);
    }

    public void removePassword() {
        prefs.edit()
                .remove(SALT_KEY)
                .remove(HASH_KEY)
                .putInt(ATTEMPTS_KEY, 0)
                .apply();
    }

    public boolean validPassword(String password) {

        return password != null
                && password.matches("[\\p{IsArabic}]{4,32}");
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

    private byte[] hashPassword(
            String password,
            byte[] salt) {

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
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
