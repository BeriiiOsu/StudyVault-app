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
import static com.beriii.studyvault.utils.DataConstants.KEY_NOTE_LAYOUT;
import static com.beriii.studyvault.utils.DataConstants.KEY_NOTE_SORT;
import static com.beriii.studyvault.utils.DataConstants.NOTE_LAYOUT_GRID;
import static com.beriii.studyvault.utils.DataConstants.KEY_PIN_HASH;
import static com.beriii.studyvault.utils.DataConstants.KEY_SHORT_BREAK;
import static com.beriii.studyvault.utils.DataConstants.KEY_WORK_DURATION;
import static com.beriii.studyvault.utils.DataConstants.PREF_NAME;
import static com.beriii.studyvault.utils.DataConstants.KEY_STUDY_AUTO_TTS;
import static com.beriii.studyvault.utils.DataConstants.KEY_STUDY_DEF_FIRST;
import static com.beriii.studyvault.utils.DataConstants.THEME_MODE;

import android.content.Context;
import android.content.SharedPreferences;

import com.beriii.studyvault.ai.AIProviders;

public class PrefManager {
    private static PrefManager INSTANCE;
    private final SharedPreferences preferences;
    private final SharedPreferences securePrefs;
    private PrefManager(Context context){
        Context app = context.getApplicationContext();
        preferences = app.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        securePrefs = SecurePrefs.get(app);
        migrateLegacyAiKeys();
    }
    public static void init(Context context){
        if(INSTANCE == null){
            INSTANCE = new PrefManager(context);
        }
    }
    public static PrefManager getInstance(){
        return INSTANCE;
    }

    private void migrateLegacyAiKeys() {
        if (preferences.getBoolean("ai_migrated_v1", false)) return;
        String legacyKey = preferences.getString("gemini_api_key", "");
        String legacyModel = preferences.getString("ai_model", "");

        boolean hadKey = legacyKey != null && !legacyKey.trim().isEmpty();
        if (hadKey) {
            securePrefs.edit().putString("api_key_gemini", legacyKey).apply();
            preferences.edit()
                    .putBoolean("ai_verified_gemini", true)
                    .putString("ai_provider", "gemini")
                    .apply();
        }
        if (legacyModel != null && !legacyModel.isEmpty()) {
            preferences.edit().putString("ai_model_gemini", legacyModel).apply();
        }
        // Drop the plaintext key from regular prefs (do not echo it anywhere).
        preferences.edit()
                .remove("gemini_api_key")
                .remove("ai_model")
                .putBoolean("ai_migrated_v1", true)
                .apply();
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

    // AI Provider settings

    public String getActiveProvider() {
        return preferences.getString("ai_provider", AIProviders.DEFAULT_PROVIDER);
    }
    public void setActiveProvider(String providerId) {
        preferences.edit().putString("ai_provider", providerId).apply();
    }

    public String getApiKey(String providerId) {
        return securePrefs.getString("api_key_" + providerId, "");
    }
    public void setApiKey(String providerId, String key) {
        securePrefs.edit().putString("api_key_" + providerId, key == null ? "" : key).apply();
    }

    public String getModelFor(String providerId, String fallback) {
        String stored = preferences.getString("ai_model_" + providerId, "");
        return (stored == null || stored.isEmpty()) ? fallback : stored;
    }
    public void setModelFor(String providerId, String model) {
        preferences.edit().putString("ai_model_" + providerId, model == null ? "" : model).apply();
    }

    public String getCustomBaseUrl() {
        return preferences.getString("ai_custom_base_url", "");
    }
    public void setCustomBaseUrl(String url) {
        preferences.edit().putString("ai_custom_base_url", url == null ? "" : url).apply();
    }

    public boolean isProviderVerified(String providerId) {
        return preferences.getBoolean("ai_verified_" + providerId, false);
    }
    public void setProviderVerified(String providerId, boolean verified) {
        preferences.edit().putBoolean("ai_verified_" + providerId, verified).apply();
    }

    public boolean isAiUsable() {
        String pid = getActiveProvider();
        return isProviderVerified(pid)
                && getApiKey(pid) != null && !getApiKey(pid).trim().isEmpty();
    }
    public String[][] getCachedModels(String providerId) {
        String raw = preferences.getString("ai_models_cache_" + providerId, "");
        if (raw == null || raw.isEmpty()) return null;
        try {
            com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(raw).getAsJsonObject();
            com.google.gson.JsonArray vArr = root.getAsJsonArray("v");
            com.google.gson.JsonArray lArr = root.getAsJsonArray("l");
            if (vArr == null || lArr == null) return null;
            String[] values = new String[vArr.size()];
            String[] labels = new String[lArr.size()];
            for (int i = 0; i < vArr.size(); i++) values[i] = vArr.get(i).getAsString();
            for (int i = 0; i < lArr.size(); i++) labels[i] = lArr.get(i).getAsString();
            if (values.length == 0) return null;
            return new String[][]{values, labels};
        } catch (Exception e) {
            return null;
        }
    }

    public void setCachedModels(String providerId, String[] values, String[] labels) {
        if (values == null || values.length == 0) {
            preferences.edit().remove("ai_models_cache_" + providerId).apply();
            return;
        }
        com.google.gson.JsonObject root = new com.google.gson.JsonObject();
        com.google.gson.JsonArray vArr = new com.google.gson.JsonArray();
        com.google.gson.JsonArray lArr = new com.google.gson.JsonArray();
        for (String s : values) vArr.add(s);
        for (String s : labels) lArr.add(s);
        root.add("v", vArr);
        root.add("l", lArr);
        preferences.edit().putString("ai_models_cache_" + providerId, root.toString()).apply();
    }

    // Note sort: "updated", "created", "title"
    public String getNoteSort() { return preferences.getString(KEY_NOTE_SORT, "updated"); }
    public void setNoteSort(String sort) { preferences.edit().putString(KEY_NOTE_SORT, sort).apply(); }

    // Note list layout: "grid" (2-column staggered) or "list" (single-column). Default: grid.
    public String getNoteLayout() { return preferences.getString(KEY_NOTE_LAYOUT, NOTE_LAYOUT_GRID); }
    public void setNoteLayout(String layout) { preferences.edit().putString(KEY_NOTE_LAYOUT, layout).apply(); }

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
