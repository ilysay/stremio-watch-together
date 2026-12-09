package com.stremiowt.android;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

// Salon StremioWT + appli Stremio du téléphone, synchronisés par la session média de Stremio.
// Même rôle que inject.js et Session côté PC : appliquer ce que fait le salon (pause, lecture, déplacement, synchro
// régulière de l'hôte, attente des membres qui chargent, nouvelle vidéo) et envoyer ce que fait la personne.
//
// Stremio Android ne change pas d'état d'un coup : un déplacement passe par une pause et un chargement, une reprise
// par un chargement. On n'envoie donc au salon qu'un état stabilisé (rien de neuf pendant SETTLE_MS), comparé
// à ce qu'on avait demandé soi-même (« expect ») pour ne jamais renvoyer l'effet de nos propres ordres.
public class SyncService extends Service implements Room.Events {
    static final String TAG = "StremioWT";
    static final String STREMIO = "com.stremio.one";
    static final String ACTION_LEAVE = "com.stremiowt.android.LEAVE";
    static final long SETTLE_MS = 1200;        // état de Stremio considéré stable après ce délai sans changement
    static final long EXPECT_MS = 8000;        // le temps laissé à Stremio pour appliquer un ordre du salon
    static final long JUMP_MS = 3000;          // au-delà, un écart de position est un déplacement de la personne
    static final long BUFFER_MS = 1500;        // chargement signalé au salon s'il dure plus que ça
    static final long SEEK_EPS_FORCED = 1000, SEEK_EPS_SYNC = 2500, SEEK_EPS_EXACT = 600;

    // L'écran suit l'état du service par ceci.
    static SyncService current;
    static Runnable onChange;
    static final List<String[]> feed = new ArrayList<>();   // { auteur (vide = info), texte }
    static String lastError;
    static final List<String> journal = new ArrayList<>();  // journal technique (« Copier le journal »)

    // Écrit dans le journal Android et dans le journal copiable (200 lignes au plus).
    static void log(String text) {
        log(text);
        String line = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.ROOT).format(new java.util.Date()) + " " + text;
        synchronized (journal) {
            journal.add(line);
            while (journal.size() > 200) journal.remove(0);
        }
    }                                // dernier échec définitif, montré sous le formulaire

    final Handler main = new Handler(Looper.getMainLooper());
    Room room;
    String name = "Android";
    String status = "";
    boolean connected, failed;
    long connectedSince;          // début de la séance (pour sa durée, statistiques anonymes)
    List<String> members = new ArrayList<>();

    MediaController stremio;

    // État stable connu (le dernier envoyé au salon ou reçu de lui) : pause ou lecture, position, à quel moment.
    static final class Snap {
        final boolean paused; final long pos, at;
        Snap(boolean paused, long pos, long at) { this.paused = paused; this.pos = pos; this.at = at; }
        long now(long t) { return paused ? pos : pos + (t - at); }
    }
    Snap base;                  // ce que le salon croit de nous
    Snap expect;                // ce qu'on vient de demander à Stremio
    long expectUntil;
    Snap roomState;             // l'état du salon d'après le dernier message (pour le mode admin)
    String videoKey;            // vidéo du salon, « #/player/<type>/<id>/<vidéo> » (comme videoKey dans inject.js)
    boolean opening;            // nouvelle vidéo lancée : on attend que Stremio la joue
    boolean roomWaiting;        // l'hôte fait attendre le salon pendant qu'un membre charge
    boolean adminOn;            // seul l'hôte contrôle la lecture
    boolean bufferSent;
    long bufferingSince;
    long tolerance = SEEK_EPS_SYNC, toleranceUntil;   // déplacements de Stremio imprécis (images clés)
    JSONObject pending;         // ordre reçu quand Stremio ne jouait rien encore

    // ---- Service ----

    @Override
    public void onCreate() {
        super.onCreate();
        Telemetry.init(this);
        current = this;
        startForeground(1, notification(T.t("Connexion au salon…", "Joining the room…")));
        MediaSessionManager m = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        try {
            ComponentName listener = new ComponentName(this, Listener.class);
            m.addOnActiveSessionsChangedListener(this::onSessions, listener, main);
            onSessions(m.getActiveSessions(listener));
        } catch (SecurityException e) {
            info(T.t("Accès aux notifications refusé : impossible de piloter Stremio.", "Notification access denied: can't control Stremio."));
        }
    }

    Notification notification(String text) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel("room", T.t("Salon", "Room"), NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, "room");
        } else b = new Notification.Builder(this);
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent leave = PendingIntent.getService(this, 1, new Intent(this, SyncService.class).setAction(ACTION_LEAVE), PendingIntent.FLAG_UPDATE_CURRENT);
        return b.setContentTitle("Stremio Watch Together").setContentText(text).setSmallIcon(R.drawable.ic_notif)
                .setContentIntent(open).setOngoing(true)
                .addAction(new Notification.Action.Builder(null, T.t("Quitter le salon", "Leave the room"), leave).build()).build();
    }

    void showNotification(String text) {
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, notification(text));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_LEAVE.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        String code = intent == null ? null : intent.getStringExtra("code");
        if (intent != null && intent.getStringExtra("name") != null) name = intent.getStringExtra("name");
        if (code != null) {
            if (room != null) room.leave();
            connected = false;
            failed = false;
            members = new ArrayList<>();
            videoKey = null; opening = false; roomWaiting = false; adminOn = false; base = null; expect = null; pending = null;
            room = new Room(name, this);
            room.join(code);
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (connectedSince > 0) Telemetry.sessionEnded(SystemClock.elapsedRealtime() - connectedSince);
        if (room != null) room.leave();
        if (stremio != null) stremio.unregisterCallback(callback);
        main.removeCallbacksAndMessages(null);
        current = null;
        changed();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    // ---- Stremio ----

    void onSessions(List<MediaController> list) {
        MediaController found = null;
        if (list != null) for (MediaController c : list) if (STREMIO.equals(c.getPackageName())) found = c;
        if (found == null) {
            if (stremio != null) { stremio.unregisterCallback(callback); stremio = null; base = null; changed(); }
            return;
        }
        if (stremio != null && stremio.getSessionToken().equals(found.getSessionToken())) return;
        if (stremio != null) stremio.unregisterCallback(callback);
        stremio = found;
        stremio.registerCallback(callback, main);
        base = null;
        log("lecteur Stremio : " + title());
        settleLater();
    }

    // Classe imbriquée statique (pas de classe interne ni anonyme : d8 8.2 plante sur celles de javac 21).
    final MediaController.Callback callback = new StremioCallback(this);

    static final class StremioCallback extends MediaController.Callback {
        final SyncService sv;
        StremioCallback(SyncService sv) { this.sv = sv; }
        @Override public void onPlaybackStateChanged(PlaybackState state) { sv.settleLater(); }
        @Override public void onMetadataChanged(MediaMetadata metadata) { sv.changed(); }
        @Override public void onSessionDestroyed() { sv.stremio = null; sv.base = null; sv.changed(); }
    }

    String title() {
        MediaMetadata md = stremio == null ? null : stremio.getMetadata();
        CharSequence t = md == null ? null : md.getDescription().getTitle();
        return t == null ? "" : t.toString();
    }

    PlaybackState state() { return stremio == null ? null : stremio.getPlaybackState(); }

    static boolean ready(PlaybackState s) {
        return s != null && (s.getState() == PlaybackState.STATE_PLAYING || s.getState() == PlaybackState.STATE_PAUSED);
    }

    static boolean playing(PlaybackState s) { return s != null && s.getState() == PlaybackState.STATE_PLAYING; }

    // Position actuelle : la dernière donnée par Stremio, plus le temps écoulé depuis si la vidéo joue.
    static long position(PlaybackState s) {
        if (s == null) return -1;
        long pos = s.getPosition();
        if (s.getState() == PlaybackState.STATE_PLAYING)
            pos += (long) ((SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
        return pos;
    }

    final Runnable settle = this::onSettled;

    // Chaque changement relance l'attente : on ne regarde l'état qu'une fois Stremio stable.
    void settleLater() {
        changed();
        PlaybackState s = state();
        long now = SystemClock.elapsedRealtime();
        if (s != null && s.getState() == PlaybackState.STATE_BUFFERING) { if (bufferingSince == 0) bufferingSince = now; }
        else bufferingSince = 0;
        main.removeCallbacks(settle);
        main.postDelayed(settle, s != null && s.getState() == PlaybackState.STATE_BUFFERING ? BUFFER_MS : SETTLE_MS);
    }

    void onSettled() {
        PlaybackState s = state();
        if (s == null || room == null || !connected) return;
        long now = SystemClock.elapsedRealtime();

        // Chargement qui dure : le salon attend (comme pour un membre PC dont la vidéo charge).
        if (s.getState() == PlaybackState.STATE_BUFFERING) {
            if (!bufferSent) { bufferSent = true; send(msg("buffer").with("on", true).with("progress", 0)); }
            return;
        }
        if (!ready(s)) return;
        boolean paused = !playing(s);
        long pos = position(s);
        if (bufferSent) { bufferSent = false; send(msg("buffer").with("on", false).with("time", pos)); }

        // Nouvelle vidéo prête : l'hôte attend ce signal pour repartir avec tout le monde, et renvoie sa position.
        if (opening) {
            opening = false;
            base = new Snap(paused, pos, now);
            expect = null;
            send(msg("need-sync"));
            info(T.t("Vidéo prête, synchro avec le salon…", "Video ready, syncing with the room…"));
            return;
        }
        if (pending != null) { JSONObject p = pending; pending = null; onMessage(p); return; }

        // Effet d'un ordre du salon : Stremio a fait ce qu'on lui a demandé (à l'imprécision des déplacements près).
        if (expect != null) {
            long slack = Math.max(SEEK_EPS_SYNC, Math.min(15000, tolerance + 2000));
            if (paused == expect.paused && Math.abs(pos - expect.now(now)) <= slack) {
                long miss = Math.abs(pos - expect.now(now));
                if (miss > SEEK_EPS_SYNC) { tolerance = Math.min(12000, miss + 1500); toleranceUntil = now + 60000; }
                expect = null;
                base = new Snap(paused, pos, now);
                return;
            }
            if (now < expectUntil) { main.postDelayed(settle, SETTLE_MS); return; }
            expect = null;   // Stremio n'a pas suivi, ou la personne a agi entre-temps : traité comme son geste
        }
        if (base == null) { base = new Snap(paused, pos, now); return; }
        if (roomWaiting) { base = new Snap(paused, pos, now); return; }

        boolean jumped = Math.abs(pos - base.now(now)) > JUMP_MS;
        if (!jumped && paused == base.paused) { base = new Snap(paused, pos, now); return; }

        // Geste de la personne sur le téléphone.
        if (adminOn && roomState != null) {
            info(T.t("L'hôte contrôle la lecture : retour à sa position.", "The host controls playback: back to their position."));
            apply(roomState.paused, roomState.now(now), SEEK_EPS_FORCED);
            return;
        }
        if (jumped) send(msg("seek").with("time", pos).with("paused", paused));
        else send(msg(paused ? "pause" : "play").with("time", pos));
        log((jumped ? "déplacement" : paused ? "pause" : "lecture") + " (moi) à " + fmt(pos));
        base = new Snap(paused, pos, now);
        roomState = base;
    }

    // Met Stremio dans l'état du salon : position (si l'écart dépasse eps), puis lecture ou pause.
    void apply(boolean paused, long target, long eps) {
        PlaybackState s = state();
        long now = SystemClock.elapsedRealtime();
        roomState = new Snap(paused, target, now);
        if (!ready(s)) return;
        long pos = position(s);
        if (now < toleranceUntil) eps = Math.max(eps, tolerance);
        // Déjà demandé à l'instant (une pause suivie de la synchro de l'hôte, par exemple) : Stremio n'a pas encore
        // mis sa position à jour, on ne redemande pas le même déplacement.
        if (expect != null && now < expectUntil && expect.paused == paused && Math.abs(expect.now(now) - target) <= Math.max(eps, SEEK_EPS_SYNC)) return;
        MediaController.TransportControls t = stremio.getTransportControls();
        boolean move = Math.abs(pos - target) > eps, toggle = paused == playing(s);
        if (!move && !toggle) { if (expect == null) base = new Snap(paused, pos, now); return; }
        expect = new Snap(paused, move ? target : pos, now);
        expectUntil = now + EXPECT_MS;
        base = expect;
        if (move) t.seekTo(Math.max(0, target));
        if (paused && playing(s)) t.pause();
        else if (!paused && !playing(s)) t.play();
        log("appliqué : " + (paused ? "pause" : "lecture") + " à " + fmt(target) + (move ? " (depuis " + fmt(pos) + ")" : ""));
    }

    // ---- Salon ----

    @Override
    public void onStatus(String text, boolean isConnected, boolean fatal) {
        boolean first = isConnected && !connected;
        // Première connexion à ce salon : un « join » (comme un invité PC), et le début de la séance.
        if (first && connectedSince == 0) { connectedSince = SystemClock.elapsedRealtime(); Telemetry.send("join", 0, null); }
        status = text;
        connected = isConnected;
        failed = fatal;
        if (fatal) lastError = text;
        showNotification(isConnected ? T.t("Synchro du salon en cours", "Room sync is on") : text);
        changed();
        // À l'arrivée : si une vidéo joue déjà, on demande la position de l'hôte.
        if (first && ready(state())) send(msg("need-sync"));
        if (fatal) stopSelf();
    }

    @Override
    public void onMessage(JSONObject m) {
        String type = m.optString("type");
        String from = m.optString("from", "?");
        long late = SystemClock.elapsedRealtime() - m.optLong("receivedAt", SystemClock.elapsedRealtime());
        switch (type) {
            case "presence": {
                JSONArray a = m.optJSONArray("members");
                members = new ArrayList<>();
                if (a != null) for (int i = 0; i < a.length(); i++) members.add(a.optString(i));
                String who = m.optString("who");
                if (!who.equals(name)) info("join".equals(m.optString("event")) ? T.f("%s a rejoint le salon", "%s joined the room", who) : T.f("%s est parti", "%s left", who));
                changed();
                return;
            }
            case "chat": {
                String text = m.optString("text", "").trim();
                if (text.isEmpty() && m.optString("gif", "").startsWith("https://")) text = "GIF";
                if (!text.isEmpty()) post(from, text.length() > 300 ? text.substring(0, 300) : text);
                return;
            }
            case "admin":
                adminOn = m.optBoolean("on");
                info(adminOn ? T.t("L'hôte contrôle maintenant la lecture", "The host now controls playback")
                        : T.t("Tout le monde peut de nouveau contrôler la lecture", "Everyone can control playback again"));
                return;
            case "open":
                openVideo(m.optString("hash", null), m.optString("v5", null), from);
                return;
            case "roulette-open": {
                String id = m.optString("id");
                if (id.matches("^tt\\d{1,10}$")) openVideo("#/player/movie/" + id + "/" + id, null, T.t("La roulette", "The roulette"));
                return;
            }
            case "wait": {
                JSONArray names = m.optJSONArray("names");
                boolean me = false;
                if (names != null) for (int i = 0; i < names.length(); i++) me |= name.equals(names.optString(i));
                if (me) return;   // c'est nous qu'on attend : on continue de charger
                if (!roomWaiting) info(T.t("En attente d'un membre qui charge…", "Waiting for someone who is loading…"));
                roomWaiting = true;
                PlaybackState s = state();
                if (playing(s)) apply(true, position(s), Long.MAX_VALUE);
                return;
            }
            case "go": {
                roomWaiting = false;
                if (!sameVideo(m.optString("hash", null))) return;
                boolean paused = m.optBoolean("paused");
                apply(paused, m.optLong("time") + (paused ? 0 : late), m.optBoolean("exact") ? SEEK_EPS_EXACT : SEEK_EPS_FORCED);
                return;
            }
            case "play": case "pause": case "seek": case "sync": {
                boolean sync = "sync".equals(type), force = m.optBoolean("force");
                String hash = m.optString("hash", null);
                if (hash != null && hash.startsWith("#/player/")) {
                    String key = key(hash);
                    if (videoKey == null && !opening && !ready(state())) { openVideo(hash, m.optString("v5", null), from); return; }
                    // L'hôte regarde autre chose : sa synchro régulière ne fait rien, un ordre explicite ouvre sa vidéo.
                    if (videoKey != null && !key.equals(videoKey)) {
                        if (sync && !force) return;
                        openVideo(hash, m.optString("v5", null), from);
                        return;
                    }
                    videoKey = key;
                }
                if (opening || (roomWaiting && sync)) return;
                if (!ready(state())) { pending = m; return; }
                boolean paused = "pause".equals(type) || (!"play".equals(type) && m.optBoolean("paused"));
                if (!sync) info("play".equals(type) ? T.f("%s a repris la lecture", "%s resumed", from)
                        : "pause".equals(type) ? T.f("%s a mis pause", "%s paused", from)
                        : T.f("%s est allé à %s", "%s jumped to %s", from, fmt(m.optLong("time"))));
                apply(paused, m.optLong("time") + (paused ? 0 : late), sync && !force ? SEEK_EPS_SYNC : SEEK_EPS_FORCED);
                return;
            }
            default:
        }
    }

    // Même règle que videoKey dans inject.js : lien déjà court (Stremio 5), ou lien complet du lecteur (Stremio 4 / Web).
    static String key(String hash) {
        String[] p = hash.split("\\?")[0].split("/", -1);
        if (p.length < 3 || !"player".equals(p[1]) || isType(p[2])) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < Math.min(5, p.length); i++) b.append(i == 0 ? "" : "/").append(p[i]);
            return b.toString();
        }
        if (p.length >= 8 && isType(Uri.decode(p[5]))) return "#/player/" + Uri.decode(p[5]) + "/" + Uri.decode(p[6]) + "/" + Uri.decode(p[7]);
        return "#/player/other/" + (p[2].length() > 24 ? p[2].substring(0, 24) : p[2]);
    }

    static boolean isType(String t) { return t.equals("movie") || t.equals("series") || t.equals("channel") || t.equals("tv") || t.equals("other"); }

    boolean sameVideo(String hash) { return hash == null || videoKey == null || key(hash).equals(videoKey); }

    // Un autre a lancé une vidéo. Hôte sous Stremio 5 avec une source normale : son lien complet (« v5 ») ouvre
    // directement le lecteur sur la même source. Sinon (source privée, Stremio 4) : la fiche, où l'on choisit sa source.
    void openVideo(String hash, String v5, String from) {
        if (hash == null || !hash.startsWith("#/player/")) return;
        String k = key(hash);
        if (k.equals(videoKey) && !opening && ready(state())) return;
        videoKey = k;
        opening = true;
        pending = null;
        expect = null;
        String[] p = k.split("/");
        if (p.length < 5 || p[2].equals("other")) {
            info(T.f("%s a lancé une vidéo privée : lance la même dans Stremio", "%s started a private video: start the same one in Stremio", from));
            return;
        }
        boolean sameSource = v5 != null && v5.startsWith("#/player/") && v5.length() > 9;
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(sameSource ? "stremio:///player/" + v5.substring(9)
                    : "stremio:///detail/" + p[2] + "/" + Uri.encode(p[3]) + "/" + Uri.encode(p[4])));
            i.setPackage(STREMIO);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            info(sameSource ? T.f("%s a lancé une vidéo : ouverte dans Stremio", "%s started a video: opened in Stremio", from)
                    : T.f("%s a lancé une vidéo : choisis ta source dans Stremio", "%s started a video: pick your source in Stremio", from));
        } catch (Exception e) {
            info(T.t("Impossible d'ouvrir Stremio. Est-il installé ?", "Couldn't open Stremio. Is it installed?"));
        }
    }

    void sendChat(String text) {
        text = text.replace("\r", " ").replace("\n", " ").trim();
        if (text.isEmpty() || !connected) return;
        if (text.length() > 300) text = text.substring(0, 300);
        send(msg("chat").with("text", text));
        post(T.t("toi", "you"), text);
    }

    Msg msg(String type) { return new Msg().with("type", type); }

    // JSONObject dont put ne lance pas d'exception (les clés et valeurs d'ici sont toujours valides).
    static final class Msg extends JSONObject {
        Msg with(String k, Object v) {
            try { put(k, v); } catch (Exception ignored) { }
            return this;
        }
    }

    void send(JSONObject m) {
        if (room != null && connected) room.send(m);
    }

    void info(String text) { post("", text); }

    void post(String who, String text) {
        // Le journal peut finir dans une issue publique : pas le contenu des messages du chat.
        log(who.isEmpty() ? text : "message de chat");
        synchronized (feed) {
            feed.add(new String[] { who, text });
            while (feed.size() > 80) feed.remove(0);
        }
        changed();
    }

    static String fmt(long ms) {
        long s = Math.max(0, ms) / 1000;
        return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
    }

    static void changed() {
        if (onChange != null) onChange.run();
    }
}
