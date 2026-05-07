package com.beriii.studyvault.utils;

import android.content.Context;
import android.graphics.drawable.Drawable;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.beriii.studyvault.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class NoteColorHelper {

    private static final Map<String, Integer> COLOR_MAP = new LinkedHashMap<>();
    private static final Map<String, Integer> BACKGROUND_MAP = new LinkedHashMap<>();

    static {
        COLOR_MAP.put("Default", R.color.note_default);
        COLOR_MAP.put("Red",     R.color.note_red);
        COLOR_MAP.put("Orange",  R.color.note_orange);
        COLOR_MAP.put("Yellow",  R.color.note_yellow);
        COLOR_MAP.put("Green",   R.color.note_green);
        COLOR_MAP.put("Blue",    R.color.note_blue);
        COLOR_MAP.put("Purple",  R.color.note_purple);
        COLOR_MAP.put("Pink",    R.color.note_pink);

        BACKGROUND_MAP.put("gradient_sunset",   R.drawable.bg_note_gradient_sunset);
        BACKGROUND_MAP.put("gradient_ocean",    R.drawable.bg_note_gradient_ocean);
        BACKGROUND_MAP.put("gradient_forest",   R.drawable.bg_note_gradient_forest);
        BACKGROUND_MAP.put("gradient_lavender", R.drawable.bg_note_gradient_lavender);
        BACKGROUND_MAP.put("gradient_mint",     R.drawable.bg_note_gradient_mint);
        BACKGROUND_MAP.put("gradient_sand",     R.drawable.bg_note_gradient_sand);
        BACKGROUND_MAP.put("gradient_rose",     R.drawable.bg_note_gradient_rose);
        BACKGROUND_MAP.put("gradient_slate",    R.drawable.bg_note_gradient_slate);
        BACKGROUND_MAP.put("gradient_cherry",   R.drawable.bg_note_gradient_cherry);
        BACKGROUND_MAP.put("gradient_lime",     R.drawable.bg_note_gradient_lime);
    }

    public static int resolveNoteColor(Context context, String colorKey) {
        Integer resId = COLOR_MAP.get(colorKey);
        if (resId == null) resId = COLOR_MAP.get("Default");
        return ContextCompat.getColor(context, resId);
    }

    @Nullable
    public static Drawable resolveBackgroundDrawable(Context context, String colorKey) {
        if (colorKey == null) return null;
        Integer resId = BACKGROUND_MAP.get(colorKey);
        if (resId == null) return null;
        return ContextCompat.getDrawable(context, resId);
    }

    public static boolean isBackgroundKey(String colorKey) {
        return colorKey != null && BACKGROUND_MAP.containsKey(colorKey);
    }

    public static Set<String> getColorKeys() {
        return COLOR_MAP.keySet();
    }

    public static Set<String> getBackgroundKeys() {
        return BACKGROUND_MAP.keySet();
    }

    public static List<String> getAllKeys() {
        List<String> all = new ArrayList<>(COLOR_MAP.keySet());
        all.addAll(BACKGROUND_MAP.keySet());
        return all;
    }

    public static List<String> getAllDisplayNames() {
        return Arrays.asList(
                "Default", "Red", "Orange", "Yellow", "Green", "Blue", "Purple", "Pink",
                "Sunset", "Ocean", "Forest", "Lavender", "Mint",
                "Sand", "Rose", "Slate", "Cherry", "Lime");
    }
}
