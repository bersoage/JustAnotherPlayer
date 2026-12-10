<p align="center"><img src="docs/logos/logo-b-horizontal-fondo-oscuro.png" alt="JustAnotherPlayer" width="560"></p>

# JustAnotherPlayer

**English** · [Español](README.es.md)

**The Android TV video player with its own sound panel: volume booster, Bluetooth balance, dialogue boost, bass, treble, echo, audio sync, and your choice of Dolby Vision or HDR10.**

Based on [Just (Video) Player](https://github.com/moneytoo/Player) by Marcel Dopita (moneytoo), public domain. Built first for **Android TV**, and it works on phones too.

> Made by **@Sr.BernS - Bernardo Soage - Corrientes, Argentina**

## 🤝 Better with FlareBelt

Just is the recommended player of **[FlareBelt](https://github.com/bersoage/FlareBelt)**, the video library by the same author. Together:

- **Installs itself:** FlareBelt downloads Just and keeps it up to date, no APK hunting.
- **Open and resume:** pick a movie or episode in FlareBelt and Just starts with the title, right where you left off.
- **Reports what you watched:** when you exit, Just tells FlareBelt how far you got. It marks it as watched, adds it to «Continue watching» and syncs it with **Simkl**.
- **Network videos:** files on your PC or NAS (SMB) reach Just through FlareBelt, with a large buffer for heavy files.
- **Translated subtitles:** if a video has subtitles in another language, Just translates them to yours on the device. The first time it downloads that language once; after that it works offline.

## 🆕 What's new (things no other player has)

### 🔊 Sound panel (fifth button on the bar)
- **Software volume booster:** from 0 to +12 dB.
- **Left / right balance:** also works with **Bluetooth headphones and speakers**, where Android has no balance of its own, because the player does it.
- **Dialogue boost:** raises the center channel of 5.1 / 7.1 movies, where dialogue usually lives, and mixes everything down to stereo.
- **Always stereo:** audio is decoded and mixed inside the player, never handed off to hardware that can't handle it.
- **Diagnostic line** that shows which audio is coming in and confirms processing is on.

![Sound panel](docs/capturas/en-panel-sonido.jpg)

### 🎚️ Effects: bass, treble and echo
Its own screen, opened from the sound panel. **Bass** and **Treble** from -12 to +12 dB, and **Echo** from 0 to 100 %, with adjustable delay (150 to 600 ms) and a **bounce** mode that sweeps left to right. No reverb, on purpose, so 4K videos don't bog down the processor.

![Effects](docs/capturas/en-efectos.jpg)

### ⏱️ Floating audio sync, ±3000 ms
Adjust it on a floating strip **over the video**, so you can watch the lips while you fix it. It stays up for 60 seconds and closes with OK. Hold the button down to move faster.

![Audio sync over the video](docs/capturas/en-sincronia.jpg)

### 🧠 Remembers every video
When you come back to a video, it restores its audio track, subtitle, screen mode, speed, sync offsets, balance, dialogue boost, booster and effects.

### 💬 Subtitles
Floating subtitle sync over the video (±10 s) and correct reading of ANSI files (accents and special characters), with a manual option in settings.

**Detected language:** if a subtitle track has no language tag, Just recognizes it from the first lines and shows it as «English (SRT) (detected)».

**Position and size** of subtitles from the same menu, with sample text and the video paused while you adjust.

**Automatic translation** of embedded subtitles into the language you choose (with Google ML Kit, offline once the language is downloaded), with the option to show the original in small text below. All from the subtitle button's own menu: tracks, «None», translate and show original.

![English subtitles translated to Spanish, with the original below](docs/capturas/es-subtitulos.jpg)

### 🎛️ A bar designed for the remote
Audio track and speed in plain sight, its own subtitle menu and **one-click Settings**, which pauses the video and leaves it as it was when you return. On a phone held upright, the bar shows only Subtitles and Audio track, and the rest goes in the ⋮ menu.

![Control bar](docs/capturas/en-barra.jpg)

### 🛟 Lifesaver
If playback gets stuck for 15 seconds (it happens over the network when seeking), Just lets you know and rebuilds the player at the same spot, without you having to exit and come back in.

### 📡 Network buffer and updates
Normal / Large / Maximum buffer for heavy files over the network, with the seconds loaded shown next to the time when the video comes over the network. The app tells you when there's a new beta and downloads it from GitHub (always after you confirm).

### 🌈 Dolby Vision or HDR10, your choice
If the file has both, you pick which one plays. No flicker in HDR10.

### 🌍 In 13 languages
English, Spanish, Brazilian Portuguese, Simplified Chinese, Japanese, Korean, German, French, Italian, Russian, Turkish, Indonesian and Hindi. Choose it in **Settings › General › Language** (or «Same as system»). Spotted a translation mistake? Open an [issue](https://github.com/bersoage/JustAnotherPlayer/issues) with the phrase and your fix, or go to **Settings › About › Translation mistake?**.

### 🎨 Its own design
Red seek bar with a white dot and red center, redesigned icons, an **animated equalizer** on the sound button (it only moves while playing), dark settings with a red accent, and the bar shows for **3 seconds at the start of every video**.

## What it keeps from Just Player

- Audio and subtitle tracks, speed control
- Swipe and double-tap to seek; brightness and volume gestures
- Pinch to zoom, screen fit (fit / crop), Picture in Picture
- Automatic frame rate matching on Android TV
- Formats: audio (AC3, EAC3, DTS, TrueHD, Opus, FLAC, AAC...), video (H.264, H.265, VP9, AV1...), MP4, MKV, WebM, TS containers and more, plus DASH, HLS and RTSP streaming
- No ads, no tracking and no unnecessary permissions

## Installation

1. Download the latest APK from [**Releases → beta**](https://github.com/bersoage/JustAnotherPlayer/releases/tag/beta) or straight from this fixed link, which always gets the latest beta: [`JustAnotherPlayer.apk`](https://github.com/bersoage/JustAnotherPlayer/releases/download/beta/JustAnotherPlayer.apk). After that, the app tells you when there's a new one.
2. Install it on your TV or phone. It's a **separate** app: it doesn't replace Just Player.
3. Open a video; the sound button is the fifth one on the bar.

On Android TV, it's handy to bring the APK over on a USB stick or with an app like Downloader.

## Status

Beta, under development. Changes are tested on a TCL TV with Bluetooth audio. If something doesn't work, open an *issue* with your device model.

## Help JustAnotherPlayer keep growing

JustAnotherPlayer is free and ad-free. Your support helps us maintain the project, make improvements and build new features.

<p>
  <a href="https://paypal.me/bersoage"><img src="docs/apoyo/paypal.svg" height="44" alt="PayPal"></a>&nbsp;
  <a href="https://cafecito.app/bersoage"><img src="docs/apoyo/cafecito.svg" height="44" alt="Cafecito"></a>
</p>

**PayPal:** from any country, with a card or PayPal account · **Cafecito:** from Argentina, with Mercado Pago

## Credits and license

- Development and design: **@Sr.BernS - Bernardo Soage - Corrientes, Argentina**
- Based on: [Just (Video) Player](https://github.com/moneytoo/Player) by Marcel Dopita (moneytoo), [Unlicense](LICENSE)
- Engine: [Media3 / ExoPlayer](https://github.com/androidx/media)
