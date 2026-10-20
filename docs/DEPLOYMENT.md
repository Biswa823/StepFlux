# 🚢 StepFlux Production Build & Deployment Guide

## 1. Prerequisites for Google Play Release

Before submitting **StepFlux** to the Google Play Store, complete these essential steps:
1. Google Play Developer Account ($25 one-time registration).
2. Google AdMob Account with verified payment details.
3. Google Cloud / Firebase Console Project configured with production SHA-1 and SHA-256 fingerprints.

---

## 2. Generating the Release Signing Keystore

Execute this command in your terminal to create a cryptographic upload keystore:

```bash
keytool -genkeypair -v -keystore stepflux-release.jks -alias stepflux-key -keyalg RSA -keysize 2048 -validity 10000
```

> [!CAUTION]
> **Store `stepflux-release.jks` and your keystore passwords in a secure password manager.**
> Never commit `.jks` files or passwords to GitHub. If lost, you cannot update your app on the Google Play Store.

---

## 3. Configuring Gradle Signing

Create `StepFlux/signing.properties` (which is excluded by `.gitignore`):

```properties
KEYSTORE_FILE=../stepflux-release.jks
KEYSTORE_PASSWORD=your_keystore_password
KEY_ALIAS=stepflux-key
KEY_PASSWORD=your_key_password
```

In `StepFlux/app/build.gradle`, verify that release builds reference this signing config:

```groovy
signingConfigs {
    release {
        storeFile file(KEYSTORE_FILE)
        storePassword KEYSTORE_PASSWORD
        keyAlias KEY_ALIAS
        keyPassword KEY_PASSWORD
    }
}
buildTypes {
    release {
        minifyEnabled true
        shrinkResources true
        proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        signingConfig signingConfigs.release
    }
}
```

---

## 4. Production AdMob ID Configuration

Before building the release bundle, replace test ad units in:

1. **`app/src/main/AndroidManifest.xml`**:
   ```xml
   <meta-data
       android:name="com.google.android.gms.ads.APPLICATION_ID"
       android:value="ca-app-pub-YOUR_ADMOB_PUB_ID~YOUR_APP_ID"/>
   ```
2. **`app/src/main/java/com/stepflux/app/MainActivity.java`**:
   - Update `REWARDED_AD_UNIT_ID` with your production Rewarded Ad Unit ID.
   - Update `INTERSTITIAL_AD_UNIT_ID` with your production Interstitial Ad Unit ID.

---

## 5. Building the Android App Bundle (AAB)

Google Play requires the **Android App Bundle (.aab)** format for all new app submissions:

```bash
cd StepFlux
./gradlew clean
./gradlew bundleRelease
```

The output bundle will be generated at:
```text
StepFlux/app/build/outputs/bundle/release/app-release.aab
```

---

## 6. Google Play Console Submission Checklist

### A. Privacy Policy & Legal Compliance
- URL: Host `app/src/main/assets/privacy_policy/code.html` on GitHub Pages or Firebase Hosting.
- Google Play Console requires a live public HTTPS link to your privacy policy.

### B. Sensitive Permissions Declarations
StepFlux declares the following high-privilege Android permissions in `AndroidManifest.xml`:
- `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION`: Required for GPS route tracking and distance measurement during walks.
- `ACTIVITY_RECOGNITION`: Required for step counter sensor telemetry.
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_LOCATION`: Required to track steps when the phone screen is turned off.

In the Google Play Console **Data Safety** section, disclose that Location data is collected only while an active walking workout is in progress, and is not sold to data brokers.
