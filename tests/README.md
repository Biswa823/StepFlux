# 🧪 StepFlux Automated Test Suite & Regression Testing

This directory documents automated unit tests, regression tests, and verification scripts for the **StepFlux** project.

---

## 1. Test Architecture

The test suite covers:
1. **Security & Price Validation Tests**: Ensures native whitelist blocks any spoofed reward claims before contacting Firestore.
2. **Cadence Limiting Tests**: Verifies frequency capping prevents superhuman step bursts (> 5 steps/sec).
3. **Billing Signature Validation Tests**: Ensures RSA cryptographic validation functions reliably.

---

## 2. Running Automated Tests

Run JVM unit tests directly via Gradle from the `StepFlux/` root directory:

```bash
# Execute all local unit tests
./gradlew testDebugUnitTest

# Generate HTML test report
# Report available at: app/build/reports/tests/testDebugUnitTest/index.html
```

---

## 3. Test Cases Implemented

- `RewardValidationTest.java`:
  - `testGooglePlayValidPrices()`: Verifies 1000, 5000, 10000, 25000 SFX denominations pass validation.
  - `testSpoofedPriceRejection()`: Confirms altered prices (e.g., 1 SFX or 500 SFX) are strictly rejected.
  - `testCouponPrices()`: Verifies boAt (100 SFX), Myntra (150 SFX), and Ajio (100 SFX) coupon valuations.
  - `testInvalidRewardNameRejection()`: Confirms unlisted or null rewards return `false`.
