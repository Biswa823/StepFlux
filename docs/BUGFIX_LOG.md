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
