# 🧠 Architecture Decision Records (ADR)

This document chronicles the fundamental architectural and technological decisions made during the design and development of **StepFlux**.

---

## ADR-001: Hybrid Native-Web Architecture vs. React Native / Flutter

- **Status**: Accepted
- **Context**: We needed a visually stunning, responsive user interface with gaming aesthetics, while requiring deep, continuous integration with Android hardware sensors, GPS location callbacks, AdMob SDK, and Play Billing.
- **Decision**: Adopt an **Android Native Shell (Java)** embedding high-performance **WebView assets (HTML5/Tailwind/CSS3)** connected via `@JavascriptInterface`.
- **Consequences**:
  - *Positive*: Zero third-party bridge overhead (Hermes, Dart VM); app package size remains small (~15MB vs 45MB+); 100% direct access to Android Background Services and Sensors; micro-animations can be developed with standard CSS without mobile styling bottlenecks.
  - *Trade-off*: Requires disciplined bi-directional API sanitation in `WebAppInterface.java`.

---

## ADR-002: OpenStreetMap (osmdroid) vs. Google Maps Platform

- **Status**: Accepted
- **Context**: The app displays real-time GPS paths, routes, and map tracking tiles. Google Maps Platform charges per map load / tile request after small free quotas, which would render the business model unprofitable for a free-to-play walking app.
- **Decision**: Integrate **OpenStreetMap** using `org.osmdroid:osmdroid-android:6.1.18` and Leaflet tile layers.
- **Consequences**:
  - *Positive*: 100% free with zero API keys or monthly billing quotas; supports client-side tile caching for offline map viewing; fully customizable dark-mode map tiles.
  - *Trade-off*: Search geocoding relies on Nominatim/Photon rather than Google Places API.

---

## ADR-003: Native Anti-Cheat Enforcement vs. Client-Side JavaScript Logic

- **Status**: Accepted
- **Context**: Cheaters and bot developers can inspect WebView DOM elements and inject arbitrary JavaScript via Chrome Remote Debugging to modify variables such as `walletBalance` or `sfxCost`.
- **Decision**: **Zero Trust on Frontend JavaScript**. All critical calculations (step limits, cadence throttling, reward price validation, coin deduction, and walk earnings) are strictly executed within compiled Java methods in `WebAppInterface.java`.
- **Consequences**:
  - *Positive*: Client-side DOM manipulation cannot spoof reward costs or inject artificial balances; tamper attempts are blocked and logged.
  - *Trade-off*: Requires strict synchronization between native SharedPreferences and Firestore document writes.

---

## ADR-004: Dual Hardware Step Counting Sensor Strategy

- **Status**: Accepted
- **Context**: Android devices exhibit diverse hardware specs. Some budget devices omit `Sensor.TYPE_STEP_COUNTER` (which tracks cumulative boot steps) or disable it in deep sleep, but retain `Sensor.TYPE_STEP_DETECTOR` (which triggers on individual footsteps).
- **Decision**: Implement a **Dual Sensor Strategy**:
  1. Default to `Sensor.TYPE_STEP_COUNTER` for hardware-accumulated accuracy.
  2. Fall back gracefully to `Sensor.TYPE_STEP_DETECTOR` with internal incrementation if the primary sensor is absent.
- **Consequences**:
  - *Positive*: Guarantees step tracking support across 99.4% of Android devices running Android 7.0 (API 24) through Android 14 (API 34).

---

## ADR-005: Decoupled Map Camera & User Pan Stability

- **Status**: Accepted
- **Context**: Previously, whenever GPS location polled every 2 seconds, the map auto-centered to the user's current coordinates. When users searched for a destination or panned the map to inspect route details, the map would abruptly snap back to the start point, creating an unusable UX.
- **Decision**: Introduce explicit camera lock state management (`isAutoCenterActive`), touch/drag event handlers, and a "Recenter" button. If the user manual pans or zooms the map, auto-centering is temporarily suspended.
- **Consequences**:
  - *Positive*: Stable destination inspection and free map panning without disruptive snapping.
