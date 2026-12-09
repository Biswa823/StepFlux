# 🚀 StepFlux — Walk & Earn GPS Mobile Application

<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="96" height="96" alt="StepFlux Logo" />
  <h3>Walk, Track, Earn & Redeem — Production Android Fitness Ecosystem</h3>
  <p>A hybrid native-web Android application engineered for real-time GPS route tracing, hardware step telemetry, anti-cheat security, and gamified digital rewards.</p>
</div>

---

## 📌 Executive Summary

**StepFlux** (`com.stepflux.app`) is an Android fitness-rewards application that converts real-world physical activity (steps and distance) into virtual SFX currency. Users can track their outdoor walking sessions with live GPS polyline mapping, monitor pacing telemetry, complete daily milestone challenges, and redeem earned tokens for authentic digital gift cards and brand vouchers.

The application combines a high-performance **Android Native Shell** (Sensors, Fused Location Provider, Foreground Service, AdMob, Billing Client) with an ultra-responsive, glassmorphic **HTML5/Tailwind/CSS3 Web UI** connected seamlessly via a bi-directional JavaScript Interface Bridge.

---

## ✨ Core Features

- 🚶 **Hardware Step Telemetry**: Direct sensor integration with `Sensor.TYPE_STEP_COUNTER` and `Sensor.TYPE_STEP_DETECTOR` fallback.
- 🎨 **Interactive UI, SVG & HTML5 Canvas Engineering**:
  - **SVG Dual Chrono-Gauges & Speedometer Arc Dials** (`activity_history/code.html`, `wallet_rewards/code.html`): Precision `stroke-dasharray` / `stroke-dashoffset` radial progress telemetry meters and 7-day dynamic horizon bars.
  - **1080×1080 HTML5 Canvas Card Exporter**: Programmatic Canvas 2D renderer for social milestone cards (radial glow gradients, custom typography, rounded rect primitives, PNG export).
  - **Web Admin Operations Console** (`web-admin/index.html`): Responsive Tailwind CSS dashboard with real-time Firestore tables, status filters, and CSV export.
- 🗺️ **Live GPS Route Mapping**: Powered by OpenStreetMap (`osmdroid`) & Leaflet.js Cockpit HUD with real-time polyline tracking, live speedometer, and destination routing.
- 🛡️ **Military-Grade Anti-Cheat**:
  - Pacing cadence limiter: Rejects unnatural frequencies (> 5 steps/sec).
  - Shaker detection: Rejects stationary phone shaking using 3-axis accelerometer variance.
  - Mock Location defense: Blocks fake GPS and GPS spoofing tools.
  - Root & Tamper detection: Probes for Magisk, KernelSU, APatch, Frida, and Xposed frameworks.
  - Server-side price validation: Enforces reward coin costs natively, ignoring client-side DOM tampering.
- 💰 **Gamified Reward Store**: Redeem SFX for Google Play Codes (₹10–₹250), Amazon Pay, Flipkart, Myntra, Ajio, Domino's, and instant brand coupons.
- 💎 **Monetization & Mediation Engine**:
  - **Google AdMob + Unity Ads Mediation**: Dual ad network pipeline for 100% fill rate and maximized eCPM.
  - **Clean Monetization Experience**: Rewarded ads decommissioned for optimal user experience; non-intrusive top banner and alternate screen-open interstitial ads with 30s anti-spam protection.
  - **Alternate Screen-Open Interstitial Rule**: 50% frequency (1st open ad, 2nd open skip, 3rd open ad...) across Map, Wallet, History, and Profile.
  - **Dynamic Periodic Timer**: 2m ➔ 2m ➔ 4m cadence for non-intrusive session monetization.
  - **Google Play In-App Billing**: Pro/Premium ad-free subscription bypass.
- ☁️ **Cloud Synchronization**: Real-time Firebase Authentication (Google Sign-In) and Cloud Firestore synchronization for persistent balances and audit logs.

---

## 🛠️ Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Mobile Core** | Android SDK 34 (Java 8), Gradle 8.2 |
| **UI Shell** | Android WebView with custom WebAppInterface Bridge |
| **Frontend Presentation** | HTML5, CSS3, Tailwind utility styling, Google Fonts (Inter, Outfit) |
| **Mapping Engine** | OpenStreetMap (`osmdroid-android:6.1.18`), Leaflet.js |
| **Location Services** | Google Play Services (`play-services-location:21.0.1`) |
| **Cloud Backend** | Google Firebase BOM (Authentication, Cloud Firestore) |
| **Monetization** | Google Mobile Ads (`play-services-ads:23.0.0`), Unity Ads Mediation (`com.google.ads.mediation:unity:4.12.5.0`), Google Play Billing |
| **Sensors** | Android Sensor Framework (Step Counter, Step Detector, Accelerometer) |

---

## 📂 Repository Structure

```text
StepFlux/
├── app/
│   ├── src/main/
│   │   ├── java/com/stepflux/app/
│   │   │   ├── MainActivity.java             # Core entry point, WebView setup, AdMob, Billing
│   │   │   ├── SplashActivity.java           # Animated splash gate
│   │   │   ├── bridge/
│   │   │   │   └── WebAppInterface.java      # Bi-directional Java-to-JS bridge & anti-cheat
│   │   │   ├── services/
│   │   │   │   └── StepCounterService.java   # Background foreground step tracking service
│   │   │   ├── receivers/
│   │   │   │   └── ReminderReceiver.java     # Daily morning & evening alarm receiver
│   │   │   └── util/
│   │   │       └── Security.java             # RSA signature verification for Play Billing
│   │   ├── assets/                           # Modular Web UI Screens
│   │   │   ├── stepflux_onboarding_login/    # Auth & Onboarding UI
│   │   │   ├── live_walking_tracker/         # GPS tracking dashboard & OpenStreetMap
│   │   │   ├── wallet_rewards/               # Reward store & transaction history
│   │   │   ├── profile/                      # User profile, custom avatar, tier badges
│   │   │   ├── activity_history/             # Past workout records
│   │   │   ├── privacy_policy/               # Google Play compliant privacy policy
│   │   │   └── terms_of_service/             # Legal terms of service
│   │   └── AndroidManifest.xml               # Permissions, Services, Activities declaration
├── docs/                                     # Comprehensive Architecture & Engineering Docs
│   ├── ARCHITECTURE.md                       # System architecture & component interaction
│   ├── DATABASE.md                           # Cloud Firestore schema & collections
│   ├── SECURITY.md                           # Multi-layered anti-cheat & security specs
│   ├── API.md                                # JavaScript Interface Bridge methods
│   ├── DECISIONS.md                          # Architectural & tech stack decisions record
│   ├── BUGFIX_LOG.md                         # Historical bugs, root causes, and resolutions
│   ├── PROJECT_STATUS.md                     # Component audit & readiness checklist
│   ├── TASKS.md                              # Future development roadmap
│   ├── TESTING.md                            # Testing strategy & automated scripts
│   ├── DEPLOYMENT.md                         # Release build, ProGuard & Play Console guide
│   ├── CHANGELOG.md                          # Version release history
│   └── KNOWN_ISSUES.md                       # Known edge cases & mitigations
├── .gitignore                                # Excludes credentials, build artifacts, and secrets
├── .env.example                              # AdMob & In-App Billing key placeholders
└── README.md                                 # Main project documentation
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio** Hedgehog (2023.1.1) or newer
- **JDK 17** (or JDK 1.8+)
- **Android SDK** API Level 34 installed
- Physical Android device with Step Counter and GPS sensors (recommended for live testing)

### Setup Instructions
1. **Clone the repository:**
   ```bash
   git clone https://github.com/Biswa823/StepFlux.git
   cd StepFlux
   ```

2. **Configure Local Secrets (Optional for Android Release / Firebase):**
   - Copy `google-services.json.example` to `app/google-services.json` and add your Firebase project config.
   - Copy `firestore.rules.example` to `firestore.rules` and replace `YOUR_ADMIN_FIREBASE_UID` with your Admin UID.
   - Copy `web-admin/firebase-config.example.js` to `web-admin/firebase-config.js` for the Web Admin Dashboard.
   - Optionally set `ADMOB_INTERSTITIAL_ID`, `ADMOB_BANNER_ID`, and `GOOGLE_WEB_CLIENT_ID` in `local.properties` (defaults safely to official Google test IDs when omitted).

3. **Build and Run (Android):**
   ```bash
   # Build debug APK
   ./gradlew assembleDebug

   # Install directly to connected device
   ./gradlew installDebug
   ```

4. **Preview & Verify Frontend UI / SVG / Canvas Screens Directly in Browser:**
   All WebView UI modules include deterministic browser-preview fallbacks when `window.StepFlux` is absent:
   ```bash
   npx serve app/src/main/assets
   ```
   - Open `/activity_history/code.html` to verify **SVG Dual Chrono-Gauges**, `DAILY / WEEKLY / MONTHLY` tab filtering, **7-Day Velocity Horizon**, **HTML Report Download**, and the **1080×1080 Canvas Share Card** generator.
   - Open `/wallet_rewards/code.html` to verify the **Speedometer Arc Dial HUD** and voucher redemption modal workflows.
   - Open `/stepflux_dashboard/code.html` and `/live_walking_tracker/code.html` to verify goal meters and Leaflet route cockpit UI.

---

## 📚 Technical Documentation Index

For in-depth architectural diagrams, security blueprints, and database documentation, explore the `docs/` folder:

- 🏗️ **[System Architecture](docs/ARCHITECTURE.md)** — Architectural layers, JS-to-Native bridge, lifecycle management.
- 🗄️ **[Database Architecture](docs/DATABASE.md)** — Firestore schemas, document collections, security rules.
- 🛡️ **[Security & Anti-Cheat](docs/SECURITY.md)** — Cadence filtering, mock location blocking, root detection, billing security.
- 🔌 **[JavaScript Bridge API Reference](docs/API.md)** — Complete signature and usage of `window.StepFlux.*` methods.
- 🧠 **[Architecture Decisions (ADR)](docs/DECISIONS.md)** — Why OpenStreetMap? Why WebView? Why Native Anti-Cheat?
- 🐛 **[Bugfix History](docs/BUGFIX_LOG.md)** — Root-cause analysis of map stability, classpath, and billing fixes.
- 📊 **[Project Status](docs/PROJECT_STATUS.md)** — Production readiness audit and feature verification.
- 🚢 **[Deployment Guide](docs/DEPLOYMENT.md)** — Play Store AAB generation, Proguard rules, App Signing.

---

## 📄 License & Intellectual Property
StepFlux is proprietary software developed by Biswamber Jena. All rights reserved.
