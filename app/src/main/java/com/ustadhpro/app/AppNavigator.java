

package com.ustadhpro.app;

import android.app.Activity;

public class AppNavigator {

    private final Activity activity;

    public AppNavigator(Activity activity) {
        this.activity = activity;
    }

    public void openSchools() {
        new SchoolManager(activity).showSchools();
    }

    public void openGroups(long schoolId, String schoolName, String level) {
        new GroupManager(activity, schoolId, schoolName, level).showGroups();
    }

    public void openIndividual(long schoolId, String schoolName) {
        new IndividualManager(activity, schoolId, schoolName).showMenu();
    }
}
