# 📋 StepFlux Development Tasks & Future Roadmap

## 🎯 Phase 1: Pre-Launch Polish & Release (v1.0.0)

- [x] Integrate dual hardware step sensors (`TYPE_STEP_COUNTER` & `TYPE_STEP_DETECTOR`).
- [x] Implement OpenStreetMap real-time GPS tracking with camera recenter stabilization.
- [x] Configure Google Firebase Authentication with automatic Google Sign-In.
- [x] Implement Cloud Firestore collections (`users`, `walks`, `transactions`, `redemptions`).
- [x] Enforce military-grade anti-cheat: cadence limiter, shaker detection, root probing, mock GPS blocking.
- [x] Implement server-side reward store price validation across 11 digital rewards.
- [x] Integrate Google AdMob Rewarded Video Ads (2x multiplier) and Interstitial Ads.
- [x] Implement In-App Billing for Premium ad-free subscription with RSA verification.
- [ ] Swap AdMob test IDs with official production IDs before Play Store release.
- [ ] Generate production release signing keystore (`stepflux-release.jks`).
- [ ] Upload final Android App Bundle (`.aab`) to Google Play Console.

---

## 🚀 Phase 2: Engagement & Social Features (v1.1.0 – v1.3.0)

- [x] **Stitch Speedometer Stage Wallet & Rewards UI (v1.3.0)**:
  - Concentric circular SVG dials (`arcGlow`), telemetry pods, high-energy CTA ignition.
  - Perforated 100 SFX referral pass ticket and clean sport ledger empty state.
- [x] **Social Walking Challenges & Referrals (v1.3.0)**:
  - Invite friends via referral link with 100 SFX coin kickbacks and promo code redemption.
- [ ] **Global & City Leaderboards**:
  - Weekly and monthly walking tiers (Bronze, Silver, Gold, Diamond, Legend).
  - Firestore aggregation queries for top step earners.
- [ ] **Audio Voice Coach**:
  - Native Text-to-Speech (`android.speech.tts.TextToSpeech`) announcements during walks:
    - *"1 kilometer completed! Current pace: 5 minutes 30 seconds."*

---

## 🔮 Phase 3: Wearables & Ecosystem Expansion (v1.2.0)

- [ ] **Wear OS Companion App**:
  - Independent step telemetry for smartwatch users.
- [ ] **Google Health Connect Integration**:
  - Bi-directional sync with Samsung Health, Google Fit, and Garmin devices.
- [ ] **Direct UPI Instant Cashout Gateway**:
  - Direct bank transfer integration via Razorpay / Cashfree payout APIs for Indian users.
