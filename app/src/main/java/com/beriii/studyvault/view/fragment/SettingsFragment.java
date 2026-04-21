package com.beriii.studyvault.view.fragment;

import static com.beriii.studyvault.utils.DataConstants.AUTH_CHANGE_PIN;
import static com.beriii.studyvault.utils.DataConstants.AUTH_SETUP_PIN;
import static com.beriii.studyvault.utils.DataConstants.EXTRA_AUTH_PURPOSE;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.AuthenticationController;
import com.beriii.studyvault.controller.SettingsController;
import com.beriii.studyvault.utils.AiService;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.JsonExporter;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.activity.AuthenticationActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class SettingsFragment extends PreferenceFragmentCompat implements SettingsController.SettingsView {

    private SettingsController settingsController;
    private final ActivityResultLauncher<Intent> exportLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) settingsController.exportData(requireContext(), uri);
                }
            });

    private final ActivityResultLauncher<Intent> importLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) settingsController.importData(requireContext(), uri);
                }
            });

    private final ActivityResultLauncher<Intent> ringtoneLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri ringtoneUri = result.getData().getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
                    if (ringtoneUri != null) {
                        PrefManager.getInstance().setTimerSound(ringtoneUri.toString());
                        Preference timerPref = findPreference("timer_sound");
                        if (timerPref != null) {
                            String title = RingtoneManager.getRingtone(requireContext(), ringtoneUri).getTitle(requireContext());
                            timerPref.setSummary(title);
                        }
                    } else {
                        PrefManager.getInstance().setTimerSound("default");
                        Preference timerPref = findPreference("timer_sound");
                        if (timerPref != null) timerPref.setSummary("Default alarm sound");
                    }
                }
            });

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.preference, rootKey);
        ThemeManager.applyFont(getActivity(), PrefManager.getInstance().getFontStyle());
        settingsController = new SettingsController();
        settingsController.attachView(this);

        // Theme
        ListPreference themePref = findPreference("theme_mode");
        if (themePref != null) {
            themePref.setValue(String.valueOf(PrefManager.getInstance().getThemeMode()));
            themePref.setOnPreferenceChangeListener((pref, newValue) -> {
                int mode = Integer.parseInt(newValue.toString());
                settingsController.changeTheme(mode);
                return true;
            });
        }

        // Font
        ListPreference fontPref = findPreference("font_style");
        if (fontPref != null) {
            fontPref.setValue(PrefManager.getInstance().getFontStyle());
            fontPref.setOnPreferenceChangeListener((pref, newValue) -> {
                PrefManager.getInstance().setFontStyle(newValue.toString());
                requireActivity().recreate();
                return true;
            });
        }

        // AI Model Setup
        ListPreference aiModelPref = findPreference("ai_model");
        if (aiModelPref != null) {
            aiModelPref.setOnPreferenceChangeListener((pref, newValue) -> {
                PrefManager.getInstance().setAiModel(newValue.toString());
                return true;
            });
        }
        loadDynamicAiModels();

        // Custom API Key
        Preference apiKeyPref = findPreference("custom_gemini_api_key");
        if (apiKeyPref != null) {
            String currentKey = PrefManager.getInstance().getGeminiApiKey();
            apiKeyPref.setSummary(currentKey.isEmpty() ? "Not set (Required for AI features)" : "API Key is set");

            apiKeyPref.setOnPreferenceClickListener(pref -> {
                EditText input = new EditText(requireContext());
                input.setHint("Paste Gemini API Key here");
                input.setText(PrefManager.getInstance().getGeminiApiKey());

                FrameLayout container = new FrameLayout(requireContext());
                FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                params.setMargins(64, 32, 64, 0);
                input.setLayoutParams(params);
                container.addView(input);

                String instructions = "StudyVault requires your own Google Gemini API key to power AI features. This keeps the app free and private.\n\n" +
                        "How to get one (Free):\n" +
                        "1. Go to aistudio.google.com/app/apikey\n" +
                        "2. Sign in with your Google Account\n" +
                        "3. Click 'Create API Key' (in a new project)\n" +
                        "4. Copy the long text and paste it here.\n\n" +
                        "Privacy Assurance: Your API key is stored locally on this device. It is ONLY used to communicate directly with Google's servers. We cannot see, access, or use your key.";

                MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Google Gemini API Key")
                        .setMessage(instructions)
                        .setView(container)
                        .setPositiveButton("Save", null)
                        .setNegativeButton("Cancel", null)
                        .setNeutralButton("Delete Key", (dialog, which) -> {
                            PrefManager.getInstance().setGeminiApiKey("");
                            apiKeyPref.setSummary("Not set (Required for AI features)");
                            Toast.makeText(requireContext(), "API Key removed", Toast.LENGTH_SHORT).show();
                            loadDynamicAiModels();
                        });

                AlertDialog dialog = builder.create();
                dialog.show();

                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    String newKey = input.getText().toString().trim();
                    if (newKey.isEmpty()) {
                        Toast.makeText(requireContext(), "Key cannot be empty.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Toast.makeText(requireContext(), "Validating key...", Toast.LENGTH_SHORT).show();

                    AiService.validateApiKey(newKey, new AiService.AiCallback() {
                        @Override
                        public void onSuccess(String result) {
                            PrefManager.getInstance().setGeminiApiKey(newKey);
                            apiKeyPref.setSummary("API Key is set");
                            Toast.makeText(requireContext(), "API Key saved successfully!", Toast.LENGTH_SHORT).show();
                            loadDynamicAiModels();
                            dialog.dismiss();
                        }

                        @Override
                        public void onError(String error) {
                            Toast.makeText(requireContext(), "Validation Failed: " + error, Toast.LENGTH_LONG).show();
                        }
                    });
                });

                return true;
            });
        }

        // App Lock
        SwitchPreferenceCompat lockPref = findPreference("lock_enabled");
        if (lockPref != null) {
            lockPref.setChecked(PrefManager.getInstance().isLockEnabled());
            lockPref.setOnPreferenceChangeListener((pref, newValue) -> {
                boolean enabled = (boolean) newValue;
                if (enabled && !new AuthenticationController().hasPinSet()) {
                    Intent intent = new Intent(requireContext(), AuthenticationActivity.class);
                    intent.putExtra(EXTRA_AUTH_PURPOSE, AUTH_SETUP_PIN);
                    startActivity(intent);
                    return false;
                }
                PrefManager.getInstance().setLockEnabled(enabled);
                return true;
            });
        }

        // Change PIN
        Preference changePinPref = findPreference("change_pin");
        if (changePinPref != null) {
            changePinPref.setOnPreferenceClickListener(pref -> {
                Intent intent = new Intent(requireContext(), AuthenticationActivity.class);
                intent.putExtra(EXTRA_AUTH_PURPOSE, AUTH_CHANGE_PIN);
                startActivity(intent);
                return true;
            });
        }

        // Biometric
        SwitchPreferenceCompat biometricPref = findPreference("biometric_enabled");
        if (biometricPref != null) {
            biometricPref.setChecked(PrefManager.getInstance().isBiometricEnabled());
            biometricPref.setOnPreferenceChangeListener((pref, newValue) -> {
                PrefManager.getInstance().setBiometricEnabled((boolean) newValue);
                return true;
            });
        }

        // Disguise
        SwitchPreferenceCompat disguisePref = findPreference("disguise_enabled");
        if (disguisePref != null) {
            disguisePref.setChecked(PrefManager.getInstance().isDisguiseEnabled());
            disguisePref.setOnPreferenceChangeListener((pref, newValue) -> {
                settingsController.toggleDisguise(requireContext(), (boolean) newValue);
                return true;
            });
        }

        // Display Name
        EditTextPreference namePref = findPreference("display_name");
        if (namePref != null) {
            namePref.setText(PrefManager.getInstance().getDisplayName());
            namePref.setOnPreferenceChangeListener((pref, newValue) -> {
                PrefManager.getInstance().setDisplayName(newValue.toString());
                return true;
            });
        }

        // Export
        Preference exportPref = findPreference("export_data");
        if (exportPref != null) {
            exportPref.setOnPreferenceClickListener(pref -> {
                confirmExportSizeThenLaunch();
                return true;
            });
        }

        // Import
        Preference importPref = findPreference("import_data");
        if (importPref != null) {
            importPref.setOnPreferenceClickListener(pref -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES,
                        new String[]{"application/zip", "application/json", "text/plain"});
                importLauncher.launch(intent);
                return true;
            });
        }

        // Timer Sound
        Preference timerSoundPref = findPreference("timer_sound");
        if (timerSoundPref != null) {
            String currentUri = PrefManager.getInstance().getTimerSound();
            if (currentUri != null && !currentUri.equals("default") && !currentUri.isEmpty()) {
                try {
                    String title = RingtoneManager.getRingtone(requireContext(), Uri.parse(currentUri)).getTitle(requireContext());
                    timerSoundPref.setSummary(title);
                } catch (Exception e) {
                    timerSoundPref.setSummary("Choose the sound to play when a session ends");
                }
            } else {
                timerSoundPref.setSummary("Default alarm sound");
            }
            timerSoundPref.setOnPreferenceClickListener(pref -> {
                Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM | RingtoneManager.TYPE_NOTIFICATION);
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Timer Sound");
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
                String saved = PrefManager.getInstance().getTimerSound();
                if (saved != null && !saved.isEmpty() && !saved.equals("default")) {
                    intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(saved));
                }
                ringtoneLauncher.launch(intent);
                return true;
            });
        }
    }

    private static final long EXPORT_WARN_BYTES = 50L * 1024 * 1024;

    private void confirmExportSizeThenLaunch() {
        Context ctx = requireContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            long estimated = JsonExporter.estimateSize(ctx);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                if (estimated > EXPORT_WARN_BYTES) {
                    String human = humanReadableSize(estimated);
                    new MaterialAlertDialogBuilder(ctx)
                            .setTitle("Large backup")
                            .setMessage("This backup will be about " + human +
                                    " in size because of your images, audio, and drawings. Continue?")
                            .setPositiveButton("Continue", (d, w) -> launchExportChooser())
                            .setNegativeButton("Cancel", null)
                            .show();
                } else {
                    launchExportChooser();
                }
            });
        });
    }

    private void launchExportChooser() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, "studyvault_backup.zip");
        exportLauncher.launch(intent);
    }

    private static String humanReadableSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(java.util.Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(java.util.Locale.US, "%.1f MB", mb);
        double gb = mb / 1024.0;
        return String.format(java.util.Locale.US, "%.1f GB", gb);
    }

    private void loadDynamicAiModels() {
        String apiKey = PrefManager.getInstance().getGeminiApiKey();
        if (apiKey == null || apiKey.trim().isEmpty()) {
            apiKey = com.beriii.studyvault.utils.AiConfig.GEMINI_API_KEY;
        }

        ListPreference aiModelPref = findPreference("ai_model");
        if (aiModelPref != null) {
            aiModelPref.setSummaryProvider(null);
            aiModelPref.setSummary("Fetching available models...");
            aiModelPref.setEnabled(false);

            AiService.fetchAvailableModels(apiKey, new AiService.ModelsCallback() {
                @Override
                public void onSuccess(String[] names, String[] values) {
                    if (names.length == 0) {
                        aiModelPref.setSummaryProvider(null);
                        aiModelPref.setSummary("No text models found for this key");
                        return;
                    }

                    aiModelPref.setEntries(names);
                    aiModelPref.setEntryValues(values);
                    aiModelPref.setEnabled(true);

                    String currentSavedModel = PrefManager.getInstance().getAiModel();
                    boolean modelExists = false;
                    for (String val : values) {
                        if (val.equals(currentSavedModel)) {
                            modelExists = true;
                            break;
                        }
                    }

                    if (!modelExists && values.length > 0) {
                        currentSavedModel = values[0];
                        PrefManager.getInstance().setAiModel(currentSavedModel);
                    }

                    aiModelPref.setValue(currentSavedModel);
                    aiModelPref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                }

                @Override
                public void onError(String error) {
                    aiModelPref.setSummaryProvider(null);
                    aiModelPref.setSummary("Failed to load models");
                }
            });
        }
    }

    @Override
    public void onThemeChanged() {
        requireActivity().recreate();
    }

    @Override
    public void onExportSuccess() {
        Toast.makeText(requireContext(), "Data exported successfully", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onExportError(String message) {
        Toast.makeText(requireContext(), "Export failed: " + message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onImportSuccess() {
        Toast.makeText(requireContext(), "Data imported successfully", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onImportError(String message) {
        Toast.makeText(requireContext(), "Failed to import data", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDisguiseToggled(boolean enabled) {
        Toast.makeText(requireContext(), enabled ? "App disguised as Calculator" : "Disguise removed", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        settingsController.detachView();
    }
}