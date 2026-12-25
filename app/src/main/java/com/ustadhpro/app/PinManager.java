
package com.ustadhpro.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PinManager {

    private static final String PREFS = "UstadhProSecurity";
    private static final String SALT_KEY = "pin_salt";
    private static final String HASH_KEY = "pin_hash";
    private static final String LOCK_ENABLED_KEY = "lock_enabled";

    private final SharedPreferences prefs;

    public PinManager(Context context) {
        prefs = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE);
    }

    public boolean hasPin() {
        return prefs.contains(HASH_KEY)
                && prefs.contains(SALT_KEY);
    }

    public boolean isLockEnabled() {
        return hasPin()
                && prefs.getBoolean(LOCK_ENABLED_KEY, true);
    }

    public boolean setLockEnabled(boolean enabled) {
        if (!hasPin()) return false;

        return prefs.edit()
                .putBoolean(LOCK_ENABLED_KEY, enabled)
                .commit();
    }

    public boolean setPin(String pin) {
        if (!validPin(pin)) return false;

        boolean alreadyHasPin = hasPin();

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        byte[] hash = hashPin(pin, salt);
        if (hash == null) return false;

        SharedPreferences.Editor editor = prefs.edit()
                .putString(SALT_KEY, toHex(salt))
                .putString(HASH_KEY, toHex(hash));

        if (!alreadyHasPin) {
            editor.putBoolean(LOCK_ENABLED_KEY, true);
        }

        return editor.commit();
    }

    public boolean verifyPin(String pin) {
        if (!hasPin() || pin == null) return false;

        try {
            byte[] salt = fromHex(
                    prefs.getString(SALT_KEY, ""));

            byte[] savedHash = fromHex(
                    prefs.getString(HASH_KEY, ""));

            byte[] enteredHash = hashPin(pin, salt);

            if (enteredHash == null) return false;

            return Arrays.equals(savedHash, enteredHash);

        } catch (Exception e) {
            return false;
        }
    }

    public boolean changePin(String oldPin, String newPin) {
        if (!verifyPin(oldPin)) return false;
        return setPin(newPin);
    }

    public void removePin() {
        prefs.edit()
                .remove(SALT_KEY)
                .remove(HASH_KEY)
                .remove(LOCK_ENABLED_KEY)
                .apply();
    }

    private boolean validPin(String pin) {
        return pin != null
                && pin.matches("[0-9]{4,8}");
    }

    private byte[] hashPin(String pin, byte[] salt) {
        try {
            KeySpec spec = new PBEKeySpec(
                    pin.toCharArray(),
                    salt,
                    120000,
                    256
            );

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256");

            return factory.generateSecret(spec).getEncoded();

        } catch (Exception e) {
            return null;
        }
    }

    private String toHex(byte[] data) {
        StringBuilder result = new StringBuilder();

        for (byte b : data) {
            result.append(String.format("%02x", b & 0xff));
        }

        return result.toString();
    }

    private byte[] fromHex(String value) {
        if (value == null || value.isEmpty()
                || value.length() % 2 != 0) {
            throw new IllegalArgumentException("Invalid data");
        }

        byte[] result = new byte[value.length() / 2];

        for (int i = 0; i < result.length; i++) {
            int index = i * 2;
            result[i] = (byte) Integer.parseInt(
                    value.substring(index, index + 2), 16);
        }

        return result;
    }
}
