# 🏗️ StepFlux System Architecture

## 1. Architectural Overview

StepFlux adopts a **Hybrid Native-Web Architecture**. The application combines the ultra-low latency, hardware access, and anti-cheat control of the **Android Native Runtime** with the styling flexibility, rich micro-animations, and visual fidelity of modern **Web Technologies (HTML5 / Tailwind CSS / Vanilla JS)**.

```mermaid
graph TD
    subgraph Frontend_Presentation ["Frontend Presentation Layer (Assets)"]
        UI_Login["Onboarding & Login (code.html)"]
        UI_Tracker["Live GPS Tracker (code.html)"]
        UI_Wallet["Rewards & Wallet (code.html)"]
        UI_Profile["User Profile & Stats (code.html)"]
        UI_History["Activity History (code.html)"]
    end

    subgraph Native_Bridge ["Native Bridge & Security Layer"]
        Bridge["WebAppInterface.java (@JavascriptInterface)"]
        AntiCheat["Anti-Cheat & Validation Engine\n(Cadence, Shaker, Mock GPS, Root)"]
    end

    subgraph Native_Core ["Android Native Shell"]
        MainAct["MainActivity.java (Coordinator)"]
        SplashAct["SplashActivity.java"]
        Service["StepCounterService.java (Foreground Service)"]
        Receiver["ReminderReceiver.java (AlarmManager)"]
        SecurityUtil["Security.java (RSA Signature Verifier)"]
    end

    subgraph Device_Hardware ["Device Hardware & OS Subsystems"]
        Sensors["SensorManager\n(TYPE_STEP_COUNTER, TYPE_STEP_DETECTOR, ACCEL)"]
        GPS["FusedLocationProviderClient\n(High Precision GPS / Network)"]
        Prefs["Encrypted SharedPreferences\n(Isolated UID State)"]
    end

    subgraph External_Cloud ["Cloud & External Services"]
        FirebaseAuth["Firebase Authentication (Google OAuth)"]
        Firestore["Cloud Firestore (NoSQL Database)"]
        AdMob["Google AdMob SDK & Unity Ads Mediation\n(Rewarded, Interstitial, Banner)"]
        PlayBilling["Google Play In-App Billing (Subscriptions)"]
        OSMTiles["OpenStreetMap Tile Servers (Leaflet / osmdroid)"]
    end

    %% Interactions
    Frontend_Presentation <-->|Bi-directional JS Bridge| Bridge
    Bridge --> AntiCheat
    Bridge <--> MainAct
    MainAct <--> Service
    MainAct <--> Receiver
    MainAct <--> SecurityUtil

    MainAct <--> Sensors
    MainAct <--> GPS
    Bridge <--> Prefs

    MainAct <--> FirebaseAuth
    Bridge <--> Firestore
    MainAct <--> AdMob
    MainAct <--> PlayBilling
    UI_Tracker <--> OSMTiles
```

---

## 2. Core Architectural Layers

### A. Presentation Layer (WebView Assets)
- Located in `app/src/main/assets/`.
- Written in vanilla HTML5, CSS3, and JavaScript with dark-mode glassmorphic aesthetics.
- Completely decouple layout from native business logic; the frontend invokes native methods through `window.StepFlux.*` and handles callbacks (e.g., `window.updateLocation()`, `window.onWalkSaved()`, `window.initWallet()`).
- No external heavy frontend frameworks (React, Angular) are used, achieving instantaneous cold-start rendering (< 150ms).

### B. Communication Bridge (`WebAppInterface.java`)
- Acts as the single point of truth and security gateway between WebView and Android OS.
- Annotated with `@JavascriptInterface` to expose explicit, sanitized native methods.
- Enforces strict input validation, type safety, and prevents price spoofing or cadence manipulation before data touches the database.

### C. Native Background Execution (`StepCounterService.java`)
- Registered as an Android Foreground Service with persistent status notification.
- Ensures physical steps are continually counted and logged even when the device is locked, in pocket, or when the screen is turned off.
- Automatically handles deep-sleep power states (Doze mode) using wake locks and alarm scheduling.

### D. Cloud Storage & Identity Layer
- **Firebase Authentication**: Manages Google OAuth token exchanges and returns persistent UIDs.
- **Cloud Firestore**: Real-time NoSQL database holding user profiles, walk histories, balance journals, and reward redemption claims.

---

## 3. Real-Time Data Flow: Walk Session

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant TrackerUI as Tracker (code.html)
    participant Bridge as WebAppInterface.java
    participant GPS as FusedLocationProvider
    participant Sensors as Step Sensor
    participant Firestore as Cloud Firestore
    participant Wallet as Wallet State

    User->>TrackerUI: Click "Start Walk"
    TrackerUI->>Bridge: StepFlux.startWalkSession()
    Bridge->>GPS: Request High-Accuracy Location Updates (2s)
    Bridge->>Sensors: Capture baseline step counter snapshot

    loop Every 2 Seconds
        GPS-->>Bridge: onLocationResult(lat, lng, speed, isMock)
        Bridge->>Bridge: Verify mock GPS & speed variance
        Bridge-->>TrackerUI: window.updateLocation(lat, lng, speed, totalDist)
        Sensors-->>Bridge: onSensorChanged(newSteps)
        Bridge->>Bridge: Validate step cadence (< 5 steps/sec)
        Bridge-->>TrackerUI: window.updateStepCount(sessionSteps)
    end

    User->>TrackerUI: Click "End Walk"
    TrackerUI->>Bridge: StepFlux.endWalkSession(steps, distance, duration)
    Bridge->>Bridge: Calculate eligible SFX earnings (apply daily cap & 2x multiplier)
    Bridge->>Firestore: Add document to "walks" collection
    Bridge->>Firestore: Increment "users/{uid}.walletBalance"
    Bridge->>Firestore: Add transaction document to "transactions"
    Firestore-->>Bridge: Document written successfully
    Bridge-->>TrackerUI: window.onWalkSaved(walkId)
    Bridge-->>Wallet: Update in-memory & SharedPreferences balance
```

---

## 4. State Synchronization & Offline Resilience

1. **Guest Isolation**: When an unauthenticated user earns rewards, balances are preserved in local `SharedPreferences`. Once Google Sign-In is completed, `WebAppInterface.syncUserSessionWithFirestore()` automatically imports and merges the guest balance into the newly created Firestore user document.
2. **UID-Partitioned Storage**: To prevent account leakage or balance poisoning on shared devices, all local keys are partitioned by UID (e.g., `wallet_balance_<uid>`, `daily_walk_earnings_sfx_<date>_<uid>`).
3. **Anti-Clock Tampering**: When checking daily reward cooldowns and streak limits, the app verifies monotonic hardware uptime (`SystemClock.elapsedRealtime()`) against wall-clock time (`System.currentTimeMillis()`) to detect manual phone date manipulation.

---

## 4. Monetization & Mediation Architecture

StepFlux implements an enterprise multi-network monetization pipeline leveraging **Google AdMob Mediation with Unity Ads**:

```mermaid
flowchart TD
    App["StepFlux User Interaction"] --> AdController{"Ad Event Router"}
    
    AdController -->|User Click: Opt-In Reward| RewardedReq["Rewarded Video Request"]
    AdController -->|Screen Open (50% Alternate)| InterstitialReq["Interstitial Request"]
    AdController -->|Periodic Timer (2m-2m-4m)| InterstitialReq
    AdController -->|Back Navigation (Occasional)| InterstitialReq
    
    RewardedReq --> MediationEngine["Google AdMob Mediation Core"]
    InterstitialReq --> MediationEngine
    
    MediationEngine -->|Highest eCPM Bidding| AdMobNet["Google AdMob Network"]
    MediationEngine -->|Highest eCPM Bidding / Fallback| UnityNet["Unity Ads Network (Game ID: YOUR_UNITY_GAME_ID)"]
    
    AdMobNet --> AdDisplay["Ad Display Surface"]
    UnityNet --> AdDisplay
    
    AdDisplay -->|Completed Rewarded Video| CreditEngine["Native Coin Credit Engine (+1.0 / +5.0 SFX)"]
    AdDisplay -->|Dismissed Interstitial| NavEngine["Proceed Screen Flow"]
```

- **Zero Unrewarded Rewarded Ads**: All Rewarded Ads are strictly opt-in and grant tangible SFX coins.
- **Fail-Safe Mediation**: Unity Ads acts as both a competitive real-time bidder and a 100% fill-rate backstop.
