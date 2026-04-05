package com.beriii.studyvault.controller;

import android.content.Context;
import android.net.Uri;

import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.DisguiseHelper;
import com.beriii.studyvault.utils.GameEngine;
import com.beriii.studyvault.utils.JsonExporter;
import com.beriii.studyvault.utils.JsonImporter;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;

import java.io.InputStream;
import java.io.OutputStream;

public class SettingsController {
    public interface SettingsView {
        void onThemeChanged();
        void onExportSuccess();
        void onExportError(String message);
        void onImportSuccess();
        void onImportError(String message);
        void onDisguiseToggled(boolean enabled);
    }
    private SettingsView view;

    public void attachView(SettingsView view) {
        this.view = view;
    }
    public void detachView() {
        this.view = null;
    }

    public void changeTheme(int mode) {
        PrefManager.getInstance().setThemeMode(mode);
        ThemeManager.applyTheme(mode);
        if (view != null) view.onThemeChanged();
    }

    public void exportData(Context context, Uri uri) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                OutputStream os = context.getContentResolver().openOutputStream(uri);
                if (os != null) {
                    boolean success = JsonExporter.export(context, os);
                    AppExecutors.getInstance().mainThread().execute(() -> {
                        if (view != null) {
                            if (success) {
                                GameEngine.onDataExported(context);
                                view.onExportSuccess();
                            }
                            else view.onExportError("Export failed");
                        }
                    });
                }
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (view != null) view.onExportError(e.getMessage());
                });
            }
        });
    }

    public void importData(Context context, Uri uri) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                InputStream is = context.getContentResolver().openInputStream(uri);
                if (is != null) {
                    boolean success = JsonImporter.importData(context, is);
                    AppExecutors.getInstance().mainThread().execute(() -> {
                        if (view != null) {
                            if (success) view.onImportSuccess();
                            else view.onImportError("Invalid backup file");
                        }
                    });
                }
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (view != null) view.onImportError(e.getMessage());
                });
            }
        });
    }

    public void toggleDisguise(Context context, boolean enabled) {
        DisguiseHelper.setDisguiseEnabled(context, enabled);
        PrefManager.getInstance().setDisguiseEnabled(enabled);
        if (view != null) view.onDisguiseToggled(enabled);
    }
}
