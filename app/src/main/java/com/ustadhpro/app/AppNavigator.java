
package com.ustadhpro.app;

import android.app.Activity;

public class AppNavigator {

    private final Activity activity;

    public AppNavigator(Activity activity) {
        this.activity = activity;
    }

    public void openGroups(long schoolId, String schoolName, String level) {
        GroupManager manager =
                new GroupManager(activity, schoolId, schoolName, level);

        manager.showGroups();
    }

    public void openSchools() {
        new SchoolManager(activity).showSchools();
    }
}
