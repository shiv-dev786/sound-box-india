# Changelog

Distinguish every Sound Box India release by incrementing `versionCode` and `versionName` (`v<versionName>`).

## v1.0.0 (versionCode 10)

- Latest production release of Sound Box India set to v1.0.0 (versionCode 10), superseding v1.0.1 and establishing v1.0.0 as the official Latest release on GitHub.

## v1.0.0 (versionCode 9)

- Bump release version to v1.0.1 (versionCode 8) with Light/Dark/System theme system, zero-flash startup, and hidden build numbers.

## v1.0.0 (versionCode 7)

- Clean Semantic Versioning (`1.0.0`) backed by centralized `version.properties` and monotonic `versionCode` release automation, with internal build numbers hidden from all user-facing UI.
- Complete Light, Dark (`#121212` / `#242424`), and System Default theme system with instant switching in Settings, synchronous pre-UI startup hydration (zero flash), and 100% offline persistence.
- Google Play Protect & release hardening: R8 minification (`isMinifyEnabled = true`), resource shrinking (`isShrinkResources = true`), stripped release `Log` calls, narrowed `<queries>` manifest declarations, and strict certificate verification.
- Verified GitHub Auto-Update Center (`update.json` manifest, `Cache-Control: no-cache`, HTTPS-only allow-listed downloads, SHA-256 verification, package & signing certificate equality checks, and official browser release handoff).
- Hardened CI release pipeline (`JDK 21`, Android SDK 36 Robolectric verification, strict release-keystore enforcement, and automatic stale-asset cleanup).

## v1.0.0-rc (versionCode 6)

- Redesigned Indian Fintech UI across 10 core screens with adaptive Light, Dark, and System
  themes plus bilingual English / हिंदी UI switching.
- Dedicated My QR Code counter standee screen with NPCI VPA validation, one-tap copy, and
  high-resolution printable PNG export.
- Multi-period PDF & CSV reports (Today, Yesterday, Week, Month, Custom Date Range) with live
  report preview, hourly trend chart, and app breakdown.
- Categorized Settings Hub: Payment Alerts, Voice Settings (Male/Female preference, 13 Indian
  languages, reorderable announcement blocks), Audio Settings (Safe Loud Mode, call pause),
  Privacy & Security, Backup & Restore (duplicate-safe encrypted restore), App Preferences, and About.
- Room database v2 (`MIGRATION_1_2`) with transaction source tracking and duplicate-safe restore.

## v1.0-3 (versionCode 3)

- New **Settings → Payment Announcement** merchant announcement system: shop/business name,
  custom opening sentence, custom payment sentence, custom ending sentence, amount formatting
  (digits / Indian grouping / spoken words), Hindi + English (all existing languages kept),
  Android TTS voice selection where the device supports it, speech rate/pitch, live ₹500 sample
  preview and test announcement, and an enable/disable switch.
- Smart template variables `{amount}`, `{shop}`, `{app}`, `{time}` usable in any sentence,
  with sanitized values (a shop name cannot inject variables) and length caps.
- Merchant templates and shop name are stored locally only, encrypted with the Android Keystore
  (same DataStore + SecretBox as profile/voice text). No cloud, no uploads.
- Detection hardening: failed/pending/declined/reversed/refunded/cancelled wording now rejects
  even template matches; the credited amount wins over a balance mentioned elsewhere; messages
  with multiple different amounts and no credit-word anchor are ignored instead of guessed;
  amounts written with their unit ("500 रुपये प्राप्त हुए") are recognised.
- Clear labelling everywhere: announcements are **notification-based**, not bank-confirmed
  payment verification.
- `versionName` unchanged (`1.0`); `versionCode` incremented to `3`.

## v1.0-2 (versionCode 2)

- New premium OLED neon-glass interface across every screen.
- New Sound Box India launcher icon (adaptive foreground/background, all mipmap densities,
  round icon, Android 12 splash, dashboard header, About screen and notification large icon).
- Room database replaces the hand-written SQLite helper, with an automatic one-time import
  of the previous database (sensitive columns still encrypted with the Android Keystore).
- New screens: notification manager, voice customization, app-wise controls, privacy &
  security dashboard, update center, about.
- App-wise enable/disable controls and speech rate/pitch.
- GitHub Releases update system: versionCode comparison, HTTPS-only download with a host
  allow-list, SHA-256 verification, APK signing-certificate pinning, and Android's official
  package installer (never silent).
- `versionName` set to `1.0`; `versionCode` incremented to `2`.
- Manifest tightened: boot receiver no longer exported, FileProvider for updates,
  network security config, INTERNET only for updates.
