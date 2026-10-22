# 📄 Product Requirements Document (PRD) — StepFlux

**App Name:** StepFlux  
**Package:** `com.stepflux.app`  
**Platform:** Android (minSdk 24, targetSdk 36)  
**Architecture:** Hybrid Native (Android Shell + WebAppInterface Bridge + HTML5/CSS/JS Assets)  
**Version:** 1.1.1 (VersionCode 11)  
**Status:** Pre-Launch / Active Production Build  

---

## 1. Executive Summary & Vision

**StepFlux** is a gamified, move-to-earn fitness tracking mobile application that converts real-world physical activity (walking, jogging, running) into digital currency (**SFX Coins**). SFX Coins can be redeemed for tangible rewards, including Amazon gift cards, Flipkart vouchers, Google Play balance, and direct wallet cashouts.

The core mission is to promote everyday healthy movement through instant gratification, social validation, and economic reward incentives, backed by military-grade anti-cheat algorithms to protect the integrity of the reward pool.

---

## 2. Target Audience & User Personas

1. **The Daily Commuter (20–35 yrs):**
   - Walks to metro stations, bus stops, or offices daily.
   - Motivator: Earning passive rewards for footsteps they already take.
2. **The Fitness & Health Enthusiast (18–45 yrs):**
   - Tracks daily 10,000 steps, running sessions, and caloric burn.
   - Motivator: Real-time GPS path mapping, pace metrics, streak bonuses, and milestone achievements.
3. **The Casual Student / Gamer (16–24 yrs):**
   - Wants Google Play credits for gaming in-app purchases or pocket money.
   - Motivator: Rewarded video ad multipliers, 7-day streak challenges, and referral bonuses.

---

## 3. Core Tokenomics & Reward Engine

| Mechanism | Rule / Value | Details |
| :--- | :--- | :--- |
| **Base Step Conversion** | 1,000 Steps = 1.00 SFX | Free tier standard rate |
| **Daily Walking Cap** | 10,000 Steps (10.00 SFX max) | Prevents runaway coin inflation |
| **Premium Multiplier** | 2.0x Boost (1,000 Steps = 2.00 SFX) | In-App Google Play Subscription |
| **5,000 Steps Milestone** | +2.50 SFX Bonus | Claimable once per calendar day |
| **10,000 Steps Milestone**| +5.00 SFX Bonus | Claimable once per calendar day |
| **7-Day Streak Bonus** | +50.00 SFX | Consecutively claiming 7 days |
| **Referral Reward** | +25.00 SFX | Credited when referred user signs in |
| **AdMob Rewarded Ads** | +0.50 SFX or 2x Session Multiplier | Max 10 ads/day with 60s cooldown |

---

## 4. Anti-Cheat & Security Specifications

StepFlux utilizes multi-layered fraud prevention to stop device emulators, auto-clickers, and fake GPS spoofers:

1. **Hardware Dual-Sensor Fusion:** Reads device hardware pedometer (`TYPE_STEP_COUNTER` & `TYPE_STEP_DETECTOR`), strictly blocking software-generated synthetic step events.
2. **Cadence Limiting (Max 4.0 Steps/sec):** Flags and ignores unrealistic high-frequency shaking.
3. **Linear Accelerometer Shake Detection:** Differentiates natural walking motion from repetitive phone shaking via RMS acceleration filtering.
4. **GPS Speed & Teleportation Gate:** Speed capped at 25 km/h (running/jogging permitted; vehicle rides and spoofed location jumps rejected).
5. **Mock Location Detection:** Checks `location.isFromMockProvider()` on Android 12+ and system mock settings.
6. **Device Root & Tamper Probing:** Detects `su` binaries, test-keys, Magisk, and dangerous package signatures.
7. **Firebase App Check (Play Integrity API):** Blocks unauthorized backend access, Postman scripts, and modified APK binaries at the network gate.

---

## 5. Screen Inventory & Flow

```mermaid
graph TD
    A[Splash Screen] --> B{Authenticated?}
    B -- No --> C[Google Sign-In / Guest Mode]
    B -- Yes --> D[StepFlux Dashboard]
    C --> D
    D --> E[Live GPS Tracker]
    D --> F[Wallet & Rewards Store]
    D --> G[Activity History & Reports]
    D --> H[Profile & Settings]
    H --> I[Admin Portal Passcode Protected]
```

### Screen Details:
- **Dashboard (`stepflux_dashboard`):** Real-time step counter ring, calorie/distance calculation, streak tracker, quick walk start, milestone claim buttons.
- **GPS Tracker (`live_walking_tracker`):** OpenStreetMap (OSMDroid) live route polyline, GPS lock indicator, pace/speed gauges, end-session summary.
- **Wallet & Rewards (`wallet_rewards`):** Balance display, 11 reward items with strict server validation, transaction history feed, redemption claim modal.
- **Activity History (`activity_history`):** 7-day dynamic step bar chart, chronological session log, Canvas HD milestone card generator, download PDF/HTML report.
- **Profile (`profile`):** User profile, referral code sharing, sound toggles, language selector modal, developer/admin passcode entry.
- **Admin Portal (`admin`):** View all pending redemptions, approve with voucher codes/PINs, or reject with automatic coin refund reconciliation.

---

## 6. Non-Functional Requirements (NFRs)

- **Performance:** 60fps smooth WebView rendering, hardware accelerated transitions, <200ms bridge response time.
- **Battery Optimization:** Step counting handled by dedicated foreground service (`StepCounterService`) using wake locks only when active; zero unnecessary battery drain in sleep.
- **Offline First:** 100MB persistent disk caching on Firestore; step counts and wallet state survive restarts without internet.
- **Scalability:** All list queries bounded with `.limit(50)` and `.limit(100)` to ensure zero runaway Firestore read charges during viral spikes.
