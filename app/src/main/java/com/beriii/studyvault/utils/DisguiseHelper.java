package com.beriii.studyvault.utils;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

public class DisguiseHelper {
    private static final String REAL_ACTIVITY = "com.beriii.studyvault.view.activity.SplashActivity";
    private static final String ALIAS_ACTIVITY = "com.beriii.studyvault.view.activity.CalculatorAlias";

    public static void setDisguiseEnabled(Context context, boolean enabled) {
        PackageManager pm = context.getPackageManager();

        ComponentName realComponent = new ComponentName(context, REAL_ACTIVITY);
        ComponentName aliasComponent = new ComponentName(context, ALIAS_ACTIVITY);

        pm.setComponentEnabledSetting(realComponent,
                enabled ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP);

        pm.setComponentEnabledSetting(aliasComponent,
                enabled ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
    }

    public static boolean isDisguiseEnabled(Context context) {
        PackageManager pm = context.getPackageManager();
        ComponentName aliasComponent = new ComponentName(context, ALIAS_ACTIVITY);
        int state = pm.getComponentEnabledSetting(aliasComponent);
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }
}
