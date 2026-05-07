package com.beriii.studyvault.ai;

import com.beriii.studyvault.utils.AiService;
import com.beriii.studyvault.utils.AppExecutors;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class ClaudeProvider implements AIProvider {

    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    private static final String API_VERSION = "2023-06-01";

    private static final String[] MODEL_VALUES = {
            "claude-opus-4-6",
            "claude-sonnet-4-6",
            "claude-haiku-4-5-20251001"
    };
    private static final String[] MODEL_LABELS = {
            "Claude Opus 4.6 (Most Capable)",
            "Claude Sonnet 4.6 (Balanced - Recommended)",
            "Claude Haiku 4.5 (Fast & Cheap)"
    };

    @Override public String id() { return "claude"; }
    @Override public String displayName() { return "Anthropic Claude"; }
    @Override public String[] modelValues() { return MODEL_VALUES.clone(); }
    @Override public String[] modelLabels() { return MODEL_LABELS.clone(); }
    @Override public String defaultModel() { return "claude-sonnet-4-6"; }
    @Override public boolean supportsImages() { return true; }
    @Override public boolean isCustom() { return false; }

    @Override
    public void listModels(Config cfg, ModelsCallback callback) {
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                HttpUtil.Response r = HttpUtil.get(
                        "https://api.anthropic.com/v1/models?limit=100",
                        headers(cfg.apiKey));
                if (!r.ok()) {
                    String msg = HttpUtil.parseError(r.body, r.code);
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError(msg));
                    return;
                }
                JSONObject root = new JSONObject(r.body);
                JSONArray data = root.getJSONArray("data");
                java.util.List<String> values = new java.util.ArrayList<>();
                java.util.List<String> labels = new java.util.ArrayList<>();
                for (int i = 0; i < data.length(); i++) {
                    JSONObject m = data.getJSONObject(i);
                    String id = m.optString("id", "");
                    if (id.isEmpty()) continue;
                    String label = m.optString("display_name", id);
                    values.add(id);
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
                JSONObject body = new JSONObject();
                body.put("model", cfg.model);
                body.put("max_tokens", 1);
                JSONArray messages = new JSONArray();
                JSONObject msg = new JSONObject();
                msg.put("role", "user");
                msg.put("content", "ping");
                messages.put(msg);
                body.put("messages", messages);

                HttpUtil.Response r = HttpUtil.postJson(API_URL, headers(cfg.apiKey), body.toString());
                deliver(r, callback, "Verified");
            } catch (Exception e) {
                deliverError(callback, "Network error: " + e.getMessage());
            }
        });
    }

    @Override
    public void generateContent(Config cfg, String prompt, String base64Payload,
                                String mimeType, AiService.AiCallback callback) {
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("model", cfg.model);
                body.put("max_tokens", 4096);

                JSONArray messages = new JSONArray();
                JSONObject msg = new JSONObject();
                msg.put("role", "user");

                JSONArray content = new JSONArray();
                JSONObject textBlock = new JSONObject();
                textBlock.put("type", "text");
                textBlock.put("text", prompt);
                content.put(textBlock);

                if (base64Payload != null && !base64Payload.isEmpty()
                        && mimeType != null && mimeType.startsWith("image/")) {
                    JSONObject imgBlock = new JSONObject();
                    imgBlock.put("type", "image");
                    JSONObject source = new JSONObject();
                    source.put("type", "base64");
                    source.put("media_type", mimeType);
                    source.put("data", base64Payload);
                    imgBlock.put("source", source);
                    content.put(imgBlock);
                } else if (base64Payload != null && !base64Payload.isEmpty()
                        && "application/pdf".equals(mimeType)) {
                    JSONObject docBlock = new JSONObject();
                    docBlock.put("type", "document");
                    JSONObject source = new JSONObject();
                    source.put("type", "base64");
                    source.put("media_type", "application/pdf");
                    source.put("data", base64Payload);
                    docBlock.put("source", source);
                    content.put(docBlock);
                }

                msg.put("content", content);
                messages.put(msg);
                body.put("messages", messages);

                HttpUtil.Response r = HttpUtil.postJson(API_URL, headers(cfg.apiKey), body.toString());
                if (!r.ok()) {
                    deliverError(callback, HttpUtil.parseError(r.body, r.code));
                    return;
                }
                JSONObject root = new JSONObject(r.body);
                JSONArray parts = root.getJSONArray("content");
                StringBuilder out = new StringBuilder();
                for (int i = 0; i < parts.length(); i++) {
                    JSONObject p = parts.getJSONObject(i);
                    if ("text".equals(p.optString("type"))) out.append(p.optString("text"));
                }
                final String text = out.toString();
                AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess(text));
            } catch (Exception e) {
                deliverError(callback, e.getMessage());
            }
        });
    }

    private static Map<String, String> headers(String apiKey) {
        Map<String, String> h = new HashMap<>();
        h.put("x-api-key", apiKey);
        h.put("anthropic-version", API_VERSION);
        return h;
    }

    private static void deliver(HttpUtil.Response r, AiService.AiCallback cb, String okMsg) {
        if (r.ok()) {
            AppExecutors.getInstance().mainThread().execute(() -> cb.onSuccess(okMsg));
        } else {
            String msg = HttpUtil.parseError(r.body, r.code);
            AppExecutors.getInstance().mainThread().execute(() -> cb.onError(msg));
        }
    }

    private static void deliverError(AiService.AiCallback cb, String msg) {
        AppExecutors.getInstance().mainThread().execute(() -> cb.onError(msg));
    }
}
