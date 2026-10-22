# 🧠 Project Memory & Context — StepFlux

This document contains persistent project context, critical IDs, credentials structure, and architectural gotchas to preserve continuity across all development sessions.

---

## 1. Application & Environment Identifiers

| Parameter | Value | Notes |
| :--- | :--- | :--- |
| **App Name** | StepFlux | Move-to-Earn GPS Fitness App |
| **Package Name** | `com.stepflux.app` | Target application ID |
| **Version Code** | `11` | Current active code in `app/build.gradle` |
| **Version Name** | `"1.1.1"` | Current semantic version |
| **Target SDK** | `36` (Android 16 compliant) | Google Play Store requirements |
| **Min SDK** | `24` (Android 7.0 Nougat) | Covers 98%+ active devices |
| **Firebase Project** | `stepflux` | Firebase Console project ID |

---

## 2. Admin & Security Credentials

### Admin Identity:
- **Admin Email:** `jenabiswamber99@gmail.com`
- **Admin Firebase UID:** `RWHkv9SSZ8bVAhs23lFQ2RbeZcj2`
- **Admin Passcode Hash:** `f45ee3a526513b553cde3b639c9991b21bc5a49668097a1c68ca4dea49b6ec48` (SHA-256)
- **Permissions:** Admin has full read/write rights in `firestore.rules` over `redemptions`, `users`, `transactions`, and `walks` for support and refund reconciliation.

### Firebase App Check & Play Integrity:
- **Provider:** Google Play Integrity API
- **Console Status:** `✔ Registered`
- **Debug Keystore SHA-256:**
  ```text
  5F:05:BB:6E:40:14:A3:B9:D4:93:B1:BC:85:29:8D:6F:A0:74:2C:02:3A:B3:BE:49:8F:53:4F:7B:4F:6E:93:AF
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
