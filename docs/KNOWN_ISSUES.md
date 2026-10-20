# ⚠️ StepFlux Known Issues & Mitigations

This document outlines known platform limitations, edge cases, and their current mitigation strategies.

---

### 1. OEM Aggressive Battery Optimization (Doze Mode)
- **Platforms Affected**: Xiaomi (MIUI/HyperOS), Huawei (EMUI), OnePlus (OxygenOS), Samsung (OneUI).
- **Description**: Certain device manufacturers implement aggressive proprietary battery managers that kill background foreground services after 30–60 minutes of screen-off time, potentially pausing step counting.
- **Mitigation**:
  - `StepCounterService` runs as an explicit Android Foreground Service with a persistent notification.
  - Future update will introduce a "Battery Optimization" prompt directing users to set app background usage to "Unrestricted" in system settings.

---

### 2. Indoor GPS Coordinate Drift
- **Platforms Affected**: All devices when tracking indoors or inside basements.
- **Description**: Without direct satellite line-of-sight, cell tower and Wi-Fi triangulation can cause location "jumps" of 10 to 30 meters while the user is sitting still.
- **Mitigation**:
  - `WebAppInterface` enforces an accuracy threshold: coordinates with horizontal accuracy radius `> 25 meters` are discarded from distance and earnings calculations.
  - Accelerometer variance must correlate with GPS displacement before distance credit is granted.

---

### 3. AdMob Ad Inventory Rate Limiting (Test Environment)
- **Platforms Affected**: Development & Testing devices.
- **Description**: When testing 2x rewarded ads repeatedly within minutes, Google AdMob test servers may return error code 3 (`ERROR_CODE_NO_FILL`).
- **Mitigation**:
  - App catches ad load failures gracefully and alerts the user with a Toast notification rather than stalling the walk completion workflow.
  - Production ad units will be served with frequency capping configured via AdMob Console.

---

### 4. Sandbox Voucher Generation
- **Platforms Affected**: Reward Store coupon claims.
- **Description**: Currently, instant coupon vouchers (boAt, Myntra, Ajio) generate authenticated mock PINs and card numbers in sandbox mode until the enterprise gift card API provider (e.g., Qwikcilver / Woohoo API) is contracted.
- **Mitigation**: All transactions are permanently logged to the `redemptions` Firestore collection for manual admin fulfillment and audit verification.
