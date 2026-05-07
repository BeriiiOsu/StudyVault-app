package com.beriii.studyvault.ai;

import com.beriii.studyvault.utils.AiService;
import com.beriii.studyvault.utils.AppExecutors;

import org.json.JSONArray;
import org.json.JSONObject;

public class GeminiProvider implements AIProvider {

    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/";

    private static final String[] MODEL_VALUES = {
            "models/gemini-2.0-flash",
            "models/gemini-2.5-flash",
            "models/gemini-2.5-pro",
            "models/gemma-3-27b-it"
    };
    private static final String[] MODEL_LABELS = {
            "Gemini 2.0 Flash (Fast & Stable)",
            "Gemini 2.5 Flash (Latest - Recommended)",
            "Gemini 2.5 Pro (Heavy & Smart)",
            "Gemma 3 27B (Open Source)"
    };

    @Override public String id() { return "gemini"; }
    @Override public String displayName() { return "Google Gemini"; }
    @Override public String[] modelValues() { return MODEL_VALUES.clone(); }
    @Override public String[] modelLabels() { return MODEL_LABELS.clone(); }
    @Override public String defaultModel() { return "models/gemini-2.5-flash"; }
    @Override public boolean supportsImages() { return true; }
    @Override public boolean isCustom() { return false; }

    @Override
    public void listModels(Config cfg, ModelsCallback callback) {
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                HttpUtil.Response r = HttpUtil.get(BASE + "models?key=" + cfg.apiKey, null);
                if (!r.ok()) {
                    String msg = HttpUtil.parseError(r.body, r.code);
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError(msg));
                    return;
                }
                JSONObject root = new JSONObject(r.body);
                JSONArray models = root.getJSONArray("models");
                java.util.List<String> values = new java.util.ArrayList<>();
                java.util.List<String> labels = new java.util.ArrayList<>();
                for (int i = 0; i < models.length(); i++) {
                    JSONObject m = models.getJSONObject(i);
                    String name = m.optString("name", "");
                    if (name.isEmpty()) continue;
                    String lower = name.toLowerCase();
                    if (lower.contains("embedding") || lower.contains("aqa")
                            || lower.contains("vision-only") || lower.contains("imagen")
                            || lower.contains("tts") || lower.contains("image-generation")) continue;

                    boolean supportsGen = false;
                    JSONArray methods = m.optJSONArray("supportedGenerationMethods");
                    if (methods != null) {
                        for (int j = 0; j < methods.length(); j++) {
                            if ("generateContent".equals(methods.optString(j))) {
                                supportsGen = true;
                                break;
                            }
                        }
                    }
                    if (!supportsGen) continue;

                    String label = m.optString("displayName", name);
                    values.add(name);
                    labels.add(label);
                }
                String[] v = values.toArray(new String[0]);
                String[] l = labels.toArray(new String[0]);
                AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess(v, l));
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> callback.onError("Network error: " + e.getMessage()));
            }
        });
    }

    @Override
    public void verify(Config cfg, AiService.AiCallback callback) {
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                String url = BASE + cfg.model + ":generateContent?key=" + cfg.apiKey;
                JSONObject body = buildBody("ping", null, null);
                body.put("generationConfig", new JSONObject().put("maxOutputTokens", 1));
                HttpUtil.Response r = HttpUtil.postJson(url, null, body.toString());
                if (r.ok()) {
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess("Verified"));
                } else {
                    String msg = HttpUtil.parseError(r.body, r.code);
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError(msg));
                }
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> callback.onError("Network error: " + e.getMessage()));
            }
        });
    }

    @Override
    public void generateContent(Config cfg, String prompt, String base64Payload,
                                String mimeType, AiService.AiCallback callback) {
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                String url = BASE + cfg.model + ":generateContent?key=" + cfg.apiKey;
                JSONObject body = buildBody(prompt, base64Payload, mimeType);
                HttpUtil.Response r = HttpUtil.postJson(url, null, body.toString());
                if (!r.ok()) {
                    String msg = HttpUtil.parseError(r.body, r.code);
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError(msg));
                    return;
                }
                JSONObject root = new JSONObject(r.body);
                JSONArray candidates = root.getJSONArray("candidates");
                JSONObject content = candidates.getJSONObject(0).getJSONObject("content");
                JSONArray parts = content.getJSONArray("parts");
                String text = parts.getJSONObject(0).getString("text");
                AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess(text));
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> callback.onError(e.getMessage()));
            }
        });
    }

    private static JSONObject buildBody(String prompt, String base64Payload, String mimeType) throws Exception {
        JSONObject body = new JSONObject();
        JSONArray contents = new JSONArray();
        JSONObject contentObj = new JSONObject();
        JSONArray parts = new JSONArray();

        JSONObject textPart = new JSONObject();
        textPart.put("text", prompt);
        parts.put(textPart);

        if (base64Payload != null && !base64Payload.isEmpty() && mimeType != null) {
            JSONObject inlineDataPart = new JSONObject();
            JSONObject inlineDataObj = new JSONObject();
            inlineDataObj.put("mimeType", mimeType);
            inlineDataObj.put("data", base64Payload);
            inlineDataPart.put("inlineData", inlineDataObj);
            parts.put(inlineDataPart);
        }

        contentObj.put("parts", parts);
        contents.put(contentObj);
        body.put("contents", contents);
        return body;
    }
}
