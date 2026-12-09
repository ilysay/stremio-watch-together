package com.stremiowt.android;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Statistiques anonymes, comme la version PC (src/Telemetry.cs) : un identifiant aléatoire créé à l'installation,
// l'évènement (lancement, salon rejoint, durée de séance, erreur), la version et la langue. Jamais le pseudo,
// le code du salon ni ce qui est regardé. Le serveur range la version Android à part (« android-0.1.1 »).
// Désactivables dans l'appli : un dernier signal « optout », puis plus rien.
final class Telemetry {
    static final String URL = "https://stremiowt-stats.stremiowt.workers.dev/ping";
    static final ExecutorService sender = Executors.newSingleThreadExecutor();
    static final Set<String> errorsSent = new HashSet<>();
    static Context app;

    static void init(Context c) { if (app == null) app = c.getApplicationContext(); }

    static SharedPreferences prefs() { return app.getSharedPreferences("telemetry", Context.MODE_PRIVATE); }

    static boolean enabled() { return app != null && prefs().getBoolean("enabled", true); }

    static void setEnabled(boolean on) {
        if (app == null || on == enabled()) return;
        if (!on) send("optout", 0, null);   // part avant la coupure
        prefs().edit().putBoolean("enabled", on).apply();
    }

    static String installId() {
        String id = prefs().getString("id", null);
        if (id == null || id.length() != 32) {
            id = UUID.randomUUID().toString().replace("-", "");
            prefs().edit().putString("id", id).apply();
        }
        return id;
    }

    static String version() {
        try { return app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionName; } catch (Exception e) { return "0"; }
    }

    // Une erreur n'est comptée qu'une fois par lancement de l'appli.
    static void error(String code) {
        synchronized (errorsSent) { if (!errorsSent.add(code)) return; }
        send("error", 0, code);
    }

    static void sessionEnded(long ms) {
        double m = ms / 60000.0;
        send("session", 0, m < 5 ? "0-5m" : m < 30 ? "5-30m" : m < 60 ? "30-60m" : m < 120 ? "1-2h" : m < 180 ? "2-3h" : "3h+");
    }

    static void send(String event, int size, String detail) {
        if (!enabled() && !"optout".equals(event)) return;
        final String body;
        try {
            JSONObject o = new JSONObject().put("id", installId()).put("v", version()).put("event", event)
                    .put("size", size).put("lang", Locale.getDefault().getLanguage()).put("os", "android");
            if (detail != null) o.put("detail", detail);
            body = o.toString();
        } catch (Exception e) { return; }
        sender.execute(() -> {
            try {
                byte[] b = body.getBytes(StandardCharsets.UTF_8);
                HttpURLConnection c = (HttpURLConnection) new URL(URL).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setFixedLengthStreamingMode(b.length);
                try (OutputStream out = c.getOutputStream()) { out.write(b); }
                c.getResponseCode();
                c.disconnect();
            } catch (Exception ignored) { }
        });
    }

    private Telemetry() { }
}
