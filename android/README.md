<div align="center">

<img src="../docs/logo.png" width="112" alt="Stremio Watch Together logo">

# Stremio Watch Together for Android (beta)

**Join a watch party from your Android phone, in sync with friends on PC or Mac.**
Same rooms, same invite codes. It controls the official Stremio app.

![Beta](https://img.shields.io/badge/status-beta-f5a623?style=flat-square)

</div>

> [!NOTE]
> **This is a beta: it works on my test setup, but I can't guarantee it on every phone yet.** Your feedback is what will make it solid: phone model, Android version, what worked and what didn't. In the app, tap **"Problem? Copy the log for a report"**, then paste it into [an issue](https://github.com/ilysay/stremio-watch-together/issues).

## What you need

- An Android phone or tablet with **Android 7 or newer**.
- The **official Stremio app** ([Play Store](https://play.google.com/store/apps/details?id=com.stremio.one)).
- A friend who **creates the room on a PC or Mac** with StremioWT 4.2 or newer. The Android app can join a room, not create one (yet).

## Install

1. Download **[StremioWT-android.apk](https://github.com/ilysay/stremio-watch-together/releases)** from the Android release (on your phone).
2. Open it. Android asks to allow installing apps from your browser or file manager: allow it, then tap **Install**.
3. Open **Stremio Watch Together**.

The app isn't on the Play Store yet, so Play Protect may show a warning: that's expected for an app installed from a file.

## The one permission it needs

The app asks for **notification access**. **It doesn't read your notifications.** On Android, it's the only way an app can pause, play or move the player of another app (here, Stremio). The app walks you through it:

1. Tap **Open the setting**.
2. Turn on **Stremio Watch Together**, then confirm. Android shows a scary warning: that's normal.
3. Come back with the back button: you'll see **✓ All set**.

<details>
<summary><b>The switch is greyed out ("Restricted setting")</b></summary>

On Android 13 and newer, apps installed from a file can't get this permission until you unlock it:

1. In the app, tap **Open app info** (or go to Settings → Apps → Stremio Watch Together).
2. Tap the **⋮** menu at the top right, then **Allow restricted settings** (confirm with your PIN or fingerprint).
3. Go back to the app and tap **Open the setting** again.

</details>

Android 13+ may also ask to allow notifications: say yes, so the "Room sync is on" notification keeps the sync running while Stremio is on screen.

## How to use it

1. Your friend creates a room on PC or Mac and sends you the **code** (like `K7MQ2X9F`) or the invite link. Opening the invite link on your phone fills the code in for you.
2. Enter your name and the code, tap **Join**.
3. When the host starts a video, Stremio opens it on your phone, **on the same source** when the host uses Stremio 5 with a normal source. With a private source (Real-Debrid…), Stremio opens the movie page: pick your own source.
4. Play, pause and seek on either side: everyone follows. The chat works too (text).

Keep StremioWT running during the movie: the notification "Room sync is on" shows it's active. Tap **Leave** in that notification to stop.

## Privacy

The app sends **anonymous stats** to know if it works: a random ID created at install, launches, rooms joined, session length, errors, app version and language. **Never** your name, the room code or what you watch. You can turn them off with the checkbox on the join screen.

## Differences from the PC app

| Feature | PC / Mac | Android (beta) |
|---|:---:|:---:|
| Join a room, sync play/pause/seek | ✅ | ✅ |
| Same source as the host (Stremio 5) | ✅ | ✅ |
| Create a room | ✅ | not yet |
| Chat | ✅ | text only |
| Movie roulette | ✅ | opens the chosen movie |
| Starting a video from the phone | ✅ announced to the room | not announced: start videos from the PC |

Seeking on Android Stremio lands on the nearest keyframe, so the phone can be a few seconds off right after a jump. The app tolerates it instead of seeking again and again.

## Problems?

<details>
<summary><b>The sync stops during the movie</b></summary>

Some phones (Xiaomi, Samsung, Huawei…) stop background apps to save battery. In Settings → Battery, set Stremio Watch Together to **Unrestricted** (or "Don't optimize"). The app shows a tip with a shortcut once you're in a room.

</details>

<details>
<summary><b>"The host has a different StremioWT version"</b></summary>

The host needs StremioWT 4.1 or newer. Ask them to update (the update button in the app).

</details>

<details>
<summary><b>Nothing happens when the host plays</b></summary>

Check that **Stremio** is playing a video on your phone (the app shows "Stremio · playing 12:34"), and that notification access is still on. Then tap "Copy the log" and open an issue: it helps a lot.

</details>

## Check the file

The APK is signed with the project's key. Its certificate SHA-256 fingerprint is:

```
2d8414af98053761a5c9e218bf30352d082cf6748edaf2593b635626e9baf5f6
```

Every future update is signed with the same key: Android refuses an update signed with another one.

## Build it yourself

No Android Studio needed: the Android SDK command-line tools (build-tools 34, platform android-28) and a JDK 21. Then run `android/app/build.ps1` on Windows. Without your own signing key it signs with a local test key.
