<div align="center">
  <img src="assets/app_icon.png" alt="Sound Box India App Icon" width="140" height="140" />
  <h1>Sound Box India — Offline UPI Soundbox App for Android</h1>
  <p><strong>Free, 100% Offline UPI Voice Alert &amp; Payment Sound Box App for Indian Shopkeepers — Instant Hindi, English &amp; Hinglish Audio Alerts, 300% Loud Mode, Printable NPCI UPI QR Standee &amp; AES-256 Encrypted Local Storage.</strong></p>
  <p>
    <a href="https://github.com/shiv-dev786/sound-box-india/releases/latest"><img src="https://img.shields.io/github/v/release/shiv-dev786/sound-box-india?color=107C41&label=Download%20APK&style=for-the-badge" alt="Latest Release" /></a>
    <a href="https://github.com/shiv-dev786/sound-box-india/releases/latest"><img src="https://img.shields.io/badge/Android-8.0%2B-0B1E40?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" /></a>
    <a href="#100-offline-local-storage--aes-256-encryption"><img src="https://img.shields.io/badge/Storage-100%25%20Offline-F37021?style=for-the-badge" alt="100% Offline" /></a>
    <a href="#play-protect-safe-permissions"><img src="https://img.shields.io/badge/Google%20Play%20Protect-Safe%20Permissions-1446A0?style=for-the-badge" alt="Play Protect Safe Permissions" /></a>
  </p>
  <p>
    <strong>Download Latest Android Soundbox APK (<code>v1.0.0</code>):</strong><br />
    👉 <a href="https://github.com/shiv-dev786/sound-box-india/releases/latest"><strong>Download SoundBoxIndia-v1.0.0.apk from GitHub Releases</strong></a>
  </p>
</div>

---

## What is Sound Box India?

**Sound Box India** turns any Android smartphone into a fast, ultra-loud **UPI Soundbox App** and **Payment Sound Box** — with **zero monthly rental fees, zero login, zero cloud servers, and zero ads**.

Whenever a customer pays via **Google Pay (GPay), PhonePe, Paytm, BHIM UPI, Amazon Pay, CRED, BharatPe, PhonePe Business, Paytm for Business, or major Indian Bank apps**, Sound Box India instantly reads the payment notification locally on your phone, announces the exact rupee amount aloud with **300% Loud Mode**, and logs every transaction in an encrypted local ledger.

> **Search Topics:** Sound Box India · UPI Soundbox App · Payment Sound Box · UPI Voice Alert · QR Code Payment Alert · Android Soundbox APK · Hindi UPI Alert App · Offline Soundbox · Free Merchant Payment Announcer

---

## App Screenshots

<p align="center">
  <img src="assets/screenshots/home_dashboard.png" alt="Sound Box India Home Dashboard" width="175" />
  <img src="assets/screen_popup.png" alt="Full-Screen Payment Pop-Up" width="175" />
  <img src="assets/screenshots/alert_settings.png" alt="Sound Box India Alert Settings" width="175" />
  <img src="assets/screenshots/upi_qr_standee.png" alt="Sound Box India NPCI UPI QR Standee" width="175" />
  <img src="assets/screenshots/privacy_security.png" alt="Sound Box India Privacy and Security" width="175" />
</p>

| Home Dashboard | Full-Screen Payment Pop-Up | Voice & 300% Loud Alerts | Printable NPCI UPI QR | Privacy & AES-256 Security |
| :---: | :---: | :---: | :---: | :---: |
| Live daily collection & 1-tap test sound | Instant payment received receipt overlay | Hindi, English & Hinglish + 300% Loud Mode | Universal NPCI QR code & shop standee | AES-256-GCM local encryption & app lock |

---

## Complete Features List

### 1. Instant UPI Voice Alert & 300% Ultra-Loud Mode
- **Multi-Language Announcements:** Clear voice alerts in **Hindi (हिंदी)**, **English**, and **Hinglish** (plus regional Indian language support).
- **Voice Customization:** Choose **Male or Female** voice, adjust speaking speed (**Slow / Normal / Fast**), and set volume presets (**50% / 80% / 100%**).
- **300% Loud Mode (अल्ट्रा लाउड मोड):** Automatically raises `STREAM_MUSIC` to maximum hardware volume and applies an Android `LoudnessEnhancer` gain boost for noisy shop counters, then cleanly restores your original phone volume once the announcement ends.
- **Anti-Duplicate Playback Protection:** Strict `1000ms` debounce and `QUEUE_FLUSH` singleton playback ensure payment alerts and test sounds never speak twice.

### 2. Customizable Voice Announcement Order & Phrase Builder
- Choose from quick presets or build your own speaking sequence:
  - **Payment First (Default):** `"₹500 प्राप्त हुए, [Shop Name], धन्यवाद!"`
  - **Shop Name First:** `"[Shop Name] में ₹500 प्राप्त हुए, धन्यवाद!"`
  - **Payment Only (Short & Fast):** `"₹500 प्राप्त हुए"`
  - **Full Custom Order:** Toggle ON/OFF and reorder `[Shop Name]`, `[Amount Received]`, `[UPI App Name]`, and `[Thank You Message]`.
- Edit your **Shop Name** and custom closing phrase (e.g., `"धन्यवाद!"`, `"फिर पधारें!"`) with instant live voice preview.

### 3. Universal NPCI-Compliant UPI QR Code Generator & Printable Standee
- Generates strict official NPCI deep links (`upi://pay?pa=<UPI_ID>&pn=<SHOP_NAME>&cu=INR`) with automatic space-trimming and VPA validation (`username@bankhandle`) — preventing `"Invalid QR"` or `"Merchant limit exceeded"` errors on **GPay, PhonePe, Paytm, and BHIM**.
- High-contrast **Error Correction Level H** QR code with crisp white quiet zone.
- **Download High-Res QR & Share QR:** Exports a counter-ready printable PNG standee featuring your Shop Name, UPI ID, and GPay / PhonePe / Paytm / BHIM badges directly to `Pictures/SoundBoxIndia/` and `Documents/SoundBoxIndia/`.

### 4. 100% Offline Local Storage & AES-256 Encryption
- **Zero Cloud, Zero Login, Zero Fake Data:** Fresh installs start clean (`₹0`, `0 payments`) with zero hardcoded shop names or fake transactions.
- **Dedicated Phone Folder (`Internal Storage > Documents > SoundBoxIndia`):** Save daily/weekly/monthly **PDF reports**, **CSV exports**, **QR standees**, and **encrypted backup files (`.enc`)** locally with in-app **View / Verify / Delete** controls.
- **End-to-End Local Encryption (`AES-256-GCM`):** Sensitive shop details, transaction records, and `.enc` backups are encrypted using a hardware-backed **Android Keystore** key (`AES/GCM/NoPadding`) with a fresh random IV per record and file.
- **Optional Native Phone Screen Lock:** Turn on **Unlock with Phone Screen Lock** in Privacy Settings to use your phone's built-in **Fingerprint, Face Unlock, or Device PIN/Pattern** (`BiometricPrompt`) — no separate app password is ever created or stored.

### 5. Play Protect-Safe Permissions & In-App Updates
- **Minimal Permissions:** Uses `NotificationListenerService` solely to detect incoming UPI payment notifications locally. Does **NOT** request `REQUEST_INSTALL_PACKAGES`, `READ_SMS`, `RECEIVE_SMS`, `QUERY_ALL_PACKAGES`, or `MANAGE_EXTERNAL_STORAGE`.
- **Play Protect-Safe Update Checker:** Check for new releases right inside **Privacy Settings -> Check for Updates**, which opens the official **GitHub Releases** page (`https://github.com/shiv-dev786/sound-box-india/releases/latest`) directly in your browser/download manager.

---

## How to Download & Install the Android Soundbox APK

1. Open the [**GitHub Releases**](https://github.com/shiv-dev786/sound-box-india/releases/latest) page.
2. Under **Assets**, tap **`SoundBoxIndia-v1.0.0.apk`** to download the Android APK.
3. Open the downloaded `.apk` file on your Android phone (allow installing from your browser/Files app if prompted by Android).
4. Launch **Sound Box India**, enter your **Shop Name** (optional), and grant **Notification Access** so the app can announce incoming UPI payments automatically.
5. Tap **Test Sound** to verify volume and voice settings, and open **My QR Code** to create or print your shop's UPI standee.

---

## Play Protect-Safe Permissions

| Permission | Purpose |
|---|---|
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Locally reads incoming UPI payment notifications to trigger instant voice alerts and history logs |
| `POST_NOTIFICATIONS` | Displays the ongoing monitoring notification on Android 13+ |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps payment alert monitoring active reliably in the background |
| `RECEIVE_BOOT_COMPLETED` | Automatically resumes payment monitoring after phone restart |
| `INTERNET` | Used strictly for optional, user-initiated app update checks from GitHub Releases |

---

## Building from Source

```bash
git clone https://github.com/shiv-dev786/sound-box-india.git
cd sound-box-india
./gradlew clean assembleRelease
```

Release builds use standard Gradle signing via `SOUNDBOX_*` GitHub Actions secrets (or a local git-ignored `keystore.properties`) without hardcoded credentials.

---

## Disclaimer

**Sound Box India** is an independent, offline-first utility app built for Indian merchants. It is **not affiliated with** NPCI, Google Pay, PhonePe, Paytm, BHIM, or any bank. Voice announcements are generated locally from incoming UPI app notifications for counter convenience — always confirm final settlement inside your official bank or UPI app.

---

## 👨‍💻 Developer Credit

**Made by Shiv Dev** • Repository: [`shiv-dev786/sound-box-india`](https://github.com/shiv-dev786/sound-box-india)
