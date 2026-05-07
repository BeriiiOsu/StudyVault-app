package com.beriii.studyvault.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

public final class SecurePrefs {
    private static final String FILE_NAME = "studyvault_secure";
    private static SharedPreferences INSTANCE;

    private SecurePrefs() {}

    public static synchronized SharedPreferences get(Context context) {
        if (INSTANCE != null) return INSTANCE;
        Context app = context.getApplicationContext();
        try {
            MasterKey masterKey = new MasterKey.Builder(app)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            INSTANCE = EncryptedSharedPreferences.create(
                    app,
                    FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            INSTANCE = app.getSharedPreferences(FILE_NAME + "_fallback", Context.MODE_PRIVATE);
        }
        return INSTANCE;
    }
}
