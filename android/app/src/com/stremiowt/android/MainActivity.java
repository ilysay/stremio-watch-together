package com.stremiowt.android;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.InputType;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

// Écran unique : vérifications (accès aux notifications, Stremio installé), rejoindre un salon, puis le salon
// (membres, ce que joue Stremio, fil des évènements et chat). Construit en code, aux couleurs de StremioWT.
public class MainActivity extends Activity {
    static final int BG = 0xFF0D0C14, CARD = 0xFF1B1928, ACCENT = 0xFF7B5BF5, TEXT = 0xFFECEBF2, MUTED = 0xFF96929C,
            OK = 0xFF3DDC84, WARN = 0xFFFFC46B;
    final Handler handler = new Handler();
    LinearLayout root, setup, joinBox, roomBox, feedBox;
    EditText nameField, codeField, chatField;
    TextView roomStatus, membersLine, playingLine, joinError;
    ScrollView feedScroll;
    int feedShown = -1;
    boolean wentToSettings, hadAccess, justGranted, triedOnce;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Telemetry.init(this);
        if (saved == null) Telemetry.send("launch", 0, null);
        getWindow().setStatusBarColor(BG);
        root = column();
        root.setBackgroundColor(BG);
        root.setPadding(dp(18), dp(18), dp(18), dp(12));

        TextView title = text("Stremio Watch Together", 22, TEXT, true);
        root.addView(title);
        root.addView(text(T.t("Regardez Stremio ensemble, chacun sur son écran.", "Watch Stremio together, each on your own screen.") + " · v" + version() + T.t(" bêta", " beta"), 14, MUTED, false));

        setup = column();
        root.addView(setup, wrap(dp(12)));

        // Rejoindre : pseudo et code (court « K7MQ2X9F » ou long « WT-… »).
        joinBox = card();
        nameField = field(T.t("Ton pseudo", "Your name"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nameField.setText(getPreferences(MODE_PRIVATE).getString("name", ""));
        codeField = field(T.t("Code du salon (ex. K7MQ2X9F)", "Room code (e.g. K7MQ2X9F)"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        codeField.setImeOptions(EditorInfo.IME_ACTION_GO);
        codeField.setOnEditorActionListener((v, id, ev) -> { join(); return true; });
        joinError = text("", 13, WARN, false);
        joinBox.addView(text(T.t("Rejoindre un salon", "Join a room"), 17, TEXT, true));
        joinBox.addView(nameField, wrap(dp(10)));
        joinBox.addView(codeField, wrap(dp(8)));
        joinBox.addView(joinError, wrap(dp(4)));
        joinBox.addView(button(T.t("Rejoindre", "Join"), true, v -> join()), wrap(dp(8)));
        joinBox.addView(text(T.t("Le salon se crée sur un PC ou un Mac avec StremioWT : demande le code à la personne qui l'a créé.",
                "Rooms are created on a PC or Mac with StremioWT: ask the person who created it for the code."), 13, MUTED, false), wrap(dp(10)));
        root.addView(joinBox, wrap(dp(12)));
        joinBox.addView(link(T.t("Un problème ? Copier le journal pour un rapport", "Problem? Copy the log for a report"), v -> copyJournal()), wrap(dp(10)));
        // Statistiques anonymes, désactivables (comme sur PC).
        android.widget.CheckBox stats = new android.widget.CheckBox(this);
        stats.setText(T.t("Envoyer des statistiques anonymes (lancements, salons rejoints, durée des séances). Jamais ton pseudo, le code ni ce que tu regardes.",
                "Send anonymous stats (launches, rooms joined, session length). Never your name, the code or what you watch."));
        stats.setTextColor(MUTED);
        stats.setTextSize(12);
        stats.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        stats.setChecked(Telemetry.enabled());
        stats.setOnCheckedChangeListener((b, on) -> Telemetry.setEnabled(on));
        joinBox.addView(stats, wrap(dp(6)));

        // Salon : état, membres, ce que joue Stremio, fil et chat.
        roomBox = column();
        LinearLayout info = card();
        roomStatus = text("", 15, TEXT, true);
        membersLine = text("", 13, MUTED, false);
        playingLine = text("", 13, MUTED, false);
        info.addView(roomStatus);
        info.addView(membersLine, wrap(dp(4)));
        info.addView(playingLine, wrap(dp(4)));
        LinearLayout actions = row();
        actions.addView(button(T.t("Ouvrir Stremio", "Open Stremio"), true, v -> openStremio()), weight());
        actions.addView(space(dp(8)));
        actions.addView(button(T.t("Quitter", "Leave"), false, v -> leave()), weight());
        info.addView(actions, wrap(dp(10)));
        info.addView(link(T.t("Un problème ? Copier le journal pour un rapport", "Problem? Copy the log for a report"), v -> copyJournal()), wrap(dp(10)));
        roomBox.addView(info);
        feedBox = column();
        feedScroll = new ScrollView(this);
        feedScroll.addView(feedBox);
        roomBox.addView(feedScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout chatRow = row();
        chatField = field(T.t("Message au salon", "Message to the room"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        chatField.setImeOptions(EditorInfo.IME_ACTION_SEND);
        chatField.setOnEditorActionListener((v, id, ev) -> { sendChat(); return true; });
        chatRow.addView(chatField, weight());
        chatRow.addView(space(dp(8)));
        chatRow.addView(button(T.t("Envoyer", "Send"), true, v -> sendChat()));
        roomBox.addView(chatRow, wrap(dp(8)));
        root.addView(roomBox, new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(root);
        SyncService.onChange = () -> handler.post(this::render);
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // De retour des réglages : l'accès vient-il d'être donné ?
        if (wentToSettings && hasAccess() && !hadAccess) justGranted = true;
        if (wentToSettings && !hasAccess()) triedOnce = true;
        wentToSettings = false;
        hadAccess = hasAccess();
        render();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        super.onPause();
    }

    final Runnable tick = this::tickNow;

    void tickNow() {
        renderPlaying();
        handler.postDelayed(tick, 1000);
    }

    // Lien d'invitation (https://join.stremiowt.workers.dev/#CODE), ou commandes de test par ADB :
    // am start -n com.stremiowt.android/.MainActivity --es cmd join:CODE [--es name Pseudo] | leave | chat:texte
    //   | play | pause | seek:<ms>  (ces trois-là agissent sur Stremio comme la personne le ferait, pour tester la synchro)
    void handleIntent(Intent intent) {
        if (intent == null) return;
        Uri data = intent.getData();
        if (data != null && data.getFragment() != null && !data.getFragment().isEmpty()) codeField.setText(data.getFragment());
        String cmd = intent.getStringExtra("cmd");
        if (cmd == null) return;
        if (intent.getStringExtra("name") != null) nameField.setText(intent.getStringExtra("name"));
        SyncService sv = SyncService.current;
        if (cmd.startsWith("join:")) { codeField.setText(cmd.substring(5)); join(); }
        else if (cmd.equals("leave")) leave();
        else if (cmd.startsWith("chat:")) { chatField.setText(cmd.substring(5)); sendChat(); }
        else if (sv != null && sv.stremio != null) {
            if (cmd.equals("play")) sv.stremio.getTransportControls().play();
            else if (cmd.equals("pause")) sv.stremio.getTransportControls().pause();
            else if (cmd.startsWith("seek:")) sv.stremio.getTransportControls().seekTo(Long.parseLong(cmd.substring(5)));
            SyncService.log("test : " + cmd);
        }
    }

    void join() {
        String code = codeField.getText().toString().trim(), name = nameField.getText().toString().trim();
        if (name.isEmpty()) { joinError.setText(T.t("Choisis un pseudo.", "Pick a name.")); return; }
        if (code.isEmpty()) { joinError.setText(T.t("Entre le code du salon.", "Enter the room code.")); return; }
        if (!hasAccess()) { joinError.setText(T.t("Autorise d'abord l'accès (ci-dessus).", "Allow access first (above).")); return; }
        joinError.setText("");
        SyncService.lastError = null;
        if (name.length() > 32) name = name.substring(0, 32);
        getPreferences(MODE_PRIVATE).edit().putString("name", name).apply();
        synchronized (SyncService.feed) { SyncService.feed.clear(); }
        feedShown = -1;
        Intent i = new Intent(this, SyncService.class).putExtra("code", code).putExtra("name", name);
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        render();
    }

    void leave() {
        stopService(new Intent(this, SyncService.class));
        handler.postDelayed(this::render, 200);
    }

    void sendChat() {
        SyncService sv = SyncService.current;
        String t = chatField.getText().toString();
        if (sv == null || t.trim().isEmpty()) return;
        sv.sendChat(t);
        chatField.setText("");
    }

    void openStremio() {
        Intent i = getPackageManager().getLaunchIntentForPackage(SyncService.STREMIO);
        if (i != null) startActivity(i);
    }

    // ---- Accueil : les autorisations, en étapes ----

    static final String LISTENER_DETAIL = "android.settings.NOTIFICATION_LISTENER_DETAIL_SETTINGS";   // Android 11+
    static final String LISTENER_EXTRA = "android.provider.extra.NOTIFICATION_LISTENER_COMPONENT_NAME";

    LinearLayout stremioStep() {
        LinearLayout c = card();
        c.addView(text(T.t("Étape 1 : installer Stremio", "Step 1: install Stremio"), 17, WARN, true));
        c.addView(text(T.t("StremioWT pilote l'appli Stremio de ton téléphone : installe-la d'abord, puis reviens ici.",
                "StremioWT controls the Stremio app on your phone: install it first, then come back here."), 14, MUTED, false), wrap(dp(6)));
        c.addView(button(T.t("Installer Stremio", "Install Stremio"), true, v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + SyncService.STREMIO))); }
            catch (Exception e) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.stremio.com/downloads"))); }
        }), wrap(dp(10)));
        return c;
    }

    LinearLayout accessStep() {
        LinearLayout c = card();
        c.addView(text(T.t("Une seule autorisation à donner", "Just one permission to give"), 17, WARN, true));
        c.addView(text(T.t("Pour mettre Stremio en pause ou le faire avancer en même temps que tes amis, Android impose « l'accès aux notifications ». StremioWT ne lit aucune notification : c'est seulement la porte d'entrée pour piloter le lecteur d'une autre appli.",
                "To pause or move Stremio along with your friends, Android requires \"notification access\". StremioWT doesn't read any notification: it's just the way in to control another app's player."), 14, MUTED, false), wrap(dp(6)));
        c.addView(step(1, T.t("Appuie sur « Ouvrir le réglage » ci-dessous.", "Tap \"Open the setting\" below.")), wrap(dp(10)));
        c.addView(step(2, T.t("Active « Stremio Watch Together », puis confirme. Android affiche un avertissement : c'est normal.",
                "Turn on \"Stremio Watch Together\", then confirm. Android shows a warning: that's expected.")), wrap(dp(6)));
        c.addView(step(3, T.t("Reviens ici avec la flèche retour.", "Come back here with the back button.")), wrap(dp(6)));
        c.addView(button(T.t("Ouvrir le réglage", "Open the setting"), true, v -> openAccessSetting()), wrap(dp(12)));
        // Android 13 et plus, appli installée hors Play Store : l'interrupteur est grisé (« paramètre restreint »).
        if (android.os.Build.VERSION.SDK_INT >= 33 && !fromPlayStore()) {
            LinearLayout r = column();
            r.setPadding(dp(12), dp(10), dp(12), dp(10));
            r.setBackground(round(0xFF262338, 10));
            r.addView(text(triedOnce ? T.t("Le réglage était grisé ?", "Was the setting greyed out?") : T.t("Si le réglage est grisé", "If the setting is greyed out"), 15, triedOnce ? WARN : TEXT, true));
            r.addView(text(T.t("Android bloque ce réglage pour les applis installées hors Play Store. Pour le débloquer : ouvre les infos de l'appli, touche le menu ⋮ en haut à droite, puis « Autoriser les paramètres restreints ». Reviens ensuite ici et appuie de nouveau sur « Ouvrir le réglage ».",
                    "Android blocks this setting for apps installed outside the Play Store. To unlock it: open the app info, tap the ⋮ menu at the top right, then \"Allow restricted settings\". Then come back here and tap \"Open the setting\" again."), 13, MUTED, false), wrap(dp(4)));
            r.addView(button(T.t("Ouvrir les infos de l'appli", "Open app info"), false, v -> {
                wentToSettings = true;
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            }), wrap(dp(8)));
            c.addView(r, wrap(dp(12)));
        }
        return c;
    }

    // Directement l'interrupteur de StremioWT (Android 11+) : un appui sur retour ramène ici. Sinon la liste.
    void openAccessSetting() {
        wentToSettings = true;
        String me = new ComponentName(this, Listener.class).flattenToString();
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            try { startActivity(new Intent(LISTENER_DETAIL).putExtra(LISTENER_EXTRA, me)); return; }
            catch (Exception ignored) { }
        }
        try { startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }

    boolean fromPlayStore() {
        try { return "com.android.vending".equals(getPackageManager().getInstallerPackageName(getPackageName())); }
        catch (Exception e) { return false; }
    }

    // La notification « Synchro du salon en cours » : sans elle, Android coupe plus vite l'appli en arrière-plan.
    boolean notificationsAllowed() {
        return ((android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE)).areNotificationsEnabled();
    }

    LinearLayout notificationsStep() {
        LinearLayout c = card();
        c.addView(text(T.t("Autorise les notifications de StremioWT", "Allow StremioWT's notifications"), 17, WARN, true));
        c.addView(text(T.t("Pendant le film, StremioWT affiche « Synchro du salon en cours ». Sans cette notification, Android peut couper la synchro quand Stremio est à l'écran.",
                "During the movie, StremioWT shows \"Room sync is on\". Without this notification, Android may stop the sync while Stremio is on screen."), 14, MUTED, false), wrap(dp(6)));
        c.addView(button(T.t("Autoriser les notifications", "Allow notifications"), true, v -> {
            wentToSettings = true;
            Intent i = android.os.Build.VERSION.SDK_INT >= 26
                    ? new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", getPackageName())
                    : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
            startActivity(i);
        }), wrap(dp(10)));
        return c;
    }

    LinearLayout doneCard() {
        LinearLayout c = card();
        c.addView(text(T.t("✓ Tout est prêt", "✓ All set"), 17, OK, true));
        c.addView(text(T.t("StremioWT peut maintenant piloter Stremio. Entre ton pseudo et le code du salon.",
                "StremioWT can now control Stremio. Enter your name and the room code."), 14, MUTED, false), wrap(dp(4)));
        handler.postDelayed(() -> { justGranted = false; render(); }, 8000);
        return c;
    }

    // Conseil batterie, une fois dans le salon : certaines marques coupent les applis en arrière-plan.
    boolean batteryTip() {
        if (getPreferences(MODE_PRIVATE).getBoolean("batteryTipDone", false)) return false;
        android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
        return pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    LinearLayout batteryCard() {
        LinearLayout c = card();
        c.addView(text(T.t("Conseil : la synchro se coupe pendant le film ?", "Tip: does the sync stop during the movie?"), 15, TEXT, true));
        c.addView(text(T.t("Certains téléphones (Xiaomi, Samsung, Huawei…) arrêtent les applis en arrière-plan pour économiser la batterie. Si ça arrive, retire StremioWT de l'économie de batterie.",
                "Some phones (Xiaomi, Samsung, Huawei…) stop background apps to save battery. If that happens, exclude StremioWT from battery saving."), 13, MUTED, false), wrap(dp(4)));
        LinearLayout r = row();
        r.addView(button(T.t("Réglage batterie", "Battery setting"), false, v -> {
            try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
        }), weight());
        r.addView(space(dp(8)));
        r.addView(button(T.t("Plus tard", "Later"), false, v -> { getPreferences(MODE_PRIVATE).edit().putBoolean("batteryTipDone", true).apply(); render(); }), weight());
        c.addView(r, wrap(dp(8)));
        return c;
    }

    LinearLayout step(int n, String what) {
        LinearLayout r = row();
        r.setGravity(Gravity.TOP);
        TextView num = text(String.valueOf(n), 13, Color.WHITE, true);
        num.setGravity(Gravity.CENTER);
        num.setBackground(round(ACCENT, 12));
        r.addView(num, new LinearLayout.LayoutParams(dp(24), dp(24)));
        r.addView(space(dp(10)));
        r.addView(text(what, 14, TEXT, false), weight());
        return r;
    }

    String version() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return "?"; }
    }

    String stremioVersion() {
        try { return getPackageManager().getPackageInfo(SyncService.STREMIO, 0).versionName; } catch (Exception e) { return T.t("non installé", "not installed"); }
    }

    // Rapport pour une issue GitHub : appareil, versions, autorisations, puis le journal technique.
    // Ni code de salon ni adresse : seulement ce qui aide à comprendre un problème.
    void copyJournal() {
        StringBuilder b = new StringBuilder("StremioWT Android ").append(version())
                .append("\nAppareil : ").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
                .append("\nAndroid : ").append(android.os.Build.VERSION.RELEASE).append(" (API ").append(android.os.Build.VERSION.SDK_INT).append(')')
                .append("\nStremio : ").append(stremioVersion())
                .append("\nAccès aux notifications : ").append(hasAccess() ? "oui" : "non")
                .append("\nNotifications de l'appli : ").append(notificationsAllowed() ? "oui" : "non")
                .append("\nInstallé depuis le Play Store : ").append(fromPlayStore() ? "oui" : "non")
                .append("\n\n");
        synchronized (SyncService.journal) { for (String l : SyncService.journal) b.append(l).append('\n'); }
        android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(android.content.ClipData.newPlainText("StremioWT", b.toString()));
        android.widget.Toast.makeText(this, T.t("Journal copié : colle-le dans une issue GitHub.", "Log copied: paste it into a GitHub issue."), android.widget.Toast.LENGTH_LONG).show();
    }

    TextView link(String s, View.OnClickListener click) {
        TextView t = text(s, 13, 0xFFA48CFF, false);
        t.setOnClickListener(click);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    boolean hasAccess() {
        String list = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return list != null && list.contains(new ComponentName(this, Listener.class).flattenToString());
    }

    boolean hasStremio() {
        try { getPackageManager().getPackageInfo(SyncService.STREMIO, 0); return true; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }

    // ---- Affichage ----

    void render() {
        // Ce qu'il manque avant de pouvoir synchroniser, une étape à la fois.
        setup.removeAllViews();
        boolean ready = false;
        if (!hasStremio()) setup.addView(stremioStep(), wrap(dp(4)));
        else if (!hasAccess()) setup.addView(accessStep(), wrap(dp(4)));
        else if (!notificationsAllowed()) setup.addView(notificationsStep(), wrap(dp(4)));
        else ready = true;
        // Juste après avoir donné l'accès : confirmation au retour dans l'appli.
        if (ready && justGranted) setup.addView(doneCard(), wrap(dp(4)));

        SyncService sv = SyncService.current;
        boolean inRoom = sv != null;
        joinBox.setVisibility(inRoom || !ready ? View.GONE : View.VISIBLE);
        roomBox.setVisibility(inRoom ? View.VISIBLE : View.GONE);
        if (inRoom && batteryTip()) setup.addView(batteryCard(), wrap(dp(4)));
        if (!inRoom) { if (SyncService.lastError != null) joinError.setText(SyncService.lastError); return; }
        roomStatus.setText((sv.connected ? "● " : "○ ") + (sv.status.isEmpty() ? T.t("Connexion au salon…", "Joining the room…") : sv.status)
                + (sv.adminOn ? T.t(" · l'hôte contrôle la lecture", " · the host controls playback") : ""));
        roomStatus.setTextColor(sv.connected ? OK : WARN);
        membersLine.setText(sv.members.isEmpty() ? "" : T.t("Dans le salon : ", "In the room: ") + android.text.TextUtils.join(", ", sv.members));
        renderPlaying();
        renderFeed();
    }

    void renderPlaying() {
        SyncService sv = SyncService.current;
        if (sv == null || playingLine == null) return;
        PlaybackState s = sv.state();
        String t = sv.title();
        if (s == null) playingLine.setText(T.t("Stremio ne joue rien pour l'instant. Lance la même vidéo que les autres, ou attends que l'hôte en lance une.",
                "Stremio isn't playing anything yet. Start the same video as the others, or wait for the host to start one."));
        else playingLine.setText((t.isEmpty() ? "Stremio" : t) + " · " + (SyncService.playing(s) ? T.t("lecture", "playing")
                : s.getState() == PlaybackState.STATE_BUFFERING ? T.t("chargement", "loading") : T.t("pause", "paused")) + " " + SyncService.fmt(SyncService.position(s)));
    }

    void renderFeed() {
        List<String[]> items;
        synchronized (SyncService.feed) { items = new ArrayList<>(SyncService.feed); }
        if (items.size() == feedShown) return;
        feedShown = items.size();
        feedBox.removeAllViews();
        for (String[] it : items) {
            TextView v = text(it[0].isEmpty() ? it[1] : it[0] + " : " + it[1], 14, it[0].isEmpty() ? MUTED : TEXT, false);
            if (!it[0].isEmpty()) v.setTypeface(Typeface.DEFAULT);
            feedBox.addView(v, wrap(dp(6)));
        }
        feedScroll.post(() -> feedScroll.fullScroll(View.FOCUS_DOWN));
    }

    // ---- Petites aides de mise en page ----

    int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }

    LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }

    LinearLayout card() {
        LinearLayout c = column();
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(round(CARD, 14));
        return c;
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(type);
        e.setSingleLine(true);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setBackground(round(0xFF262338, 10));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        return e;
    }

    Button button(String label, boolean primary, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(primary ? Color.WHITE : TEXT);
        b.setBackground(round(primary ? ACCENT : 0xFF2C2940, 10));
        b.setOnClickListener(click);
        return b;
    }

    View space(int w) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(w, 1)); return v; }

    LinearLayout.LayoutParams wrap(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = top;
        return p;
    }

    LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, -2, 1); }
}
