package com.beriii.studyvault.ai;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class AIProviders {

    public static final String DEFAULT_PROVIDER = "gemini";

    private static final Map<String, AIProvider> REGISTRY = build();

    private AIProviders() {}

    public static AIProvider get(String id) {
        AIProvider p = REGISTRY.get(id);
        return p != null ? p : REGISTRY.get(DEFAULT_PROVIDER);
    }

    public static String[] ids() {
        return REGISTRY.keySet().toArray(new String[0]);
    }

    public static String[] displayNames() {
        String[] ids = ids();
        String[] names = new String[ids.length];
        for (int i = 0; i < ids.length; i++) names[i] = REGISTRY.get(ids[i]).displayName();
        return names;
    }

    private static Map<String, AIProvider> build() {
        Map<String, AIProvider> m = new LinkedHashMap<>();
        m.put("claude", new ClaudeProvider());
        m.put("gemini", new GeminiProvider());
        m.put("openai", new OpenAIProvider());
        m.put("deepseek", new OpenAIProvider(
                "deepseek", "DeepSeek",
                "https://api.deepseek.com",
                new String[]{"deepseek-chat", "deepseek-reasoner"},
                new String[]{"DeepSeek Chat (V3 - Recommended)", "DeepSeek Reasoner (R1)"},
                "deepseek-chat", false, false));
        m.put("xai", new OpenAIProvider(
                "xai", "xAI (Grok)",
                "https://api.x.ai/v1",
                new String[]{"grok-4", "grok-3", "grok-3-mini", "grok-2-1212"},
                new String[]{"Grok 4 (Latest)", "Grok 3", "Grok 3 Mini (Fast)", "Grok 2"},
                "grok-3", true, false));
        m.put("mistral", new OpenAIProvider(
                "mistral", "Mistral AI",
                "https://api.mistral.ai/v1",
                new String[]{"mistral-large-latest", "mistral-medium-latest", "mistral-small-latest", "codestral-latest"},
                new String[]{"Mistral Large (Most Capable)", "Mistral Medium (Balanced)", "Mistral Small (Fast)", "Codestral (Code)"},
                "mistral-medium-latest", false, false));
        m.put("groq", new OpenAIProvider(
                "groq", "Groq (Fast Inference)",
                "https://api.groq.com/openai/v1",
                new String[]{"llama-3.3-70b-versatile", "llama-3.1-8b-instant", "deepseek-r1-distill-llama-70b", "mixtral-8x7b-32768"},
                new String[]{"Llama 3.3 70B (Recommended)", "Llama 3.1 8B (Instant)", "DeepSeek R1 Distill 70B", "Mixtral 8x7B"},
                "llama-3.3-70b-versatile", false, false));
        m.put("custom", new CustomProvider());
        return Collections.unmodifiableMap(m);
    }
}
