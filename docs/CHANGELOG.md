# 📜 StepFlux Changelog

All notable changes to the **StepFlux** project are documented in this file.

---

## [1.1.0] — 2026-10-21

### Added
- **Dynamic Notifications System**:
  - Replaced hardcoded static notifications with live, activity-driven notifications across Dashboard, Activity History, Wallet Rewards, and Profile.
  - Generates contextual alerts for recorded walk sessions, streak updates, daily goal percentages, and wallet balances.
  - Added notification unread badge indicator on home bell icon.
  - Added "Clear All" dismiss action with persistent storage and sleek empty state with "Reset Alerts".
- **Real Activity Report Generation & Download**:
  - Implemented `downloadReport()` generating printable, branded HTML summary documents with session breakdown tables and summary stats.
  - Added native bridge `downloadReport()` saving files to public `Downloads/StepFlux/` with Android MediaStore scanner integration.
- **HD Social Share Card & Multi-Channel Sharing**:
  - Implemented client-side HTML5 Canvas 2D engine rendering 1080x1080 HD milestone cards with custom neon themes, metrics, and activity charts.
  - Added native bridge `saveImageToGallery()` saving PNG cards directly into Android Gallery (`Pictures/StepFlux`).
  - Added native package-targeted sharing (`shareToPackage`) for WhatsApp (`com.whatsapp`), Twitter/X (`com.twitter.android`), and system chooser fallback.
  - Added dynamic referral link and stat copying.
- **Language Selector Fix**:
  - Resolved language selector edit/selection error in Settings/Profile.

---

## [1.0.0-RC1] — 2026-10-17

### Added
- **Anti-Cheat Hardening**:
  - Implemented real-time cadence frequency limiter (capped at 5 steps/sec).
  - Added stationary phone shaker detection comparing accelerometer variance to GPS displacement.
  - Extended root detection matrix to cover modern kernel tools: **KernelSU**, **APatch**, **Frida**, and **Xposed**.
- **Reward Store Security**:
  - Added native server-side price validation whitelist in `WebAppInterface.java` for all 11 store rewards.
- **Map Camera Stability**:
  - Decoupled map camera from GPS ticks when users drag, zoom, or inspect a destination.
  - Added floating Recenter button.
- **Play Billing Security**:
  - Implemented dual cryptographic signature verification (`SHA256withRSA` & `SHA1withRSA`) in `Security.java`.
- **Database Rules**:
  - Resolved expired Firebase test rules with permanent authentication-verified Firestore security rules.

---

## [0.9.0-BETA] — 2026-06-05

### Added
- Complete UI redesign of the Reward Store featuring neon-lime gaming aesthetic, glassmorphic cards, and voucher badges.
- Integration of OpenStreetMap (`osmdroid`) with real-time polyline path tracing.
- Google AdMob integration: Rewarded video ads for 2x walk earnings multiplier and Interstitial navigation ads.
- Cloud Firestore synchronization for users, walk sessions, transactions, and redemptions.

---

## [0.1.0-ALPHA] — 2026-05-26

### Added
- Initial project scaffolding for Android Native Shell with WebView.
- Hardware `Sensor.TYPE_STEP_COUNTER` step listener.
- Basic guest wallet balance stored in local `SharedPreferences`.
- Google Sign-In authentication flow.
