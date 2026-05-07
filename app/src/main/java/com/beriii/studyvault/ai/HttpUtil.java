package com.beriii.studyvault.ai;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

final class HttpUtil {

    private HttpUtil() {}

    static final class Response {
        final int code;
        final String body;
        Response(int code, String body) { this.code = code; this.body = body; }
        boolean ok() { return code >= 200 && code < 300; }
    }

    static Response postJson(String url, Map<String, String> headers, String body) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            if (headers != null) {
                for (Map.Entry<String, String> e : headers.entrySet()) {
                    conn.setRequestProperty(e.getKey(), e.getValue());
                }
            }
            conn.setDoOutput(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(60000);
            try (OutputStream os = conn.getOutputStream()) {
                byte[] in = body.getBytes("utf-8");
                os.write(in, 0, in.length);
            }
            int code = conn.getResponseCode();
            return new Response(code, readStream(conn, code));
        } finally {
            conn.disconnect();
        }
    }

    static Response get(String url, Map<String, String> headers) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setRequestMethod("GET");
            if (headers != null) {
                for (Map.Entry<String, String> e : headers.entrySet()) {
                    conn.setRequestProperty(e.getKey(), e.getValue());
                }
            }
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            int code = conn.getResponseCode();
            return new Response(code, readStream(conn, code));
        } finally {
            conn.disconnect();
        }
    }

    static String parseError(String rawBody, int httpCode) {
        if (rawBody == null || rawBody.isEmpty()) {
            return "HTTP " + httpCode;
        }
        try {
            JSONObject root = new JSONObject(rawBody);
            if (root.has("error")) {
                Object err = root.get("error");
                if (err instanceof JSONObject) {
                    JSONObject errObj = (JSONObject) err;
                    if (errObj.has("message")) return errObj.optString("message");
                    return errObj.toString();
                }
                return String.valueOf(err);
            }
            if (root.has("message")) return root.optString("message");
        } catch (Exception ignored) {}
        return rawBody;
    }

    private static String readStream(HttpURLConnection conn, int code) {
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(
                    code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream(),
                    "utf-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
