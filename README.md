# HeadphonesShape PEQ

[![Version: 1.0.0](https://img.shields.io/badge/Version-1.0.0-ff8a1f)](#quick-start)
[![Platform: Android 9+](https://img.shields.io/badge/Platform-Android%209%2B-2ea44f?logo=android&logoColor=white)](#quick-start)
[![Kotlin + Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#build)
[![App ID: io.github.tom3k5.headphonesshapepeq](https://img.shields.io/badge/App%20ID-io.github.tom3k5.headphonesshapepeq-ff8a1f)](#quick-start)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Website: innovibe.pl](https://img.shields.io/badge/Website-innovibe.pl-ff8a1f)](https://innovibe.pl/en/headphonesshape-peq/)
[![Sponsor](https://img.shields.io/badge/Sponsor-Buy%20me%20a%20coffee-ff8a1f?logo=ko-fi&logoColor=white)](https://innovibe.pl/en/ko-fi/)
[![Follow @tom3k5](https://img.shields.io/github/followers/tom3k5?label=Follow%20%40tom3k5&style=social)](https://github.com/tom3k5)

**Standalone Android acoustic studio for headphone sound shaping, headphone-to-headphone target simulation (8,850+ AutoEQ models), and precision USB-C DAC/AMP hardware control — styled with the InnoVibe dark/warm visual system.**

[Website](https://innovibe.pl/en/headphonesshape-peq/) · [Sound Studio & Features](#sound-studio--features) · [Quick Start](#quick-start) · [Supported Hardware](#supported-hardware) · [Distribution](#distribution) · [Build](#build) · [Support & Feedback](#support--feedback) · [License & Acknowledgements](#license--acknowledgements)

---

## Sound Studio & Features

- **Headphone Simulation, `MY` Quick Switch & Acoustic Morphing:** Pair your current headphones once on **DAC** or **EQ** (`YOUR HEADPHONES`), switch instantly between recently connected models and active profile headphones in the **`MY`** tab (offline-ready), pick any of **8,850+ headphone measurements** or curated target curves (`Harman IE 2019`, `oratory1990`, `Harman OE 2018`, `Diffuse Field`, `Flat`) via `SIMULATE / TARGET`, and shape your sound with a live **0–100% Strength Morph** slider, expandable **Tone Tilt (`Bass / Vocals / Air`)** macro bar, and real-time clipping/auto-preamp assist.
- **Triple-Curve Acoustic Analyzer:** Real-time midrange-aligned (`300 Hz – 2 kHz`) response graph showing **Original** (`#5FA8FF`), **Target / Simulated Model** (`#E8B86B`), **Custom EQ Result** (`#FAFAF9`), optional **48 kHz Nyquist cramping** overlay, **XY / Hz / dB** node axis lock, and the compensation delta ribbon (`Gain / Clipping` aware).
- **Two Tactile Editing Modes:**
  - **Bipolar Graphic Mixer:** Frequency-sorted vertical faders around a dashed `0 dB` centerline (`+` amber boost / `−` cool cut) with `GainFeel` haptic ticks and double-tap reset to `0 dB`.
  - **Precision PEQ Editor:** Protected 450 ms **Hold `−` / `+`** band management, responsive grid (`2×5` for 9–10 bands), instant **band mute** (tap or double-tap), filter type switching, precision **`−` / `+`** micro-step controls across sliders, and **Equal-Loudness A/B** level delta readout.
- **Unified Profile & DAC Sync (`DAC` · `EQ` · `PROFILES`) & Multi-Format Export:** Selecting a saved profile sets your connected headphones on **DAC** and restores saved DAC playback settings (amp class, digital filter, gain, DRE, balance, global/pre-gain, max volume trim). Changing DAC playback settings or headphones marks the active profile modified so you can overwrite it or save under a new name from **EQ** or **PROFILES**. Includes library management (`Archive`, drag reorder, swipe actions, JSON backup/restore, haptic strength, USB auto-attach), export to **Equalizer APO (`.txt`)**, **PipeWire / EasyEffects (`equalizer#0` `.json`)**, and **normalized RBJ Biquad SOS**, and automatic EN/PL/ZH localization.
- **Full MOONDROP Position (`35D8:0123`) & Multi-DAC Control:** Native USB HID support for MOONDROP (including hardware slot A/B switching on Position), Fosi Audio (`DS3`), CrinEar, FiiO, SnowSky (including Bluetooth GAIA on `beta`/`perf`), TRN, Tanchjim, AFUL, Truthear, LETSHUOER, Kiwi Ears, EPZ, NiceHCK, Hi-MAX, and JCally — with a DAC **Hardware Limits** summary card, verified read-back, and zero background services.

---

## Quick Start

1. Install the Android APK (`io.github.tom3k5.headphonesshapepeq`, version `1.0.0`) on Android 9+ with USB OTG support.
2. Follow the first-run guide on **DAC** to grant USB access (if a DAC is attached) and pick **YOUR HEADPHONES**.
3. Open **EQ** to choose a target curve or simulate another headphone model with **SIMULATE / TARGET**, tune **Strength** or adjust bands in **Mixer** / **Precision PEQ**, then **HOLD TO SEND** to write to your DAC.

---

## Supported Hardware

<details>
<summary>Supported DAC Matrix &amp; PEQ Limits (expand)</summary>

| DAC / Family | USB VID:PID | Bands &amp; Filters | DAC Tab Controls |
|---|---|---|---|
| **MOONDROP Position** | `35D8:0123` | 8 (`PK, LS, HS, LP, HP`), `0.5 dB` preamp | `EQ INDEX`, `GLOBAL GAIN`, `PRE GAIN`, `MIC GAIN`, `HEADPHONES` |
| **Fosi Audio DS3** | `152A:889B` · UAC1 `20B1:80D5` | 32 (UAC1: 8), `PK, LS, HS, LP, HP, NO, AP, BP, BS` | `EQ`, `FILTER`, `LIGHT`, `GAIN`, `VOLUME`, `UPSAMPLING`, `USB MODE`, `GAME`, `HEADPHONES` |
| **CrinEar Protocol Micro / Max** | `3302:C20F` / `43CC` | 8 / 10 (`PK, LS, HS`; `LP, HP` on Max &amp; Micro) | `MAX VOLUME`, `FILTER`, `OUTPUT`, `BALANCE`, `MIC GAIN`, `HEADPHONES` |
| **TRN Black Pearl / SPACE II / EMBER-01** | `3302:43E8` / `4381` / `44D9` | 10 (`PK, LS, HS, LP, HP`) | `FILTER`, `OUTPUT`, `GAIN`, `BALANCE`, `MIC GAIN`, `DRE`, `VOLUME`, `HEADPHONES` |
| **Truthear KEYX / LETSHUOER LC01 / TP65 / Hi-MAX / Octave** | `3302:4362` / `43EF` / `4325` / `12CA` / `39C3` | 8 / 10 (`PK, LS, HS`; `PK` only on Octave) | `HEADPHONES` |
| **FiiO KA15 / K13 R2R / JA11 / JIEZI / Air Link** | `2972:0104` / `0120` / `0102` / `0151` / `0158` | 5 / 10 (`PK, LS, HS` on KA15 &amp; Air Link; +`LP, HP` on JA11; +`BP, LP, HP, AP` on K13 R2R &amp; JIEZI) | `VOLUME`, `STEPS`, `BALANCE`, `FILTER`, `OUTPUT`, `DRE`, `BRIGHTNESS`, `USB AUDIO`, `RESET`, `HEADPHONES` |
| **SnowSky Melody / Tiny A / RETRO NANO** | `2972:0126` / `0147` (`0146`) / `0A12:4007` | 10 (`PK, LS, HS` on Melody; +`LP, HP` on RETRO NANO; +`BP, LP, HP, AP` on Tiny A) | `VOLUME`, `STEPS`, `BALANCE`, `FILTER`, `GAIN`, `OUTPUT`, `DRE`, `MIC`, `LIGHT`, `BUTTONS`, `HEADPHONES` |
| **MOONDROP Dawn Pro 2 / FreeDSP Mini / DUSK-SP / MAY / Echo-A / CHU II DSP** | `35D8:011D` / `98D4` / `1499` / `1497`, `3302:12C5`, `31B2:0113` | 5–9 (`PK, LS, HS`; +`LP, HP` on Echo-A &amp; Dawn Pro 2) | `PRESET` (DUSK-SP / MAY), `GLOBAL GAIN`, `HEADPHONES` |
| **Kiwi Ears Allegro Mini / AD1 / AD1 Pro · JCally JM12** | `31B2:0111` / `0113`, `3302:20E3` | 5 (`PK` on Allegro Mini; `PK, LS, HS` on AD1 / AD1 Pro / JM12) | `EQ`, `GLOBAL GAIN`, `HEADPHONES` |

</details>

---

## Build

Requires **JDK 17+** (or JDK 21) and the **Android SDK** (`compileSdk 37.2`, `minSdk 28`, `targetSdk 36`):

```bash
cd android
./wsl-build.sh :core:test :app:testDebugUnitTest
./wsl-build.sh :app:lintRelease :app:assembleRelease
```

---

## Distribution

- 🌐 **Project homepage:** [**innovibe.pl/en/headphonesshape-peq/**](https://innovibe.pl/en/headphonesshape-peq/) (Polish: [**innovibe.pl/headphonesshape-peq/**](https://innovibe.pl/headphonesshape-peq/)) — overview, feature tour, screenshots, and browser EQ preview.
- 📦 **GitHub Releases & Obtainium:** Signed universal APKs and `SHA256SUMS` are published on [**GitHub Releases**](https://github.com/tom3k5/headphonesshape-peq/releases), ready for direct install or automatic updates via **Obtainium**.
- 🛡️ **F-Droid & IzzyOnDroid:** Pure FOSS Android build with Fastlane metadata in `fastlane/metadata/android/` (`en-US`, `pl-PL`, `zh-CN`), an F-Droid recipe in [`docs/distribution/io.github.tom3k5.headphonesshapepeq.yml`](docs/distribution/io.github.tom3k5.headphonesshapepeq.yml), and Google dependency metadata stripped (`dependenciesInfo` disabled).
- 📱 **Google Play:** Play-compliant App Bundle built via `./wsl-build.sh :app:bundlePlay` (external donation cards hidden via `SHOW_DONATE_LINKS = false`); Data Safety & Play Console declaration checklist in [`docs/distribution/README.md`](docs/distribution/README.md).

## Support & Feedback

- 🌐 **Project homepage & documentation:** [**InnoVibe — HeadphonesShape PEQ**](https://innovibe.pl/en/headphonesshape-peq/) ([PL](https://innovibe.pl/headphonesshape-peq/)).
- ☕ **Buy me a coffee:** Support continued development via [**InnoVibe Support**](https://innovibe.pl/en/ko-fi/) (or tap **Buy me a coffee…** at the bottom of the **Profiles** tab or inside **About, Privacy & Licences**).
- 🐛 **Bug & hardware reports:** Tap **REPORT BUG OR SEND FEEDBACK** in **Profiles → ABOUT · PRIVACY · LICENCES**, or **SEND REPORT** on unsupported DACs → [**github.com/tom3k5/headphonesshape-peq/issues**](https://github.com/tom3k5/headphonesshape-peq/issues).
- 🔒 **100% offline-first, zero telemetry:** No analytics, ads, or background traffic. HTTPS requests occur only when you fetch AutoEQ measurements/targets on demand. See [`PRIVACY.md`](PRIVACY.md).

---

## License & Acknowledgements

Licensed under the **Apache License, Version 2.0** (see [`LICENSE`](LICENSE), [`NOTICE`](NOTICE), and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)).

- **DSP, Sound Studio & Modifications:** Headphone sound-shaping & simulation studio features, Tone Tilt, Multi-Format Export, Triple-Curve Analyzer, MOONDROP Position support, and InnoVibe visual styling developed by `tom3k5`.
- **Upstream Foundation:** Built upon the Android app architecture, UI kit, USB HID/GAIA transport, and hardware protocol catalog derived from [**Contour**](https://github.com/Chronosauros/contour) by **Chronosaur** (Apache License 2.0 — see [`NOTICE`](NOTICE) and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)).
- **Acoustic Data & Protocols:**
  - [**jaakkopasanen/AutoEq**](https://github.com/jaakkopasanen/AutoEq) (`MIT`) — measurement index, PEQ target data, and acoustic reference curves.
  - [**jeromeof/devicePEQ**](https://github.com/jeromeof/devicePEQ) (`0BSD`) & [**EffectiveEquivalent/FreeDSP-Studio**](https://github.com/EffectiveEquivalent/FreeDSP-Studio) (`MIT`) — WalkPlay, FiiO, Fosi, TRN, and FreeDSP HID protocol references.
  - [**potatosalad775/eqcaps**](https://github.com/potatosalad775/eqcaps) (`CC0-1.0` data / `MIT` code) — device capability reference data consulted for MOONDROP Position.
  - [**tom3k5/moondrop-position-dac**](https://github.com/tom3k5/moondrop-position-dac) (`MIT`) — MOONDROP Position (`35D8:0123`) firmware `0.5` protocol work.
- **DSP, Formats & UX Inspirations (clean-room implementations, no external GPL code copied):**
  - **Audio EQ Cookbook** (Robert Bristow-Johnson) — biquad filter equations and normalized Second-Order Sections (`SOS`) coefficient export.
  - [**wwmm/easyeffects**](https://github.com/wwmm/easyeffects) (`GPL-3.0`) & [**crachecode/easyeffects-eq-presets**](https://gitlab.com/crachecode/easyeffects-eq-presets) — PipeWire / EasyEffects v7+ `equalizer#0` JSON preset format compatibility.
  - [**danipro93/cascaded-biquad-calculator**](https://gitlab.com/danipro93/cascaded-biquad-calculator) & [**vkahl/eq**](https://gitlab.com/vkahl/eq) — cascaded biquad SOS (`b0, b1, b2, a1, a2`) table & export conventions.
  - [**x42/fil4.lv2**](https://gitlab.com/x42/fil4.lv2) (`GPL-2.0`) — precision parameter micro-steps, axis-lock workflow, Equal-Loudness A/B level delta indication, and 48 kHz vs 384 kHz Nyquist cramping visualization concept.
  - [**sncore/novaeq**](https://gitlab.com/sncore/novaeq) — 3-band *Tone Tilt* macro control (`Bass / Vocals / Air`) concept layered over precision parametric EQ (`ToneTilt.kt`).
  - [**pinapelz/fiio-snowsky-echo-flac-tool**](https://gitlab.com/pinapelz/fiio-snowsky-echo-flac-tool) — explicit per-device hardware limits & capabilities card on the DAC screen (`DeviceSpecs.kt`).
  - **Equalizer APO** & **squig.link** — parametric EQ text interoperability and preamp reference display conventions.

Unofficial open-source software; not affiliated with or endorsed by MOONDROP, CrinEar, FiiO, SnowSky, TRN, Tanchjim, Kiwi Ears, Fosi Audio, Truthear, LETSHUOER, or any other hardware manufacturer.
