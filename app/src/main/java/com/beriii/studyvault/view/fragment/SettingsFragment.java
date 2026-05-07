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
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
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
import com.beriii.studyvault.ai.AIProvider;
import com.beriii.studyvault.ai.AIProviders;
import com.beriii.studyvault.controller.AuthenticationController;
import com.beriii.studyvault.controller.SettingsController;
import com.beriii.studyvault.utils.AiService;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.JsonExporter;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.activity.AuthenticationActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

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

        setupAiPreferences();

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

    // AI Generation section

    private ListPreference aiProviderPref;
    private ListPreference aiModelPref;
    private Preference aiApiKeyPref;

    private void setupAiPreferences() {
        aiProviderPref = findPreference("ai_provider");
        aiModelPref = findPreference("ai_model");
        aiApiKeyPref = findPreference("ai_api_key");
        if (aiProviderPref == null || aiModelPref == null || aiApiKeyPref == null) return;

        String[] providerIds = AIProviders.ids();
        String[] providerLabels = AIProviders.displayNames();
        aiProviderPref.setEntries(providerLabels);
        aiProviderPref.setEntryValues(providerIds);

        String activeId = PrefManager.getInstance().getActiveProvider();
        aiProviderPref.setValue(activeId);

        aiProviderPref.setOnPreferenceChangeListener((pref, newValue) -> {
            String chosen = newValue.toString();
            PrefManager.getInstance().setActiveProvider(chosen);
            refreshModelPref(chosen);
            refreshApiKeySummary(chosen);
            return true;
        });

        aiApiKeyPref.setOnPreferenceClickListener(pref -> {
            showApiKeyDialog(PrefManager.getInstance().getActiveProvider());
            return true;
        });

        refreshModelPref(activeId);
        refreshApiKeySummary(activeId);
    }

    private void refreshModelPref(String providerId) {
        AIProvider provider = AIProviders.get(providerId);
        if (provider.isCustom()) {
            aiModelPref.setEnabled(false);
            String custom = PrefManager.getInstance().getModelFor(providerId, "");
            aiModelPref.setSummaryProvider(null);
            aiModelPref.setSummary(custom.isEmpty()
                    ? "Set custom model in 'API Key & Verification'"
                    : custom);
            return;
        }

        String[] values;
        String[] labels;
        String[][] cached = PrefManager.getInstance().getCachedModels(providerId);
        if (cached != null) {
            values = cached[0];
            labels = cached[1];
        } else {
            values = provider.modelValues();
            labels = provider.modelLabels();
        }

        aiModelPref.setEnabled(true);
        aiModelPref.setEntries(labels);
        aiModelPref.setEntryValues(values);

        String saved = PrefManager.getInstance().getModelFor(providerId, provider.defaultModel());
        boolean exists = false;
        for (String v : values) {
            if (v.equals(saved)) { exists = true; break; }
        }
        if (!exists) {
            saved = values.length > 0 ? values[0] : provider.defaultModel();
            PrefManager.getInstance().setModelFor(providerId, saved);
        }
        aiModelPref.setValue(saved);
        aiModelPref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());

        aiModelPref.setOnPreferenceChangeListener((pref, newValue) -> {
            PrefManager.getInstance().setModelFor(providerId, newValue.toString());
            return true;
        });
    }

    private void fetchAndCacheModels(String providerId, AIProvider.Config cfg) {
        AIProvider provider = AIProviders.get(providerId);
        provider.listModels(cfg, new AIProvider.ModelsCallback() {
            @Override
            public void onSuccess(String[] values, String[] labels) {
                if (!isAdded()) return;
                if (values == null || values.length == 0) return;
                PrefManager.getInstance().setCachedModels(providerId, values, labels);
                if (providerId.equals(PrefManager.getInstance().getActiveProvider())) {
                    refreshModelPref(providerId);
                }
            }
            @Override
            public void onError(String error) {
            }
        });
    }

    private void refreshApiKeySummary(String providerId) {
        AIProvider provider = AIProviders.get(providerId);
        String key = PrefManager.getInstance().getApiKey(providerId);
        boolean hasKey = key != null && !key.trim().isEmpty();
        boolean verified = PrefManager.getInstance().isProviderVerified(providerId);

        String summary;
        if (!hasKey) {
            summary = "Not set (Required for AI features)";
        } else if (verified) {
            summary = "✅ Verified for " + provider.displayName();
        } else {
            summary = "⚠ Key set but not verified — open to verify";
        }
        aiApiKeyPref.setSummary(summary);
    }

    private void showApiKeyDialog(String providerId) {
        AIProvider provider = AIProviders.get(providerId);
        Context ctx = requireContext();
        View view = LayoutInflater.from(ctx).inflate(R.layout.dialog_ai_setup, null);

        TextView tvInstructions = view.findViewById(R.id.tvAiInstructions);
        TextInputLayout tilBaseUrl = view.findViewById(R.id.tilCustomBaseUrl);
        TextInputEditText etBaseUrl = view.findViewById(R.id.etCustomBaseUrl);
        TextInputLayout tilCustomModel = view.findViewById(R.id.tilCustomModel);
        TextInputEditText etCustomModel = view.findViewById(R.id.etCustomModel);
        TextInputEditText etApiKey = view.findViewById(R.id.etApiKey);
        MaterialButton btnVerify = view.findViewById(R.id.btnVerify);
        ProgressBar pbVerify = view.findViewById(R.id.pbVerify);
        TextView tvStatus = view.findViewById(R.id.tvStatus);

        tvInstructions.setText(instructionsFor(provider));
        etApiKey.setText(PrefManager.getInstance().getApiKey(providerId));

        if (provider.isCustom()) {
            tilBaseUrl.setVisibility(View.VISIBLE);
            tilCustomModel.setVisibility(View.VISIBLE);
            etBaseUrl.setText(PrefManager.getInstance().getCustomBaseUrl());
            etCustomModel.setText(PrefManager.getInstance().getModelFor(providerId, ""));
        }

        boolean alreadyVerified = PrefManager.getInstance().isProviderVerified(providerId);
        if (alreadyVerified) {
            tvStatus.setText("✅ Previously verified");
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle(provider.displayName())
                .setView(view)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Delete Key", (d, w) -> {
                    PrefManager.getInstance().setApiKey(providerId, "");
                    PrefManager.getInstance().setProviderVerified(providerId, false);
                    PrefManager.getInstance().setCachedModels(providerId, null, null);
                    refreshApiKeySummary(providerId);
                    refreshModelPref(providerId);
                    Toast.makeText(ctx, "API key removed", Toast.LENGTH_SHORT).show();
                })
                .create();

        dialog.show();

        btnVerify.setOnClickListener(v -> {
            String key = textOf(etApiKey);
            if (key.isEmpty()) {
                tvStatus.setText("❌ Enter an API key first");
                return;
            }
            String model;
            String baseUrl = null;
            if (provider.isCustom()) {
                baseUrl = textOf(etBaseUrl);
                model = textOf(etCustomModel);
                if (baseUrl.isEmpty()) {
                    tvStatus.setText("❌ Enter a base URL");
                    return;
                }
                if (model.isEmpty()) {
                    tvStatus.setText("❌ Enter a model name");
                    return;
                }
            } else {
                model = PrefManager.getInstance().getModelFor(providerId, provider.defaultModel());
            }

            pbVerify.setVisibility(View.VISIBLE);
            btnVerify.setEnabled(false);
            tvStatus.setText("Verifying...");

            String finalBaseUrl = baseUrl;
            String finalModel = model;
            AiService.verify(providerId, key, model, baseUrl, new AiService.AiCallback() {
                @Override
                public void onSuccess(String result) {
                    if (!isAdded()) return;
                    pbVerify.setVisibility(View.GONE);
                    btnVerify.setEnabled(true);
                    tvStatus.setText("✅ Verified — fetching available models…");
                    PrefManager.getInstance().setApiKey(providerId, key);
                    PrefManager.getInstance().setProviderVerified(providerId, true);
                    if (provider.isCustom()) {
                        PrefManager.getInstance().setCustomBaseUrl(finalBaseUrl);
                        PrefManager.getInstance().setModelFor(providerId, finalModel);
                    }
                    refreshApiKeySummary(providerId);
                    refreshModelPref(providerId);

                    fetchAndCacheModels(providerId,
                            new AIProvider.Config(key, finalModel, finalBaseUrl));
                }

                @Override
                public void onError(String error) {
                    if (!isAdded()) return;
                    pbVerify.setVisibility(View.GONE);
                    btnVerify.setEnabled(true);
                    String low = error == null ? "" : error.toLowerCase();
                    String prefix;
                    if (low.contains("network") || low.contains("unable") || low.contains("timeout")
                            || low.contains("unknownhost") || low.contains("connect")) {
                        prefix = "⚠ ";
                    } else {
                        prefix = "❌ ";
                    }
                    tvStatus.setText(prefix + (error == null ? "Verification failed" : error));
                }
            });
        });

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String key = textOf(etApiKey);
            if (key.isEmpty()) {
                Toast.makeText(ctx, "Key cannot be empty.", Toast.LENGTH_SHORT).show();
                return;
            }
            PrefManager.getInstance().setApiKey(providerId, key);
            if (provider.isCustom()) {
                PrefManager.getInstance().setCustomBaseUrl(textOf(etBaseUrl));
                String custom = textOf(etCustomModel);
                if (!custom.isEmpty()) PrefManager.getInstance().setModelFor(providerId, custom);
            }
            refreshApiKeySummary(providerId);
            refreshModelPref(providerId);
            dialog.dismiss();
        });
    }

    private static String textOf(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private static String instructionsFor(AIProvider provider) {
        switch (provider.id()) {
            case "claude":
                return "Get a Claude key at console.anthropic.com → API Keys.\n\n"
                        + "Your key is stored encrypted on this device and only used to call Anthropic.";
            case "gemini":
                return "Get a Gemini key (free) at aistudio.google.com/app/apikey.\n\n"
                        + "Your key is stored encrypted on this device and only used to call Google.";
            case "openai":
                return "Get an OpenAI key at platform.openai.com → API Keys.\n\n"
                        + "Your key is stored encrypted on this device and only used to call OpenAI.";
            case "deepseek":
                return "Get a DeepSeek key at platform.deepseek.com → API Keys.\n\n"
                        + "Your key is stored encrypted on this device.";
            case "xai":
                return "Get an xAI key at console.x.ai → API Keys.\n\n"
                        + "Your key is stored encrypted on this device.";
            case "mistral":
                return "Get a Mistral key at console.mistral.ai → API Keys.\n\n"
                        + "Your key is stored encrypted on this device.";
            case "groq":
                return "Get a Groq key (free tier) at console.groq.com → API Keys.\n\n"
                        + "Your key is stored encrypted on this device.";
            case "custom":
                return "Use any OpenAI-compatible endpoint (Ollama, LiteLLM, LocalAI, "
                        + "Cohere, Perplexity, Together, etc.). Provide the base URL "
                        + "(without /chat/completions), the model name, and an API key.";
            default:
                return "Enter and verify your API key for " + provider.displayName() + ".";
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
