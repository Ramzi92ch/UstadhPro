
package com.ustadhpro.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PinManager {

    private static final String PREFS = "ustadhpro_security";
    private static final String HASH = "pin_hash";
    private static final String SALT = "pin_salt";

    private static final int ITERATIONS = 120000;
    private static final int KEY_LENGTH = 256;

    private final SharedPreferences preferences;

    public PinManager(Context context) {
        preferences = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE
        );
    }

    public boolean hasPin() {
        return preferences.contains(HASH)
                && preferences.contains(SALT);
    }

    public boolean setPin(String pin) {
        if (pin == null || !pin.matches("\\d{4,8}")) {
            return false;
        }

        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);

            String hash = hashPin(pin, salt);

            return preferences.edit()
                    .putString(HASH, hash)
                    .putString(SALT, Base64.encodeToString(
                            salt, Base64.NO_WRAP))
                    .commit();

        } catch (Exception e) {
            return false;
        }
    }

    public boolean verifyPin(String pin) {
        if (pin == null || !hasPin()) {
            return false;
        }

        try {
            byte[] salt = Base64.decode(
                    preferences.getString(SALT, ""),
                    Base64.NO_WRAP
            );

            String savedHash = preferences.getString(HASH, "");
            String enteredHash = hashPin(pin, salt);

            return constantTimeEquals(savedHash, enteredHash);

        } catch (Exception e) {
            return false;
        }
    }

    public boolean changePin(String oldPin, String newPin) {
        if (!verifyPin(oldPin)) {
            return false;
        }

        return setPin(newPin);
    }

    public boolean removePin(String pin) {
        if (!verifyPin(pin)) {
            return false;
        }

        return preferences.edit()
                .remove(HASH)
                .remove(SALT)
                .commit();
    }

    private String hashPin(String pin, byte[] salt)
            throws Exception {

        PBEKeySpec spec = new PBEKeySpec(
                pin.toCharArray(),
                salt,
                ITERATIONS,
                KEY_LENGTH
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256"
                    );

            byte[] result = factory.generateSecret(spec)
                    .getEncoded();

            return Base64.encodeToString(
                    result, Base64.NO_WRAP
            );

        } finally {
            spec.clearPassword();
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;

        byte[] x = a.getBytes();
        byte[] y = b.getBytes();

        if (x.length != y.length) return false;

        int difference = 0;

        for (int i = 0; i < x.length; i++) {
            difference |= x[i] ^ y[i];
        }

        return difference == 0;
    }
}

