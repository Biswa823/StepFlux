# 🧠 Project Memory & Context — StepFlux

This document contains persistent project context, critical IDs, credentials structure, and architectural gotchas to preserve continuity across all development sessions.

---

## 1. Application & Environment Identifiers

| Parameter            | Value                       | Notes                                     |
| :------------------- | :-------------------------- | :---------------------------------------- |
| **App Name**         | StepFlux                    | Move-to-Earn GPS Fitness App              |
| **Package Name**     | `com.stepflux.app`          | Target application ID                     |
| **Version Code**     | `11`                        | Current active code in `app/build.gradle` |
| **Version Name**     | `"1.1.1"`                   | Current semantic version                  |
| **Target SDK**       | `36` (Android 16 compliant) | Google Play Store requirements            |
| **Min SDK**          | `24` (Android 7.0 Nougat)   | Covers 98%+ active devices                |
| **Firebase Project** | `stepflux`                  | Firebase Console project ID               |

---

## 2. Admin & Security Credentials

### Admin Identity & Operations:

- **Admin Identity:** Verified via Google OAuth & SHA-256 signature list in gitignored `web-admin/firebase-config.js`
- **Admin Firebase UID:** `YOUR_ADMIN_FIREBASE_UID` (configured locally in `firestore.rules`)
- **Web Admin Portal:** Dedicated standalone dashboard located in `web-admin/index.html` (Run with `python server.py`).
- **In-App Admin Removal:** In-app 5-tap profile picture admin shortcut and modal have been completely removed from `profile/code.html` and deactivated in `WebAppInterface.java` for full end-user security isolation.
- **Permissions:** Admin has full read/write rights in `firestore.rules` over `redemptions`, `users`, `transactions`, and `walks` for support and refund reconciliation.

### Firebase App Check & Play Integrity:

- **Provider:** Google Play Integrity API
- **Console Status:** `✔ Registered`
- **Debug Keystore SHA-256:**
  ```text
  YOUR_DEBUG_KEYSTORE_SHA256_FINGERPRINT
  ```
- **Enforce Mode Warning:** Do NOT enable "Enforce" in Firebase Console until production rollout completes.

---

## 3. Database Architecture & Optimization

- **Persistent Offline Cache:** Configured to `100MB` in `WebAppInterface.java` via `FirebaseFirestoreSettings`.
- **Query Read Boundaries:**
  - `transactions`: `.whereEqualTo("userId", uid).limit(50)`
  - `redemptions`: `.whereEqualTo("userId", uid).limit(50)`
  - `walks`: `.whereEqualTo("userId", uid).limit(100)`
  - Admin `redemptions`: `.limit(100)`
- **Composite Indexes Config:** Stored in `StepFlux/firestore.indexes.json`.
- **Security Rules Config:** Stored in `StepFlux/firestore.rules`.

---

## 4. Key Architectural Patterns & Gotchas

### A. Hybrid Bridge Architecture (`WebAppInterface.java`)

- The app uses an Android WebView loading local assets (`file:///android_asset/.../code.html`).
- **Never rename or change `@JavascriptInterface` method signatures** without verifying all asset files (`stepflux_dashboard`, `live_walking_tracker`, `wallet_rewards`, `activity_history`, `profile`).
- All JavaScript execution from Java must run on UI thread via `activity.runOnUiThread(() -> activity.executeJavaScript(...))`.

### B. Background Step Tracking (`StepCounterService.java`)

- Doze mode kills standard background threads. Step counting MUST run in the Android Foreground Service with `step_counter_channel` and wake lock.
- Local daily steps are stored in `SharedPreferences` under `today_accumulated_steps` and isolated by date `yyyy-MM-dd`.

### C. Reward Pricing Invariance

- Never allow client JavaScript to declare reward coin costs.
- Always use `WebAppInterface.validateRewardPrice(rewardName, claimedCost)` which references an immutable whitelist before calling Firestore.

---

## 5. Compliance & Data Governance (DPDP Act 2023 & Google Play)

- **DPDP Grievance Officer:**
  - Email: `grievance@stepflux.app` (fallback: `stepflux.app@gmail.com`)
  - Statutory Response: Acknowledgment within 48h, resolution within 30 days.
- **Account & Data Erasure Pipeline (`deleteUserAccountAndData`):**
  - Triggered via `Profile → Delete Account & Data` with confirmation modal.
  - Bridge method: `StepFlux.deleteUserAccountAndData()` -> `activity.deleteUserAccountAndData()`.
  - Atomically erases:
    1. Cloud Firestore user document (`users/{uid}`).
    2. Native Android `StepFluxPrefs` SharedPreferences cache.
    3. WebView local and session storage.
    4. Firebase Auth user account (`currentUser.delete()`).
    5. Revokes Google Sign-In authorization.
- **Consent & Cookie Architecture:**
  - Strict zero-cookie policy on client devices.
  - Explicit DPDP Act 2023 opt-in checkbox on `stepflux_onboarding_login/code.html` required prior to Google OAuth login.
  - Device storage transparency badge displayed to all first-time visitors.

---

## 6. Advertising, Mediation & Monetization Identifiers

### A. AdMob & Unity Ads Mediation Credentials:

| Provider         | Parameter              | Value                                     | Description                                      |
| :--------------- | :--------------------- | :---------------------------------------- | :----------------------------------------------- |
| **Unity Ads**    | Android Game ID        | `YOUR_UNITY_GAME_ID`                      | Configured in Unity Cloud Dashboard (`StepFlux`) |
| **Unity Ads**    | Organization Core ID   | `YOUR_UNITY_ORG_ID`                       | Configured in Unity Cloud Dashboard              |
| **Unity Ads**    | Rewarded Placement     | `BP_Rewarded_Android`                     | Legacy placement (decommissioned in v1.4.0)      |
| **Unity Ads**    | Interstitial Placement | `BP_Interstitial_Android`                 | Full-Screen Interstitial Placement               |
| **Unity Ads**    | Banner Placement       | `BP_Banner_Android`                       | 320x50 Banner Placement                          |
| **Google AdMob** | Interstitial Ad Unit   | `BuildConfig.ADMOB_INTERSTITIAL_ID`       | Configured via `local.properties` (Test: `ca-app-pub-3940256099942544/1033173712`) |
| **Google AdMob** | Banner Ad Unit         | `BuildConfig.ADMOB_BANNER_ID`             | Configured via `local.properties` (Test: `ca-app-pub-3940256099942544/6300978111`) |
| **Adapter Lib**  | Google-Unity Adapter   | `com.google.ads.mediation:unity:4.12.5.0` | Integrated in `app/build.gradle`                 |

### B. Ad Serving Rules & Policies:

1. **Opt-in Rewarded Ads (100% Policy Compliant):**
   - Home Dashboard: Free Ad Reward card (+5.0 SFX).
   - Wallet Screen: Daily Video Bonus card (+1.0 SFX, max 5 videos/day).
   - Profile Screen: Cloud Backup Sync reward.
   - Live Map: Optional 2X session steps coin boost.
2. **Alternate Screen-Open Interstitial Rule (`opens % 2 == 1`):**
   - Active across: `map`, `wallet`, `history`, `profile`.
   - 1st open: Interstitial Ad shown.
   - 2nd open: Interstitial Ad skipped.
   - 3rd open: Interstitial Ad shown...
   - Protected by 30-second anti-spam cooldown (`AD_COOLDOWN_MS = 30000`).
3. **Occasional Back Navigation Ads:**
   - 50% rate (`lastBackAdIndex % 2 == 1`) showing Interstitial Ad only with 30s cooldown.
4. **Dynamic Periodic Ad Timer (2m -> 2m -> 4m Cadence):**
   - Trigger 1: 2 minutes after launch.
   - Trigger 2: 2 minutes after Trigger 1.
   - Trigger 3: 4 minutes break after Trigger 2.
   - Cycle continuously repeats during active app usage.
5. **Premium Bypass:**
   - `isPremium == true` suppresses 100% of all ads throughout the app.

### 4. AdMob & Monetization Policy (v1.4.0 Update)

- **Rewarded Ads**: Permanently removed across the entire app (MainActivity, WebAppInterface, Wallet, Dashboard, Profile).
- **Active Formats**: Banner Ads (top HUD) and Interstitial Ads (alternate 50% screen opens + periodic 2m-2m-4m cadence + back navigation).
- **Anti-Spam Cooldown**: 30-second cooldown (`AD_COOLDOWN_MS = 30000`) protects all interstitial triggers.
- **Premium Exemption**: `isPremium == true` completely suppresses all Banner and Interstitial ads.

### 5. Activity History Architecture (`activity_history/code.html` - v1.4.1)

- **Dual Chrono-Gauge HUD**: Left dial tracks Total Distance (km) + time elapsed; Right dial tracks Active Burn (kcal) + SFX yield. Both use animated SVG circle tracks (`circumference: 251.2`).
- **Temporal Filtering**: `Daily` (last 24h), `Weekly` (last 7d), `Monthly` (last 30d).
- **7-Day Horizon**: Live sync with `StepFlux.getStepCount()` for today's active bar, calculating efficiency against daily 10K threshold.
- **Reporting & Sharing**: Built-in 1080x1080 Canvas HD Share Card generator (`StepFlux.saveImageToGallery()`) and printable HTML report (`StepFlux.downloadReport()`).
