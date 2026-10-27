# 🐛 StepFlux Bugfix & Engineering Log

This log documents notable issues, root causes, and resolutions implemented in the **StepFlux** codebase.

---

### Issue #1: Map Auto-Snap During Destination Inspection
- **Symptom**: When a user searched for a destination and zoomed in to inspect the route, the map violently snapped back to the user's starting point every 2 seconds.
- **Root Cause**: GPS location tick handler in `live_walking_tracker/code.html` unconditionally executed `map.panTo([lat, lng])` on every tick, ignoring user drag or zoom state.
- **Resolution**:
  - Implemented `isAutoCenterActive` flag.
  - Added event listeners for `movestart`, `dragstart`, and `zoomstart` to automatically set `isAutoCenterActive = false`.
  - Added a floating "Recenter" target button to re-engage auto-following when desired.
- **Files Modified**: `app/src/main/assets/live_walking_tracker/code.html`.

---

### Issue #2: Firestore Operations Blocked Due to Rule Expiration
- **Symptom**: Cloud Firestore collections (`users`, `walks`, `transactions`) were not being created; app showed 0 saved balance upon restart.
- **Root Cause**: The default Firebase test mode security rule had an expiration date (`if request.time < timestamp.date(2026, 6, 25)`), which passed, causing silent `PERMISSION_DENIED` errors on all write operations.
- **Resolution**: Updated Firestore Security Rules to permanent authentication-verified rules (`allow read, write: if request.auth != null;`).
- **Files Modified**: Firebase Console Firestore Rules.

---

### Issue #3: Client-Side Price Spoofing Vulnerability in Reward Store
- **Symptom**: Potential vulnerability where a modified web client could pass a spoofed `sfxCost` (e.g., 1 coin) to `recordStoreRedemption()`.
- **Root Cause**: Price validation previously relied partly on frontend JavaScript variables before invoking native bridge.
- **Resolution**:
  - Added strict native validator `WebAppInterface.validateRewardPrice(rewardName, claimedCost)` containing an immutable whitelist table for all 11 rewards.
  - Deducts balance natively before recording the order in Firestore.
- **Files Modified**: `app/src/main/java/com/stepflux/app/bridge/WebAppInterface.java`.

---

### Issue #4: Google Play Billing In-App Purchase Signature Validation
- **Symptom**: Premium upgrade verification failed on certain Android 13+ devices when Google Play returned SHA-256 signatures.
- **Root Cause**: Legacy verification method only accepted `SHA1withRSA` certificates.
- **Resolution**: Implemented dual-algorithm verification in `Security.java`: first attempts `SHA256withRSA`, and gracefully falls back to `SHA1withRSA`.
- **Files Modified**: `app/src/main/java/com/stepflux/app/util/Security.java`.

---

### Issue #5: Step Counter Paused in Deep Sleep (Doze Mode)
- **Symptom**: On aggressive battery management ROMs (MIUI, ColorOS, OneUI), step counting paused when screen was turned off.
- **Root Cause**: Standard background threads are killed when device enters low-power Doze state.
- **Resolution**: Promoted step counting to an explicit **Android Foreground Service** (`StepCounterService.java`) with a persistent `NotificationChannel` (`step_counter_channel`) and `PARTIAL_WAKE_LOCK`.
- **Files Modified**: `app/src/main/java/com/stepflux/app/services/StepCounterService.java`, `AndroidManifest.xml`.

---

### Issue #6: IDE Incomplete Classpath Red Squiggly Warnings
- **Symptom**: VS Code Problems tab displayed 4 false-positive warnings regarding incomplete Android SDK classpath bindings.
- **Root Cause**: Eclipse JDT Language Server lacking full Android Gradle plugin build model parsing.
- **Resolution**: Configured `"java.errors.incompleteClasspath.severity": "ignore"` in `.vscode/settings.json`.
- **Files Modified**: `.vscode/settings.json`.

---

### Issue #7: History Report & Social Sharing Were Mock/Dummy Only
- **Symptom**: Tapping "Download Full Report" or "Share Card" in Activity History only displayed static toasts without generating files or opening native sharing channels; notification drawer showed hardcoded mockup text.
- **Root Cause**: WebView JavaScript methods lacked native bridge file saving and Intent routing APIs.
- **Resolution**:
  - Implemented `downloadReport()` in `WebAppInterface.java` writing printable HTML reports to `Downloads/StepFlux/` with MediaStore indexing.
  - Implemented client-side Canvas 2D engine rendering 1080x1080 HD milestone cards, paired with `saveImageToGallery()` saving to `Pictures/StepFlux`.
  - Added `shareToPackage()` targeting WhatsApp, Twitter, and system chooser.
  - Built dynamic notification generator reading real walk records, wallet balances, streak status, and daily goal progress.
- **Files Modified**: `app/src/main/java/com/stepflux/app/bridge/WebAppInterface.java`, `app/src/main/assets/activity_history/code.html`, `app/src/main/assets/stepflux_dashboard/code.html`, `app/src/main/assets/wallet_rewards/code.html`, `app/src/main/assets/profile/code.html`.

---

### Issue #8: Language Selector Modal Selection Error
- **Symptom**: Clicking on language options in Settings/Profile gave errors or failed to persist selected locale.
- **Root Cause**: Missing selection handler binding and asset reference discrepancies.
- **Resolution**: Fixed language option event bindings, properly saving locale preference to `localStorage` and refreshing UI.
- **Files Modified**: `app/src/main/assets/profile/code.html`.

---

### Issue #9: Firebase Security & Unauthorized Client Vulnerability (Bot/Spoof Protection)
- **Symptom**: Cloud Firestore and Auth endpoints could potentially be targeted by emulators, modified APKs, or external scripts.
- **Root Cause**: Missing attestation verification on incoming client requests.
- **Resolution**:
  - Added `firebase-appcheck-playintegrity` dependency in `app/build.gradle`.
  - Initialized `FirebaseAppCheck` with Google Play Integrity provider in `MainActivity.java`.
  - Extracted debug SHA-256 and configured App Check in Firebase Console.
- **Files Modified**: `app/build.gradle`, `app/src/main/java/com/stepflux/app/MainActivity.java`.

---

### Issue #10: Viral Scalability: Unbounded Queries & Missing Firestore Offline Cache
- **Symptom**: High database read costs and potential latency spikes under heavy usage as user history accumulates.
- **Root Cause**: History queries (`transactions`, `redemptions`, `walks`) lacked limits (`.limit(...)`), causing full collection scans per screen load.
- **Resolution**:
  - Configured 100MB offline persistent cache via `FirebaseFirestoreSettings` in `WebAppInterface.java`.
  - Enforced `.limit(50)` on `transactions` and `redemptions`, and `.limit(100)` on `walks`.
  - Defined official composite indexes in `firestore.indexes.json` and hardened rules in `firestore.rules`.
- **Files Modified**: `app/src/main/java/com/stepflux/app/bridge/WebAppInterface.java`, `firestore.indexes.json`, `firestore.rules`, `firebase.json`.

---

### Issue #11: Reward Store Dark-on-Dark Contrast Glitch & Missing Material Glyphs
- **Symptom**: In the Rewards Store modal (`wallet_rewards/code.html`), card denomination amounts (`₹10`, `₹50`, etc.) were displayed in dark slate/blue text against dark obsidian cards, rendering them unreadable. Additionally, the "How It Works" section had missing Material Symbol ligatures where the word `"giftcard"` appeared as broken, overlapping raw plaintext.
- **Root Cause**:
  1. A global light-mode CSS rule (`#light-mode-styles .text-white { color: #0f172a !important; }`) leaked into dynamically injected modal markup, forcefully turning white text into dark navy.
  2. The Google Material Symbols font failed to render the `giftcard` ligature in WebView/offline contexts, falling back to plaintext.
  3. Cards used generic placeholder icons instead of brand-accurate vector assets.
- **Resolution**:
  1. Scoped the light-mode CSS override using `:not(#store-modal *):not(#claim-modal *)` so modal text remains high-contrast pure white (`#ffffff`).
  2. Replaced fragile Material Symbol text ligatures with clean numbered badge circles (`1`, `2`) for step indicators.
  3. Created 9 official branded vector SVG logos in `app/src/main/assets/wallet_rewards/icons/` (Google Play, Amazon Pay, Flipkart, Myntra, AJIO, INOX, Domino's, Prime, boAt) and restyled cards with the Stitch "Kinetic Pulse" design system (obsidian glassmorphism, luminous borders, neon lime SFX badges).
  4. 100% of underlying JavaScript business logic, coin deduction math, and redemption handlers were strictly preserved.
- **Files Modified**: `app/src/main/assets/wallet_rewards/code.html`, `app/src/main/assets/wallet_rewards/icons/*.svg`.

---

### Issue #12: Share Walking Stats Popup Text Contrast Glitch & Disjointed Solid White Buttons
- **Symptom**: In the Activity History screen (`activity_history/code.html`), tapping "Share Activity" opened a popup where:
  1. The modal title ("SHARE WALKING STATS") and Total Steps metric (`7,200 steps`) rendered in dark navy/slate text against dark obsidian background, making them almost invisible.
  2. The 4 social share buttons (WhatsApp, Stories, Twitter, More) and "Copy Link" button appeared as stark, blinding solid white squares inside the dark AMOLED theme.
  3. The weekly activity graph rendered as flat, lifeless 4px horizontal grey dashes.
- **Root Cause**:
  1. Global light-mode stylesheet rules (`.text-white`, `.text-on-surface`, `.bg-surface-container-high`) leaked into dynamically generated `#share-modal` elements.
  2. `#share-mini-bars` lacked minimum height thresholds and day labels, causing bars to collapse when step session data was small.
- **Resolution**:
  1. Scoped light-mode CSS overrides in both `theme-preload-script` and `initThemeState()` to exclude `#share-modal` and `#notification-drawer` via `:not(#share-modal *):not(#notification-drawer *)`.
  2. Applied Stitch "Kinetic Pulse" obsidian glassmorphism (`#090e18`) with pure white typography (`#ffffff !important`) and electric lime glowing accents.
  3. Replaced stark white button squares with dark glassmorphic tiles (`rgba(255, 255, 255, 0.04)`) with brand-colored glowing halos (WhatsApp emerald, Stories pink gradient, Twitter/X sky blue, More neon lime).
  4. Redesigned weekly activity bars as dynamic capsule pills with day abbreviations (`M`, `T`, `W`, `T`, `F`, `S`, `S`) and neon lime gradient highlights for active days.
  5. 100% preserved all underlying JavaScript logic, `downloadShareCard()` Canvas 2D engine, `shareToPackage()` bridge routing, and clipboard copying.
- **Files Modified**: `app/src/main/assets/activity_history/code.html`.


