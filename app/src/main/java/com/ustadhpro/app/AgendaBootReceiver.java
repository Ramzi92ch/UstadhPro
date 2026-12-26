package com.ustadhpro.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AgendaBootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        if (context == null || intent == null) return;

        String action = intent.getAction();

        if (action == null) return;

        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {

            AgendaNotificationScheduler scheduler =
                    new AgendaNotificationScheduler(context);

            scheduler.scheduleAll();
        }
    }
}
