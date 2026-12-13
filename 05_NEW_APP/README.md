# Sound Box India

Independent, local-only Android soundbox app. It listens for UPI payment
notifications (and optionally bank SMS), records the payment locally, and speaks
the amount in 13 Indian languages.

- **Application name:** Sound Box India
- **Package:** `dev.soundbox.local`
- **Version:** `1.0` (versionCode 2)
- **minSdk:** 31 · **target/compile:** 36
- **Stack:** Kotlin, Jetpack Compose (Material 3), coroutines/Flow, Room, Preferences DataStore, Android Keystore
- **No Firebase, Supabase, analytics, ads or payment processing.**
- **Network:** only the optional GitHub update check / APK download.

It is **not affiliated with** A1 Soundbox, any bank, NPCI, or any UPI app.

---

## What it does

| Area | Behavior |
|---|---|
| Detection | `NotificationListenerService` reads payment alerts from PhonePe, Google Pay, Paytm, BHIM and WhatsApp templates; generic credit parsing for user-added apps |
| SMS (opt-in) | `RECEIVE_SMS` receiver accepts known bank senders (58-bank registry) |
| Parsing | Amount formats (₹/Rs/INR, commas, decimals), Indic digits, spam/debit/group-summary rejection, payer extraction |
| Announcement | Text-to-speech queue, per-language phrase, mute, rate/pitch, in-call deferral, English fallback |
| History | Today total, searchable announcement history, source filters, day totals, replay, delete |
| App-wise controls | Enable/disable each supported UPI app; add/remove custom apps |
| Notification manager | Access status, master alerts, SMS mode, battery optimisation |
| Voice customization | 13 languages, speech rate/pitch, thank-you and ending note, test |
| Privacy dashboard | Storage/encryption/backup/network/signature status and honest limitations |
| Reports | 1/7/30-day totals, average, largest, bar chart, per-app breakdown, share |
| Team | Local staff list with name, phone, role |
| Updates | GitHub Releases check, SHA-256 + signing-certificate verification, system installer |
| Settings | Profile, voice, detection, privacy, update, data reset, about |

## Requirements

- Windows/macOS/Linux with JDK 17–21
- Android SDK with platform 36 and build-tools 36
- Gradle 8.14.3

## Build

```powershell
$env:JAVA_HOME="C:\path\to\jdk-21"
gradle :app:assembleDebug
gradle :app:assembleRelease
```

Outputs:

```
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release.apk
```

`local.properties` must point at the SDK.

## Test

```powershell
gradle :app:testDebugUnitTest
gradle :app:lintDebug
```

## Update channel

Set the public release-only repository before building:

```properties
# gradle.properties
soundbox.update.githubOwner=your-owner
soundbox.update.githubRepo=sound-box-india-releases
```

Never add a Personal Access Token. See `../04_DOCUMENTATION/GITHUB_RELEASES_SETUP.md`.

## Install and first run

1. Open the app and enter your business or your name.
2. Tap **Open notification access** and enable **Sound Box India**.
3. Optionally allow notifications and battery-optimization exemption.
4. Tap **Test announcement** to hear the current voice.
5. Receive a UPI payment; the amount is recorded and spoken.

## Permissions

| Permission | Why |
|---|---|
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Read payment notifications (user-granted) |
| `POST_NOTIFICATIONS` | Show the monitoring notification |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keep monitoring alive |
| `RECEIVE_BOOT_COMPLETED` | Restart monitoring after reboot (if enabled) |
| `RECEIVE_SMS` | Optional bank SMS detection, requested only when enabled |
| `INTERNET` | Optional GitHub update check / APK download only |
| `REQUEST_INSTALL_PACKAGES` | Hand a verified APK to the system installer after your confirmation |

`android:usesCleartextTraffic="false"`, a network security config with system-only
trust anchors, and a host allow-list in the updater restrict network use further.

## Architecture

```
app/src/main/java/dev/soundbox/local/
├── SoundboxApp.kt / MainActivity.kt
├── core/common        formatters, hashing, logging
├── core/model         Transaction, AppSettings, Language, UpiApp, StaffMember
├── core/security      SecretBox (Keystore AES-GCM), envelope, SecretText
├── data               Room database + DAOs + repositories, DataStore settings
├── parsing            config loader, normalizer, parser, deduplicator
├── detection          notification listener, SMS receiver, pipeline, monitor service, boot receiver
├── tts                engine, announcement queue, phrase composer
├── domain             analytics (summary, daily totals, per-app, CSV)
├── di                 AppContainer
├── update             GitHub client, APK verifier, installer, update manager
└── ui                 neon theme, components, AppViewModel, screens
```

Data is stored in `soundbox_room.db` (Room; sensitive columns encrypted) and a
Preferences DataStore (`soundbox_settings`). Both are app-private. Backup and
device transfer are disabled (`allowBackup=false` + extraction rules).
The pre-Room database is imported once and deleted after a verified copy.

## Known limitations

- No on-device runtime test was possible in the build environment (no adb device). Detection/TTS behavior is code- and unit-verified, not device-verified.
- Losing the Android Keystore key makes encrypted columns unreadable.
- Notifications can be spoofed by any app with notification access; announcements are convenience, not bank verification.
- No automatic listener self-repair, no volume boost.
- Built-in templates cover five UPI apps; add others as custom apps.
