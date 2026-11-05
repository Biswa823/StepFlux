# 📊 Release Tracker & Roadmap — StepFlux

This document tracks completed versions, feature statuses, and upcoming production milestones for **StepFlux**.

---

## 1. Version Release History

| Version | VersionCode | Date | Key Highlights | Status |
| :--- | :---: | :---: | :--- | :---: |
| **v1.0.0** | 1 | Jun 2026 | Initial MVP: Dual-sensor step counting, OSM live map, wallet | Released |
| **v1.0.4** | 5 | Jun 2026 | Play Console compliance updates, AdMob reward multipliers | Released |
| **v1.0.6** | 7 | Jun 2026 | Foreground service doze stabilization, Google Play Billing | Released |
| **v1.1.0** | 9 | Oct 2026 | Canvas 1080x1080 share card generator, MediaStore PDF reports | Staged |
| **v1.1.1** | 10 | Oct 2026 | Play Integrity App Check, Firestore caching & .limit() scale | Released |
| **v1.4.1** | 11 | Nov 2026 | Activity History HUD overhaul: Dual Chrono-Gauges, 7-day velocity horizon, HD share card | **Active Production** |


---

## 2. Feature Completion Matrix

### A. Core Telemetry & Movement
- [x] Hardware pedometer sensor fusion (`TYPE_STEP_COUNTER` + `TYPE_STEP_DETECTOR`)
- [x] Foreground Service (`StepCounterService`) with persistent notification
- [x] OpenStreetMap (OSMDroid) live route rendering with polyline path
- [x] GPS recenter auto-follow stabilization
- [x] Calorie burn estimation (Metabolic Equivalent of Task algorithm)
- [x] Distance calculation from step cadence and GPS coordinates

### B. Economy, Rewards & Monetization
- [x] Steps-to-SFX coin conversion engine
- [x] Daily walking cap (10,000 steps = 10 SFX base)
- [x] 5,000 & 10,000 step daily milestone claim bonuses
- [x] 7-Day streak tracking & bonus claims
- [x] 11 Digital reward store redemptions (Amazon, Flipkart, Google Play, UPI)
- [x] Google Play In-App Billing (Ad-free 2x Premium Subscription)
- [x] AdMob Rewarded Video Ads (+0.50 SFX / 2x session multiplier)
- [x] AdMob Interstitial Ads (session completion)

### C. Security & Anti-Cheat
- [x] Cadence limiter (Max 4.0 steps/sec)
- [x] Linear accelerometer repetitive phone shake detector
- [x] Mock GPS location detection
- [x] Root & Magisk detection
- [x] Server-side reward store price validation table
- [x] Firebase App Check with Google Play Integrity API
- [x] Hardened role-based Firestore Security Rules

### D. Scalability & Performance
- [x] Firestore 100MB offline persistent disk caching
- [x] Query limit capping (`.limit(50)` on transactions, `.limit(100)` on walks)
- [x] Firestore composite indexes config (`firestore.indexes.json`)
- [x] Offline-first local SharedPreferences mirroring

### E. Social & Media Sharing
- [x] HTML/PDF printable activity history reports saved to `Downloads/StepFlux`
- [x] Client-side 1080x1080 Canvas HD milestone card rendering
- [x] Direct native share routing (WhatsApp, Twitter, Instagram, system chooser)
- [x] Referral code generation and sharing

### F. Privacy, DPDP 2023 & Play Store Compliance
- [x] Digital Personal Data Protection (DPDP) Act 2023 statutory privacy policy
- [x] Purpose specification & explicit consent notice prior to data collection
- [x] Formally appointed Grievance Redressal Officer with 30-day statutory resolution timeline
- [x] In-app permanent "Delete Account & Data" (Right to Erasure & Google Play policy)
- [x] Native bridge data wiping (`users/{uid}` in Firestore, SharedPreferences, and WebView storage)
- [x] Zero tracking cookie policy with local offline cache transparency disclaimers
- [x] Updated Terms of Service aligned with Indian jurisdiction

---

## 3. Upcoming Milestone Roadmap

```mermaid
gantt
    title StepFlux Release Roadmap
    dateFormat  YYYY-MM
    section Version 1.1
    App Check & Scalability Quotas :done, 2026-10, 2026-10
    Play Store Production Bundle   :active, 2026-10, 2026-11
    section Version 1.2
    Global & City Leaderboards     :2026-11, 2026-12
    Audio Voice Coach (TTS)        :2026-12, 2027-01
    section Version 1.3
    Wear OS Smartwatch Companion   :2027-01, 2027-02
    Google Health Connect Sync     :2027-02, 2027-03
```

### Next Immediate Tasks (v1.1 Release Finalization):
1. [ ] Replace AdMob test IDs with live production AdMob Ad Unit IDs in `app/src/main/res/values/strings.xml`.
2. [ ] Generate signed release Android App Bundle (`./gradlew bundleRelease`).
3. [ ] Upload `.aab` to Google Play Console Production track.

### Sprint 9: Monetization, AdMob Policy & Unity Mediation (Completed: 2026-10-29)
- [x] **AdMob Rewarded Ad Policy Fix**: Removed unauthorized automatic rewarded ads on screen transitions and back navigation.
- [x] **Wallet Opt-in Daily Bonus**: Added "Daily Video Bonus" card (+1.0 SFX, max 5/day) with live countdown in `wallet_rewards/code.html`.
- [x] **Alternate Screen-Open Interstitial Rule**: Configured 50% alternate open rule (`opens % 2 == 1`) across `map`, `wallet`, `history`, `profile`.
- [x] **Dynamic Periodic Timer**: Upgraded static 6m timer to repeating 2m -> 2m -> 4m cadence.
- [x] **Unity Ads Mediation Integration**: Added official adapter `com.google.ads.mediation:unity:4.12.5.0`, ProGuard keep rules, and registered Game ID `YOUR_UNITY_GAME_ID` with placements `BP_Rewarded_Android`, `BP_Interstitial_Android`, `BP_Banner_Android`.
