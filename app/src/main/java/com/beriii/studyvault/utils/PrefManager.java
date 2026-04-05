package com.beriii.studyvault.utils;

import static com.beriii.studyvault.utils.DataConstants.DEFAULT_LONG_BREAK;
import static com.beriii.studyvault.utils.DataConstants.DEFAULT_SHORT_BREAK;
import static com.beriii.studyvault.utils.DataConstants.DEFAULT_WORK_DURATION;
import static com.beriii.studyvault.utils.DataConstants.FONT_STYLE;
import static com.beriii.studyvault.utils.DataConstants.KEY_BIOMETRIC_ENABLED;
import static com.beriii.studyvault.utils.DataConstants.KEY_DISGUISE_ENABLED;
import static com.beriii.studyvault.utils.DataConstants.KEY_DISPLAY_NAME;
import static com.beriii.studyvault.utils.DataConstants.KEY_LOCK_ENABLED;
import static com.beriii.studyvault.utils.DataConstants.KEY_LONG_BREAK;
import static com.beriii.studyvault.utils.DataConstants.KEY_NOTE_SORT;
import static com.beriii.studyvault.utils.DataConstants.KEY_PIN_HASH;
import static com.beriii.studyvault.utils.DataConstants.KEY_SHORT_BREAK;
import static com.beriii.studyvault.utils.DataConstants.KEY_WORK_DURATION;
import static com.beriii.studyvault.utils.DataConstants.PREF_NAME;
import static com.beriii.studyvault.utils.DataConstants.KEY_STUDY_AUTO_TTS;
import static com.beriii.studyvault.utils.DataConstants.KEY_STUDY_DEF_FIRST;
import static com.beriii.studyvault.utils.DataConstants.THEME_MODE;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefManager {
    private static PrefManager INSTANCE;
    private final SharedPreferences preferences;
    private PrefManager(Context context){
        preferences = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }
    public static void init(Context context){
        if(INSTANCE == null){
            INSTANCE = new PrefManager(context);
        }
    }
    public static PrefManager getInstance(){
        return INSTANCE;
    }

    // Theme: 0=system, 1=light, 2=dark
    public int getThemeMode() {
        return preferences.getInt(THEME_MODE, 0);
    }
    public void setThemeMode(int mode){
        preferences.edit().putInt(THEME_MODE, mode).apply();
    }

    // Font: "sans-serif", "serif", "monospace"
    public String getFontStyle(){
        return preferences.getString(FONT_STYLE, "sans-serif");
    }
    public void setFontStyle(String fontStyle){
        preferences.edit().putString(FONT_STYLE, fontStyle).apply();
    }

    // AI Model
    public String getAiModel(){
        return preferences.getString("ai_model", "models/gemini-2.5-flash");
    }
    public void setAiModel(String model){
        preferences.edit().putString("ai_model", model).apply();
    }

    // Custom Gemini API Key
    public String getGeminiApiKey() {
        return preferences.getString("gemini_api_key", "");
    }
    public void setGeminiApiKey(String key) {
        preferences.edit().putString("gemini_api_key", key).apply();
    }

    // Note sort: "updated", "created", "title"
    public String getNoteSort() { return preferences.getString(KEY_NOTE_SORT, "updated"); }
    public void setNoteSort(String sort) { preferences.edit().putString(KEY_NOTE_SORT, sort).apply(); }

    // Disguise
    public boolean isDisguiseEnabled() { return preferences.getBoolean(KEY_DISGUISE_ENABLED, false); }
    public void setDisguiseEnabled(boolean enabled) { preferences.edit().putBoolean(KEY_DISGUISE_ENABLED, enabled).apply(); }

    // PIN
    public String getPinHash() { return preferences.getString(KEY_PIN_HASH, null); }
    public void setPinHash(String hash) { preferences.edit().putString(KEY_PIN_HASH, hash).apply(); }

    // Lock
    public boolean isLockEnabled() { return preferences.getBoolean(KEY_LOCK_ENABLED, false); }
    public void setLockEnabled(boolean enabled) { preferences.edit().putBoolean(KEY_LOCK_ENABLED, enabled).apply(); }

    // Biometric
    public boolean isBiometricEnabled() { return preferences.getBoolean(KEY_BIOMETRIC_ENABLED, false); }
    public void setBiometricEnabled(boolean enabled) { preferences.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply(); }

    // Display name
    public String getDisplayName() { return preferences.getString(KEY_DISPLAY_NAME, "Student"); }
    public void setDisplayName(String name) { preferences.edit().putString(KEY_DISPLAY_NAME, name).apply(); }

    // Study Settings
    public boolean isAutoTtsEnabled() { return preferences.getBoolean(KEY_STUDY_AUTO_TTS, false); }
    public void setAutoTtsEnabled(boolean enabled) { preferences.edit().putBoolean(KEY_STUDY_AUTO_TTS, enabled).apply(); }

    public boolean isShowDefinitionFirst() { return preferences.getBoolean(KEY_STUDY_DEF_FIRST, false); }
    public void setShowDefinitionFirst(boolean showFirst) { preferences.edit().putBoolean(KEY_STUDY_DEF_FIRST, showFirst).apply(); }



    // Pomodoro durations
    public int getWorkDuration() { return preferences.getInt(KEY_WORK_DURATION, DEFAULT_WORK_DURATION); }

    public int getShortBreak() { return preferences.getInt(KEY_SHORT_BREAK, DEFAULT_SHORT_BREAK); }

    public int getLongBreak() { return preferences.getInt(KEY_LONG_BREAK, DEFAULT_LONG_BREAK); }

    // Timer alarm sound
    public String getTimerSound() { return preferences.getString("timer_sound", "default"); }
    public void setTimerSound(String uri) { preferences.edit().putString("timer_sound", uri).apply(); }
}
