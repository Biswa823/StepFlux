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

### Admin Identity & Operations:
- **Admin Email:** `admin@example.com`
- **Admin Firebase UID:** `YOUR_ADMIN_FIREBASE_UID`
- **Admin Passcode:** `000000` (SHA-256: `YOUR_ADMIN_PASSCODE_SHA256_HASH`)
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
