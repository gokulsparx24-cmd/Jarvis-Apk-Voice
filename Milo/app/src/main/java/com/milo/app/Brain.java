package com.milo.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.*;
import java.net.*;
import java.util.Scanner;
import org.json.*;

/** Asks Gemini what a sentence means. Call from a background thread. */
class Brain {
    static final String MODEL = "gemini-flash-latest";
    static final String RULES = "You are Milo, a phone voice assistant. Reply only with JSON having keys "
            + "type, target, message, reply. type is open (target = app name), send (target = contact name, "
            + "message = text for WhatsApp), play (target = app name, message = title), time, or chat. "
            + "For chat, or anything you cannot do, put a short spoken answer in reply. "
            + "Never invent a contact or message. The user said: ";

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("milo", 0); }

    static Command think(String key, String text) throws Exception {
        URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent");
        HttpURLConnection h = (HttpURLConnection) url.openConnection();
        h.setConnectTimeout(10000);
        h.setReadTimeout(20000);
        h.setDoOutput(true);
        h.setRequestProperty("Content-Type", "application/json");
        h.setRequestProperty("x-goog-api-key", key);
        JSONObject body = new JSONObject()
                .put("contents", new JSONArray().put(new JSONObject()
                        .put("parts", new JSONArray().put(new JSONObject().put("text", RULES + text)))))
                .put("generationConfig", new JSONObject().put("responseMimeType", "application/json"));
        try (OutputStream o = h.getOutputStream()) { o.write(body.toString().getBytes("UTF-8")); }
        if (h.getResponseCode() != 200)
            return new Command("chat", "", "AI error " + h.getResponseCode());
        try (Scanner s = new Scanner(h.getInputStream(), "UTF-8").useDelimiter("\\A")) {
            JSONObject r = new JSONObject(new JSONObject(s.next()).getJSONArray("candidates")
                    .getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text"));
            String type = r.optString("type");
            return new Command(type, r.optString("target"),
                    r.optString(type.equals("chat") ? "reply" : "message"));
        }
    }
}
