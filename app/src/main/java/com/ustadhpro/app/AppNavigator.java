package com.ustadhpro.app;

import android.content.Context;
import android.app.Activity;

public class AppNavigator {

    private final Activity activity;

    public AppNavigator(Activity activity) {
        this.activity = activity;
    }

    public void showSchools() {
        SchoolManager manager =
                new SchoolManager(activity);

        manager.showSchools();
    }

    public void showGroups(String school, String level) {
        GroupManager manager =
                new GroupManager(activity);

        manager.showGroupMenu(school, level);
    }

    public void showIndividuals() {
        IndividualManager manager =
                new IndividualManager(activity);

        manager.showMenu();
    }

    public Context getContext() {
        return activity;
    }
}
