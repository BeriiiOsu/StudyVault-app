package com.beriii.studyvault.utils;

import android.graphics.Bitmap;
import android.util.Base64;

import com.beriii.studyvault.ai.AIProvider;
import com.beriii.studyvault.ai.AIProviders;

import java.io.ByteArrayOutputStream;

public class AiService {

    public interface AiCallback {
        void onSuccess(String result);
        void onError(String error);
    }

    private AiService() {}

    public static void generateContent(String prompt, String base64Payload,
                                       String mimeType, AiCallback callback) {
        String providerId = PrefManager.getInstance().getActiveProvider();
        AIProvider provider = AIProviders.get(providerId);
        AIProvider.Config cfg = configFor(provider);
        if (cfg.apiKey == null || cfg.apiKey.trim().isEmpty()) {
            callback.onError("API key not set for " + provider.displayName());
            return;
        }
        provider.generateContent(cfg, prompt, base64Payload, mimeType, callback);
    }

    public static void verify(String providerId, String apiKey, String model,
                              String baseUrl, AiCallback callback) {
        AIProvider provider = AIProviders.get(providerId);
        String resolvedModel = (model == null || model.isEmpty()) ? provider.defaultModel() : model;
        AIProvider.Config cfg = new AIProvider.Config(apiKey, resolvedModel, baseUrl);
        provider.verify(cfg, callback);
    }

    private static AIProvider.Config configFor(AIProvider provider) {
        PrefManager prefs = PrefManager.getInstance();
        String key = prefs.getApiKey(provider.id());
        String model = prefs.getModelFor(provider.id(), provider.defaultModel());
        String baseUrl = provider.isCustom() ? prefs.getCustomBaseUrl() : null;
        return new AIProvider.Config(key, model, baseUrl);
    }

    public static String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream);
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP);
    }
}
