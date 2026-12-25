# Conversations M3

A unified **Material 3 Expressive** conversations home screen widget for Android 12+ (API 31+), built with **Jetpack Glance**, **Jetpack Compose**, `androidx.graphics.shapes`, and pure **Material You Dynamic Color** (no fixed brand colors).

- **100% on-device & event-driven** — uses Android's native `NotificationListenerService` with zero background polling and zero battery drain.
- **No third-party APIs, no logins, no ads, no trackers.**
- **No `INTERNET` permission** — your messages and avatars physically cannot leave your device.
- **Languages:** English (`en`) & Ukrainian (`uk`) with instant in-app switching.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/01_home_widget.png" width="19%" alt="Home screen 4x4 widget" />
  <img src="docs/screenshots/02_widget_preview.png" width="19%" alt="Live 4-size widget preview" />
  <img src="docs/screenshots/03_apps_picker.png" width="19%" alt="Messenger & app picker" />
  <img src="docs/screenshots/04_feed.png" width="19%" alt="Conversations feed" />
  <img src="docs/screenshots/05_settings_ukraine.png" width="19%" alt="Settings & Made in Ukraine" />
</p>

---

## Features

- **Unified Across All Your Messengers**
  - Automatically detects and enables installed defaults (**Telegram**, **Telegram Web**, **Slack**, **Google Messages**, **Viber**) on first launch.
  - Built-in searchable **Apps Picker** with popular messengers pinned at the top — add or remove **WhatsApp, Signal, Instagram, Discord, Messenger**, or any other app in one tap.
- **Smart Notification Parsing & Noise Filtering**
  - Parses `NotificationCompat.MessagingStyle` (`EXTRA_MESSAGES`, `Person.icon` / `largeIcon`, group titles, unread counts, and localized media labels like *Photo*, *Video*, *Voice message*, *Document*).
  - Reliable fallback parser (`EXTRA_TITLE`, `EXTRA_TEXT_LINES`, `EXTRA_BIG_TEXT`, `EXTRA_TEXT`) for messengers like **Viber**.
  - Automatically filters out service notifications (group summaries, ongoing/foreground services, sync/backup progress, typing indicators), missed calls, and emoji reactions.
- **Tap Directly Into the Exact Chat**
  - Tapping any conversation launches the exact chat via its saved notification `contentIntent` (`PendingIntent`), with an automatic fallback to opening the messenger app if the `PendingIntent` has expired.
- **4 Adaptive Material 3 Expressive Layouts (`SizeMode.Exact`)**
  - **`4×1`** — Horizontal strip of up to 5 organic M3 avatars (`androidx.graphics.shapes`) with unread count & messenger mini-icon badges.
  - **`2×2`** — Compact 2×2 grid of 4 avatar tiles with contact name, unread badge, and messenger mini-icon.
  - **`4×3` / `4×4`** — Scrollable `LazyColumn` of expressive pill cards dynamically sized to your launcher's exact dp height so **3 or 4 full cards** fit cleanly with zero cut-off rows, while swiping scrolls smoothly through up to 30 chats.
  - Clean M3 Expressive **“All caught up”** empty state with a scalloped checkmark badge, local downscaled WebP avatar caching (`96×96`), and Dynamic Color monograms when no contact photo is available.
- **Two Display Modes + Interactive Demo Mode**
  - **Unread only** — read a chat in your messenger and it disappears from the widget immediately.
  - **Recent conversations** — keeps up to 30 recent chats locally in DataStore and clears the unread badge once read.
  - **Demo mode** — preview all 4 widget sizes instantly with sample chats in English or Ukrainian.

---

## Privacy & Permissions

Conversations M3 does **not** declare `android.permission.INTERNET` in its [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml). Everything runs locally on your phone.

| Permission / Access | Purpose | Required? |
|---|---|---|
| Notification Access (`BIND_NOTIFICATION_LISTENER_SERVICE`) | Read incoming chat notifications from the messengers you select | Yes |
| `RECEIVE_BOOT_COMPLETED` | Rebind listener and refresh widgets after reboot | Automatic |

---

## Installation

1. Download the latest signed APK from [**GitHub Releases**](https://github.com/kirdeleg/conversations-widget-m3/releases/latest).
2. Install the APK on your Android 12+ device.
3. Open **Conversations** and grant **Notification Access**.
   - **Android 13–16 note (Restricted Settings):** If the switch in Notification Access is greyed out for sideloaded APKs, tap **Open app info** inside the app → tap the **⋮** menu (top right) → **Allow restricted settings** → return and enable Notification Access.
4. Pick your messengers in the **Apps** tab and tap **Add widget to home screen** (or add **Conversations** from your launcher's widget picker).

> Tip: Works seamlessly with [Obtainium](https://github.com/ImranR98/Obtainium) for automatic updates directly from GitHub Releases.

---

## Building from Source

Requirements: **JDK 17**, **Android SDK (API 36)**, Gradle wrapper included.

```bash
git clone https://github.com/kirdeleg/conversations-widget-m3.git
cd conversations-widget-m3
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

For local release builds, configure your own keystore in `local.properties` (excluded from Git):

```properties
signing.storeFile=/path/to/release.jks
signing.storePassword=...
signing.keyAlias=...
signing.keyPassword=...
```

---

## Made in Ukraine 🇺🇦

This widget was created in Ukraine during Russian missile and drone bombings.
It is completely free and has no ads or trackers. If you enjoy using it, please consider supporting Ukraine:

- **UNITED24** (official fundraising platform of Ukraine): https://u24.gov.ua/donate
- **Come Back Alive** (largest Ukrainian defense & humanitarian charity): https://savelife.in.ua/en/donate-en/

---

## License

**All Rights Reserved (Source-Available)** — see [`LICENSE`](LICENSE) for full terms.
The source code is published for transparency, security auditing, and personal builds only. Redistribution of modified or rebranded builds is not permitted without written permission.
