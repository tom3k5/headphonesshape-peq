# Distribution Channels & Release Checklist

**App ID:** `io.github.tom3k5.headphonesshapepeq`
**Version:** `1.0.0` (`versionCode = 84`)
**Official Website:** [innovibe.pl/en/headphonesshape-peq/](https://innovibe.pl/en/headphonesshape-peq/) · [innovibe.pl/headphonesshape-peq/](https://innovibe.pl/headphonesshape-peq/) (PL)
**Source & Releases:** [github.com/tom3k5/headphonesshape-peq](https://github.com/tom3k5/headphonesshape-peq)
**Privacy Policy:** [`PRIVACY.md`](../../PRIVACY.md)

---

## 1. Channel Matrix

| Channel | Build Task & Artifact | Store Metadata | Status & Notes |
| --- | --- | --- | --- |
| **GitHub Releases** | `./wsl-build.sh :app:assembleRelease` (signed APK + `SHA256SUMS`) | Release notes | Ready (`SHOW_DONATE_LINKS = true`). |
| **Obtainium** | Watches GitHub Releases APK | Repo URL | Ready (`v1.0.0` tag & release APK published on GitHub Releases). |
| **IzzyOnDroid** | Signed `release` APK from GitHub Releases | `fastlane/metadata/android/` | Fast onboarding via GitHub issue / PR referencing GitHub Releases APK + Fastlane assets (`dependenciesInfo` disabled). |
| **F-Droid (Main Repo)** | Source build (`release`, `gradle: [yes]`) | `fastlane/metadata/android/` | Recipe in [`io.github.tom3k5.headphonesshapepeq.yml`](io.github.tom3k5.headphonesshapepeq.yml). Verify `compileSdk = 37` SDK availability in `fdroiddata` CI. |
| **Google Play Store** | `./wsl-build.sh :app:bundlePlay` (`app-play.aab`) | `fastlane/metadata/android/` + [`google-play-data-safety.md`](google-play-data-safety.md) | Play build disables `SupportCoffeeCard` (`SHOW_DONATE_LINKS = false`) ahead of future Play Billing premium. |
| **innovibe.pl Landing** | Links to GitHub Releases / stores | Web copy + browser preview | Live at [`innovibe.pl/headphonesshape-peq/`](https://innovibe.pl/headphonesshape-peq/) and [`innovibe.pl/en/headphonesshape-peq/`](https://innovibe.pl/en/headphonesshape-peq/). |

---

## 2. Fastlane Metadata & Store Graphics

Located at `fastlane/metadata/android/{en-US,pl-PL,zh-CN}/`:

- Text limits verified (`title.txt <= 30`, `short_description.txt <= 80`, `full_description.txt <= 4000`, `changelogs/84.txt <= 500`).
- Store graphics in `fastlane/metadata/android/{en-US,pl-PL,zh-CN}/images/`:
  - `icon.png` (`512x512` 32-bit PNG in `en-US/images/`, matching the centered adaptive launcher icon)
  - `featureGraphic.png` (`1024x500` localized PNG — Play Console banner & F-Droid showcase)
  - `phoneScreenshots/*.png` (localized real device captures showing EQ Mixer + AutoEQ curves, Precision PEQ editor, `SIMULATE / TARGET` AutoEQ picker, and DAC hardware settings & limits)

---

## 3. F-Droid & IzzyOnDroid Specifics

1. **Zero proprietary dependencies:** `android/app/build.gradle.kts` sets `dependenciesInfo { includeInApk = false; includeInBundle = false }` so no Google dependency metadata block is embedded in APKs or bundles.
2. **Pure FOSS dependencies:** Only Kotlin, Coroutines, Serialization, and AndroidX Compose/Core libraries — no Firebase, Play Services, or Play Billing in `release`.
3. **F-Droid (`fdroiddata`):** [`io.github.tom3k5.headphonesshapepeq.yml`](io.github.tom3k5.headphonesshapepeq.yml) uses `subdir: android` and `gradle: [yes]`, which builds the standard `release` variant (`SHOW_DONATE_LINKS = true`). Replace `commit: v1.0.0` with the exact release tag/commit once published and check `fdroidserver` support for `compileSdk = 37` (`compileSdkMinor = 2`).

---

## 4. Google Play Store (`play` buildType)

1. **Dedicated `play` build type:** Defined in `android/app/build.gradle.kts` inheriting `release` (same `applicationId`, R8 minification, resource shrinking, release USB policy) with `BuildConfig.SHOW_DONATE_LINKS = false`.
   - External Ko-fi / "Buy me a coffee" cards are hidden and stripped by R8 from `:app:bundlePlay` (`app/build/outputs/bundle/play/app-play.aab`).
   - Future paid/premium tiers will be added strictly via Google Play Billing inside `play` without affecting the FOSS `release` variant.
2. **Build & verify Play App Bundle:**
   ```bash
   cd android && ./wsl-build.sh :app:bundlePlay
   ```
   Output: `android/app/build/outputs/bundle/play/app-play.aab` (upload to Google Play Console with Play App Signing enabled).
3. **Data Safety & Review Notes:** Follow [`google-play-data-safety.md`](google-play-data-safety.md) verbatim when filling out the Play Console Data Safety form.
4. **Listing copy rules:** `fastlane/metadata/android/*/full_description.txt` keeps store descriptions free of third-party Android store promotions so the same metadata fits both Google Play and F-Droid.
