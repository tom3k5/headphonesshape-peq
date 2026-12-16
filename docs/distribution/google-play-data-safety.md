# Google Play Console — Data Safety & Policy Declaration

**App ID:** `io.github.tom3k5.headphonesshapepeq`
**Google Play Build Task:** `cd android && ./wsl-build.sh :app:bundlePlay` (`app/build/outputs/bundle/play/app-play.aab`)
**Privacy Policy URL:** `https://github.com/tom3k5/headphonesshape-peq/blob/main/PRIVACY.md`
**Support / Homepage URL:** `https://innovibe.pl/en/headphonesshape-peq/`

---

## 1. Data Safety Questionnaire (Play Console Answers)

### Step 1: Data collection and security
- **Does your app collect or share any of the required user data types?** → **No**
- **Is all of the user data collected by your app encrypted in transit?** → *(Not shown when "No data collected", though note all on-demand AutoEQ fetches and optional user-initiated GitHub issue links use HTTPS/TLS.)*
- **Do you provide a way for users to request that their data is deleted?** → *(N/A — no user accounts or off-device user data storage; all EQ profiles live strictly in device private app storage and are deleted on uninstall or via Android App Info → Clear storage.)*

### Verification Matrix (Why "No data collected / shared" is accurate)
| Component / Action | Behavior in `play` build | Leaves device automatically? |
| --- | --- | --- |
| Custom EQ profiles, AutoEQ cache, app preferences | Stored locally in Android private files / SharedPreferences | No |
| AutoEQ catalog & measurements (`AutoEqRepository.kt`) | Fetches public `raw.githubusercontent.com/jaakkopasanen/AutoEq` files over HTTPS only when user searches/loads a headphone target | No personal or device-identifying payload sent |
| USB-C DAC/AMP (`android.hardware.usb.action.USB_DEVICE_ATTACHED`) | Reads/writes PEQ filter registers locally over Android `UsbManager` | No |
| Bluetooth GAIA (`BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN`) | Not declared in `main`, `release`, or `play` manifests (only in `beta` / `perf`) | No |
| `SEND REPORT` / `REPORT BUG OR SEND FEEDBACK` | Opens the system browser to a pre-filled `github.com/tom3k5/headphonesshape-peq/issues/new` URL (`ReportLink`); user reviews and decides whether to submit in their own GitHub session | Never transmitted silently or automatically |
| Analytics / Ads / Crash Reporting SDKs | None linked in `build.gradle.kts` or `libs.versions.toml` | No |
| External Donation / Coffee Card (`SupportCoffeeCard`) | Disabled at compile time (`BuildConfig.SHOW_DONATE_LINKS = false`) and stripped by R8 in `:app:bundlePlay` | Removed in Play build |

---

## 2. Payments & Monetization Alignment

- **`play` build (`SHOW_DONATE_LINKS = false`):** All Ko-fi / "Buy me a coffee" cards and URL triggers are omitted from the UI and stripped from bytecode by R8.
- **Future Premium Tiers:** When paid features are introduced later on Google Play, implement them through Google Play Billing (`com.android.billingclient:billing-ktx`) confined to the `play` build/module so `release` (GitHub / F-Droid / IzzyOnDroid) keeps zero proprietary Google dependencies.

---

## 3. Permissions & Device Compatibility Notes for Reviewers

If Google Play App Review asks about permissions or USB intent behavior:
1. **`INTERNET`**: Used solely when the user explicitly opens **AutoEQ** to download public headphone target curves (`github.com/jaakkopasanen/AutoEq`). All studio EQ editing, local presets, and USB DAC tuning work offline.
2. **`android.hardware.usb.action.USB_DEVICE_ATTACHED`** (`android.hardware.usb.host`, `required="true"`): Allows Android phones with USB Host support to detect and communicate with supported USB-C DAC/AMP dongles over USB HID/Audio interfaces.
3. **App Access Instructions:** All features in the app are available immediately without login or account creation.
