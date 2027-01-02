# Distribution Channels & Release Checklist

**App ID:** `io.github.tom3k5.headphonesshapepeq`
**Version:** `1.0.0` (`versionCode = 100`)
**Official Website:** [innovibe.pl/en/headphonesshape-peq/](https://innovibe.pl/en/headphonesshape-peq/) · [innovibe.pl/headphonesshape-peq/](https://innovibe.pl/headphonesshape-peq/) (PL)
**Source Repository:** [github.com/tom3k5/headphonesshape-peq](https://github.com/tom3k5/headphonesshape-peq) *(source code only — no binary GitHub Releases)*
**Privacy Policy:** [`PRIVACY.md`](../../PRIVACY.md)

---

## 1. Channel Matrix

| Channel | Build Task & Artifact | Store Metadata | Status & Notes |
| --- | --- | --- | --- |
| **GitHub Repository** | Source code only (no binary APK/AAB releases) | `README.md` | Public Apache-2.0 source history and tags. |
| **F-Droid (Main Repo)** | Source build (`release`, `gradle: [yes]`) | `fastlane/metadata/android/` | Recipe in [`io.github.tom3k5.headphonesshapepeq.yml`](io.github.tom3k5.headphonesshapepeq.yml). Verify `compileSdk = 37` SDK availability in `fdroiddata` CI. |
| **Google Play Store** | `./wsl-build.sh :app:testPlayUnitTest :app:lintPlay :app:bundlePlay` (`app-play.aab`) | Managed separately in Play Console | Dedicated `play` App Bundle (`IS_PLAY_DISTRIBUTION = true`, `SHOW_DONATE_LINKS = false`) with Google Play Billing `9.2.1` (`pro_lifetime` / `buy-lifetime`, base `$5.99` USD with Google Play local conversion — Poland preview `29.99 PLN`, one-time), `mailto:hspeq@innovibe.pl`, and clean Play pages (`/en/headphonesshape-peq/play/`, `/headphonesshape-peq/play/`, `/en/headphonesshape-peq/privacy/`). |
| **innovibe.pl Landing** | Links to source repository & app stores (once published) | Web copy + browser preview | Live at [`innovibe.pl/headphonesshape-peq/`](https://innovibe.pl/headphonesshape-peq/) and [`innovibe.pl/en/headphonesshape-peq/`](https://innovibe.pl/en/headphonesshape-peq/). |

---

## 2. Fastlane Metadata & Store Graphics

Located at `fastlane/metadata/android/{en-US,pl-PL,zh-CN}/`:

- Text limits verified (`title.txt <= 30`, `short_description.txt <= 80`, `full_description.txt <= 4000`, `changelogs/100.txt <= 500`).
- Store graphics in `fastlane/metadata/android/{en-US,pl-PL,zh-CN}/images/`:
  - `icon.png` (`512x512` 32-bit PNG in `{en-US,pl-PL,zh-CN}/images/`, matching the centered adaptive launcher icon)
  - `featureGraphic.png` (`1024x500` localized PNG — Play Console banner & F-Droid showcase)
  - `phoneScreenshots/*.png` (localized `1080×1920` captures: `1.png` Expert 10-band Mixer on TRN Black Pearl with `EW300 → 7Hz Zero 2`, `2.png` Simple Mode with Tone Tilt, `3.png` Connected Headphones picker with pinned `Flat (no OPRA)` and `MY` switcher, `4.png` TRN Black Pearl `FW 0.6` hardware settings)

---

## 3. F-Droid & IzzyOnDroid Specifics

1. **Zero proprietary dependencies:** `android/app/build.gradle.kts` sets `dependenciesInfo { includeInApk = false; includeInBundle = false }` so no Google dependency metadata block is embedded in APKs or bundles.
2. **Pure FOSS dependencies in `release`:** Only Kotlin, Coroutines, Serialization, and AndroidX Compose/Core libraries — no Firebase, Play Services, or Play Billing in `release`.
3. **F-Droid (`fdroiddata`):** [`io.github.tom3k5.headphonesshapepeq.yml`](io.github.tom3k5.headphonesshapepeq.yml) uses `subdir: android` and `gradle: [yes]`, which builds the standard `release` variant. Replace `commit: v1.0.0` with the exact release tag/commit once published and check `fdroidserver` support for `compileSdk = 37` (`compileSdkMinor = 2`).

---

## 4. Google Play Store (`play` buildType)

1. **Dedicated `play` build type:** Defined in `android/app/build.gradle.kts` inheriting `release` (same `applicationId`, R8 minification, resource shrinking, release USB policy) with `BuildConfig.SHOW_DONATE_LINKS = false`, `BuildConfig.IS_PLAY_DISTRIBUTION = true`, and isolated `playImplementation` dependencies (`com.android.billingclient:billing-ktx:9.2.1`, `androidx.fragment:fragment:1.9.2`).
2. **Product & policy guardrails:**
   - One-time non-consumable SKU `pro_lifetime` (Purchase Option ID `buy-lifetime`, base price `$5.99` USD with Google Play local conversion — Poland preview `29.99 PLN`; dynamic price always loaded in-app from `ProductDetails.oneTimePurchaseOfferDetailsList`).
   - Variant-specific resources (`src/play/res/values{,-pl,-zh}/strings.xml`) point to the dedicated Play pages (`https://innovibe.pl/en/headphonesshape-peq/play/`, PL `https://innovibe.pl/headphonesshape-peq/play/`, Privacy `https://innovibe.pl/en/headphonesshape-peq/privacy/`) and `mailto:hspeq@innovibe.pl`, while `copyPlayLicences` bundles `src/play/PRIVACY_PLAY.md` as `assets/licences/PRIVACY.md`.
   - Non-Play FOSS builds (`release`, `beta`, F-Droid) point to the main open-source product pages (`https://innovibe.pl/en/headphonesshape-peq/`, PL `https://innovibe.pl/headphonesshape-peq/`) and `PRIVACY.md`.
   - `PlayPolicyGuardTest` enforces both channels' URLs and zero forbidden steering tokens in `:app:testPlayUnitTest`.
3. **Build & verify Play App Bundle:**
   ```bash
   cd android && ./wsl-build.sh :app:testPlayUnitTest :app:lintPlay :app:bundlePlay
   ```
   Output: `android/app/build/outputs/bundle/play/app-play.aab` (upload to Google Play Console with Play App Signing enabled using a Google-managed signing key and separate local upload key).
4. **Listing copy rules:** `fastlane/metadata/android/` serves F-Droid / IzzyOnDroid (FOSS `release` build). Keep the Google Play Store listing separate in Play Console with explicit `Free` vs `Pro Lifetime` disclosures and zero external steering links.
