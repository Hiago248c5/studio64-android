# Studio 64 Player for Android

Play Super Mario 64 hacks made with **Studio 64, by supermochi64**, on your phone, with touch
controls.

Studio 64 runs the real game (sm64ex compiled to WebAssembly). This app runs that same engine in
a full-screen WebView, with an on-screen analog stick, buttons, Bluetooth controller support and
10 languages.

This repository contains only the Android app. Studio 64 itself lives in the official repository,
[supermochi64/studio64](https://github.com/supermochi64/studio64), and is downloaded from there
when the game is built.

## What you need

| | |
|---|---|
| **Your ROM** | Super Mario 64, **USA** version (`.z64`, `.n64`, `.v64` or zipped). Nothing from it is included here. |
| **A GitHub account** | Free. If you have no PC, this is where the game is built, in the cloud. |
| **Android 7.0 or newer** | With an up-to-date WebView / Chrome. |

The game engine is built **from your ROM**, once. It contains Nintendo's code and assets, so it is
never included in the public APK and must never be published.

## No PC: your personal APK, built in the cloud (from your phone)

1. **Make a private copy of this repository.** In your phone's browser, use **Use this template →
   Create a new repository → Private**, or open `github.com/new/import`, paste
   `https://github.com/Hiago248c5/studio64-android` and choose **Private**.
   A regular fork won't work: a fork of a public repository is always public.
2. **Add your ROM.** In your private copy, open the `rom/` folder and use **Add file → Upload
   files**. (Or, instead, create the secret `SM64_ROM_URL` with a private download link to your ROM:
   *Settings → Secrets and variables → Actions*.)
3. **Run the build.** **Actions** tab → enable workflows if asked → **Personal APK (needs your
   ROM)** → **Run workflow**. It takes about 20-40 minutes.
4. **Download and install.** Open the finished run and download **Studio64-Personal-APK** under
   *Artifacts*. The zip contains `Studio64-Personal.apk`. Install it (allow "install unknown apps").

The personal APK comes with the original game and Studio 64's sample hacks. It installs next to
the public player and is for you only: don't share it.

The workflow refuses to run in a public repository, and the public build refuses to run if a ROM
is found in the repository.

## The editor and the AI assistant, without a PC (Codespaces)

The app is a player. To make hacks with the full Studio 64 editor and its AI assistant from your
phone or tablet, run Studio 64 in a GitHub Codespace (a computer in the cloud, opened in the browser):

1. On this repository's page: **Code → Codespaces → Create codespace on main**.
2. Wait for it to install (a few minutes). Studio 64 starts by itself on port **8064**: open it from
   the **Ports** tab (globe icon) or the notification.
3. The first time, drop your ROM in the page; it builds the game (20-30 minutes, once).
4. Make your hack. Set up the AI assistant in Studio 64's AI settings (your own key or login).
5. **Share → Playable game**, download the zip, and import it in the app.

Free GitHub accounts include about 60 hours of Codespaces a month. Stop the Codespace when you're
done (github.com/codespaces → ⋯ → Stop). Keep port 8064 private (the default). A tablet, or a phone
in landscape, works best: the editor is made for mouse and keyboard.

## With a PC

In Studio 64, use **Share → Playable game** and import the `name-playable.zip` in the app
(**Import** button, or "Open with"). You can also play straight from your PC over Wi-Fi: start
Studio 64 with `HOST=0.0.0.0 ./start-studio64.sh` and use **Play from PC** in the app.

## Other people's hacks

Once the app has the engine (from your personal APK or an imported playable game), any
**`.s64hack`** file can be imported and played. `.s64hack` files contain nothing from Nintendo, so
they can be shared freely.

## Controls

| On screen | N64 |
|---|---|
| Analog stick (appears where your thumb lands, left half) | Analog stick, with pressure |
| A / B / Z | A / B / Z (slide your finger from A to B) |
| Yellow ▲ ▼ ◀ ▶ | C buttons (camera) |
| R / START | R (camera mode) / Start (pause) |
| ⚙ | Size, opacity, vibration, stick mode |
| Android Back | Level list; from the list, back to the library |

Bluetooth controllers work too; the on-screen buttons hide when one is connected. The language
follows the system, or the one picked on the home screen (Português, English, Español, Français,
Deutsch, Italiano, Русский, 日本語, 简体中文, 한국어).

## Building the public APK

- **GitHub:** the **Android APK (public)** workflow runs on every change in `android/` and publishes
  the APK as the release `android-v<versionName>` (from `android/app/build.gradle`). Raise
  `versionName` and `versionCode` there to make a new release.
- **Android Studio / Gradle:** `gradle -p android :app:assembleRelease` (Gradle 8.7, JDK 17).
- **Without Gradle:** `android/tools/build_apk.sh <build-tools dir> <android.jar> <keystore> <password>`,
  using only aapt2, d8, zipalign and apksigner. The Java code avoids inner and anonymous classes on
  purpose: the d8 from build-tools 34, run on JDK 21, crashes on them.

## Files

- `android/app/src/main/java/net/studio64/player/`: `MainActivity` (the WebView), `PageClient`
  (serves the pages), `Importer` (playable games, `.s64hack`, the cloud pack), `JsBridge`, `Strings`
- `android/app/src/main/assets/touch/touch.js`: the touch controls and the virtual gamepad
- `android/app/src/main/assets/launcher/`: the library screen and its translations (`i18n.js`)
- `android/tools/cloud_build.mjs`: builds Studio 64 from the ROM without a screen and makes the pack
- `.github/workflows/personal-apk.yml`: the personal APK (private repository + ROM)
- `.github/workflows/android-apk.yml`: the public APK (no game inside)
- `.devcontainer/`: Studio 64 (the editor) in a GitHub Codespace

## Legal

The public APK contains nothing from Nintendo. The personal APK and imported games are made from
**your own ROM** and contain Nintendo's code, graphics and sounds: play them yourself, don't publish
them. Studio 64 is a project by **supermochi64**, under the MIT license. This is a fan project, not
affiliated with or endorsed by Nintendo. *Super Mario 64* and Mario are trademarks of Nintendo.
