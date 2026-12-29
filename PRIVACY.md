# Privacy Policy — HeadphonesShape PEQ

**Last updated:** December 27, 2026

**HeadphonesShape PEQ** (`io.github.tom3k5.headphonesshapepeq`) is an offline-first, open-source Android application. Official project page: [innovibe.pl/en/headphonesshape-peq/](https://innovibe.pl/en/headphonesshape-peq/) (Polish: [innovibe.pl/headphonesshape-peq/](https://innovibe.pl/headphonesshape-peq/)).

- **No telemetry or analytics:** The app contains no analytics SDKs, crash-reporting trackers, advertising libraries, or user accounts.
- **Local storage & offline file imports only:** Custom EQ profiles, app preferences, the cached OPRA catalogue, and any local files you choose to import (Equalizer APO `.txt`, Wavelet/GraphicEQ `.txt`, squig.link/REW CSV, ASR CSV/XLSX measurements, or JSON library backups) are processed strictly on your device and never uploaded anywhere.
- **USB-C DAC/AMP hardware access:** Android USB Host permission is requested solely to read and write PEQ filter parameters on the USB audio device you connect.
- **Bluetooth GAIA (optional beta/diagnostic builds):** Release and Play builds request no Bluetooth permissions. Internal beta/perf builds may use Bluetooth permissions strictly when you choose to connect to a compatible Bluetooth DAC to transfer PEQ settings.
- **On-demand OPRA catalogue:** The app may refresh the OPRA parametric EQ catalogue (`database_v1.jsonl`, CC BY-SA 4.0) from `https://innovibe.pl/opra/` when you browse or refresh headphones. A gzip snapshot is bundled so the catalogue also works offline.
- **Voluntary bug & hardware reports:** Tapping **SEND REPORT** or **REPORT BUG OR SEND FEEDBACK** opens your browser to a pre-filled GitHub Issues link (`github.com/tom3k5/headphonesshape-peq/issues/new`) that you review and choose whether to submit. Hardware report links contain only technical fields (`VID:PID`, USB interface/HID descriptors, chip probe summary, phone manufacturer/model, Android version, and app channel/version) — never device serial numbers, saved EQ profiles, files, or personal contact details.
- **Google Play Billing (Google Play distribution only):** The version distributed via Google Play uses Google Play Billing strictly to process and verify the optional one-time **Pro Lifetime** in-app purchase. Purchase history and billing identifiers are handled by Google Play over encrypted connections; the app uses no custom servers, ads, or analytics SDKs. FOSS source builds (`release` / F-Droid / IzzyOnDroid) do not include the Google Play Billing library.
- **Contact & source:** Source code and issue tracker are hosted at [github.com/tom3k5/headphonesshape-peq](https://github.com/tom3k5/headphonesshape-peq).
