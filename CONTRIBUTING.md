# Contributing to HeadphonesShape PEQ

Thanks for helping! HeadphonesShape PEQ is an open-source Android project licensed under Apache-2.0.

## Reports from other DACs & Feedback

The most useful contribution is a report from a DAC that HeadphonesShape PEQ does not support yet, or bug/feature feedback:
- Plug your DAC into your phone, open HeadphonesShape PEQ, tap **ADD** or **REPORT THIS DAC**, and tap **SEND REPORT** to open a pre-filled issue at `https://github.com/tom3k5/headphonesshape-peq/issues/new`.
- For general bugs or suggestions, open **Profiles → ABOUT · PRIVACY · LICENCES → REPORT BUG OR SEND FEEDBACK**.

Please do not send unverified write commands to hardware. A DAC you add manually shows `TEST` until its protocol is verified on real hardware.

## Code

- Two modules: `android/core` is pure Kotlin/JVM (model, DSP, OPRA catalog / AutoEQ solver, codecs, device protocols, no Android dependencies); `android/app` is the Jetpack Compose Android app. No Kotlin Multiplatform, no NDK.
- Verification checks: `cd android && ./wsl-build.sh :core:test :app:testDebugUnitTest :app:testPlayUnitTest :app:lintDebug :app:lintRelease :app:lintPlay`.
- Device safety: writes to a DAC occur only on explicit user action, every EQ write is verified by read-back, and frames follow documented hardware protocols.
- Code from other projects must have a licence compatible with Apache-2.0. Document it in `THIRD_PARTY_NOTICES.md` and `NOTICE`.

By contributing you agree that your contribution is licensed under the Apache License, Version 2.0.
