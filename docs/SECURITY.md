# 🛡️ StepFlux Security & Anti-Cheat Architecture

## 1. Threat Model & Security Objectives

Because **StepFlux** issues real monetary rewards (Google Play codes, Amazon Pay, Flipkart cards), it is a high-value target for automated bots, GPS spoofers, physical phone shakers, and memory tampering tools. 

To maintain financial sustainability and Play Store compliance, the application implements a multi-layered, zero-trust security architecture.

---

## 2. Multi-Layered Defense Grid

```mermaid
graph TD
    UserAction["Physical Activity / Reward Request"] --> Filter1

    subgraph Defense_Grid ["StepFlux Anti-Cheat Defense Matrix"]
        Filter1["Layer 1: Device Integrity & Root Detection\n(Magisk, KernelSU, APatch, Frida, Xposed)"]
        Filter1 -->|Passed| Filter2["Layer 2: GPS Authenticity Validation\n(Mock Location Provider Detection)"]
        Filter2 -->|Passed| Filter3["Layer 3: Step Cadence & Frequency Limiter\n(Max 5 Steps/sec | 300 Steps/min)"]
        Filter3 -->|Passed| Filter4["Layer 4: Stationary Shaker Filter\n(3-Axis Accelerometer vs Distance Variance)"]
        Filter4 -->|Passed| Filter5["Layer 5: Clock Manipulation & Time-Travel Defense\n(Hardware Monotonic Clock vs Wall-Clock)"]
        Filter5 -->|Passed| Filter6["Layer 6: Native Server-Side Price Enforcement\n(Reward Price Whitelist Table)"]
        Filter6 -->|Passed| Filter7["Layer 7: Cryptographic Billing Verification\n(SHA256withRSA Signature Verifier)"]
    end

    Filter7 -->|Valid| Action["Grant Coins / Issue Gift Card Voucher"]
    Filter1 -.->|Failed| Reject["Block Claim / Show Security Toast / Zero Earning"]
    Filter2 -.->|Failed| Reject
    Filter3 -.->|Failed| Reject
    Filter4 -.->|Failed| Reject
    Filter5 -.->|Failed| Reject
    Filter6 -.->|Failed| Reject
    Filter7 -.->|Failed| Reject
```

---

## 3. Detailed Security Mechanisms

### A. Device Integrity & Root Detection (`WebAppInterface.java`)
- **Binary Probing**: Scans system paths for binary su executors:
  ```text
  /system/bin/su, /system/xbin/su, /sbin/su, /data/local/xbin/su,
  /data/local/bin/su, /system/sd/xbin/su, /su/bin/su
  ```
- **Package Presence**: Checks for root manager APKs:
  - Superuser, SuperSU, Magisk (`/system/app/Magisk.apk`)
  - Modern kernel-level root tools: **KernelSU** and **APatch**
- **Dynamic Hooking Detection**: Scans runtime processes and libraries for instrumentation tools:
  - **Frida** framework (`frida-server`)
  - **Xposed** bridge and subtrate hooks
- **Build Fingerprint**: Verifies `android.os.Build.TAGS` does not contain `test-keys` (identifying custom insecure ROMs).

### B. GPS Mock Location Blocking
- Uses Android's `Location.isFromMockProvider()` on API < 31, and `location.isMock()` on Android 12+ (API 31+).
- If any GPS coordinate in the walking session is flagged as mock/simulated:
  - Distance increment is zeroed.
  - Earnings for that coordinate interval are rejected.
  - A persistent security warning is logged.

### C. Step Cadence Limiting (Superhuman Burst Defense)
- Real humans running at Olympic sprint speeds rarely exceed 4.0 to 4.5 steps per second.
- StepFlux enforces a hard limit of **5.0 steps per second (300 steps per minute)**.
- If sensor input delta indicates an impossible burst (e.g., auto-clicker or frequency generator):
  ```java
  double cadence = (double) stepsDelta / timeDeltaSeconds;
  if (cadence > 5.0) {
      Log.w(TAG, "Unnatural cadence detected: " + cadence + " steps/sec. Throttling.");
      // Excess steps discarded
  }
  ```

### D. Stationary Phone Shaker Detection
- To prevent users from sitting on a couch and vigorously shaking their phone to farm coins:
  - The app compares **Step Count Delta** with **GPS Distance Traveled**.
  - If steps increment by > 200 without at least 50 meters of verifiable GPS displacement within a reasonable timeframe, earnings are throttled and flagged.

### E. Clock Manipulation & Time-Travel Defense
- Cheaters often set their phone clock forward by 24 hours to bypass daily reward cooldowns and streak timers.
- StepFlux compares wall-clock time (`System.currentTimeMillis()`) against the hardware uptime clock (`SystemClock.elapsedRealtime()`).
- If clock backward jumps or non-monotonic timestamps are detected, the streak bonus claim is rejected.

### F. Native Reward Price Enforcement
- Malicious users might inspect web elements in Chrome DevTools/WebView and tamper with the JavaScript variable `sfxCost` (e.g., trying to claim a ₹250 gift card for 1 SFX).
- `WebAppInterface.validateRewardPrice(rewardName, claimedCost)` contains an immutable native whitelist:
  ```java
  case "Google Play Code":
  case "Amazon Pay Card":
  case "Flipkart Card":
      return Math.abs(claimedCost - 1000) < 0.01 ||
             Math.abs(claimedCost - 5000) < 0.01 ||
             Math.abs(claimedCost - 10000) < 0.01 ||
             Math.abs(claimedCost - 25000) < 0.01;
  ```
- If a client sends an altered price, the transaction is immediately rejected and logged as a security alert.

### G. Cryptographic Billing Verification (`Security.java`)
- Google Play In-App Purchases for Premium VIP upgrades are verified using RSA public-key cryptography.
- Supports dual signature algorithms: `SHA256withRSA` and fallback `SHA1withRSA`.
- Verifies purchase tokens and receipts directly against Google Play's signed payload before activating VIP multiplier benefits.
