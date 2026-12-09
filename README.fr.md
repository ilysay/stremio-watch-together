<div align="center">

<img src="docs/logo.png" width="112" alt="Logo de Stremio Watch Together">

# Stremio Watch Together

**Regardez films et séries avec vos amis sur Stremio, parfaitement synchronisés.**
Une petite appli, un code d'invitation, sans compte, sans serveur.

[![Télécharger](https://img.shields.io/github/v/release/ilysay/stremio-watch-together?label=t%C3%A9l%C3%A9charger&style=for-the-badge&color=2f80ff)](https://github.com/ilysay/stremio-watch-together/releases/latest)

![Windows 10/11](https://img.shields.io/badge/Windows-10%20%7C%2011-0c2048?style=flat-square)
[![Linux](https://img.shields.io/badge/Linux-x64-0c2048?style=flat-square&logo=linux&logoColor=white)](linux/README.md)
[![Mac](https://img.shields.io/badge/Mac-Apple%20Silicon%20%7C%20Intel-0c2048?style=flat-square&logo=apple&logoColor=white)](mac/README.md)
![Taille](https://img.shields.io/badge/taille-~1%20Mo-0c2048?style=flat-square)
![Langues](https://img.shields.io/badge/langues-15-0c2048?style=flat-square)
[![Licence MIT](https://img.shields.io/badge/licence-MIT-0c2048?style=flat-square)](LICENSE)

[English](README.md)

<img src="docs/preview.png" width="820" alt="Écran d'accueil et salon avec le chat">

</div>

## Télécharger

| | |
|---|---|
| 🪟 **Windows** | **[Télécharger StremioWT.exe](https://github.com/ilysay/stremio-watch-together/releases/latest/download/StremioWT.exe)** puis double-cliquez dessus. Il faut l'[application Stremio pour Windows](https://www.stremio.com/downloads). |
| 🐧 **Linux** | **[Télécharger StremioWT-linux-x64](https://github.com/ilysay/stremio-watch-together/releases/latest/download/StremioWT-linux-x64)**, puis suivez le **[guide Linux](linux/README.md)** (un script d'installation, page en anglais). |
| 🍎 **Mac** | **[Télécharger StremioWT-mac.zip](https://github.com/ilysay/stremio-watch-together/releases/latest/download/StremioWT-mac.zip)** (Apple Silicon et Intel), puis suivez le **[guide Mac](mac/README.md)** (page en anglais). Il faut Chrome, Edge ou Brave. |
| 📱 **Android** (bêta, pour rejoindre) | **[Télécharger StremioWT-android.apk](https://github.com/ilysay/stremio-watch-together/releases/tag/android-v0.1.0-beta)**, puis suivez le **[guide Android](android/README.md)** (page en anglais). Il faut l'appli Stremio officielle ; quelqu'un sur PC ou Mac crée le salon. |

## En vidéo

https://github.com/user-attachments/assets/d6ba2f92-6f26-4fec-a811-aa4ec20408ba

## 🎰 Nouveau dans la 4.1 : la roulette

<img src="docs/roulette.webp" width="720" alt="La roulette qui fait défiler des affiches de films">

Personne n'arrive à choisir ? L'hôte lance la roulette et tout le salon voit la même roue tourner, en direct.
Elle choisit des films qui devraient plaire à tout le monde, d'après les genres que chacun regarde sur Stremio, et écarte ceux que quelqu'un a déjà vus. Ton historique ne quitte jamais ton PC : seules les préférences de genres sont partagées.

- 🎭 **Thèmes** : Horreur, Nanar, Années 90, Pépite cachée, Moins de 1 h 40, ou Surprise.
- ⚔️ **Battle royale** : 3 tirages, puis les finalistes sont éliminés un par un jusqu'au dernier film.
- ❓ **Affiches cachées** : on ne juge pas un film à son affiche, elle se retourne à la toute fin.
- 🗳️ **Vote et veto** : un vote express de 12 secondes, un veto par personne et par soirée, et des réactions emoji pendant que ça tourne.
- ▶️ **Un clic** et le film démarre chez tout le monde.

## Pourquoi

Stremio n'a pas de soirée film à plusieurs, et partager son écran sur Discord dégrade l'image et le son.
**Stremio Watch Together** synchronise plutôt le Stremio de chacun : tout le monde regarde en pleine qualité sur son propre PC, et les pauses, la lecture, les déplacements et les changements d'épisode sont répercutés instantanément à tout le salon.

## Fonctionnalités

- 🎰 **Roulette de films** : choisit un film qui devrait plaire à tout le salon, avec thèmes, battle royale, vote et veto ([voir plus haut](#-nouveau-dans-la-41--la-roulette)).
- 🎬 **Vraie synchro** : lecture, pause, déplacement et épisode suivant suivent le salon, avec recalage automatique.
- 🧩 **Directement dans Stremio** : Stremio s'ouvre avec un bouton **Watch Together**. Héberger, rejoindre, inviter et voir qui est là sans quitter Stremio ; la petite fenêtre StremioWT se met de côté.
- 🔗 **Rejoindre en un clic** : l'hôte envoie un lien d'invitation. Les amis qui n'ont pas l'appli arrivent sur une page qui leur donne le bon téléchargement (Windows, Linux ou Mac) et les fait entrer dès qu'ils l'ouvrent ; ceux qui l'ont entrent directement. Ceux qui ont l'appli peuvent aussi taper le code court du salon, comme `K7MQ2X9F`.
- 🔄 **Mises à jour en un clic** : quand une version sort, l'appli la télécharge depuis GitHub, vérifie son empreinte SHA-256 et redémarre.
- ⏳ **Attend ceux qui chargent** : si le flux de quelqu'un charge, tout le monde se met en pause et reprend ensemble, aussi longtemps qu'il le faut. Un nouvel épisode démarre au même moment pour tout le monde, une fois que chacun l'a chargé. L'hôte peut cliquer sur un pseudo pour ne plus attendre cette personne.
- 🐢 **Alerte de source trop lente** : si le torrent de quelqu'un est trop lent, ou ne trouve aucun peer, tout le monde est prévenu et invité à choisir une source avec plus de seeds (ou Real-Debrid).
- 🛟 **Résiste à un plantage de Stremio** : le salon reste ouvert, les amis sont prévenus, et un bouton **Relancer Stremio** vous remet en synchro.
- 👑 **Contrôle de l'hôte** : un interrupteur, et seul l'hôte peut mettre pause, avancer ou changer d'épisode.
- 👀 **La version de Stremio de chacun** à côté de son pseudo, avec un avertissement quand les versions n'ouvrent pas les torrents de la même façon.
- 💬 **Chat avec émotes et GIF**, dans la fenêtre et par-dessus la vidéo (touche **T** dans Stremio).
- 🛡️ **Les sources privées restent privées** : les liens Real-Debrid ou d'autres débrideurs ne sont jamais envoyés au salon. Les amis reçoivent l'épisode et choisissent leur propre source.
- 📔 **Mon journal** : tout ce que vous regardez (films, séries, animes) est noté avec affiches et notes. Les films s'exportent vers Letterboxd en un clic.
- 🌍 **15 langues**, choisies automatiquement selon la langue de votre ordinateur : English, Français, Español, Português, Deutsch, Italiano, Türkçe, Polski, Čeština, Русский, 中文, हिन्दी, العربية, বাংলা, Bahasa Indonesia.
- 🪶 **Léger et portable** : un seul `.exe` d'environ 1 Mo, rien à installer ni à configurer.

## Démarrage rapide

> [!TIP]
> **🐧 Sous Linux ?** Suivez plutôt le **[guide Linux](linux/README.md)** (page en anglais). Amis sous Linux, Mac et Windows peuvent partager le même salon. Un souci avec votre distribution ? [Ouvrez une issue](https://github.com/ilysay/stremio-watch-together/issues) pour nous dire comment ça s'est passé.
>
> **🍎 Sur Mac ?** Suivez le **[guide Mac](mac/README.md)** (page en anglais). Un souci ? Chaque signalement aide.

**Il faut (Windows) :** Windows 10 ou 11 et l'[application Stremio pour PC](https://www.stremio.com/downloads) officielle : Stremio 5 (la version actuelle) ou Stremio 4.

### Organiser une soirée
1. [Téléchargez `StremioWT.exe`](https://github.com/ilysay/stremio-watch-together/releases/latest) et double-cliquez dessus.
2. Cliquez sur **Héberger un salon**, dans l'appli ou avec le bouton **Watch Together** dans Stremio. Le lien d'invitation est copié, et le code court du salon (comme `K7MQ2X9F`) s'affiche.
3. Envoyez le lien ou le code à vos amis (Discord, WhatsApp…), puis lancez un film dans Stremio.

### Rejoindre un ami
1. Cliquez sur le lien d'invitation reçu, ou copiez le code.
2. Double-cliquez sur `StremioWT.exe`. L'appli lit un code copié et rejoint le salon toute seule. Vous pouvez aussi taper le code court dans **Rejoindre un salon**.

> À l'ouverture de StremioWT, Stremio redémarre une fois en mode « Watch Together », avec le bouton **Watch Together** dedans. Gardez StremioWT ouvert pendant le film (il se réduit tout seul). L'appli s'affiche dans la langue de votre ordinateur ; pour la changer : ⚙ Paramètres.

## Comment ça marche

```mermaid
flowchart LR
    subgraph PC de l'hôte
        A[Stremio] <-- DevTools local --> B[StremioWT]
        B <--> R[(Salon)]
    end
    R <-- tunnel Cloudflare<br/>HTTPS --> C[StremioWT]
    R <-- tunnel Cloudflare<br/>HTTPS --> D[StremioWT]
    C <-- DevTools local --> E[Stremio]
    D <-- DevTools local --> F[Stremio]
```

- **L'appli de l'hôte fait tourner le salon** elle-même et ouvre un [tunnel Cloudflare](https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/do-more-with-tunnels/trycloudflare/) gratuit et temporaire. Pas de compte ni de serveur tiers, et le salon disparaît quand l'hôte ferme l'appli.
- Sur chaque PC, StremioWT dialogue avec Stremio par son port de débogage **local** et y injecte un petit script qui détecte et applique lecture, pause, déplacements et changements d'épisode.
- Seuls de **petits messages de contrôle** passent par le salon (« pause à 12:34 », « ouvre l'épisode S2E5 »…), jamais la vidéo : chacun regarde depuis son propre Stremio.

## Vie privée et sécurité

| | |
|---|---|
| 🙈 **Adresses IP** | Les amis passent par Cloudflare : personne dans le salon ne voit l'IP de l'hôte ni celle des autres. |
| 🔒 **Liens de débrideur** | Les liens Real-Debrid et autres sources privées ne sont jamais partagés, seulement l'épisode. |
| 🧾 **Sans compte** | Pas d'inscription, pas de connexion, rien de stocké sur vous sur un serveur. |
| 💬 **Chat** | Texte simple (300 caractères max), 5 messages par 10 s. Les GIF ne viennent que de Giphy et Tenor : un lien ne peut pas servir à récupérer l'IP des spectateurs. |
| 📊 **Statistiques anonymes** | L'appli envoie un identifiant d'installation aléatoire, la version, la langue, la taille du salon, des codes d'erreur et la durée arrondie des séances, pour compter les utilisateurs et repérer les bugs. Jamais de pseudo, titre, lien, message ni IP. Désactivable dans ⚙ **Paramètres**. Le [code du serveur](telemetry/worker.js) est public. |
| 🐞 **Rapports de bug** | Seulement si vous cliquez sur **Signaler un bug** (dans ⚙ **Paramètres** ou sous une erreur) puis sur **Envoyer**. Vous voyez d'abord exactement ce qui part : votre message, les versions de l'appli et du système, et le journal de l'appli (il peut contenir votre pseudo et les titres regardés). Gardé 30 jours, jamais partagé. |
| 🔍 **Open source** | Tout le code est ici, sous licence MIT. L'exe de chaque version est compilé à partir de ce code. |

**« Windows a protégé votre ordinateur » ?** L'exe n'est pas signé (une signature coûte quelques centaines d'euros par an), donc SmartScreen prévient pour tout nouveau téléchargement. Cliquez sur **Informations complémentaires → Exécuter quand même**. Vous pouvez aussi le compiler vous-même (voir plus bas) ou comparer son empreinte SHA-256 avec celle indiquée dans la version :

```powershell
Get-FileHash .\StremioWT.exe -Algorithm SHA256
```

**Antivirus :** [VirusTotal](https://www.virustotal.com/gui/file/a41f938558bddb85695cba07b26a50bfd9ce48799bdd358ee6dffd2b535971a0) indique 1/71, une estimation de l'IA de Malwarebytes (`MachineLearning/Anomalous`), fréquente pour les nouveaux outils non signés. Elle est en cours de signalement à Malwarebytes comme faux positif. Les 70 autres antivirus, dont Microsoft Defender, ne détectent rien.

## FAQ

<details>
<summary><b>« Stremio introuvable » ?</b></summary>

StremioWT pilote l'**application Stremio pour PC**, il doit donc d'abord la trouver. Il cherche un Stremio déjà ouvert, puis dans les dossiers d'installation habituels (`AppData\Local\Programs\Stremio`, `Program Files`…). Ce message apparaît quand :

- **Vous utilisez Stremio seulement dans le navigateur** (web.stremio.com) ou sur téléphone/TV : installez l'[application Stremio pour Windows](https://www.stremio.com/downloads), gratuite. La version web ne peut pas être synchronisée.
- **Stremio est installé à un endroit inhabituel** (autre disque, version portable…) : **ouvrez d'abord Stremio, puis StremioWT**. Il détecte le Stremio ouvert où qu'il soit et s'en souvient pour la suite.
</details>

<details>
<summary><b>Tout le monde doit avoir Real-Debrid ?</b></summary>

Non, chacun choisit sa source. Si l'hôte lance un lien Real-Debrid, les amis arrivent sur la page de l'épisode avec un bandeau qui leur demande de choisir une source, et le salon les recale dès qu'ils la lancent.
</details>

<details>
<summary><b>Ça marche avec les addons HTTP / débrideurs ?</b></summary>

Oui. Les liens directs ne sont volontairement pas partagés : ils contiennent souvent votre clé de débrideur et ne marchent en général que chez vous. Les amis arrivent sur le même épisode, choisissent leur source, et le salon les garde synchronisés.
</details>

<details>
<summary><b>Pourquoi mon ami a quelques minutes d'avance alors qu'on est synchronisés ?</b></summary>

Vous avez sûrement pris des versions différentes (autre montage, ou version à 25 images/s plus courte). La synchro suit le minutage : prenez la même source, même nom et même taille. L'appli prévient quand la durée de votre vidéo ne correspond pas à celle de l'hôte.
</details>

<details>
<summary><b>Et si le flux de quelqu'un est lent ?</b></summary>

Le salon se met en pause pendant son chargement et reprend ensemble. On l'attend aussi longtemps qu'il le faut. L'hôte peut aussi cliquer sur un pseudo pour ne jamais attendre cette personne.
</details>

<details>
<summary><b>Sur Linux, Mac ou téléphone ?</b></summary>

**Linux et Mac : oui !** Voir la [page Linux](linux/README.md) et la [page Mac](mac/README.md). Amis sous Windows, Linux et Mac peuvent être dans le même salon. Android : **bêta**, pour rejoindre un salon depuis son téléphone, voir la [page Android](android/README.md). iPhone : impossible (iOS ne laisse pas une appli en piloter une autre). Des amis sur Stremio 4 et Stremio 5 peuvent partager le même salon.
</details>

## Compiler soi-même

Il faut le [SDK .NET](https://dotnet.microsoft.com/download) (l'appli vise .NET Framework 4.8, inclus dans Windows).

```powershell
git clone https://github.com/ilysay/stremio-watch-together.git
cd stremio-watch-together
.\scripts\build.ps1      # lance les tests puis compile StremioWT.exe
```

L'organisation du code est décrite dans le [README anglais](README.md#build-from-source).

## Licence

Si le projet vous plaît, une ⭐ sur GitHub aide vraiment à le faire connaître.

[MIT](LICENSE). Les contributions et signalements de bugs sont les bienvenus dans les [issues](https://github.com/ilysay/stremio-watch-together/issues).

<sub>Stremio Watch Together est un projet indépendant, sans lien avec Stremio. Il n'héberge, ne fournit ni ne référence aucun contenu : il synchronise seulement ce que chacun lance déjà dans son propre Stremio.</sub>
