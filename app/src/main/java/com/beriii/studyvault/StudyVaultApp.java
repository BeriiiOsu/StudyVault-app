package com.beriii.studyvault;

import android.app.Application;

import com.beriii.studyvault.utils.PrefManager;

public class StudyVaultApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        PrefManager.init(this);
    }
}
