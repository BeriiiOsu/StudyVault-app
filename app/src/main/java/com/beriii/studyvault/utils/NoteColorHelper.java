package com.beriii.studyvault.utils;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.beriii.studyvault.R;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class NoteColorHelper {

    private static final Map<String, Integer> COLOR_MAP = new LinkedHashMap<>();

    static {
        COLOR_MAP.put("Default", R.color.note_default);
        COLOR_MAP.put("Red", R.color.note_red);
        COLOR_MAP.put("Orange", R.color.note_orange);
        COLOR_MAP.put("Yellow", R.color.note_yellow);
        COLOR_MAP.put("Green", R.color.note_green);
        COLOR_MAP.put("Blue", R.color.note_blue);
        COLOR_MAP.put("Purple", R.color.note_purple);
        COLOR_MAP.put("Pink", R.color.note_pink);
    }

    public static int resolveNoteColor(Context context, String colorKey) {
        Integer resId = COLOR_MAP.get(colorKey);
        if (resId == null) resId = COLOR_MAP.get("Default");
        return ContextCompat.getColor(context, resId);
    }

    public static Set<String> getColorKeys() {
        return COLOR_MAP.keySet();
    }
//
//    public static int getColorResId(String colorKey) {
//        Integer resId = COLOR_MAP.get(colorKey);
//        return resId != null ? resId : R.color.note_default;
//    }
}
