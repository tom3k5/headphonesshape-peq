<div align="center">

<img src="fastlane/metadata/android/en-US/images/icon.png" alt="HeadphonesShape PEQ icon" width="76" height="76" />

# HeadphonesShape PEQ

**Make your headphones sound better in seconds — and save your EQ straight into your USB-C DAC.**<br />
Simple for everyday listening, full **5–32 band Parametric EQ** when you want precision: **6,200+ built-in OPRA headphone models (12,500+ presets)** and direct USB-C DAC/AMP hardware control across **39 supported DAC profiles** — zero accounts, ads, or telemetry.

[![Version: 1.0.0 (100)](https://img.shields.io/badge/Version-1.0.0_(100)-ff8a1f)](#get-the-app--editions)
[![Platform: Android 9+](https://img.shields.io/badge/Platform-Android%209%2B-2ea44f?logo=android&logoColor=white)](#quick-start)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Live Demo: innovibe.pl](https://img.shields.io/badge/Live%20Demo-innovibe.pl-ff8a1f)](https://innovibe.pl/en/headphonesshape-peq/)
[![Buy me a coffee](https://img.shields.io/badge/Support-Buy%20me%20a%20coffee-ff8a1f?logo=ko-fi&logoColor=white)](https://innovibe.pl/en/ko-fi/)

[Interactive Browser Demo](https://innovibe.pl/en/headphonesshape-peq/) · [Why HeadphonesShape PEQ](#why-headphonesshape-peq) · [AutoEQ Precision](#autoeq-solver-precision) · [Get the App](#get-the-app--editions) · [39 Supported DACs](#supported-hardware) · [Build from Source](#build--verification)

<br />

<img src="fastlane/metadata/android/en-US/images/featureGraphic.png" alt="HeadphonesShape PEQ — Your sound. Your DAC. Parametric EQ, AutoEQ, and USB-C DAC studio" width="760" />

</div>

---

<table>
  <tr>
    <td align="center" width="25%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="Simple Mode: Simgot Audio EW300 to 7Hz Zero 2 simulation, Strength scaling, and Bass/Vocals/Air Tone Tilt on TRN Black Pearl" width="210" /><br />
      <sub><strong>Simple Mode</strong><br />One-tap presets, Strength &amp; Tone Tilt</sub>
    </td>
    <td align="center" width="25%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="Expert (PEQ) and 10-Band Mixer: TRN Black Pearl, EW300 to 7Hz Zero 2 simulation, 48 kHz Nyquist check, and matched A/B" width="210" /><br />
      <sub><strong>Expert (PEQ) &amp; 10-Band Mixer</strong><br />Triple-curve, 48 kHz &amp; matched A/B</sub>
    </td>
    <td align="center" width="25%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="Connected Headphones picker with pinned Flat (no OPRA) option, MY quick switcher, and 6,200+ built-in OPRA headphone models" width="210" /><br />
      <sub><strong>6,200+ Built-In OPRA Models</strong><br />Flat (no OPRA), offline catalog &amp; MY switcher</sub>
    </td>
    <td align="center" width="25%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" alt="USB-C DAC hardware settings on TRN Black Pearl FW 0.6: balance, mic gain, Class H/AB, gain, digital filter, and audio chain" width="210" /><br />
      <sub><strong>USB-C DAC Hardware Control</strong><br />TRN Black Pearl FW 0.6 &amp; 39 DAC profiles</sub>
    </td>
  </tr>
</table>

---

## Why HeadphonesShape PEQ?

One clean, open-source Android app instead of separate vendor tools (`Walk Play`, `FiiO Control`, `Moondrop Link`):

- **Simple Mode + Expert (PEQ) Mode:** Start in seconds with **Simple** mode (pick your headphones or leave **Flat (no OPRA)** pinned at the top of `MY`/`ALL` and onboarding, apply a ready preset or simulate another model, see **`Custom`** after manual edits and tap `None` to restore flat EQ, and scale **Tone Tilt**, AutoEQ, and `A → B` simulation with **Strength**), or switch to **Expert (PEQ)** for a **5–32 band Bipolar Mixer** and **Precision PEQ** (`XY / Hz / dB` drag lock, `PK / LS / HS / LP / HP` filters, `48 kHz` Nyquist check).
- **Built-In Offline OPRA Catalog (`6,200+` models, `12,500+` presets):** Works completely offline out of the box (CC BY-SA 4.0) with optional online refresh, headphone-to-headphone simulation (`Simgot EW300 → 7Hz x Crinacle Zero 2`), and live `20 Hz–10 kHz` RMS + `>10 kHz` residual reporting.
- **Hardware PEQ Flash (39 supported USB-C DAC profiles):** Covers the most popular PEQ dongles across every budget — including **TRN Black Pearl**, **MOONDROP Position**, **FiiO JA11 / KA15 / K13 R2R / JIEZI**, **SnowSky Melody / Tiny A / RETRO NANO**, **CrinEar Protocol Max &amp; Micro**, **TANCHJIM SPACE Pro / SPACE II / STARGATE II**, **iBasso DC04 Ultra**, **MOONDROP Dawn Pro 2 / FreeDSP Mini / Echo-A / MAY / DUSK-SP**, **JCally JM12 / PJ3**, **Kiwi Ears Allegro Mini / AD1 Pro**, **EPZ TP35 Pro**, and **Fosi Audio DS3** — with automatic post-write read-back verification. Unplug from Android and keep your EQ on iOS, Windows, Linux, consoles, and DAPs.
- **Preamp-Matched A/B &amp; Live Volatile RAM Preview:** Exact preamp-matched A/B bypass removes loudness jumps, live volatile RAM preview auditions changes without flash writes on confirmed RAM DACs (**TRN Black Pearl**, **MOONDROP Position**, **CrinEar Protocol Micro**, **Truthear KEYX**), and the `48 kHz vs 384 kHz` overlay exposes high-frequency IIR cramping.
- **Unified Profile &amp; DAC Sync + Multi-Format Export &amp; FR Import:** Save headphone EQ together with DAC settings (amp class, digital filter, gain, DRE, balance, slots), export presets to **Equalizer APO (`.txt`)**, **Wavelet / GraphicEQ (`.txt`)**, **PipeWire / EasyEffects (`equalizer#0` `.json`)**, and **RBJ Biquad SOS**, and import local FR measurements (`squig.link` / REW CSV, `GraphicEQ.txt`, ASR CSV/XLSX) 100% offline.
- **Offline-First, Private &amp; Localized:** Zero accounts, zero ads, zero analytics SDKs. Localized in **English, Polish, and Simplified Chinese**.

---

## AutoEQ Solver Precision

The pure-JVM `:core` Levenberg-Marquardt solver optimizes curves on a midrange-aligned (`300 Hz–2 kHz`) 128-point grid while enforcing strict acoustic constraints (no ultrasonic `PEAK` spikes, bounded shelves, narrow-dip protection, and headroom guard).

Verified `:core` benchmark results (`jaakkopasanen/AutoEq@7ae0f56`, raw `desired`, `KZ ZSN Pro X → Simgot EW300 silver (Filk)`):

| Target Hardware | Bands | RMS `20–6 kHz` | RMS `20–10 kHz` | Max Error `20–10 kHz` | Preamp / Fit Check |
|---|---:|---:|---:|---:|---|
| **MOONDROP Position** *(author-verified)* | 8 | `0.108 dB` | **`0.126 dB`** | `0.488 dB @ 9.3 kHz` | `−2.0 dB` (`0.5 dB` grid) · OK |
| **TRN Black Pearl** *(author-verified)* / **FiiO KA15** | 10 | `0.094 dB` | **`0.101 dB`** | `0.302 dB @ 207 Hz` | `−2.0 dB` · OK |
| **Fosi Audio DS3** *(AutoEQ cap)* | 10 | `0.081 dB` | **`0.094 dB`** | `0.321 dB @ 9.3 kHz` | `−2.0 dB` · OK |
| **JCally JM12** *(5-band limit)* | 5 | `0.235 dB` | `0.288 dB` | `0.973 dB @ 9.3 kHz` | `0.0 dB` (no HW preamp) · OK |

On `AutoEq Default` (`AutoEq IE + 8 dB`) retargets across four GRAS 711 `Simgot EW300 (silver)` measurements, `:core` achieves **`0.062–0.090 dB` RMS** on 10-band TRN Black Pearl and **`0.075–0.120 dB` RMS** on 8-band MOONDROP Position (`20 Hz–10 kHz`).

<details>
<summary>Psychoacoustic constraints &amp; solver safeguards (expand)</summary>

- **Frequency &amp; shelf bounds:** `PEAK ≤ 9 kHz` when `HIGH_SHELF` is available (`≤ 10 kHz` on PEAK-only DACs); `LOW_SHELF` within `40–300 Hz`, `HIGH_SHELF` within `5–12 kHz`, shelf `Q` within `0.40–0.75`, and `PEAK Q ≤ 6.0`.
- **Anti-overfitting:** `18 dB/oct` narrow-dip protection (`protectNarrowDips`), bandwidth-aware opposing-pair regularization, automatic anti-clipping preamp headroom (`≥ 0 dB` on DACs with writable preamp), and separate `20–10 kHz` RMS + `>10 kHz` residual readouts in the AutoEQ sheet.
- **Rig-aware targets:** Defaults to targets matching your headphone's measurement rig; targets from other couplers stay behind an explicit toggle with a cross-rig warning.
- **Scope &amp; revision policy:** Metrics above measure `:core` DSP curve fitting against pinned `jaakkopasanen/AutoEq@7ae0f56` test fixtures (`android/core/src/test/resources/autoeq/`), not in-ear acoustic measurements or physical DAC loopback. At runtime, the app uses the bundled offline **OPRA** catalog (`CC BY-SA 4.0`) with optional on-demand refresh from the `innovibe.pl/opra/` gzip mirror, while fixed `7ae0f56` fixtures remain pinned for reproducible unit-test benchmarks.

</details>

---

## Get the App &amp; Editions

End-user binaries are distributed **exclusively through app stores** (once published). This GitHub repository hosts **Apache-2.0 source code only** — prebuilt APK/AAB files are not published as GitHub Releases.

| Channel | Edition &amp; Pricing | What You Get |
|---|---|---|
| **Google Play Store** *(coming soon)* | **Free** + optional **Pro Lifetime** (`$5.99` USD base / local Play conversion, e.g. `29.99 PLN` — one-time, no subscription) | **Free:** full DSP engine, supported USB-C DAC control &amp; verified flashing (subject to per-device write/read-only capabilities below), unlimited AutoEQ &amp; target simulation auditioning, 1 saved custom profile, 1 saved headphone in `MY`. Zero ads.<br>**Pro Lifetime:** unlimited saved profiles, unlimited `MY` headphones, multi-format export (`APO .txt`, `Wavelet / GraphicEQ .txt`, `EasyEffects .json`, `RBJ SOS`, share), and full JSON library backup/restore. |
| **F-Droid** *(planned)* | Pure FOSS `release` source build | Zero proprietary dependencies (`NoopBillingGateway`, `dependenciesInfo` disabled). Metadata in [`fastlane/metadata/android/`](fastlane/metadata/android/) and recipe in [`docs/distribution/io.github.tom3k5.headphonesshapepeq.yml`](docs/distribution/io.github.tom3k5.headphonesshapepeq.yml). |
| **Live Browser Demo** | Interactive web simulator | Try the full 3-tab workflow in your browser at [**innovibe.pl/en/headphonesshape-peq/**](https://innovibe.pl/en/headphonesshape-peq/) ([PL](https://innovibe.pl/headphonesshape-peq/)). |
| **GitHub Repository** | Source code (`Apache 2.0`) | Full auditable source code, 39 DAC protocol records, **`1,077` JVM tests** (`905` `:core`, `86` `:app` debug, `86` `:app` play), **`12` Compose E2E tests** on Android API 35, and **0 `kotlinc` / Lint warnings**. |

> ☕ **Support independent development:** HeadphonesShape PEQ has zero ads and zero telemetry. If the app or open-source code saves you time, you can support ongoing development and purchasing additional USB-C DACs for direct hardware testing via [**Buy me a coffee (Ko-fi / Stripe)**](https://innovibe.pl/en/ko-fi/) — or via the one-time **Pro Lifetime** upgrade in Google Play.

---

## Quick Start

1. Install **HeadphonesShape PEQ** (`io.github.tom3k5.headphonesshapepeq`, `v1.0.0`) on **Android 9+** from an app store once published, or [build from source](#build--verification).
2. Connect a supported USB-C DAC/AMP over USB-OTG (optional — **Offline Studio** works without hardware), grant USB permission, and pick **YOUR HEADPHONES** or leave **Flat (no OPRA)**.
3. Choose a rig-compatible target or simulate another model via **SIMULATE / TARGET**, refine with **Strength**, **Tone Tilt**, **Mixer**, or **Precision PEQ**, audition with level-matched **A/B**, and **HOLD TO SEND** to flash and verify in DAC memory.

---

## Supported Hardware

Covers the onboard-PEQ smart dongles featured in [**Crinacle’s “The BEST headphone dongles in 2027 (for every budget)”**](https://www.youtube.com/watch?v=eGLIWSkPnGo&t=829s) *(independent app — not affiliated with the video creator or hardware manufacturers)*.

`devices/*.json` contains **39 device records** (`47` USB VID:PID entries) across 5 USB protocol families — **all 39 profiles** are recognized and writable in Release/Play builds (subject to per-device USB mode and register capabilities):

- **Directly bench-tested &amp; verified by this project's author (`tom3k5`, 2 models):** **MOONDROP Position (`35D8:0123`)** and **TRN Black Pearl (`3302:43E8`)** — personally tested, refined, and verified end-to-end on physical hardware.
- **Inherited from upstream [Contour](https://github.com/Chronosauros/contour) — writable in Release (37 models):** includes **FiiO** (`KA15`, `K13 R2R`, `JA11`, `JIEZI`, `Air Link`), **SnowSky** (`Melody`, `Tiny A`, `RETRO NANO` wired USB), **TANCHJIM** (`SPACE Pro`, `SPACE II`, `STARGATE II`), **CrinEar** (`Protocol Max`, `Protocol Micro`), **MOONDROP** (`Dawn Pro 2`, `FreeDSP Mini`, `Echo-A`, `MAY`, `DUSK-SP`, `CHU II DSP`), **iBasso DC04 Ultra**, **Fosi Audio DS3**, **AFUL EMBER-01**, **MUSE HiFi U3**, **Kiwi Ears** (`Allegro Mini`, `AD1`, `AD1 Pro`), **JCally** (`JM12`, `JM98MAX2`, `PJ3`), **BGVP** (`MX1`, `MX1 Pro`), **EPZ** (`TP35 Pro`, `TP65`), **Truthear KEYX**, **LETSHUOER LC01**, **NiceHCK Octave**, and **TTGK Hi-MAX**. Enabled based on upstream Contour protocol records, though **not personally bench-tested by this project's author** (per-device mode/register limits apply).

Compatibility reports and feedback are warmly welcome via [GitHub Issues](https://github.com/tom3k5/headphonesshape-peq/issues) or `hspeq@innovibe.pl`.

<details>
<summary>Supported DAC Matrix, Release Write Status &amp; Verification — 39 device records (expand)</summary>

| DAC / Family | USB VID:PID | Bands &amp; Filters | Release Mode (Recognize / Read / Write) | Physical Verification |
|---|---|---|---|---|
| **MOONDROP Position** | `35D8:0123` | 8 (`PK, LS, HS, LP, HP`), `0.5 dB` preamp | Recognize · Read · **Write EQ + RAM Preview &amp; A/B** (`Global Gain`, `Mic Gain` read-only) | **Author (`tom3k5`)** |
| **TRN Black Pearl** | `3302:43E8` | 10 (`PK, LS, HS, LP, HP`) | Recognize · Read · **Write EQ + RAM Preview &amp; A/B + Full Settings** | **Author (`tom3k5`)** + upstream |
| **TANCHJIM SPACE Pro / SPACE II / STARGATE II** | `3302:4367` / `4381` / `43D4` | 10 / 10 / 8 (`PK, LS, HS`; +`LP, HP` on SPACE II) | Recognize · Read · **Write EQ + Settings** | Upstream Contour bench |
| **AFUL EMBER-01** | `3302:44D9` | 10 (`PK, LS, HS, LP, HP`) | Recognize · Read · **Write EQ + Settings** | Upstream Contour bench |
| **iBasso DC04 Ultra** | `0661:0883` | 10 (`PK, LS, HS`) | Recognize · Read · **Write EQ** | Upstream Contour bench |
| **BGVP MX1 / MX1 Pro** | `3302:43EB` / `4324` | 8 / 10 (`PK, LS, HS`) | Recognize · Read · **Write EQ** | Upstream Contour bench |
| **MUSE HiFi U3** | `3302:2043` | 5 (`PK, LS, HS`) | Recognize · Read · **Write EQ** | Upstream Contour bench |
| **CrinEar Protocol Micro / Max** | `3302:C20F` / `43CC` | 8 / 10 (`PK, LS, HS, LP, HP`) | Recognize · Read · **Write EQ + Settings** (RAM Preview &amp; A/B on Micro) | Upstream Contour bench |
| **Fosi Audio DS3** | `152A:889B` · UAC1 `20B1:80D5` | 32 (UAC1: 8), `PK, LS, HS, LP, HP, NO, AP, BP, BS` | UAC 2.0: **Write EQ + Settings** · UAC 1.0: **EQ read-only** (USB mode &amp; game writable) | Upstream Contour bench |
| **FiiO KA15 / K13 R2R** | `2972:0104` / `0120` | 10 (`PK, LS, HS` + pass filters) | Recognize · Read · **Write EQ + Settings** | Upstream Contour bench |
| **FiiO JA11 / JIEZI** | `2972:0102` / `0151` | 5 / 10 (`PK, LS, HS, LP, HP`; +`BP, AP` on JIEZI) | UAC 2.0: **Write EQ + Settings** (`uac`/`volume-steps` read-only) · UAC 1.0: **Read-only** | Upstream Contour bench |
| **FiiO Air Link** | `2972:0158` | 10 (`PK, LS, HS`) | Recognize · Read · **Write EQ** (slots USER2–3; no DAC settings) | Upstream Contour community |
| **SnowSky Melody / Tiny A / RETRO NANO** | `2972:0126` / `0147` (`0146`) / `0A12:4007` | 10 (`PK, LS, HS` + pass filters) | Recognize · Read · **Write EQ** (`uac` read-only; RETRO NANO **wired USB only**, BT disabled) | Upstream Contour bench |
| **MOONDROP Dawn Pro 2 / DUSK-SP / MAY / CHU II DSP** | `35D8:011D` / `1499` / `1497`, `31B2:0113` | 5–9 (`PK, LS, HS`) | Recognize · Read · **Write EQ** (`Global Gain` read-only on Dawn Pro 2) | Upstream Contour bench / community |
| **MOONDROP FreeDSP Mini** | `35D8:98D4` | 8 (`PK, LS, HS`) | Recognize · Read · **Write Custom EQ (slot 7) only** | Upstream Contour community |
| **Kiwi Ears Allegro Mini / AD1 · JCally JM12 / JM98MAX2** | `31B2:0111`, `3302:20E3`, `0661:0881` | 5–8 (`PK` on Allegro Mini; `PK, LS, HS` on others) | Recognize · Read · **Write EQ + Settings** | Upstream Contour bench |
| **Kiwi Ears AD1 Pro** | `31B2:0113` | 5 (`PK, LS, HS`) | Recognize · Read · **Write EQ + EQ Switch + Global Gain** | Upstream Contour community |
| **EPZ TP35 Pro / TP65** | `3302:43E6` / `4325` | 10 (`PK, LS, HS`) | Recognize · Read · **Write EQ bands** (preamp read-only on TP65) | Upstream Contour bench / community |
| **Truthear KEYX / LETSHUOER LC01 / Hi-MAX / NiceHCK Octave** | `3302:4362` / `43EF` / `12CA` / `39C3` | 8 / 10 (`PK, LS, HS`; `PK` only on Octave) | Recognize · Read · **Write EQ** (RAM Preview &amp; A/B on KEYX; no DAC settings) | Upstream Contour community |
| **JCALLY PJ3** | `31B2:1132` | 6 (`PK, LS, HS`) | Recognize · Read · **Write EQ + EQ Switch** | Upstream Contour community |
| **Moondrop Echo-A** | `3302:12C5` | 8 (`PK, LS, HS, LP, HP`) | Recognize · Read · **Write EQ** (`Mic Gain` read-only) | Upstream Contour bench |

Full per-device protocol records live in [`devices/README.md`](devices/README.md) and [`devices/`](devices/).

</details>

---

## Build &amp; Verification

Requires **JDK 17+** (or JDK 21) and the **Android SDK** (`compileSdk 37.2`, `minSdk 28`, `targetSdk 36`). Core DSP, AutoEQ fitting, export, and hardware codecs live in pure-JVM `:core`; Android Compose UI, USB transport, and isolated billing gateways live in `:app`.

```bash
cd android
# Core DSP/protocol suite + Debug & Google Play policy unit tests
./wsl-build.sh :core:test :app:testDebugUnitTest :app:testPlayUnitTest

# Pure FOSS release build (zero Google Play dependencies)
./wsl-build.sh :app:lintRelease :app:assembleRelease

# Google Play App Bundle (R8 minified, isolated Play Billing)
./wsl-build.sh :app:lintPlay :app:bundlePlay
```

See [`docs/distribution/README.md`](docs/distribution/README.md) for the channel build matrix and metadata notes.

---

## Support &amp; Privacy

- 🌐 **Project homepage &amp; browser demo:** [**InnoVibe — HeadphonesShape PEQ**](https://innovibe.pl/en/headphonesshape-peq/) ([PL](https://innovibe.pl/headphonesshape-peq/)) · Linux companion: [**DSP Control**](https://innovibe.pl/en/dsp-control/).
- 📱 **Google Play support &amp; privacy:** [**innovibe.pl/en/headphonesshape-peq/play/**](https://innovibe.pl/en/headphonesshape-peq/play/) ([PL](https://innovibe.pl/headphonesshape-peq/play/)) · email: `hspeq@innovibe.pl`.
- 🐛 **Bug &amp; hardware reports:** Tap **REPORT BUG OR SEND FEEDBACK** in **Profiles → ABOUT · PRIVACY · LICENCES**, or open an issue at [**github.com/tom3k5/headphonesshape-peq/issues**](https://github.com/tom3k5/headphonesshape-peq/issues).
- 🔒 **Zero telemetry:** No analytics SDKs, ads, user accounts, or background network traffic. Internet access is used only when refreshing the OPRA catalog on demand (and via Google Play Billing in the `play` build). See [`PRIVACY.md`](PRIVACY.md) (FOSS) and [`android/app/src/play/PRIVACY_PLAY.md`](android/app/src/play/PRIVACY_PLAY.md) (Google Play).

---

## License &amp; Acknowledgements

Licensed under the **Apache License, Version 2.0** (see [`LICENSE`](LICENSE), [`NOTICE`](NOTICE), and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)).

- **DSP, Sound Studio &amp; Modifications:** Psychoacoustic AutoEQ solver, headphone simulation studio, Tone Tilt, Multi-Format Export, Triple-Curve Analyzer, MOONDROP Position support, and InnoVibe visual styling developed by `tom3k5`.
- **Upstream Foundation:** Android app architecture, UI kit, USB HID/GAIA transport, and shared hardware protocol catalog derived from [**Contour**](https://github.com/Chronosauros/contour) by **Chronosaur** (Apache License 2.0 — see [`NOTICE`](NOTICE) and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)).
- **Acoustic Data &amp; Protocols:**
  - [**OPRA (Open Profiles for Revealing Audio)**](https://github.com/opra-project/OPRA) (`CC BY-SA 4.0`) — bundled offline headphone catalog (`6,200+` models, `12,500+` presets) with on-demand gzip mirror at `innovibe.pl/opra/`.
  - [**jaakkopasanen/AutoEq**](https://github.com/jaakkopasanen/AutoEq) (`MIT`) — pinned unit-test benchmark fixtures and acoustic reference curves.
  - [**jeromeof/devicePEQ**](https://github.com/jeromeof/devicePEQ) (`0BSD`) &amp; [**EffectiveEquivalent/FreeDSP-Studio**](https://github.com/EffectiveEquivalent/FreeDSP-Studio) (`MIT`) — WalkPlay, FiiO, Fosi, TRN, and FreeDSP HID protocol references.
  - [**potatosalad775/eqcaps**](https://github.com/potatosalad775/eqcaps) (`CC0-1.0` data / `MIT` code) — device capability reference data consulted for MOONDROP Position.
  - [**tom3k5/moondrop-position-dac**](https://github.com/tom3k5/moondrop-position-dac) (`MIT`) — MOONDROP Position (`35D8:0123`) firmware `0.5` protocol work.
- **DSP, Formats &amp; UX Inspirations (clean-room implementations, no external GPL code copied):**
  - **Audio EQ Cookbook** (Robert Bristow-Johnson) — biquad filter equations and normalized Second-Order Sections (`SOS`) export.
  - [**wwmm/easyeffects**](https://github.com/wwmm/easyeffects) (`GPL-3.0`) &amp; [**crachecode/easyeffects-eq-presets**](https://gitlab.com/crachecode/easyeffects-eq-presets) — PipeWire / EasyEffects v7+ `equalizer#0` JSON preset compatibility.
  - [**danipro93/cascaded-biquad-calculator**](https://gitlab.com/danipro93/cascaded-biquad-calculator) &amp; [**vkahl/eq**](https://gitlab.com/vkahl/eq) — cascaded biquad SOS (`b0, b1, b2, a1, a2`) export conventions.
  - [**x42/fil4.lv2**](https://gitlab.com/x42/fil4.lv2) (`GPL-2.0`) — precision micro-steps, axis-lock workflow, Equal-Loudness A/B delta indication, and 48 kHz vs 384 kHz Nyquist cramping preview concept.
  - [**sncore/novaeq**](https://gitlab.com/sncore/novaeq) — 3-band *Tone Tilt* macro control (`Bass / Vocals / Air`) layered over parametric EQ (`ToneTilt.kt`).
  - [**pinapelz/fiio-snowsky-echo-flac-tool**](https://gitlab.com/pinapelz/fiio-snowsky-echo-flac-tool) — per-device hardware limits &amp; capabilities card on the DAC screen (`DeviceSpecs.kt`).
  - **Equalizer APO** &amp; **squig.link** — parametric EQ text interoperability and preamp reference display conventions.

Unofficial open-source software; not affiliated with or endorsed by MOONDROP, CrinEar, FiiO, SnowSky, TRN, TANCHJIM, Kiwi Ears, Fosi Audio, Truthear, LETSHUOER, or any other hardware manufacturer.
