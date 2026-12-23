# Third-party notices

HeadphonesShape PEQ (Copyright 2026 tom3k5; incorporates Apache-2.0 components from Contour, Copyright 2026 Chronosaur) is licensed under the Apache License, Version 2.0 (see `LICENSE`). This file lists everything
HeadphonesShape PEQ uses that someone else made: the libraries inside the app, code and knowledge it builds on, and the
tools used to build it. The app shows this file, `NOTICE` and `LICENSE` on its About & licences screen (at the
foot of Profiles, and in the service menu).

Summary:
- Every library inside the FOSS (`release`) build is licensed under the Apache License 2.0.
- The Google Play (`play`) build additionally links Google Play Billing (`com.android.billingclient:billing-ktx 9.2.1`, under the Google Play Core Software Development Kit Terms of Service) and `androidx.fragment:fragment 1.9.2` (Apache License 2.0) solely to support the optional one-time Pro Lifetime in-app purchase; neither library is compiled into `release` builds.
- Reused third-party code comes from Contour (Apache License 2.0 foundation), devicePEQ (WalkPlay protocol and
  coefficient maths, 0BSD), and FreeDSP-Studio (TRN Black Pearl and FreeDSP Mini write sequences, MIT; all in section 2).
- The app bundles the OPRA logo PNG (`images/opra_logo.png` from the OPRA project) and a gzip snapshot of
  `database_v1.jsonl` (CC BY-SA 4.0). Material Icons vector paths used in the UI are inlined under the
  Apache License 2.0, section 3. Variant-specific privacy documentation
  (`PRIVACY.md` in FOSS builds, `PRIVACY_PLAY.md` in Google Play builds) is packaged alongside these notices.

## 1. Libraries inside the app (all Apache License 2.0)

The app ships these libraries, shrunk by R8. The Apache License 2.0 text is in `LICENSE`.

Kotlin and JetBrains, (c) JetBrains s.r.o. and contributors:
- org.jetbrains.kotlin:kotlin-stdlib 2.5.0
- org.jetbrains.kotlinx:kotlinx-coroutines-core, kotlinx-coroutines-android 1.11.0
- org.jetbrains.kotlinx:kotlinx-serialization-core, kotlinx-serialization-json 1.13.0
- org.jetbrains:annotations 26.1.0

Android Jetpack (AndroidX), (c) The Android Open Source Project:
- Compose BOM 2026.12.00: androidx.compose.ui (ui, ui-geometry, ui-graphics, ui-text, ui-unit, ui-util) 1.13.1;
  androidx.compose.foundation (foundation, foundation-layout) 1.13.1; androidx.compose.animation (animation,
  animation-core) 1.13.1; androidx.compose.runtime (runtime, runtime-annotation, runtime-retain,
  runtime-saveable) 1.13.1; androidx.compose.material3:material3 1.5.0;
  androidx.compose.material:material-ripple 1.13.1
- androidx.activity (activity, activity-ktx, activity-compose) 1.13.1
- androidx.lifecycle (common, common-java8, runtime, runtime-ktx, runtime-compose, livedata-core, process,
  viewmodel, viewmodel-ktx, viewmodel-savedstate) 2.11.1
- androidx.savedstate (savedstate, savedstate-ktx, savedstate-compose) 1.5.0
- androidx.navigationevent (navigationevent, navigationevent-compose) 1.2.0
- androidx.core (core, core-ktx) 1.20.0, androidx.core:core-viewtree 1.0.0
- androidx.arch.core (core-common, core-runtime) 2.2.0
- androidx.annotation:annotation 1.11.0, androidx.annotation:annotation-experimental 1.6.0
- androidx.collection (collection, collection-ktx) 1.7.0
- androidx.autofill:autofill 1.3.0
- androidx.concurrent (concurrent-futures, concurrent-futures-ktx) 1.3.0
- androidx.customview:customview 1.2.0, androidx.customview:customview-poolingcontainer 1.1.0
- androidx.emoji2:emoji2 1.7.0
- androidx.graphics (graphics-path, graphics-shapes) 1.1.0
- androidx.interpolator:interpolator 1.0.0
- androidx.loader:loader 1.2.0
- androidx.profileinstaller:profileinstaller 1.4.1
- androidx.startup:startup-runtime 1.2.0
- androidx.tracing:tracing 2.0.5
- androidx.versionedparcelable:versionedparcelable 1.2.1
- androidx.viewpager:viewpager 1.1.0
- androidx.window (window, window-core) 1.5.1

Other:
- com.google.guava:listenablefuture 1.0 (an empty placeholder artifact), (c) Google
- org.jspecify:jspecify 1.0.1, (c) the JSpecify authors

Google Play (`play` build type only):
- com.android.billingclient:billing-ktx 9.2.1 (Google Play Billing Library), (c) Google LLC, Google Play Core
  Software Development Kit Terms of Service
- androidx.fragment:fragment 1.9.2, (c) The Android Open Source Project, Apache License 2.0
- Google Play services (base 18.11.1, basement 18.12.1, location 21.4.0, places-placereport 17.1.0,
  tasks 18.4.1), (c) Google LLC
- Google Data Transport (transport-api 5.0.0, transport-backend-cct and transport-runtime 5.0.1) and
  Firebase encoders (18.0.0, JSON 19.0.0, proto 17.0.0), (c) Google LLC

## 2. Code and knowledge HeadphonesShape PEQ builds on

Contour (https://github.com/Chronosauros/contour), Copyright 2026 Chronosaur, Apache License 2.0: original app
architecture, Jetpack Compose UI/UX, USB transport stack, protocol engines, and parity tests.

devicePEQ, https://github.com/jeromeof/devicePEQ, commit 0617f382e76629792a5933e6933e4b396a756a93.
The WalkPlay HID PEQ protocol and the biquad coefficient maths in
`android/core/src/main/kotlin/io/github/tom3k5/headphonesshapepeq/core/WalkPlay.kt` and `research/protocol/walkplay.py`
are ports of devicePEQ's `walkplayHidHandler.js`. `research/protocol/devicepeq-ref/` keeps verbatim reference
copies of four devicePEQ files. devicePEQ is licensed under 0BSD:

    Copyright 2024 Jerome O'Flaherty (jerome.oflaherty@icloud.com)

    Permission to use, copy, modify, and/or distribute this software for any
    purpose with or without fee is hereby granted.

    THE SOFTWARE IS PROVIDED "AS IS" AND THE AUTHOR DISCLAIMS ALL WARRANTIES WITH
    REGARD TO THIS SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF MERCHANTABILITY
    AND FITNESS. IN NO EVENT SHALL THE AUTHOR BE LIABLE FOR ANY SPECIAL, DIRECT,
    INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES WHATSOEVER RESULTING FROM
    LOSS OF USE, DATA OR PROFITS, WHETHER IN AN ACTION OF CONTRACT, NEGLIGENCE OR
    OTHER TORTIOUS ACTION, ARISING OUT OF OR IN CONNECTION WITH THE USE OR
    PERFORMANCE OF THIS SOFTWARE.

The protocol was then checked on a real CrinEar Protocol Micro (captures in `research/protocol/`). It was not
taken from any vendor tool or SDK.

FreeDSP-Studio, https://github.com/EffectiveEquivalent/FreeDSP-Studio, commit 1b42f63. What was taken: the
write sequence and pacing of the TRN Black Pearl (WalkPlay scheme 16) from `write_bank` and its helpers in
`tools/app/src/dsp2.rs` - the band frame with length byte 0x21, 25 ms after each band, the coefficient commit,
the preamp, the two flash commands and their pauses. It is used in
`android/core/src/main/kotlin/io/github/tom3k5/headphonesshapepeq/core/WalkPlay.kt` (`trnWriteSequence`) and was then
checked on a real TRN Black Pearl (`research/black-pearl-pc-2026-10-19/FINDINGS.md`). The FreeDSP Mini's read frames
and its band write (PEAK and both shelves), commit, pre-gain write, EQ save, offset save and their pacing were taken
from `tools/app/src/dsp2.rs` (`read_*`, `write_band`, `commit`, `write_preamp`, `write_bank`) at the same commit 1b42f63;
they are used in
`android/core/src/main/kotlin/io/github/tom3k5/headphonesshapepeq/core/native/FreeDspMiniCodec.kt` and `MoondropSession.kt`.
FreeDSP-Studio is licensed under the MIT License:

    MIT License

    Copyright (c) 2026 EffectiveEquivalent

    Permission is hereby granted, free of charge, to any person obtaining a copy
    of this software and associated documentation files (the "Software"), to deal
    in the Software without restriction, including without limitation the rights
    to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
    copies of the Software, and to permit persons to whom the Software is
    furnished to do so, subject to the following conditions:

    The above copyright notice and this permission notice shall be included in all
    copies or substantial portions of the Software.

    THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
    IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
    FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
    AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
    LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
    OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
    SOFTWARE.

Nothing was taken from BlackPearlControl-Android (GPL).

Formulas, formats, reference data, and design inspirations (no external GPL/incompatible code copied):
- Audio EQ Cookbook by Robert Bristow-Johnson: the biquad formulas for the response graph and normalized Second-Order Sections (`SOS`) export.
- The Equalizer APO / AutoEQ parametric text format: HeadphonesShape PEQ reads and writes it with its own parser (`TextCodecs.kt`).
- OPRA (Open Profiles for Revealing Audio), CC BY-SA 4.0 (`https://creativecommons.org/licenses/by-sa/4.0/`):
  the OPRA development build reads parametric EQ presets from the OPRA catalogue. The bundled snapshot is
  `database_v1.jsonl` at commit `0b88ecd4e2bef7cf69fd5d50f1d06fb586c10865`, stored gzip-compressed
  (`gzip -n -9`). Attribution belongs to the OPRA project and to each preset author (`oratory1990`, `AutoEQ`,
  `Rtings/AutoEQ`). Catalog page: `https://innovibe.pl/opra/`. The logo is `images/opra_logo.png` from the
  same OPRA snapshot, used with attribution in the catalogue browser. Upstream: `https://github.com/opra-project/OPRA`.
- AutoEq software (`https://github.com/jaakkopasanen/AutoEq`, MIT License) is not bundled as application code.
  The OPRA build does not fetch AutoEq at runtime. Test fixtures from its repository retain their source
  information in the fixture README. The software license alone does not establish rights for every measurement
  or target curve. Review the underlying data rights before redistributing those fixtures.
- Test fixtures in `android/core/src/test/resources/txt/`: synthetic and public AutoEQ/APO/squig.link sample profiles used strictly for unit-testing parsers and export codecs.
- Test fixtures in `android/core/src/test/resources/autoeq/zsn-pro-x-to-ew300/`: AutoEq results (`KZ ZSN Pro X`, `Simgot Audio EW300 (silver)`, `Sennheiser HD 600`) and target CSVs (`AutoEq in-ear.csv`, `Harman in-ear 2019.csv`, `Harman over-ear 2018*.csv`, commit `7ae0f56`, see its README) used only by `AutoEqRealDataTest`; not packaged into the APK.
- `potatosalad775/eqcaps` (`https://github.com/potatosalad775/eqcaps`, CC0-1.0 data / MIT code): device capability reference data consulted for MOONDROP Position (`tom3k5/moondrop-position-dac`, MIT License).
- PipeWire / EasyEffects (`https://github.com/wwmm/easyeffects`, GPL-3.0; `https://gitlab.com/crachecode/easyeffects-eq-presets`): `equalizer#0` JSON output preset schema compatibility in `EqExport.kt` (format interoperability only; no GPL code copied).
- `danipro93/cascaded-biquad-calculator` (`https://gitlab.com/danipro93/cascaded-biquad-calculator`) & `vkahl/eq` (`https://gitlab.com/vkahl/eq`): inspiration for exporting explicit per-band cascaded biquad SOS (`b0, b1, b2, 1.0, a1, a2`) tables (`EqExport.kt`).
- `x42/fil4.lv2` (`https://gitlab.com/x42/fil4.lv2`, GPL-2.0): UX/DSP inspiration for precision parameter micro-steps, graph axis locking, Equal-Loudness A/B level delta indication, and the 48 kHz vs 384 kHz Nyquist cramping overlay (clean-room Kotlin implementation; no GPL code copied).
- `sncore/novaeq` (`https://gitlab.com/sncore/novaeq`): UX inspiration for the 3-band Tone Tilt macro bar (`Bass / Vocals / Air`) layered over precision PEQ (implemented with a clean-room damped least-squares solver in `ToneTilt.kt`; no code copied).
- `pinapelz/fiio-snowsky-echo-flac-tool` (`https://gitlab.com/pinapelz/fiio-snowsky-echo-flac-tool`): product inspiration for surfacing explicit per-device hardware limits and capabilities on the DAC screen (`DeviceSpecs.kt`).
- squig.link: HeadphonesShape PEQ shows the preamp the same way, as a reference for users who know it.

## 3. Fonts, icons and images

- Fonts: No third-party fonts are bundled inside the Android APK. On Pixel phones the app asks the system for its
  Google Sans font by name; elsewhere it uses the system sans-serif. Google Sans is not part of this project and is not
  distributed with it.
- Icons: Material Icons by Google, Apache License 2.0 (18 icons inlined as vector paths in
  `android/app/src/main/kotlin/io/github/tom3k5/headphonesshapepeq/ui/kit/MaterialIcons.kt`, replacing
  `material-icons-extended` / `material-icons-core`).
- Example profiles created on first launch: general settings written for this project, part of it under the
  Apache License 2.0.
- The launcher icon and most graphics are drawn in code or as vector resources in this repo, under the
  project's Apache License 2.0.
- OPRA logo: `android/app/src/main/res/drawable-nodpi/opra_logo.png`, from the OPRA project
  (`images/opra_logo.png` at commit `0b88ecd4e2bef7cf69fd5d50f1d06fb586c10865`). Shown in the catalogue
  browser with the CC BY-SA 4.0 attribution.

## 4. Build and test tools (not inside the app)

- Gradle wrapper 9.9.4 (`android/gradlew`, `android/gradlew.bat`, `android/gradle/wrapper/gradle-wrapper.jar`,
  kept in this repo), (c) the original authors, Apache License 2.0
- Android Gradle Plugin 9.5.3 with D8 and R8, (c) Google, Apache License 2.0
- Kotlin Gradle plugin, Compose compiler plugin and serialization plugin 2.5.0, (c) JetBrains, Apache License 2.0
- kotlin-test / kotlin-test-junit 2.5.0 (Apache License 2.0), JUnit 4 (Eclipse Public License 1.0, transitive via `kotlin-test-junit`) with Hamcrest 3.0 (BSD-3-Clause), JUnit Jupiter and JUnit Platform 6.1.3 (Eclipse Public
  License 2.0), opentest4j 1.3.0 and apiguardian-api 1.1.2 (Apache License 2.0): used by unit tests only,
  downloaded by Gradle, not distributed
- JDK 17 / JDK 21 and the Android SDK: needed to build, not distributed

## 5. Trademarks

Google Play and the Google Play logo are trademarks of Google LLC. CrinEar, Protocol Micro, WalkPlay, Moondrop, FiiO, SnowSky, Fosi Audio, EasyEffects, PipeWire, Google, Pixel, Google Sans, Android and all other product names belong to
their owners. HeadphonesShape PEQ is an unofficial project and is not affiliated with or endorsed by any of them. Names are
used only to say which hardware and formats HeadphonesShape PEQ works with.
