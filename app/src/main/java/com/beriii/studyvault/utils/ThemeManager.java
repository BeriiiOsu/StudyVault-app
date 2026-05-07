package com.beriii.studyvault.utils;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;

public class ThemeManager {

    public static void applyTheme(int mode){
        switch (mode){
            case 1:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case 2:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }

    public static void applyFont(Activity activity, String fontChoice){
        if (activity == null || activity.getWindow() == null) return;
        final Typeface typeface = resolveTypeface(fontChoice);
        final View decor = activity.getWindow().getDecorView();
        applyFontToView(decor, typeface);
        decor.post(() -> {
            if (activity.getWindow() == null) return;
            applyFontToView(activity.getWindow().getDecorView(), typeface);
        });
    }

    public static void applyFontToSubtree(View root) {
        if (root == null) return;
        applyFontToView(root, resolveTypeface(PrefManager.getInstance().getFontStyle()));
    }

    private static Typeface resolveTypeface(String fontChoice) {
        if (fontChoice == null) return Typeface.SANS_SERIF;
        switch (fontChoice) {
            case "serif":     return Typeface.SERIF;
            case "monospace": return Typeface.MONOSPACE;
            default:          return Typeface.SANS_SERIF;
        }
    }

    private static void applyFontToView(View view, Typeface typeface) {
        if (view == null || typeface == null) return;
        if (view instanceof TextView) {
            ((TextView) view).setTypeface(typeface);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyFontToView(group.getChildAt(i), typeface);
            }
        }
    }
}
