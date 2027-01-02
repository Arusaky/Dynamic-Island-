<!-- Aurora documentation design; images and links only -->
<p align="center">
  <img src="docs/1.7.5/gallery/hero-en.webp" width="854" alt="Dynamic Island 1.7.5 for Android. Music, flashlight and a timer together">
</p>
<p align="center">
  <a href="https://github.com/Arusaky/Dynamic-Island-/releases/latest/download/DynamicIsland.apk"><img src="docs/readme-aurora/download-en.svg" height="43" alt="Download APK"></a>&nbsp;
  <a href="https://github.com/Arusaky/Dynamic-Island-/releases"><img src="docs/readme-aurora/releases-en.svg" height="43" alt="Releases"></a>
</p>

<p align="center">
<a href="README.md"><img src="docs/lang/ru-off.svg" height="46" alt="Русский"></a>&nbsp;&nbsp;<a href="README.en.md"><img src="docs/lang/en-on.svg" height="46" alt="English"></a>
</p>

<div align="center">

**Dynamic Island for Android 8+** · Free · No ads

[![Version 1.7.5](https://img.shields.io/badge/version-1.7.5-C6C3F7?style=for-the-badge&labelColor=1C1B22)](https://github.com/Arusaky/Dynamic-Island-/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Arusaky/Dynamic-Island-/total?style=for-the-badge&label=downloads&color=34C759&labelColor=1C1B22)](https://github.com/Arusaky/Dynamic-Island-/releases)
[![Build](https://img.shields.io/github/actions/workflow/status/Arusaky/Dynamic-Island-/android.yml?style=for-the-badge&label=build&labelColor=1C1B22)](https://github.com/Arusaky/Dynamic-Island-/actions)

[What's new](#-whats-new-in-175) · [Features](#-features) · [Installation](#-installation) · [Gestures](#-gestures) · [Settings](#%EF%B8%8F-settings) · [How it works](#-how-it-works)

</div>

---

<p align="center">
  <a href="https://godonate.ru/@arusaky-studio"><img src="https://img.shields.io/badge/Support%20development-GoDonate-E5092A?style=flat-square&amp;labelColor=1C1B22&amp;logo=githubsponsors&amp;logoColor=white" height="24" alt="Support development · GoDonate"></a><br>
  <sub>Voluntary one-time donation · Dynamic Island stays free</sub>
</p>

<p align="center">
  <img src="docs/1.7.5/gallery/replies-en.webp" width="854" alt="Fluid Milk notification with conversation history, Reply and Mark as read">
</p>

Read messages and reply right above the camera. Tap the drop to open the conversation. The Reply button appears when the messaging app supports quick replies.

**Features → Notifications → Notification style → Fluid Milk**

---

## ✨ What's new in 1.7.5

- Expand a notification drop to read the conversation and reply. Switch music players, manage multiple timers and prepare an alarm on the island.
- Swipe up or down through Brief. The island resizes smoothly. Tap the time to change the clock style.
- Try the curved notch, a third activity, individual card styles and animated glows. Adjust the flashlight beam and brightness.
- Added Quick Share, flights, match scores and a GPS indicator. Back up your settings and follow the dots to find new features.

<p align="center">
  <img src="docs/1.7.5/gallery/tools-en.webp" width="854" alt="Steps in the Brief notch and the adjustable flashlight beam">
</p>

Turn on **Features → Extra controls → Brief**, then tap the idle island. For the notch, choose **Appearance → Position and size → Like a notch**.

[Full release notes](CHANGELOG.en.md) · [Download APK](https://github.com/Arusaky/Dynamic-Island-/releases/latest/download/DynamicIsland.apk)

> [!IMPORTANT]
> Install 1.7.5 over 1.7.4 or 1.7.5-test.1–20 without uninstalling. On a test build, you can save your settings first under **Features → Backup & restore**.

---

<p><img src="docs/readme-aurora/section-divider.svg" width="854" height="8" alt=""></p>

## 📱 Features

<p align="center">
  <img src="docs/1.7.5/gallery/live-en.webp" width="854" alt="Flight and gate, Quick Share progress and a live match score">
</p>

**Features → Dynamic cards → See examples**. Tap a capsule to expand it. Real cards use data from supported notifications.

<details>
<summary><b>All cards and actions</b></summary>

<table>
<tr><th>Card</th><th>In the capsule</th><th>On tap</th></tr>
<tr><td>🎵 <b>Music</b></td><td>Artwork to the left of the camera, a sound wave in the artwork color on the right</td><td>Artwork, title, synced lyrics, seeking, ⏪ ⏸ ⏩, audio output</td></tr>
<tr><td>📞 <b>Calls</b></td><td>Incoming — avatar, name and buttons right away; during a call — a phone with the time and a wave</td><td>Name, duration, End</td></tr>
<tr><td>⏳ <b>Timer</b></td><td>An hourglass and a countdown, the last 10 seconds in red</td><td>A remaining-time ring around pause, cancel; at the end — an alarm and vibration</td></tr>
<tr><td>⏱️ <b>Stopwatch</b></td><td>Time</td><td>Pause, reset, stop</td></tr>
<tr><td>⏰ <b>Clock</b></td><td>A Clock timer or stopwatch — from the notification or, if its notifications are off, from the app's screen; screen recording in red</td><td>Large time, paused state, open the app</td></tr>
<tr><td>🌙 <b>Alarm</b></td><td>By default, 12 hours before it rings: a moon and the wake-up time; when you set an alarm — a "Wake up 7:30 · sleep 8 h 15 min" banner</td><td>An iPhone-style sleep dial: an arc from now to the alarm, the alarm time and how much sleep is left</td></tr>
<tr><td>⬇️ <b>Downloads</b></td><td>The app icon and a progress ring (Google Play, Telegram…)</td><td>Name, bar and percentage</td></tr>
<tr><td>🔦 <b>Flashlight</b></td><td>A yellow icon</td><td>A card with a beam like in iOS 18: swipe for brightness (Android 13+), tap to turn off</td></tr>
<tr><td>🔔 <b>Notifications</b></td><td>A big banner: an avatar with the app badge, the name, the text and Reply / Mark as read buttons</td><td>Reply right inside the island; tap opens the app, swipe up dismisses</td></tr>
<tr><td>🧭 <b>Navigation, rides, deliveries</b></td><td>The turn arrow and distance, for rides and deliveries — the arrival time</td><td>Where to turn, arrival time, travel time, Open</td></tr>
<tr><td>⚡ <b>Charging</b></td><td>A bolt, percentage and a battery</td><td>A charge bar</td></tr>
<tr><td>🕐 <b>Idle island</b></td><td>Capsule or notch around the camera</td><td>Clock, date, battery and shortcuts. Swipe through Brief to see steps and weather</td></tr>
<tr><td>✈️ <b>Flight</b></td><td>Plane and boarding gate</td><td>Flight number, status and local time when available</td></tr>
<tr><td>📤 <b>Quick Share</b></td><td>Direction and progress ring</td><td>Percentage and progress bar if provided by the source</td></tr>
<tr><td>⚽ <b>Sports</b></td><td>Teams and score</td><td>Match status and the latest event</td></tr>
</table>

</details>

The second activity appears in a bubble as tall as the capsule. Tap it to open the card. Enable a third activity in **Features → Behavior** to show another bubble when there is room.

### 🔔 Events

<p align="center">
  <img src="docs/1.7.5/gallery/events-en.webp" width="854" alt="Battery levels for each earbud and case, VPN, charging and time until the alarm">
</p>

Choose what to show under **Features → Events**. Individual battery levels appear when the companion app supplies them.

| | | |
| --- | --- | --- |
| ⚡ Charging started / stopped | 🪫 Low battery (5%) | 📶 Wi-Fi connected / disconnected |
| 🎧 Headphones connected / disconnected (with battery) | ✈️ Airplane mode | 🔕 Ring / vibrate / silent |
| 🔆 Adaptive brightness | 🔌 USB device | 🔓 Unlock |
| 🌙 Do Not Disturb | 💳 Hold near reader | ✅ Paid |

<p><img src="docs/readme-aurora/section-divider.svg" width="854" height="8" alt=""></p>

## 📥 Installation

1. Download **`DynamicIsland.apk`** from the [latest release](https://github.com/Arusaky/Dynamic-Island-/releases/latest) page and install it.
2. Open the app — on Home tap **Open accessibility** («Открыть спец. возможности») and turn on "Dynamic Island" («Динамический остров»).
   > On Android 13+ you'll see "Restricted setting": close it, open **App info → ⋮ → Allow restricted settings** and repeat step 2. The "⋮" menu item only appears after the first attempt.
3. Home → **Permissions** («Разрешения»): turn on **Notification access** («Доступ к уведомлениям») — without it there's no music, downloads or Clock timers.
4. There, tap **Calls** («Звонки») and allow access to the phone, call log and contacts — then the island shows incoming calls with any dialer.
5. On Android 12+ allow **Bluetooth** to see headphone names.
6. **Appearance → Position and size** («Оформление → Положение и размер») — the island turns red: move it until the red sits exactly over the camera and pick the width and height. Waterdrop camera — turn on **Like a notch** («Как вырез»).

> [!TIP]
> If the island disappears (Xiaomi and HyperOS, Oppo, realme, Samsung, Infinix…): **Permissions → Keep the island running** («Чтобы остров не закрывался») — unrestricted battery, autostart and locking in recent apps.

### If it won't install

| What the phone says | What to do |
| --- | --- |
| **"App blocked to protect your device"** / "Potentially harmful app" (Play Protect) | That's how Google treats any app not from Google Play that asks for accessibility. The code is open — you can check it. Play Store → profile icon → **Play Protect** → ⚙️ → temporarily turn off "Scan apps", install the island and turn it back on |
| **"There was a problem parsing the package"** | The file didn't download fully or was opened by the wrong app. Download `DynamicIsland.apk` from the release page in **Chrome** and open it from Chrome's downloads or **Files by Google**, not from TikTok, Telegram or video downloaders |
| **"App not installed"** over an old version | From 1.6.0 or older — uninstall the old version once: 1.6.1+ has a new signing key |
| **"Restricted setting"** / "App was denied access" when turning on the service | See step 2: **App info → ⋮ → Allow restricted settings** |
| **Installed, but there's no island** (Xiaomi, MIUI, HyperOS) | Turn the service on in Accessibility (step 2). Then **App info → Autostart** — on; **Battery saver** ("Activity control") → **No restrictions**; **Other permissions → "Display pop-up windows while running in the background"** — allow. And lock the island in recent apps: pull its card down |

New versions install over old ones; your settings are kept (from 1.6.0 or older — reinstall once, see above).

> [!TIP]
> You can update right in the island, or with [Obtainium](https://github.com/ImranR98/Obtainium): add `https://github.com/Arusaky/Dynamic-Island-` — the APK in releases is always called `DynamicIsland.apk`.

<p><img src="docs/readme-aurora/section-divider.svg" width="854" height="8" alt=""></p>

## 👆 Gestures

| Action | Result |
| --- | --- |
| Tap | Expand (can be changed: open the app, pause, next track, nothing) |
| Double tap / long press | Configurable, long press opens the app by default |
| Pull down | Expand — the capsule follows your finger |
| Pull up, tap or touch outside | Collapse |
| Push left / right | Next / previous track |
| Tap a ringing timer | Stop the alarm |

### ⏱️ My timers

<p align="center">
  <img src="docs/1.7.5/gallery/timers-en.webp" width="854" alt="My timers. Two named countdowns with independent controls">
</p>

Enable **Features → Behavior → Tapping the empty island → My timers**. Tap the idle island, choose My timers, then enter a duration and a name. Start a second timer while the first one runs.

<p><img src="docs/readme-aurora/section-divider.svg" width="854" height="8" alt=""></p>

## ⚙️ Settings

<p align="center">
  <img src="docs/1.7.5/gallery/palette-en.webp" width="854" alt="Custom download card with fill color and glass density controls">
</p>

Open **Appearance → Color and border → Individual cards**. Select a card and enable “Use a custom appearance”. Choose a fill and border. When glass is enabled, you can also adjust its density.

Four tabs:

- **Home** («Главная») — the live preview, whether the island is on, **permissions** and **Examples** («Примеры») with interactive island cards.
- **Features** («Функции») — what the island shows and how you handle it:
  - **Dynamic cards**, **notifications** and **events** — each can be turned off; notifications also have reply buttons, the number of text lines and the button color: lavender, system, from the avatar or custom.
  - **Lyrics** — in the expanded player.
  - **Gestures** and **Behavior** — when to show and collapse the island, the second-activity circle, haptics, turning the screen on for a call.
  - **System banners** — shortcuts to the Android settings where you turn off the pop-ups of the dialer, Clock and battery, so only the island shows these events.
  - **Extra controls** — Brief, steps, weather and VPN.
  - **General** — language and settings backups.
- **Appearance** («Оформление») — how the island looks:
  - **Position and size** — horizontal offset, top offset, width, height and Like a notch; the capsule updates on screen right away.
  - **Size with activity** — how much thicker and wider the capsule with an activity is than the idle one, with a live preview.
  - **Color and border** — overall appearance and individual card styles.
  - **Liquid Glass** *(experimental)* — a glass island and cards, glass density.
  - **Island expansion** — style ("Like a Fruit" with a jelly effect, "Spring", "Smooth", "No animation"), duration, elasticity, Reduce effects.
  - **Effects** — blur, live equalizer, Follow Vocals, shake, payment waves, artwork glow and battery saving.
- **About** («О приложении») — version and updates (an auto-check every 3 hours, Check now, What's new), instructions, navigation diagnostics and the GitHub page button («Страница GitHub») that leads here.

<p><img src="docs/readme-aurora/section-divider.svg" width="854" height="8" alt=""></p>

## 🧩 How it works

![Android 8+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)

<details>
<summary>For developers</summary>

<br>

Kotlin, Jetpack Compose, Material 3. Requires JDK 17 and Android SDK 35.

```bash
./gradlew assembleDebug     # app/build/outputs/apk/debug/app-debug.apk — for your own phone
./gradlew assembleRelease   # app-release-unsigned.apk — CI adds the release signature
```

Every push builds an APK in [GitHub Actions](https://github.com/Arusaky/Dynamic-Island-/actions). To release a new version, bump `versionName` and `versionCode` in `app/build.gradle.kts` and the version badge at the top of both READMEs, and add a `## [x.y.z]` section to [CHANGELOG.md](CHANGELOG.md) and [CHANGELOG.en.md](CHANGELOG.en.md) — after a push to the default branch the release with the APK and bilingual notes is created automatically. A `v*` tag works too.

| File | Responsible for |
| --- | --- |
| `service/IslandService.kt` | The accessibility service and two windows: drawing (full width, touches pass through) and touch (invisible, exactly over the island) |
| `service/NotifListener.kt` | Notification access: calls, downloads, timers from notifications |
| `service/MediaMonitor.kt` | Media sessions of any player, artwork and its color, lyrics |
| `service/SystemEvents.kt` | Charging, Wi-Fi, headphones, airplane mode, sound, brightness, USB, unlock |
| `lyrics/LyricsRepo.kt` | Lyrics: [LRCLIB](https://lrclib.net), then NetEase |
| `service/CallMonitor.kt` | Calls from the phone state, name and photo from contacts |
| `island/IslandOverlay.kt` | Choosing the main activity and the bubble, shape, springs, gestures |
| `island/Compact.kt`, `Expanded.kt` | Collapsed and expanded card views |
| `ui/` | The settings app |

Why two windows: if a window is resized during an animation, Android shows the old picture in the new place for a frame — and the island jitters. So the drawing window never changes its width, and the invisible touch window follows the island and forwards touches.

The signing key isn't stored in the repository: Gradle builds an unsigned APK, CI signs it with the key from GitHub secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`) and checks the certificate fingerprint. A local debug build is signed with the usual debug key.

</details>

<p><img src="docs/readme-aurora/section-divider.svg" width="854" height="8" alt=""></p>

## 💜 Credits

The idea and behavior come from [Dynamic Island for Windows](https://github.com/mihailkotovski/DynamicIsland) (mihailkotovski): spring animations, the player on click, a sideways push to change tracks, the ring timer, lyrics from LRCLIB. Lyrics — [LRCLIB](https://lrclib.net).

<div align="center">
<sub>Font <a href="https://github.com/rsms/inter">Inter</a> — SIL OFL 1.1 · Icons <a href="https://ionic.io/ionicons">Ionicons</a> — MIT · Made with <a href="https://claude.ai/code">Claude Code</a></sub>
</div>
