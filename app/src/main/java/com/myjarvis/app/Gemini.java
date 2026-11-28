package com.myjarvis.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Google Gemini API (user ki apni key). Network sirf yahan aur Weather mein. */
final class Gemini {
    static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    private static final String[] FALLBACKS = {DEFAULT_MODEL, "gemini-3.1-flash-lite", "gemini-3.6-flash"};

    private Gemini() {
    }

    interface Callback {
        void result(String text, String error);
    }

    static boolean ready(Context c) {
        return !Prefs.apiKey(c).isEmpty();
    }

    static void ask(Context c, String system, JSONArray contents, Callback callback) {
        String key = Prefs.apiKey(c);
        String chosen = Prefs.text(c, "model", DEFAULT_MODEL).trim();
        new Thread(() -> {
            LinkedHashSet<String> models = new LinkedHashSet<>();
            if (!chosen.isEmpty()) models.add(chosen);
            for (String m : FALLBACKS) models.add(m);
            String error = "AI से जवाब नहीं मिला।";
            for (String model : new ArrayList<>(models)) {
                try {
                    JSONObject body = new JSONObject()
                            .put("systemInstruction", new JSONObject().put("parts",
                                    new JSONArray().put(new JSONObject().put("text", system))))
                            .put("contents", contents)
                            .put("generationConfig", new JSONObject().put("responseMimeType", "application/json"));
                    String[] response = post(
                            "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent",
                            key, body.toString());
                    int status = Integer.parseInt(response[0]);
                    if (status == 200) {
                        String text = textOf(new JSONObject(response[1]));
                        Bus.MAIN.post(() -> callback.result(text, text.isEmpty() ? "AI ने खाली जवाब दिया।" : null));
                        return;
                    }
                    error = status == 400 || status == 401 || status == 403
                            ? "AI key सही नहीं लग रही। Settings में जाँचिए। (" + status + ")"
                            : status == 429 ? "AI की मुफ़्त सीमा अभी पूरी हो गई है। थोड़ी देर बाद कोशिश कीजिए।"
                            : "AI server से error " + status + " आया।";
                    if (status != 404 && status != 429 && status < 500) break;
                } catch (IOException e) {
                    error = "इंटरनेट से जुड़ नहीं पाई।";
                    break;
                } catch (JSONException | NumberFormatException e) {
                    error = "AI का जवाब समझ नहीं आया।";
                }
            }
            String message = error;
            Bus.MAIN.post(() -> callback.result(null, message));
        }).start();
    }

    private static String[] post(String url, String key, String body) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(30000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("x-goog-api-key", key);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
            int status = connection.getResponseCode();
            InputStream in = status < 400 ? connection.getInputStream() : connection.getErrorStream();
            return new String[]{String.valueOf(status), in == null ? "" : read(in)};
        } finally {
            connection.disconnect();
        }
    }

    static String read(InputStream in) throws IOException {
        try (InputStream stream = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = stream.read(buffer)) > 0) out.write(buffer, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String textOf(JSONObject response) {
        JSONArray candidates = response.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) return "";
        JSONObject content = candidates.optJSONObject(0).optJSONObject("content");
        if (content == null) return "";
        JSONArray parts = content.optJSONArray("parts");
        StringBuilder text = new StringBuilder();
        for (int i = 0; parts != null && i < parts.length(); i++) {
            JSONObject part = parts.optJSONObject(i);
            if (part != null && !part.optBoolean("thought")) text.append(part.optString("text"));
        }
        return text.toString().trim();
    }

    /** Jawab mein se JSON object nikaalo (kabhi ``` ke andar aata hai). */
    static JSONObject json(String text) {
        if (text == null) return null;
        int from = text.indexOf('{');
        int to = text.lastIndexOf('}');
        if (from < 0 || to <= from) return null;
        try {
            return new JSONObject(text.substring(from, to + 1));
        } catch (JSONException e) {
            return null;
        }
    }

    static JSONObject turn(boolean user, String text) {
        try {
            return new JSONObject().put("role", user ? "user" : "model")
                    .put("parts", new JSONArray().put(new JSONObject().put("text", text)));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    static List<String> strings(JSONArray array) {
        List<String> list = new ArrayList<>();
        for (int i = 0; array != null && i < array.length(); i++) {
            String s = array.optString(i).trim();
            if (!s.isEmpty()) list.add(s);
        }
        return list;
    }
}
