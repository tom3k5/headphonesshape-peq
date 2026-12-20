# HeadphonesShape PEQ

[![Version: 1.0.0](https://img.shields.io/badge/Version-1.0.0-ff8a1f)](#quick-start)
[![Platform: Android 9+](https://img.shields.io/badge/Platform-Android%209%2B-2ea44f?logo=android&logoColor=white)](#quick-start)
[![Kotlin + Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#build--verification)
[![App ID: io.github.tom3k5.headphonesshapepeq](https://img.shields.io/badge/App%20ID-io.github.tom3k5.headphonesshapepeq-ff8a1f)](#quick-start)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Website: innovibe.pl](https://img.shields.io/badge/Website-innovibe.pl-ff8a1f)](https://innovibe.pl/en/headphonesshape-peq/)
[![Sponsor](https://img.shields.io/badge/Sponsor-Buy%20me%20a%20coffee-ff8a1f?logo=ko-fi&logoColor=white)](https://innovibe.pl/en/ko-fi/)
[![Follow @tom3k5](https://img.shields.io/github/followers/tom3k5?label=Follow%20%40tom3k5&style=social)](https://github.com/tom3k5)

**Standalone Android acoustic studio for headphone sound shaping, headphone-to-headphone target simulation (8,850+ AutoEQ models), and precision USB-C DAC/AMP hardware control — offline-first, zero telemetry, styled with the InnoVibe dark/warm visual system.**

[Website & Browser Demo](https://innovibe.pl/en/headphonesshape-peq/) · [Sound Studio & Features](#sound-studio--features) · [Quick Start](#quick-start) · [Supported Hardware](#supported-hardware) · [Distribution & Editions](#distribution--editions) · [Build & Verification](#build--verification) · [Support & Privacy](#support--privacy) · [License & Acknowledgements](#license--acknowledgements)

---

## Sound Studio & Features

- **Headphone Simulation, `MY` Quick Switch & Acoustic Morphing:** Pair your current headphones once on **DAC** or **EQ** (`YOUR HEADPHONES`), switch instantly between recently connected models and active profile headphones in the **`MY`** tab (offline-ready from local cache), browse **8,850+ AutoEQ measurements** or curated target curves (`Harman IE 2019`, `oratory1990`, `Harman OE 2018`, `JM-1 / B&K 5128`, `LMG 5128`, `Diffuse Field`, `Flat`) via `SIMULATE / TARGET`, and shape your sound with a live **0–100% Strength Morph** slider, expandable **Tone Tilt (`Bass / Vocals / Air`)** macro bar, and real-time clipping/auto-preamp headroom guard.
- **High-Precision Psychoacoustic AutoEQ Solver & Loudness-Matched Hardware A/B:** Built-in Levenberg-Marquardt PEQ fitter that achieves **`0.09–0.13 dB` RMS (`20 Hz – 10 kHz`)** on measured 8–10 band DAC simulations (e.g., `0.126 dB` RMS / `0.488 dB` max on 8-band MOONDROP Position and `0.101 dB` RMS / `0.302 dB` max on 10-band TRN Black Pearl for `KZ ZSN Pro X → Simgot EW300`; `0.090–0.120 dB` RMS on `AutoEq Default` retargets), while strictly enforcing acoustic bounds (`PEAK ≤ 9 kHz` when `HIGH_SHELF` is available, `≤ 10 kHz` on PEAK-only DACs, `LS 40–300 Hz` / `HS 5–12 kHz` with `Q 0.40–0.75`, `PEAK Q ≤ 6.0`, `18 dB/oct` narrow-dip protection, bandwidth-aware opposing-pair regularization, rig-aware default target filtering with an explicit toggle for other couplers, anti-clipping headroom, and live `20 Hz – 10 kHz` RMS + `>10 kHz` residual reporting). Separately, hardware A/B comparison applies **ITU-R BS.1770-4 K-weighted Equal-Loudness** compensation (comparing against factory Default on MOONDROP Position and `0.1 dB` RAM-only bypass on TRN Black Pearl).
- **Triple-Curve Acoustic Analyzer:** Real-time midrange-aligned (`300 Hz – 2 kHz`) frequency response graph showing **Original** (`#5FA8FF`), **Target / Simulated Model** (`#E8B86B`), **Custom EQ Result** (`#FAFAF9`), optional **48 kHz vs 384 kHz Nyquist cramping** overlay, **XY / Hz / dB** drag axis lock, and live gain/clipping feedback.
- **Two Tactile Editing Modes:**
  - **Bipolar Graphic Mixer:** Frequency-sorted vertical faders around a dashed `0 dB` centerline (`+` amber boost / `−` cool cut) with `GainFeel` haptic ticks and double-tap reset to `0 dB`.
  - **Precision PEQ Editor:** Protected 450 ms **Hold `−` / `+`** band management, responsive grid (`2×5` for 9–10 bands), instant **band mute** (tap or double-tap), per-device filter type switching (`PK`, `LS`, `HS`, `LP`, `HP`, plus `BP`, `NO`, `AP`, `BS` on capable DACs), micro-step **`−` / `+`** fine-tuning, and **Equal-Loudness A/B** level-matched comparison.
- **Unified Profile & DAC Sync (`DAC` · `EQ` · `PROFILES`) & Multi-Format Export:** Selecting a saved profile updates your connected headphones on **DAC** and restores saved DAC playback settings (amp class, digital filter, gain, DRE, balance, global/pre-gain, max volume trim). Editing DAC settings or headphones marks the active profile modified so you can overwrite it or save under a new name from **EQ** or **PROFILES**. Includes library management (`Archive`, drag reorder, swipe actions, full JSON library backup/restore, haptic strength, USB auto-attach), multi-format export to **Equalizer APO (`.txt`)**, **PipeWire / EasyEffects (`equalizer#0` `.json`)**, and **normalized RBJ Biquad SOS**, and built-in **English / Polish / Simplified Chinese** localization.
- **Author-Verified Hardware (MOONDROP Position & TRN Black Pearl) + Shared Multi-DAC Catalog:** Directly tested, refined, and hardware-verified by the author on **MOONDROP Position (`35D8:0123`)** (8-band PEQ, hardware slot A/B switching, `0.5 dB` preamp) and **TRN Black Pearl (`3302:43E8`)** (10-band PEQ with LP/HP filters, digital filter, output class, gain, DRE, balance, volume). Another **29 USB-C DACs** (Fosi Audio `DS3`, CrinEar, FiiO, SnowSky, TANCHJIM, AFUL, Truthear, LETSHUOER, Kiwi Ears, EPZ, NiceHCK, Hi-MAX, JCally `JM12` & beta `PJ3`, and more) are included via the shared upstream device database from [**Contour**](https://github.com/Chronosauros/contour) — they should work out of the box, though they have not been personally tested by this project's author (hardware feedback is very welcome!). Includes a per-device **Hardware Limits** card, verified read-back after every flash, and zero background services. Once flashed to DAC memory, your EQ stays active across Android, iOS, Windows, Linux, consoles, and DAPs.

---

## Quick Start

1. Install **HeadphonesShape PEQ** (`io.github.tom3k5.headphonesshapepeq`, `v1.0.0`) on **Android 9+** from an app store once published (Google Play / F-Droid — see [Distribution & Editions](#distribution--editions)) or [build from source](#build--verification).
2. Connect a supported USB-C DAC/AMP over USB-OTG (optional — **Offline Studio** works without hardware), grant USB permission when prompted, and select **YOUR HEADPHONES** on **DAC** or **EQ**.
3. Pick a target curve or simulate another headphone model via **SIMULATE / TARGET**, refine with **Strength**, **Tone Tilt**, **Mixer**, or **Precision PEQ**, audition with level-matched **A/B**, and **HOLD TO SEND** to flash and verify the curve in DAC hardware memory.

---

## Supported Hardware

- **Directly tested & verified by the author:** **MOONDROP Position (`35D8:0123`)** and **TRN Black Pearl (`3302:43E8`)** — both units have been personally tested, refined, and verified end-to-end on real hardware with HeadphonesShape PEQ.
- **Shared upstream device catalog (29 additional models, including beta):** All remaining DACs in the matrix below come from the shared upstream device database inherited from [**Contour**](https://github.com/Chronosauros/contour) (including beta `JCALLY PJ3`). They should work properly, but have **not been personally tested by this project's author** — if you try one, **feedback and compatibility reports are warmly welcome** via [GitHub Issues](https://github.com/tom3k5/headphonesshape-peq/issues) or `hspeq@innovibe.pl`.

<details>
<summary>Supported DAC Matrix &amp; PEQ Limits — 31 device records (expand)</summary>

| DAC / Family | USB VID:PID | Bands &amp; Filters | DAC Tab Controls |
|---|---|---|---|
| **MOONDROP Position** | `35D8:0123` | 8 (`PK, LS, HS, LP, HP`), `0.5 dB` preamp | `EQ INDEX`, `GLOBAL GAIN`, `PRE GAIN`, `MIC GAIN`, `HEADPHONES` |
| **Fosi Audio DS3** | `152A:889B` · UAC1 `20B1:80D5` | 32 (UAC1: 8), `PK, LS, HS, LP, HP, NO, AP, BP, BS` | `EQ`, `FILTER`, `LIGHT`, `GAIN`, `VOLUME`, `UPSAMPLING`, `USB MODE`, `GAME`, `HEADPHONES` |
| **CrinEar Protocol Micro / Max** | `3302:C20F` / `43CC` | 8 / 10 (`PK, LS, HS`; `LP, HP` on Max &amp; Micro) | `MAX VOLUME`, `FILTER`, `OUTPUT`, `BALANCE`, `MIC GAIN`, `HEADPHONES` |
| **TRN Black Pearl / TANCHJIM SPACE II / AFUL EMBER-01** | `3302:43E8` / `4381` / `44D9` | 10 (`PK, LS, HS, LP, HP`) | `FILTER`, `OUTPUT`, `GAIN`, `BALANCE`, `MIC GAIN`, `DRE`, `VOLUME`, `HEADPHONES` |
| **Truthear KEYX / LETSHUOER LC01 / EPZ TP65 / Hi-MAX / NiceHCK Octave** | `3302:4362` / `43EF` / `4325` / `12CA` / `39C3` | 8 / 10 (`PK, LS, HS`; `PK` only on Octave) | `HEADPHONES` |
| **FiiO KA15 / K13 R2R / JA11 / JIEZI / Air Link** | `2972:0104` / `0120` / `0102` / `0151` / `0158` | 5 / 10 (`PK, LS, HS` on KA15 &amp; Air Link; +`LP, HP` on JA11; +`BP, LP, HP, AP` on K13 R2R &amp; JIEZI) | `VOLUME`, `STEPS`, `BALANCE`, `FILTER`, `OUTPUT`, `DRE`, `BRIGHTNESS`, `USB AUDIO`, `RESET`, `HEADPHONES` |
| **SnowSky Melody / Tiny A / RETRO NANO** | `2972:0126` / `0147` (`0146`) / `0A12:4007` | 10 (`PK, LS, HS` on Melody; +`LP, HP` on RETRO NANO; +`BP, LP, HP, AP` on Tiny A) | `VOLUME`, `STEPS`, `BALANCE`, `FILTER`, `GAIN`, `OUTPUT`, `DRE`, `MIC`, `LIGHT`, `BUTTONS`, `HEADPHONES` |
| **MOONDROP Dawn Pro 2 / FreeDSP Mini / DUSK-SP / MAY / Echo-A / CHU II DSP** | `35D8:011D` / `98D4` / `1499` / `1497`, `3302:12C5`, `31B2:0113` | 5–9 (`PK, LS, HS`; +`LP, HP` on Echo-A &amp; Dawn Pro 2) | `PRESET` (DUSK-SP / MAY), `GLOBAL GAIN`, `HEADPHONES` |
| **Kiwi Ears Allegro Mini / AD1 / AD1 Pro · JCally JM12 / PJ3 (beta)** | `31B2:0111` / `0113` / `1132`, `3302:20E3` | 5–6 (`PK` on Allegro Mini; `PK, LS, HS` on AD1 / AD1 Pro / JM12 / PJ3) | `EQ`, `GLOBAL GAIN`, `HEADPHONES` |

Full per-device protocol records live in [`devices/README.md`](devices/README.md) and [`devices/`](devices/).

</details>

---

## Distribution & Editions

End-user Android binaries are distributed **exclusively through app stores** (once published). This GitHub repository hosts the **Apache-2.0 source code only** — prebuilt APK/AAB files are not published as GitHub Releases.

| Channel | Variant &amp; Model | Notes |
|---|---|---|
| **GitHub Repository** | Source code only (`Apache 2.0`) | Full auditable source code, device records, and unit/parity tests — no binary GitHub Releases. |
| **Google Play Store** *(coming soon)* | `play` App Bundle (`Free` + optional `Pro Lifetime` one-time, `$5.99` / `19.99 PLN`) | **Free:** full DSP engine, USB-C DAC control, unlimited AutoEQ &amp; `SIMULATE / TARGET` auditioning, 1 saved custom profile, 1 headphone in `MY`.<br>**Pro Lifetime** *(one-time Google Play purchase — `$5.99` USD / `19.99 PLN` or local store equivalent, no subscription)*: unlimited saved profiles, unlimited `MY` headphones, full JSON backup/restore, and multi-format export (`APO .txt`, `EasyEffects .json`, `RBJ Biquad SOS`, share).<br>Uses isolated `playImplementation` Google Play Billing (`billing-ktx:9.2.1`) and clean Play support/privacy pages (`innovibe.pl/en/headphonesshape-peq/play/`). |
| **F-Droid** *(coming soon)* | Pure FOSS `release` source build | Zero Google Play / proprietary dependencies (`NoopBillingGateway`, `dependenciesInfo` disabled). Fastlane metadata lives in [`fastlane/metadata/android/`](fastlane/metadata/android/) and build recipe in [`docs/distribution/io.github.tom3k5.headphonesshapepeq.yml`](docs/distribution/io.github.tom3k5.headphonesshapepeq.yml). |
| **Project Website** | Interactive browser demo &amp; overview | [**innovibe.pl/en/headphonesshape-peq/**](https://innovibe.pl/en/headphonesshape-peq/) · [**innovibe.pl/headphonesshape-peq/**](https://innovibe.pl/headphonesshape-peq/) (PL). |

See [`docs/distribution/README.md`](docs/distribution/README.md) for the channel build matrix and metadata notes.

---

## Build & Verification

Requires **JDK 17+** (or JDK 21) and the **Android SDK** (`compileSdk 37.2`, `minSdk 28`, `targetSdk 36`). All core DSP, AutoEQ, export, and hardware protocol codecs live in the pure-JVM `:core` module; Android UI, USB transport, and isolated billing gateways live in `:app`.

```bash
cd android
# Core DSP/protocol suite + Debug & Google Play policy unit tests
./wsl-build.sh :core:test :app:testDebugUnitTest :app:testPlayUnitTest

# Pure FOSS release build (zero Google Play dependencies)
./wsl-build.sh :app:lintRelease :app:assembleRelease

# Google Play App Bundle (R8 minified, isolated Play Billing)
./wsl-build.sh :app:lintPlay :app:bundlePlay
```

---

## Support & Privacy

- 🌐 **Project homepage & browser demo:** [**InnoVibe — HeadphonesShape PEQ**](https://innovibe.pl/en/headphonesshape-peq/) ([PL](https://innovibe.pl/headphonesshape-peq/)).
- 📱 **Google Play support & policy:** [**innovibe.pl/en/headphonesshape-peq/play/**](https://innovibe.pl/en/headphonesshape-peq/play/) ([PL](https://innovibe.pl/headphonesshape-peq/play/)) · email: `hspeq@innovibe.pl`.
- 🐛 **Bug & hardware reports (open source):** Tap **REPORT BUG OR SEND FEEDBACK** in **Profiles → ABOUT · PRIVACY · LICENCES**, or **SEND REPORT** on unsupported DACs → [**github.com/tom3k5/headphonesshape-peq/issues**](https://github.com/tom3k5/headphonesshape-peq/issues) (Google Play builds open a pre-filled `mailto:hspeq@innovibe.pl` draft).
- ☕ **Support development:** In Google Play via the optional one-time **Pro Lifetime** upgrade (`$5.99` / local store equivalent); for open-source users, optionally via [**InnoVibe Support (Ko-fi)**](https://innovibe.pl/en/ko-fi/).
- 🔒 **Offline-first & zero telemetry:** No analytics SDKs, ads, user accounts, or background traffic. Network access runs only when you fetch AutoEQ measurements/targets on demand (and via Google Play Billing in the `play` build when checking or completing a `Pro Lifetime` purchase). See [`PRIVACY.md`](PRIVACY.md) (FOSS) and [`android/app/src/play/PRIVACY_PLAY.md`](android/app/src/play/PRIVACY_PLAY.md) (Google Play).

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

Unofficial open-source software; not affiliated with or endorsed by MOONDROP, CrinEar, FiiO, SnowSky, TRN, TANCHJIM, Kiwi Ears, Fosi Audio, Truthear, LETSHUOER, or any other hardware manufacturer.
