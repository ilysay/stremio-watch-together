package com.stremiowt.android;

import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Connexion à un salon StremioWT, comme la version PC (src/Network/Relay.cs côté hôte, Session.Listen côté invité) :
// long polling « GET /r/SALON/poll », envoi « POST /r/SALON/send ». Les messages arrivent sur le fil principal.
public class Room {
    public interface Events {
        void onMessage(JSONObject msg);
        void onStatus(String text, boolean connected, boolean fatal);   // fatal : inutile de réessayer
    }

    static final String PROTOCOL = "3.6";                  // Program.ProtocolVersion de la version PC
    static final String SHORT_SERVER = "https://stremiowt-stats.stremiowt.workers.dev/room/";
    // Mêmes adresses acceptées que la version PC (Invite.ShortTarget) : tunnel Cloudflare ou réseau local.
    static final Pattern TARGET = Pattern.compile("^(https://[a-z0-9-]{3,80}\\.trycloudflare\\.com|http://(10\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}|192\\.168\\.\\d{1,3}\\.\\d{1,3}|172\\.(1[6-9]|2\\d|3[01])\\.\\d{1,3}\\.\\d{1,3}):\\d{1,5})$");

    final String id = UUID.randomUUID().toString().replace("-", "");
    final Handler main = new Handler(Looper.getMainLooper());
    final ExecutorService sender = Executors.newSingleThreadExecutor();
    final Events events;
    final String name;
    String server, room;
    volatile boolean running;

    public Room(String name, Events events) {
        this.name = name;
        this.events = events;
    }

    // Code court (« K7MQ2X9F ») ou long (« WT-… », lien d'invitation compris) → adresse du relais et salon.
    static String[] resolve(String text) throws Exception {
        String t = text == null ? "" : text.trim();
        Matcher lng = Pattern.compile("WT-([A-Za-z0-9_-]{8,})").matcher(t);
        if (lng.find() && lng.group(1).length() > 12) {
            String b64 = lng.group(1).replace('-', '+').replace('_', '/');
            while (b64.length() % 4 != 0) b64 += "=";
            JSONObject o = new JSONObject(new String(Base64.decode(b64, Base64.DEFAULT), StandardCharsets.UTF_8));
            return check(o.optString("s").replaceAll("/+$", ""), o.optString("r"));
        }
        Matcher shrt = Pattern.compile("^(?:WT-?)?([0-9A-Za-z]{4})[-\\s]?([0-9A-Za-z]{4})$", Pattern.CASE_INSENSITIVE).matcher(t.replaceAll(".*#", ""));
        if (!shrt.find()) throw new Exception(T.t("Code invalide : 8 caractères (K7MQ2X9F) ou code WT-…", "Invalid code: 8 characters (K7MQ2X9F) or a WT-… code"));
        String code = (shrt.group(1) + shrt.group(2)).toUpperCase();
        HttpURLConnection c = (HttpURLConnection) new URL(SHORT_SERVER + code).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        int status = c.getResponseCode();
        if (status == 404) throw new Exception(T.f("Aucun salon ne correspond au code %s. Vérifie-le.", "No room matches the code %s. Check it.", code));
        if (status != 200) throw new Exception(T.t("Impossible de vérifier ce code pour le moment.", "Can't check this code right now."));
        JSONObject o = new JSONObject(read(c.getInputStream()));
        return check(o.optString("s"), o.optString("r"));
    }

    static String[] check(String server, String room) throws Exception {
        if (!TARGET.matcher(server).matches() || !room.matches("^[0-9A-Fa-f]{6}$")) throw new Exception(T.t("Adresse de salon refusée.", "Room address refused."));
        return new String[] { server, room.toUpperCase() };
    }

    public void join(final String code) {
        running = true;
        new Thread(() -> {
            try {
                String[] target = resolve(code);
                server = target[0];
                room = target[1];
                status(T.t("Connexion au salon…", "Joining the room…"), false, false);
                listen();
            } catch (Exception e) {
                running = false;
                String why = e.getMessage();
                status(why == null || e instanceof java.io.IOException ? T.t("Impossible de vérifier ce code pour le moment.", "Can't check this code right now.") : why, false, true);
            }
        }, "wt-room").start();
    }

    public void leave() {
        running = false;
    }

    // Long polling : le relais répond dès qu'il y a des messages, ou au bout de 25 s sans rien.
    void listen() {
        boolean connected = false;
        int failures = 0;
        while (running) {
            try {
                URL url = new URL(server + "/r/" + room + "/poll?id=" + id + "&name=" + URLEncoder.encode(name, "UTF-8") + "&v=" + PROTOCOL);
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(40000);
                int status = c.getResponseCode();
                if (status == 409) { Telemetry.error("version"); status(T.t("L'hôte n'a pas la même version de StremioWT : il faut la 4.1 ou plus récente des deux côtés.", "The host has a different StremioWT version: both sides need 4.1 or newer."), false, true); running = false; return; }
                if (status == 403) { Telemetry.error("room-full"); status(T.t("Ce salon est plein (20 personnes maximum).", "This room is full (20 people max)."), false, true); running = false; return; }
                if (status != 200) throw new Exception("HTTP " + status);
                JSONArray list = new JSONArray(read(c.getInputStream()));
                failures = 0;
                if (!connected) { connected = true; status(T.t("Connecté au salon", "Connected to the room"), true, false); }
                for (int i = 0; i < list.length(); i++) {
                    final JSONObject m = list.getJSONObject(i);
                    m.put("receivedAt", android.os.SystemClock.elapsedRealtime());
                    main.post(() -> events.onMessage(m));
                }
            } catch (Exception e) {
                if (!running) break;
                SyncService.log("poll : " + e);
                if (connected) { connected = false; status(T.t("Connexion perdue, nouvel essai…", "Connection lost, retrying…"), false, false); }
                if (++failures == 6) Telemetry.error("room-unreachable");
                if (failures == 6) status(T.t("Impossible de joindre le salon (l'hôte est-il lancé ?), nouvel essai…", "Can't reach the room (is the host running?), retrying…"), false, false);
                try { Thread.sleep(1500); } catch (InterruptedException ignored) { }
            }
        }
    }

    // Envoi dans l'ordre, sans bloquer le fil principal.
    public void send(final JSONObject msg) {
        if (server == null) return;
        sender.execute(() -> {
            try {
                byte[] body = msg.toString().getBytes(StandardCharsets.UTF_8);
                HttpURLConnection c = (HttpURLConnection) new URL(server + "/r/" + room + "/send?id=" + id).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setFixedLengthStreamingMode(body.length);
                try (OutputStream o = c.getOutputStream()) { o.write(body); }
                c.getResponseCode();
                c.disconnect();
            } catch (Exception e) {
                SyncService.log("envoi : " + e);
            }
        });
    }

    void status(final String text, final boolean connected, final boolean fatal) {
        main.post(() -> events.onStatus(text, connected, fatal));
    }

    static String read(InputStream in) throws Exception {
        if (in == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        in.close();
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
