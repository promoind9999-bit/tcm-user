# My truecamhd

Official native Android customer portal application for **TrueCamHD** ([truecamhd.top](https://truecamhd.top)), built with Kotlin, Jetpack Compose, and Material 3.

## Features

- **SLT Mobitel-inspired Blue & White UI:** Clean tonal surfaces, smooth transitions, skeleton loading states, generous Sinhala & English typography, and edge-to-edge layout handling.
- **Maintenance Mode Hard Lock:** Checks `maintenance.php` on launch and foreground resume (`ON_RESUME`), locking navigation (`BackHandler`) until maintenance clears, with WhatsApp support access.
- **Multi-Account Dashboard:** Account switcher, dynamic promo banner, live Flash Offer countdown timer with WhatsApp share, TPoints loyalty balance & redemption, and in-app QR / bank recharge flow.
- **Channel Lineup:** Live searchable and filterable channel directory (`channels.php`) with HD badges.
- **Issue Reporting:** Direct support ticket submission (`actions.php`) with category selection and ticket confirmation.
- **Order Tracking:** Real-time order status lookup and delivery timeline (`track_api.php`).
- **eSMS OTP Verification:** Multi-step phone verification and change flow (`sms_verify.php`) with resend countdown and attempts tracking.
- **Uninterrupted Auto-Update Bridge:** Checks `update.php` (cPanel primary) with automatic fallback to GitHub Releases API, live download progress, and `FileProvider` APK installation.

## Tech Stack

- **Language:** Kotlin (JVM Target 17)
- **UI:** Jetpack Compose + Material 3 (`Compose BOM 2024.09.00`)
- **SDK:** `minSdk = 24`, `compileSdk = 34`, `targetSdk = 34`
- **Networking & Serialization:** OkHttp `4.12.0`, Gson `2.11.0`, Kotlin Coroutines `1.8.1`
- **Package / Application ID:** `com.truecamhd.myapp`

## Build & Release

Run locally with Gradle:

```bash
gradle assembleRelease --no-daemon
```

Or trigger the **Build & Release Android APK** GitHub Actions workflow (`workflow_dispatch`) with `version_name`, `version_code`, and `release_notes`.

### Required Repository Secrets (for signed releases)

- `KEYSTORE_BASE64` — Base64-encoded release `.jks` keystore
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

If `KEYSTORE_PATH` is not configured, Gradle automatically falls back to debug signing for local verification.
