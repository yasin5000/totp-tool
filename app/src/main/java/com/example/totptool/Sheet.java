package com.example.totptool;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.io.*;
import java.net.*;

/** Sends text to the user's own Google Apps Script web app. */
final class Sheet {
    static boolean validUrl(String u) {
        return u.startsWith("https://script.google.com/") && u.endsWith("/exec");
    }

    static String url(Context c) { return c.getSharedPreferences("sheet", 0).getString("url", ""); }
    static int buttons(Context c) { return c.getSharedPreferences("sheet", 0).getInt("buttons", 3); }

    /** For a facebook.com/profile.php?id=... link returns only the number, else the text unchanged. */
    static String clean(String text) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "^(?:https?://)?(?:[a-z0-9-]+\\.)?facebook\\.com/profile\\.php\\?(?:[^\\s#]*&)?id=(\\d+)(?:[&#/]\\S*)?$",
                java.util.regex.Pattern.CASE_INSENSITIVE).matcher(text.trim());
        return m.matches() ? m.group(1) : text;
    }

    static String letter(int column) {
        return String.valueOf((char) ('A' + column - 1));
    }

    static void send(Context c, int column, String value) { send(c, column, value, null); }

    /** onSaved runs on the main thread only when the sheet confirmed the value. */
    static void send(Context c, int column, String value, Runnable onSaved) {
        Context app = c.getApplicationContext();
        String url = url(app);
        if (!validUrl(url)) { toast(app, "Save the sheet link in the app first"); return; }
        toast(app, "Sending to column " + letter(column) + "...");
        new Thread(() -> {
            String result;
            try {
                HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
                h.setConnectTimeout(15000);
                h.setReadTimeout(20000);
                h.setDoOutput(true);
                String body = "column=" + column + "&value=" + URLEncoder.encode(clean(value), "UTF-8");
                try (OutputStream o = h.getOutputStream()) { o.write(body.getBytes("UTF-8")); }
                try (BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"))) {
                    String line = r.readLine();
                    result = line != null && line.startsWith("OK")
                            ? "Saved in " + line.substring(2).trim()
                            : "Not saved. Check the script setup";
                }
                h.disconnect();
            } catch (IOException e) {
                result = "No reply. Check internet and the sheet";
            }
            String message = result;
            boolean ok = result.startsWith("Saved");
            new Handler(Looper.getMainLooper()).post(() -> {
                toast(app, message);
                if (ok && onSaved != null) onSaved.run();
            });
        }).start();
    }

    private static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }
}
