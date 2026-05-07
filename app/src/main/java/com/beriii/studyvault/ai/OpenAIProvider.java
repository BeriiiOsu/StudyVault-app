package com.beriii.studyvault.ai;

import com.beriii.studyvault.utils.AiService;
import com.beriii.studyvault.utils.AppExecutors;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class OpenAIProvider implements AIProvider {

    private static final String OPENAI_BASE = "https://api.openai.com/v1";

    private static final String[] DEFAULT_MODEL_VALUES = {
            "gpt-5", "gpt-5-mini", "gpt-4o", "gpt-4o-mini"
    };
    private static final String[] DEFAULT_MODEL_LABELS = {
            "GPT-5 (Most Capable)",
            "GPT-5 Mini (Balanced - Recommended)",
            "GPT-4o (Vision-Capable)",
            "GPT-4o Mini (Fast & Cheap)"
    };

    private final String id;
    private final String displayName;
    private final String defaultBaseUrl;
    private final String[] modelValues;
    private final String[] modelLabels;
    private final String defaultModel;
    private final boolean supportsImages;
    private final boolean isCustom;

    public OpenAIProvider() {
        this("openai", "OpenAI (GPT)", OPENAI_BASE,
                DEFAULT_MODEL_VALUES, DEFAULT_MODEL_LABELS, "gpt-5-mini", true, false);
    }

    public OpenAIProvider(String id, String displayName, String defaultBaseUrl,
                          String[] modelValues, String[] modelLabels,
                          String defaultModel, boolean supportsImages, boolean isCustom) {
        this.id = id;
        this.displayName = displayName;
        this.defaultBaseUrl = defaultBaseUrl;
        this.modelValues = modelValues;
        this.modelLabels = modelLabels;
        this.defaultModel = defaultModel;
        this.supportsImages = supportsImages;
        this.isCustom = isCustom;
    }

    @Override public String id() { return id; }
    @Override public String displayName() { return displayName; }
    @Override public String[] modelValues() { return modelValues == null ? new String[0] : modelValues.clone(); }
    @Override public String[] modelLabels() { return modelLabels == null ? new String[0] : modelLabels.clone(); }
    @Override public String defaultModel() { return defaultModel; }
    @Override public boolean supportsImages() { return supportsImages; }
    @Override public boolean isCustom() { return isCustom; }

    private static final String[] CHAT_EXCLUDE_SUBSTRINGS = {
            "embedding", "embed", "whisper", "tts", "dall-e",
            "babbage", "davinci", "audio", "realtime", "moderation",
            "ocr", "image", "transcribe", "search-", "rerank",
            "speech", "video"
    };

    private static boolean looksLikeChatModel(String id) {
        String low = id.toLowerCase();
        for (String bad : CHAT_EXCLUDE_SUBSTRINGS) {
            if (low.contains(bad)) return false;
        }
        return true;
    }

    @Override
    public void listModels(Config cfg, ModelsCallback callback) {
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                String url = baseFor(cfg) + "/models";
                HttpUtil.Response r = HttpUtil.get(url, headers(cfg.apiKey));
                if (!r.ok()) {
                    String msg = HttpUtil.parseError(r.body, r.code);
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError(msg));
                    return;
                }
                JSONObject root = new JSONObject(r.body);
                JSONArray data = root.optJSONArray("data");
                if (data == null) data = root.optJSONArray("models");
                if (data == null) {
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError("No models returned"));
                    return;
                }
                java.util.List<String> values = new java.util.ArrayList<>();
                java.util.List<String> labels = new java.util.ArrayList<>();
                for (int i = 0; i < data.length(); i++) {
                    JSONObject m = data.getJSONObject(i);
                    String mid = m.optString("id", "");
                    if (mid.isEmpty()) mid = m.optString("name", "");
                    if (mid.isEmpty()) continue;
                    if (!looksLikeChatModel(mid)) continue;
                    values.add(mid);
                    labels.add(mid);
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
                String url = baseFor(cfg) + "/chat/completions";
                JSONObject body = new JSONObject();
                body.put("model", cfg.model);
                body.put("max_completion_tokens", 1);
                JSONArray msgs = new JSONArray();
                JSONObject m = new JSONObject();
                m.put("role", "user");
                m.put("content", "ping");
                msgs.put(m);
                body.put("messages", msgs);

                HttpUtil.Response r = HttpUtil.postJson(url, headers(cfg.apiKey), body.toString());
                if (r.ok()) {
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess("Verified"));
                } else {
                    // Some providers reject max_completion_tokens; retry with max_tokens.
                    if (r.code == 400 && r.body != null && r.body.contains("max_completion_tokens")) {
                        body.remove("max_completion_tokens");
                        body.put("max_tokens", 1);
                        HttpUtil.Response r2 = HttpUtil.postJson(url, headers(cfg.apiKey), body.toString());
                        if (r2.ok()) {
                            AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess("Verified"));
                            return;
                        }
                        String msg = HttpUtil.parseError(r2.body, r2.code);
                        AppExecutors.getInstance().mainThread().execute(() -> callback.onError(msg));
                        return;
                    }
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
                String url = baseFor(cfg) + "/chat/completions";
                JSONObject body = new JSONObject();
                body.put("model", cfg.model);

                JSONArray msgs = new JSONArray();
                JSONObject userMsg = new JSONObject();
                userMsg.put("role", "user");

                boolean hasImage = base64Payload != null && !base64Payload.isEmpty()
                        && mimeType != null && mimeType.startsWith("image/");

                if (hasImage && supportsImages) {
                    JSONArray content = new JSONArray();
                    JSONObject txt = new JSONObject();
                    txt.put("type", "text");
                    txt.put("text", prompt);
                    content.put(txt);

                    JSONObject img = new JSONObject();
                    img.put("type", "image_url");
                    JSONObject imgUrl = new JSONObject();
                    imgUrl.put("url", "data:" + mimeType + ";base64," + base64Payload);
                    img.put("image_url", imgUrl);
                    content.put(img);

                    userMsg.put("content", content);
                } else {
                    String fullPrompt = prompt;
                    if (base64Payload != null && !base64Payload.isEmpty() && !hasImage) {
                        fullPrompt += "\n\n[Note: a binary attachment was provided but this provider/model "
                                + "cannot process it. Use only the text above.]";
                    }
                    userMsg.put("content", fullPrompt);
                }
                msgs.put(userMsg);
                body.put("messages", msgs);

                HttpUtil.Response r = HttpUtil.postJson(url, headers(cfg.apiKey), body.toString());
                if (!r.ok()) {
                    String msg = HttpUtil.parseError(r.body, r.code);
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError(msg));
                    return;
                }
                JSONObject root = new JSONObject(r.body);
                JSONArray choices = root.getJSONArray("choices");
                JSONObject first = choices.getJSONObject(0);
                JSONObject message = first.getJSONObject("message");
                String text = message.optString("content", "");
                AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess(text));
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> callback.onError(e.getMessage()));
            }
        });
    }

    private String baseFor(Config cfg) {
        String b = (cfg.baseUrl != null && !cfg.baseUrl.trim().isEmpty()) ? cfg.baseUrl.trim() : defaultBaseUrl;
        if (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        return b;
    }

    private static Map<String, String> headers(String apiKey) {
        Map<String, String> h = new HashMap<>();
        h.put("Authorization", "Bearer " + apiKey);
        return h;
    }
}
