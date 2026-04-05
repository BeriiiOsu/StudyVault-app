package com.beriii.studyvault.utils;

import android.graphics.Bitmap;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import android.util.Base64;

public class AiService {

    public interface AiCallback {
        void onSuccess(String result);
        void onError(String error);
    }

    public interface ModelsCallback {
        void onSuccess(String[] names, String[] values);
        void onError(String error);
    }

    public static void fetchAvailableModels(String apiKey, ModelsCallback callback) {
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models?key=" + apiKey);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) response.append(line.trim());

                    JSONObject root = new JSONObject(response.toString());
                    JSONArray models = root.getJSONArray("models");

                    java.util.List<String> namesList = new java.util.ArrayList<>();
                    java.util.List<String> valuesList = new java.util.ArrayList<>();

                    for (int i = 0; i < models.length(); i++) {
                        JSONObject model = models.getJSONObject(i);

                        boolean supportsGeneration = false;
                        if (model.has("supportedGenerationMethods")) {
                            JSONArray methods = model.getJSONArray("supportedGenerationMethods");
                            for (int j = 0; j < methods.length(); j++) {
                                if (methods.getString(j).equals("generateContent")) {
                                    supportsGeneration = true;
                                    break;
                                }
                            }
                        }

                        String name = model.getString("name");
                        String lowerName = name.toLowerCase();

                        boolean isTextModel = lowerName.contains("gemini") &&
                                !lowerName.contains("embedding") &&
                                !lowerName.contains("aqa") &&
                                !lowerName.contains("vision");

                        if (supportsGeneration && isTextModel) {
                            String displayName = model.optString("displayName", name);

                            String detail = "";
                            if (lowerName.contains("1.5-flash") || lowerName.contains("2.0-flash")) {
                                detail = " (Fast & Versatile - Recommended)";
                            } else if (lowerName.contains("pro")) {
                                detail = " (Most Capable & Accurate)";
                            } else if (lowerName.contains("lite") || lowerName.contains("nano")) {
                                detail = " (Lightweight & Fast)";
                            } else if (lowerName.contains("1.0") || lowerName.matches(".*gemini-pro$")) {
                                detail = " (Legacy Model)";
                            } else {
                                detail = " (Standard Model)";
                            }

                            namesList.add(displayName + detail);
                            valuesList.add(name);
                        }
                    }

                    AppExecutors.getInstance().mainThread().execute(() -> {
                        callback.onSuccess(namesList.toArray(new String[0]), valuesList.toArray(new String[0]));
                    });
                } else {
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError("HTTP " + responseCode));
                }
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> callback.onError(e.getMessage()));
            }
        });
    }

    public static void validateApiKey(String apiKey, AiCallback callback) {
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models?key=" + apiKey);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess("Valid"));
                } else {
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError("Invalid API Key (HTTP " + responseCode + ")"));
                }
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> callback.onError("Network error: " + e.getMessage()));
            }
        });
    }

    public static void generateContent(String modelName, String prompt, String base64Payload, String mimeType, AiCallback callback) {
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                String apiKey = PrefManager.getInstance().getGeminiApiKey();
                if (apiKey == null || apiKey.trim().isEmpty()) {
                    apiKey = AiConfig.GEMINI_API_KEY;
                }

                String API_URL = "https://generativelanguage.googleapis.com/v1beta/" + modelName + ":generateContent?key=" + apiKey;
                URL url = new URL(API_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                JSONObject payload = new JSONObject();
                JSONArray contents = new JSONArray();
                JSONObject contentObj = new JSONObject();
                JSONArray parts = new JSONArray();

                JSONObject textPart = new JSONObject();
                textPart.put("text", prompt);
                parts.put(textPart);

                if (base64Payload != null && !base64Payload.isEmpty()) {
                    JSONObject inlineDataPart = new JSONObject();
                    JSONObject inlineDataObj = new JSONObject();
                    inlineDataObj.put("mimeType", mimeType);
                    inlineDataObj.put("data", base64Payload);
                    inlineDataPart.put("inlineData", inlineDataObj);
                    parts.put(inlineDataPart);
                }

                contentObj.put("parts", parts);
                contents.put(contentObj);
                payload.put("contents", contents);

                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = payload.toString().getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"));
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }

                    JSONObject root = new JSONObject(response.toString());
                    JSONArray candidates = root.getJSONArray("candidates");
                    JSONObject firstCandidate = candidates.getJSONObject(0);
                    JSONObject content = firstCandidate.getJSONObject("content");
                    JSONArray responseParts = content.getJSONArray("parts");
                    String generatedText = responseParts.getJSONObject(0).getString("text");

                    AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess(generatedText));
                } else {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "utf-8"));
                    StringBuilder errResponse = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        errResponse.append(responseLine.trim());
                    }
                    String rawError = errResponse.toString();
                    String parsedError = "Unknown API Error (HTTP " + responseCode + ")";
                    try {
                        JSONObject errJson = new JSONObject(rawError);
                        if (errJson.has("error")) {
                            JSONObject errDetails = errJson.getJSONObject("error");
                            if (errDetails.has("message")) {
                                parsedError = errDetails.getString("message");
                            }
                        } else {
                            parsedError = rawError;
                        }
                    } catch (Exception parseEx) {
                        parsedError = rawError;
                    }
                    String finalError = parsedError;
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError(finalError));
                }
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> callback.onError(e.getMessage()));
            }
        });
    }
    
    public static String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream);
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP);
    }
}
