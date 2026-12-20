package com.ustadhpro.app;

import android.content.Context;
import android.content.SharedPreferences;

public class AppLockManager {

    private static final String PREFS = "UstadhProLock";
    private static final String KEY_TIME = "last_background_time";

    private static final long LOCK_DELAY = 60 * 1000;

    private final SharedPreferences prefs;

    public AppLockManager(Context context) {
        prefs = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE
        );
    }

    public void saveBackgroundTime() {
        prefs.edit()
                .putLong(KEY_TIME, System.currentTimeMillis())
                .apply();
    }

    public boolean shouldLock() {
        long lastTime = prefs.getLong(KEY_TIME, 0);

        if (lastTime == 0) {
            return false;
        }

        return System.currentTimeMillis() - lastTime
                >= LOCK_DELAY;
    }

    public void clearBackgroundTime() {
        prefs.edit().remove(KEY_TIME).apply();
    }
}
