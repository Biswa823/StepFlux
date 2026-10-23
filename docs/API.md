# 🔌 StepFlux JavaScript Interface (API) Reference

## 1. Overview

The `WebAppInterface` class registers a global JavaScript bridge named `StepFlux` in the WebView runtime:
```javascript
window.StepFlux;
```
All web assets (`app/src/main/assets/*/code.html`) communicate with native Android components through this bridge.

---

## 2. Native Bridge Methods (`window.StepFlux.*`)

### A. Authentication & User Profile
| Method | Arguments | Return Type | Description |
| :--- | :--- | :--- | :--- |
| `startGoogleLogin()` | None | `void` | Triggers native Google Sign-In intent dialog. |
| `signOut()` | None | `void` | Signs out of Firebase Auth and Google credentials. |
| `getUserEmail()` | None | `String` | Returns logged-in user's email or empty string. |
| `getUserDisplayName()` | None | `String` | Returns user's Google display name or default. |
| `getUserPhotoUrl()` | None | `String` | Returns Google avatar URL or custom Base64 photo. |
| `saveCustomProfilePicture(base64Str)` | `String` | `void` | Saves user-uploaded avatar to Firestore & prefs. |

---

### B. Step Tracking & Sensor Telemetry
| Method | Arguments | Return Type | Description |
| :--- | :--- | :--- | :--- |
| `getStepCount()` | None | `int` | Returns total daily steps recorded since boot. |
| `getSessionSteps()` | None | `int` | Returns steps recorded during the active walk session. |
| `isStepCounterAvailable()` | None | `boolean` | Checks if physical step sensor exists on device. |
| `startStepCounting()` | None | `void` | Registers step sensor listener and binds service. |
| `stopStepCounting()` | None | `void` | Pauses hardware sensor listener. |

---

### C. GPS & Route Navigation
| Method | Arguments | Return Type | Description |
| :--- | :--- | :--- | :--- |
| `startGPS()` | None | `void` | Requests location permissions and begins GPS poll. |
| `stopGPS()` | None | `void` | Unregisters location listener to conserve battery. |
| `startWalkSession()` | None | `void` | Initializes active walk session state and GPS polyline. |
| `endWalkSession(steps, dist, dur)` | `int, double, String` | `void` | Ends session, validates earnings, writes to Firestore. |
| `getLastWalkSession()` | None | `String` (JSON) | Retrieves cached summary of most recent walk. |
| `fetchWalkSessions()` | None | `void` | Triggers Firestore fetch of user's walk history. |

---

### D. Wallet & Gamified Rewards
| Method | Arguments | Return Type | Description |
| :--- | :--- | :--- | :--- |
| `getWalletBalance()` | None | `String` | Returns formatted balance string (e.g. `"125.50"`). |
| `addEarnings(amount)` | `double` | `void` | Safely credits coins to in-memory & Firestore wallet. |
| `claimStreakBonus()` | None | `void` | Claims daily login streak coins (enforces 24h cooldown). |
| `isWeeklyBonusClaimed()` | None | `boolean` | Returns whether daily bonus is currently on cooldown. |
| `claimMilestoneBonus(steps, reward)` | `int, double` | `boolean` | Awards bonus for 5,000 or 10,000 daily steps. |
| `recordStoreRedemption(rewardName, sfxCost, valAmt, destination, claimType)` | `String, double, double, String, String` | `String` (JSON) | Validates price, deducts coins, records gift card order in Firestore. |
| `fetchTransactionHistory()` | None | `void` | Loads combined Firestore transactions and redemptions. |

---

### E. Ads, Premium & Monetization
| Method | Arguments | Return Type | Description |
| :--- | :--- | :--- | :--- |
| `triggerRewardedAdForMultiplier()` | None | `void` | Loads & presents AdMob Rewarded Ad for 2x walk earnings. |
| `showInterstitialAd()` | None | `void` | Displays full-screen interstitial ad during transitions. |
| `isPremium()` | None | `boolean` | Checks if user has active VIP Ad-Free status. |
| `purchasePremium()` | None | `void` | Launches Google Play Billing in-app purchase flow. |

---

### F. Security & Utilities
| Method | Arguments | Return Type | Description |
| :--- | :--- | :--- | :--- |
| `isDeviceSecure()` | None | `boolean` | Returns `true` if device is free of root/tampering. |
| `saveThemeMode(mode)` | `String` | `void` | Persists user theme preference (`"dark"` / `"light"`). |
| `getThemeMode()` | None | `String` | Retrieves saved theme mode. |
| `setDailyReminder(hour, minute)` | `int, int` | `void` | Schedules exact AlarmManager daily reminder. |
| `cancelDailyReminder()` | None | `void` | Cancels scheduled daily reminder alarm. |

---

### G. Reports, File Downloads & Social Sharing
| Method | Arguments | Return Type | Description |
| :--- | :--- | :--- | :--- |
| `downloadReport(content, fileName, mimeType)` | `String, String, String` | `void` | Saves printable HTML/CSV activity report to `Downloads/StepFlux/` and scans into MediaStore. |
| `saveImageToGallery(base64Data, fileName)` | `String, String` | `void` | Decodes Base64 PNG share card and saves directly into device Gallery (`Pictures/StepFlux`). |
| `shareText(text, title)` | `String, String` | `void` | Opens native Android `Intent.ACTION_SEND` chooser for stats text. |
| `shareToPackage(packageName, text)` | `String, String` | `void` | Shares stats directly to specified app package (`com.whatsapp`, `org.telegram.messenger`, etc.) with fallback chooser. |
| `shareApp()` | None | `void` | Opens system share sheet with app invite text and Play Store link. |
| `saveNotifications(jsonStr)` | `String` | `void` | Persists dynamic notification alerts in SharedPreferences. |
| `getSavedNotifications()` | None | `String` (JSON) | Retrieves persisted notification alerts JSON array. |

---

## 3. Frontend Web Callbacks (Native ➔ Web)

The native Android layer dispatches real-time events to the web document via `WebView.evaluateJavascript()`:

```javascript
// GPS Location update (every 2-3 seconds)
window.updateLocation = function(lat, lng, speedKmH, totalDistanceMeters) {
    console.log(`GPS: ${lat}, ${lng} at ${speedKmH} km/h`);
};

// Real-time Step increment
window.updateStepCount = function(sessionSteps) {
    document.getElementById('step-counter').innerText = sessionSteps;
};

// Walk Session saved to Firestore
window.onWalkSaved = function(walkDocId) {
    console.log(`Walk session persisted with ID: ${walkDocId}`);
};

// Wallet & Dashboard refresh triggers
window.initWallet = function() { ... };
window.initDashboard = function() { ... };
window.loadUserProfile = function() { ... };

// Asynchronous transaction history loaded
window.onHistoryLoaded = function(jsonString) {
    const transactions = JSON.parse(jsonString);
    renderTransactionTable(transactions);
};
```
