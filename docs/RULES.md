# 📜 Engineering Rules & Constraints — StepFlux

These rules govern all code modifications, refactorings, and feature additions in the StepFlux codebase. **Every AI agent and developer must strictly adhere to these rules.**

---

## 1. Hybrid Bridge & Architecture Integrity

1. **Never Break the Bridge Contract:**
   - Any method in `WebAppInterface.java` annotated with `@JavascriptInterface` is called by frontend HTML/JavaScript.
   - Do NOT delete, rename, or change parameter signatures of existing bridge methods.
2. **Always Dispatch to UI Thread:**
   - Any Java-to-JavaScript communication (`activity.executeJavaScript(...)`) must be executed inside `activity.runOnUiThread(...)`.
3. **Keep Assets Self-Contained:**
   - HTML assets in `app/src/main/assets/` run locally inside WebView (`file:///android_asset/...`).
   - Do not rely on external CDNs for critical application logic. Keep JavaScript and CSS local or gracefully cached.

---

## 2. Financial & Security Invariance

1. **Server/Native Authority Over Balances:**
   - Never trust frontend JavaScript for coin additions, reward prices, or streak claims.
   - All balance updates and deductions MUST be validated and executed within `WebAppInterface.java` using synchronized thread locks.
2. **Immutable Price Whitelist:**
   - All reward costs (e.g., Amazon ₹50 = 500 SFX) are declared in `WebAppInterface.validateRewardPrice(...)`. Client-side values are treated as hints only.
3. **Admin Privilege Verification:**
   - Admin routes and Firestore operations must verify against both the admin passcode SHA-256 hash in Java AND the Admin UID (`RWHkv9SSZ8bVAhs23lFQ2RbeZcj2`) in `firestore.rules`.

---

## 3. Database Scalability & Quota Protection

1. **Never Execute Unbounded Queries:**
   - Every `.collection(...).get()` query MUST be bounded with `.limit(50)` or `.limit(100)`.
   - Never scan an entire collection on client devices.
2. **Preserve Offline Persistence:**
   - Keep Firestore persistent caching enabled with a minimum of 100MB disk quota.
   - Always update local `SharedPreferences` cache alongside Firestore writes so the user sees 0-latency UI updates.
3. **Compound Index Integrity:**
   - Any new query combining equality (`whereEqualTo`) and sorting/range (`orderBy`, `whereGreaterThan`) must be documented in `firestore.indexes.json`.

---

## 4. Anti-Cheat & Physical Sensor Verification

1. **Hardware Pedometers Only:**
   - Never accept synthetic or mocked step increments. Steps must originate from `Sensor.TYPE_STEP_COUNTER` or `Sensor.TYPE_STEP_DETECTOR`.
2. **Cadence & Speed Throttles:**
   - Cadence must never exceed 4.0 steps/second.
   - GPS speed must never exceed 25.0 km/h for walking rewards.

---

## 5. Development & Verification Workflow

1. **Always Verify Builds After Code Edits:**
   - After modifying Java files or Gradle configurations, proactively execute `./gradlew assembleDebug` to guarantee zero compilation or dexing errors.
2. **Maintain Documentation:**
   - When solving bugs or introducing breaking architectural choices, update `docs/BUGFIX_LOG.md` and `docs/CHANGELOG.md` immediately.
