package com.beriii.studyvault.ai;

import com.beriii.studyvault.utils.AiService;

public interface AIProvider {

    String id();

    String displayName();

    String[] modelValues();

    String[] modelLabels();

    String defaultModel();

    boolean supportsImages();

    boolean isCustom();

    void verify(Config cfg, AiService.AiCallback callback);

    void generateContent(Config cfg, String prompt, String base64Payload,
                         String mimeType, AiService.AiCallback callback);

    void listModels(Config cfg, ModelsCallback callback);

    interface ModelsCallback {
        void onSuccess(String[] values, String[] labels);
        void onError(String error);
    }

    final class Config {
        public final String apiKey;
        public final String model;
        public final String baseUrl;

        public Config(String apiKey, String model, String baseUrl) {
            this.apiKey = apiKey;
            this.model = model;
            this.baseUrl = baseUrl;
        }
    }
}
