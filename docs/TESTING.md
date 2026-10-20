# 🧪 StepFlux Testing & Verification Guide

## 1. Automated Build Verification

Execute these commands from the `StepFlux/` root directory to verify code compilation and bytecode integrity:

```bash
# Clean project build caches
./gradlew clean

# Compile Java source code and verify bytecode
./gradlew compileDebugJavaWithJavac --no-daemon

# Run lint analysis
./gradlew lintDebug

# Build complete Debug APK
./gradlew assembleDebug
```

---

## 2. Manual Hardware & Feature Test Matrix

| Feature | Test Case | Expected Behavior |
| :--- | :--- | :--- |
| **Step Counter** | Walk 50 physical steps with phone in pocket. | Step count increments smoothly via `updateStepCount()` callback. |
| **Sensor Fallback**| Disable `TYPE_STEP_COUNTER` via test mock. | App automatically binds `TYPE_STEP_DETECTOR` without crashing. |
| **GPS Tracking** | Walk around a 200m outdoor block. | Polyline draws on OpenStreetMap; distance and speed calculate accurately. |
| **Map Pan Lock** | Drag and zoom map during walk session. | Map camera remains stable; does NOT snap back to start position. |
| **Mock GPS Defense**| Turn on "Allow Mock Locations" and use Fake GPS app. | App detects mock provider; zeroes earnings and logs security alert. |
| **Shaker Defense** | Shake phone rapidly while sitting stationary. | Variance filter detects lack of GPS displacement; steps are ignored. |
| **Cadence Limiter**| Simulate 100 steps in 5 seconds via script. | Rate limiter caps steps to maximum 5 steps/sec (25 steps max). |
| **Store Validation**| Alter JS `sfxCost` in WebView to 1 coin. | Native `validateRewardPrice()` rejects claim; balance untouched. |
| **AdMob Rewarded** | Click 2x multiplier button on walk complete. | Rewarded video ad plays; multiplier successfully sets to 2.0x. |
| **Offline Walk** | Turn on Airplane Mode, walk 100m, click End. | Session saved to local storage; synced to Firestore upon reconnect. |

---

## 3. Supported Operating Systems & Devices

- **Minimum SDK**: Android 7.0 Nougat (API Level 24)
- **Target SDK**: Android 14 UpsideDownCake (API Level 34)
- **Tested Device Architectures**: `arm64-v8a`, `armeabi-v7a`, `x86_64`
- **OEM Test Coverage**: Samsung OneUI, Xiaomi MIUI/HyperOS, OnePlus OxygenOS, Google Pixel.
