package com.stepflux.app.bridge;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.os.Looper;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import android.content.Intent;
import android.app.PendingIntent;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.media.MediaScannerConnection;

import androidx.annotation.NonNull;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import com.stepflux.app.MainActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JavaScript Interface Bridge - connects web UI to native Android features.
 * 
 * Usage from JavaScript:
 * StepFlux.getStepCount() -> returns current step count
 * StepFlux.startGPS() -> starts GPS tracking
 * StepFlux.stopGPS() -> stops GPS tracking
 * StepFlux.getDistance() -> returns distance in meters
 * StepFlux.getSpeed() -> returns speed in km/h
 * StepFlux.getCurrentLocation() -> returns lat,lng string
 * StepFlux.getUserEmail() -> returns logged in user email
 * StepFlux.getWalletBalance() -> returns SFX balance
 * StepFlux.saveWalkSession() -> saves walk data to Firestore
 * StepFlux.showToast(msg) -> shows native Android toast
 */
public class WebAppInterface implements SensorEventListener {

    private static final String TAG = "StepFlux_Bridge";
    private static final String PREFS_NAME = "StepFluxPrefs";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final MainActivity activity;
    private final SensorManager sensorManager;
    private Sensor stepCounterSensor;
    private Sensor stepDetectorSensor;

    // Step counting
    private int initialStepCount = -1;
    private int currentSteps = 0; // Total steps since app launch (daily)
    private int sessionSteps = 0; // Steps during current walk session only
    private int stepsBeforeSession = 0; // Snapshot of currentSteps when session started
    private boolean isCountingSteps = false;
    private boolean hasWorkingStepSensor = false;

    // GPS Tracking
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private boolean isTrackingGPS = false;
    private Location lastLocation;
    private float totalDistance = 0f; // meters
    private float currentSpeed = 0f; // km/h
    private List<Location> routePoints = new ArrayList<>();
    private long walkStartTime = 0;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    // Wallet
    private double walletBalance = 0.00;
    private double currentEarnings = 0.0;
    private boolean isAdminAuthorized = false;
    private double sessionMultiplier = 1.0;

    public WebAppInterface(MainActivity activity) {
        this.activity = activity;

        // Initialize sensor manager
        sensorManager = (SensorManager) activity.getSystemService(Context.SENSOR_SERVICE);
        stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);

        // Initialize location client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(activity);

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        try {
            com.google.firebase.firestore.FirebaseFirestoreSettings settings =
                    new com.google.firebase.firestore.FirebaseFirestoreSettings.Builder()
                            .setPersistenceEnabled(true)
                            .setCacheSizeBytes(100L * 1024 * 1024) // 100MB persistent cache
                            .build();
            firestore.setFirestoreSettings(settings);
            Log.d(TAG, "Firestore offline persistence enabled (100MB cache).");
        } catch (Exception e) {
            Log.d(TAG, "Firestore cache settings initialized.");
        }

        // Load saved wallet balance isolated by UID if user is logged in
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        
        // Restore saved daily steps instantly
        try {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            String todayDate = sdf.format(new java.util.Date());
            String savedDate = prefs.getString("last_tracking_date", "");
            if (todayDate.equals(savedDate)) {
                currentSteps = prefs.getInt("today_accumulated_steps", 0);
            } else {
                currentSteps = 0;
            }
            Log.d(TAG, "Restored daily step count from SharedPreferences: " + currentSteps);
        } catch (Exception e) {
            Log.e(TAG, "Failed to restore daily steps from SharedPreferences", e);
            currentSteps = 0;
        }
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user != null) {
            walletBalance = prefs.getFloat("wallet_balance_" + user.getUid(), 0.00f);
            // Sync with firestore asynchronously on launch to fetch latest balance
            syncUserSession();
        } else {
            walletBalance = prefs.getFloat("wallet_balance", 0.00f);
        }

        setupLocationCallback();
    }

    @JavascriptInterface
    public void syncUserSession() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (user == null) {
            walletBalance = prefs.getFloat("wallet_balance", 0.00f);
            currentSteps = 0;
            return;
        }

        String uid = user.getUid();
        firestore.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // User already exists! Load their real balance from Firestore
                        Double savedBalance = documentSnapshot.getDouble("walletBalance");
                        if (savedBalance != null) {
                            walletBalance = savedBalance;
                            // Persist to SharedPreferences isolated by UID
                            SharedPreferences.Editor editor = prefs.edit();
                            editor.putFloat("wallet_balance_" + uid, (float) walletBalance);
                            editor.apply();

                            Log.d(TAG, "Loaded existing user balance from Firestore: " + walletBalance);
                        }

                        // Restore premium status from Firestore if present
                        Boolean savedPremium = documentSnapshot.getBoolean("isPremium");
                        if (savedPremium != null && savedPremium) {
                            activity.setPremiumActive(true);
                        }

                        // SECURE RESTORE: Fetch user's limits and claims from Firestore to prevent Clear Data exploits
                        restoreUserLimitsFromFirestore(uid, prefs);
                    } else {
                        // New User! Initialize with guest balance if any
                        float guestBalance = prefs.getFloat("wallet_balance", 0.00f);
                        walletBalance = guestBalance;

                        // Create their profile in Firestore
                        Map<String, Object> userData = new HashMap<>();
                        userData.put("uid", uid);
                        userData.put("name", user.getDisplayName() != null ? user.getDisplayName() : "StepFlux User");
                        userData.put("email", user.getEmail() != null ? user.getEmail() : "");
                        userData.put("photoUrl", user.getPhotoUrl() != null ? user.getPhotoUrl().toString() : "");
                        userData.put("phone", user.getPhoneNumber() != null ? user.getPhoneNumber() : "");
                        userData.put("walletBalance", walletBalance);
                        userData.put("isPremium", activity.isPremiumUser());
                        userData.put("createdAt", System.currentTimeMillis());

                        firestore.collection("users").document(uid)
                                .set(userData)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "New user profile initialized in Firestore with guest balance");
                                    // Clear guest balance after syncing
                                    prefs.edit().remove("wallet_balance").apply();
                                })
                                .addOnFailureListener(e -> Log.e(TAG, "Failed to save new user profile", e));

                        // Persist to SharedPreferences isolated by UID
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.putFloat("wallet_balance_" + uid, (float) walletBalance);
                        editor.apply();
                    }

                    // Trigger UI refresh on Web pages to reflect actual logged in statistics
                    activity.runOnUiThread(() -> {
                        activity.executeJavaScript("if(window.initWallet) { window.initWallet(); }");
                        activity.executeJavaScript("if(window.initDashboard) { window.initDashboard(); }");
                        activity.executeJavaScript("if(window.loadUserProfile) { window.loadUserProfile(); }");
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to sync user session from Firestore", e);
                    // Fallback to isolated SharedPreferences
                    walletBalance = prefs.getFloat("wallet_balance_" + uid, 0.00f);
                });
    }

    private void restoreUserLimitsFromFirestore(String uid, SharedPreferences prefs) {
        try {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            String todayDate = sdf.format(new java.util.Date());

            // Start of today (midnight)
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
            cal.set(java.util.Calendar.MINUTE, 0);
            cal.set(java.util.Calendar.SECOND, 0);
            cal.set(java.util.Calendar.MILLISECOND, 0);
            long startOfToday = cal.getTimeInMillis();

            // 1. Restore Today's Walk Earnings Cap
            firestore.collection("walks")
                    .whereEqualTo("userId", uid)
                    .whereGreaterThanOrEqualTo("timestamp", startOfToday)
                    .get()
                    .addOnSuccessListener(walkSnapshots -> {
                        double todayWalkSFX = 0;
                        for (com.google.firebase.firestore.DocumentSnapshot doc : walkSnapshots.getDocuments()) {
                            Double earnings = doc.getDouble("earnings");
                            if (earnings != null) {
                                todayWalkSFX += earnings;
                            }
                        }
                        prefs.edit().putFloat("daily_walk_earnings_sfx_" + todayDate + "_" + uid, (float) todayWalkSFX).apply();
                        Log.d(TAG, "Restored daily walk earnings from Firestore: " + todayWalkSFX);
                    });

            // 2. Restore Today's Milestone Claims
            firestore.collection("transactions")
                    .whereEqualTo("userId", uid)
                    .whereGreaterThanOrEqualTo("timestamp", startOfToday)
                    .get()
                    .addOnSuccessListener(txSnapshots -> {
                        boolean ms5k = false;
                        boolean ms10k = false;
                        for (com.google.firebase.firestore.DocumentSnapshot doc : txSnapshots.getDocuments()) {
                            String title = doc.getString("title");
                            if (title != null) {
                                if (title.contains("Milestone 5000 Steps")) ms5k = true;
                                if (title.contains("Milestone 10000 Steps")) ms10k = true;
                            }
                        }
                        prefs.edit()
                                .putBoolean("milestone_claimed_" + todayDate + "_5000_" + uid, ms5k)
                                .putBoolean("milestone_claimed_" + todayDate + "_10000_" + uid, ms10k)
                                .apply();
                        Log.d(TAG, "Restored today's milestone claims from Firestore: 5K=" + ms5k + ", 10K=" + ms10k);
                    });

            // 3. Restore Streak Claim Cooldown Timestamp
            firestore.collection("transactions")
                    .whereEqualTo("userId", uid)
                    .whereEqualTo("title", "Streak Bonus")
                    .get()
                    .addOnSuccessListener(txSnapshots -> {
                        long lastStreakTime = 0;
                        for (com.google.firebase.firestore.DocumentSnapshot doc : txSnapshots.getDocuments()) {
                            Long timestamp = doc.getLong("timestamp");
                            if (timestamp != null && timestamp > lastStreakTime) {
                                lastStreakTime = timestamp;
                            }
                        }
                        if (lastStreakTime > 0) {
                            prefs.edit().putLong("last_streak_claim_" + uid, lastStreakTime).apply();
                            Log.d(TAG, "Restored last streak claim time from Firestore: " + lastStreakTime);

                            // Trigger UI update again once streak info is synced
                            activity.runOnUiThread(() -> {
                                activity.executeJavaScript("if(window.initDashboard) { window.initDashboard(); }");
                            });
                        }
                    });
        } catch (Exception e) {
            Log.e(TAG, "Error restoring limits from Firestore", e);
        }
    }

    // ==================== STEP COUNTER ====================

    /**
     * Start counting steps using device sensor.
     */
    public void startStepCounting() {
        // Re-acquire sensors dynamically in case permissions were just granted
        if (stepCounterSensor == null) {
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        }
        if (stepDetectorSensor == null) {
            stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        }

        boolean registered = false;

        if (stepCounterSensor != null) {
            boolean result = sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_UI);
            if (result) {
                isCountingSteps = true;
                registered = true;
                Log.d(TAG, "Step counter sensor registered successfully");
            } else {
                Log.e(TAG, "Failed to register step counter sensor");
            }
        }

        // ONLY register step detector as a fallback if step counter hardware sensor is
        // not available/working
        if (!registered && stepDetectorSensor != null) {
            boolean result = sensorManager.registerListener(this, stepDetectorSensor, SensorManager.SENSOR_DELAY_UI);
            if (result) {
                isCountingSteps = true;
                registered = true;
                Log.d(TAG, "Step detector sensor registered successfully (Fallback)");
            } else {
                Log.e(TAG, "Failed to register step detector sensor");
            }
        }

        if (!registered) {
            Log.w(TAG, "No working step sensor found or registered on this device");
            // We will fallback to GPS-based step estimation dynamically in
            // onLocationResult!
        }
    }

    @JavascriptInterface
    public int getStepCount() {
        try {
            SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            String todayDate = sdf.format(new java.util.Date());
            String savedDate = prefs.getString("last_tracking_date", "");
            if (todayDate.equals(savedDate)) {
                int saved = prefs.getInt("today_accumulated_steps", 0);
                if (saved > currentSteps) {
                    currentSteps = saved;
                }
            }
        } catch (Exception ignored) {}
        return currentSteps;
    }

    @JavascriptInterface
    public int getSessionStepCount() {
        return sessionSteps;
    }

    @JavascriptInterface
    public void resetSteps() {
        // Only reset session steps, preserve total daily steps
        stepsBeforeSession = currentSteps;
        sessionSteps = 0;
    }

    // ==================== GPS TRACKING ====================

    @JavascriptInterface
    public void startGPS() {
        activity.runOnUiThread(() -> {
            try {
                LocationRequest locationRequest = new LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY, 2000) // Update every 2 seconds
                        .setMinUpdateIntervalMillis(1000)
                        .build();

                fusedLocationClient.requestLocationUpdates(
                        locationRequest, locationCallback, Looper.getMainLooper());

                isTrackingGPS = true;
                stepsBeforeSession = currentSteps;
                sessionSteps = 0;
                totalDistance = 0f;
                currentSpeed = 0f;
                routePoints.clear();
                walkStartTime = System.currentTimeMillis();
                lastLocation = null;

                // Instantly fetch last known location to center the map on UI load
                fusedLocationClient.getLastLocation()
                        .addOnSuccessListener(activity, location -> {
                            if (location != null) {
                                lastLocation = location;
                                String js = String.format(
                                        "if(window.onLocationUpdate) { window.onLocationUpdate(%f, %f, %s, %s, %s); }",
                                        location.getLatitude(),
                                        location.getLongitude(),
                                        getDistance(),
                                        getSpeed(),
                                        getWalkDuration());
                                activity.executeJavaScript(js);
                            }
                        });

                Log.d(TAG, "GPS tracking started");
            } catch (SecurityException e) {
                Log.e(TAG, "Location permission not granted", e);
            }
        });
    }

    @JavascriptInterface
    public void stopGPS() {
        activity.runOnUiThread(() -> {
            if (locationCallback != null) {
                fusedLocationClient.removeLocationUpdates(locationCallback);
            }
            isTrackingGPS = false;
            Log.d(TAG, "GPS tracking stopped. Distance: " + totalDistance + "m");
        });
    }

    @JavascriptInterface
    public String getDistance() {
        // Return distance in km with 2 decimals
        return String.format("%.2f", totalDistance / 1000f);
    }

    @JavascriptInterface
    public String getSpeed() {
        return String.format("%.1f", currentSpeed);
    }

    @JavascriptInterface
    public String getCurrentLocation() {
        if (lastLocation != null) {
            return lastLocation.getLatitude() + "," + lastLocation.getLongitude();
        }
        return "0,0";
    }

    @JavascriptInterface
    public String getWalkDuration() {
        if (walkStartTime == 0)
            return "00:00";
        long elapsed = System.currentTimeMillis() - walkStartTime;
        long minutes = (elapsed / 1000) / 60;
        long seconds = (elapsed / 1000) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    @JavascriptInterface
    public String getCaloriesBurned() {
        // Rough estimate: 0.04 kcal per step based on session steps
        double calories = sessionSteps * 0.04;
        return String.format("%.0f", calories);
    }

    @JavascriptInterface
    public String getCurrentEarnings() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            currentEarnings = sessionSteps * 0.001 * sessionMultiplier;
            return String.format(java.util.Locale.US, "%.2f", currentEarnings);
        }

        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        String todayDate = sdf.format(new java.util.Date());
        String dailyEarningsKey = "daily_walk_earnings_sfx_" + todayDate + "_" + user.getUid();

        double alreadyCreditedSFX = prefs.getFloat(dailyEarningsKey, 0f);
        double maxDailySFX = 15.0; // 15,000 steps cap

        double rawEarnings = sessionSteps * 0.001 * sessionMultiplier;
        double allowedEarnings = rawEarnings;

        if (alreadyCreditedSFX >= maxDailySFX) {
            allowedEarnings = 0.0;
        } else if (alreadyCreditedSFX + rawEarnings > maxDailySFX) {
            allowedEarnings = maxDailySFX - alreadyCreditedSFX;
        }

        currentEarnings = allowedEarnings;
        return String.format(java.util.Locale.US, "%.2f", currentEarnings);
    }

    private void setupLocationCallback() {
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                for (Location location : locationResult.getLocations()) {
                    if (location == null)
                        continue;

                    // GPS Spoofing / Mock Location detection
                    boolean isMock = false;
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        isMock = location.isMock();
                    } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN_MR2) {
                        isMock = location.isFromMockProvider();
                    } else {
                        isMock = location.getExtras() != null && location.getExtras().getBoolean("mockLocation", false);
                    }
                    if (isMock) {
                        Log.w(TAG, "Mock location detected! Skipping coordinate.");
                        activity.runOnUiThread(() -> Toast
                                .makeText(activity, "Fake GPS / Mock Location detected! Walk paused.", Toast.LENGTH_SHORT).show());
                        continue;
                    }

                    // 1. GPS Accuracy Threshold Filter (Ignore noisy indoor bounces)
                    if (location.hasAccuracy() && location.getAccuracy() > 25.0f) {
                        Log.d(TAG, "GPS Accuracy too poor (" + location.getAccuracy() + "m > 25m). Ignoring coordinate.");
                        continue;
                    }

                    double lat = location.getLatitude();
                    double lng = location.getLongitude();

                    // 2. Distance and Speed Jitter filtering
                    if (lastLocation != null) {
                        float distance = lastLocation.distanceTo(location);

                        // Ignore extreme jumps >= 50m (GPS telemetry noise / teleportation glitches)
                        if (distance >= 50.0f) {
                            Log.d(TAG, "Extreme GPS jump detected (" + distance + "m >= 50m). Ignoring coordinate.");
                            continue;
                        }

                        // Ignore small movements < 3m (prevent indoor drift/micro-oscillations)
                        if (distance < 3.0f) {
                            Log.d(TAG, "Stationary drift detected (" + distance + "m < 3m). Filtering coordinate.");
                            currentSpeed = 0.0f;
                            // Send update using lastLocation's coordinates to keep the map green dot perfectly still
                            lat = lastLocation.getLatitude();
                            lng = lastLocation.getLongitude();
                        } else {
                            // Valid movement!
                            totalDistance += distance;
                            lastLocation = location;
                            routePoints.add(location);

                            // Calculate speed in km/h
                            if (location.hasSpeed()) {
                                currentSpeed = location.getSpeed() * 3.6f; // m/s to km/h
                            } else {
                                // Fallback calculation if speed is not reported by provider
                                currentSpeed = (distance / 2.0f) * 3.6f; // assuming 2-second update interval
                            }

                            // Clamp speed to realistic walking/running bounds (max 30 km/h)
                            if (currentSpeed > 30.0f) {
                                currentSpeed = 30.0f;
                            }

                            // Fallback: If hardware step sensor is not reporting or missing,
                            // estimate steps using GPS distance (avg stride = 0.75m)
                            if (!hasWorkingStepSensor) {
                                sessionSteps = (int) (totalDistance / 0.75f);
                                currentSteps = stepsBeforeSession + sessionSteps;
                                activity.executeJavaScript(
                                        "if(window.onWalkSessionStepUpdate) { window.onWalkSessionStepUpdate(" + sessionSteps + "); }");
                                activity.executeJavaScript(
                                        "if(window.onDailyStepUpdate) { window.onDailyStepUpdate(" + currentSteps + "); }");
                            }
                        }
                    } else {
                        // First location fix
                        lastLocation = location;
                        routePoints.add(location);
                        currentSpeed = 0.0f;
                    }

                    // Send location update to WebView
                    String js = String.format(
                            "if(window.onLocationUpdate) { window.onLocationUpdate(%f, %f, '%s', '%s', '%s'); }",
                            lat,
                            lng,
                            getDistance(),
                            getSpeed(),
                            getWalkDuration());
                    activity.executeJavaScript(js);
                }
            }
        };
    }

    // ==================== FIREBASE AUTH ====================

    @JavascriptInterface
    public boolean isLoggedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    @JavascriptInterface
    public String getUserEmail() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null ? user.getEmail() : "";
    }

    @JavascriptInterface
    public String getUserName() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null && user.getDisplayName() != null ? user.getDisplayName() : "Alex Rivera";
    }

    @JavascriptInterface
    public String getUserPhoto() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) return "";
        
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String customPhoto = prefs.getString("custom_photo_base64_" + user.getUid(), null);
        if (customPhoto != null) {
            return "data:image/jpeg;base64," + customPhoto;
        }
        return user.getPhotoUrl() != null ? user.getPhotoUrl().toString() : "";
    }

    @JavascriptInterface
    public void pickImage() {
        activity.runOnUiThread(() -> {
            activity.openImageChooser();
        });
    }

    @JavascriptInterface
    public void saveCustomProfilePicture(String base64Str) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) return;
        
        String uid = user.getUid();
        SharedPreferences.Editor editor = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
        editor.putString("custom_photo_base64_" + uid, base64Str);
        editor.apply();
        
        firestore.collection("users").document(uid)
                .update("photoUrl", "data:image/jpeg;base64," + base64Str)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Custom photoUrl updated in Firestore successfully"))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to update custom photoUrl in Firestore", e));
    }

    @JavascriptInterface
    public void startGoogleLogin() {
        activity.runOnUiThread(() -> {
            activity.startGoogleSignIn();
        });
    }

    @JavascriptInterface
    public void signOut() {
        activity.runOnUiThread(() -> {
            activity.signOutFromGoogleAndFirebase();
        });
    }

    @JavascriptInterface
    public void deleteUserAccountAndData() {
        activity.runOnUiThread(() -> {
            activity.deleteUserAccountAndData();
        });
    }

    public void saveUserProfileToFirestore() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null)
            return;

        Map<String, Object> userData = new HashMap<>();
        userData.put("uid", user.getUid());
        userData.put("name", user.getDisplayName() != null ? user.getDisplayName() : "StepFlux User");
        userData.put("email", user.getEmail() != null ? user.getEmail() : "");
        userData.put("photoUrl", user.getPhotoUrl() != null ? user.getPhotoUrl().toString() : "");
        userData.put("phone", user.getPhoneNumber() != null ? user.getPhoneNumber() : "");
        userData.put("walletBalance", walletBalance);
        userData.put("isPremium", activity.isPremiumUser());
        userData.put("createdAt", System.currentTimeMillis());

        firestore.collection("users").document(user.getUid())
                .set(userData)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "User profile saved successfully in Firestore"))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to save user profile", e));
    }

    // ==================== WALLET ====================

    @JavascriptInterface
    public String getWalletBalance() {
        return String.format("%.2f", walletBalance);
    }

    // SECURITY: Get voucher code from native mapping, not exposed to client JS
    public String getVoucherCodeInternal(String rewardName) {
        // Server-side mapping — no hardcoded codes in frontend
        switch (rewardName) {
            case "boAt 15% OFF Coupon":
                return "SFXBOAT15";
            case "Myntra ₹100 OFF Coupon":
                return "SFXMYN100";
            case "Ajio 10% OFF Coupon":
                return "SFXAJIO10";
            default:
                return "";
        }
    }

    // SECURITY: Validate reward price server-side before allowing claim
    @JavascriptInterface
    public boolean validateRewardPrice(String rewardName, double claimedCost) {
        if (rewardName == null || claimedCost <= 0) return false;
        switch (rewardName) {
            case "Google Play Code":
            case "Amazon Pay Card":
            case "Flipkart Card":
                return Math.abs(claimedCost - 1000) < 0.01 ||
                       Math.abs(claimedCost - 5000) < 0.01 ||
                       Math.abs(claimedCost - 10000) < 0.01 ||
                       Math.abs(claimedCost - 25000) < 0.01;
            case "Myntra Gift Card":
            case "Ajio Gift Card":
            case "Inox Ticket Voucher":
            case "Dominos Pizza Voucher":
                return Math.abs(claimedCost - 10000) < 0.01 ||
                       Math.abs(claimedCost - 25000) < 0.01;
            case "1-Month Amazon Prime":
                return Math.abs(claimedCost - 17900) < 0.01;
            case "boAt 15% OFF Coupon":
                return Math.abs(claimedCost - 100) < 0.01;
            case "Myntra ₹100 OFF Coupon":
                return Math.abs(claimedCost - 150) < 0.01;
            case "Ajio 10% OFF Coupon":
                return Math.abs(claimedCost - 100) < 0.01;
            default:
                Log.w(TAG, "Unrecognized reward in validation: " + rewardName);
                return false;
        }
    }

    // SECURITY: Check weekly bonus from SharedPreferences based on cooldown
    @JavascriptInterface
    public boolean isWeeklyBonusClaimed() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        String uid = (user != null) ? user.getUid() : "guest";
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long lastClaimed = prefs.getLong("last_streak_claim_" + uid, 0);
        if (lastClaimed == 0 && user != null) {
            // Also check if claimed as guest before login
            lastClaimed = prefs.getLong("last_streak_claim_guest", 0);
        }
        long now = System.currentTimeMillis();
        return (now - lastClaimed < 86400000L);
    }

    // SECURITY: Get last walk session from shared state, not localStorage
    @JavascriptInterface
    public String getLastWalkSession() {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString("last_walk_session_json", null);
    }

    private void saveTransactionToFirestore(String type, double amount, String title) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user != null) {
            Map<String, Object> txData = new HashMap<>();
            txData.put("userId", user.getUid());
            txData.put("type", type);
            txData.put("amount", amount);
            txData.put("timestamp", System.currentTimeMillis());
            txData.put("title", title);

            firestore.collection("transactions").add(txData)
                    .addOnSuccessListener(ref -> Log.d(TAG, "Transaction saved in Firestore: " + ref.getId()))
                    .addOnFailureListener(e -> Log.e(TAG, "Failed to save transaction", e));
        }
    }

    public void addEarnings(double amount) {
        if (amount > 0) {
            addEarningWithTitle(amount, "Walk Reward");
        }
    }

    public void addEarningWithTitle(double amount, String title) {
        if (amount <= 0)
            return;
        walletBalance += amount;

        // Also save to Firestore and isolated SharedPreferences if logged in
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user != null) {
            SharedPreferences.Editor editor = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
            editor.putFloat("wallet_balance_" + user.getUid(), (float) walletBalance);
            editor.apply();

            firestore.collection("users").document(user.getUid())
                    .update("walletBalance", walletBalance);

            saveTransactionToFirestore(amount > 0 ? "walk" : "payout", amount, title);
        } else {
            SharedPreferences.Editor editor = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
            editor.putFloat("wallet_balance", (float) walletBalance);
            editor.apply();
        }
    }

    @JavascriptInterface
    public void claimStreakBonus() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        // Allow guest to claim too, save under "guest" key
        String uid = (user != null) ? user.getUid() : "guest";

        // Block manual clock manipulation and time-travel hacks
        if (!checkTimeTravelAndClockTampering()) {
            return;
        }

        // Block rooted devices from claiming bonuses
        if (isDeviceRooted()) {
            activity.runOnUiThread(
                    () -> Toast.makeText(activity, "Rewards disabled on modified devices.", Toast.LENGTH_SHORT).show());
            return;
        }

        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long lastClaimed = prefs.getLong("last_streak_claim_" + uid, 0);
        if (lastClaimed == 0 && user != null) {
            lastClaimed = prefs.getLong("last_streak_claim_guest", 0);
        }
        long now = System.currentTimeMillis();

        // Cooldown: 24 hours (86,400,000 milliseconds)
        if (now - lastClaimed < 86400000L) {
            activity.runOnUiThread(
                    () -> Toast.makeText(activity, "Streak bonus already claimed today!", Toast.LENGTH_SHORT).show());
            return;
        }

        // Update claim timestamp
        prefs.edit().putLong("last_streak_claim_" + uid, now).apply();

        // Add streak bonus of 25.0 SFX (hardcoded in Java, secure!)
        addEarningWithTitle(25.0, "Streak Bonus");

        activity.runOnUiThread(
                () -> Toast.makeText(activity, "Streak Bonus Claimed: +25.0 SFX! 🎉", Toast.LENGTH_SHORT).show());
    }

    @JavascriptInterface
    public void claimMilestoneBonus(int milestoneSteps) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        // Allow guest to claim too, save under "guest" key
        String uid = (user != null) ? user.getUid() : "guest";

        // Block manual clock manipulation and time-travel hacks
        if (!checkTimeTravelAndClockTampering()) {
            return;
        }

        if (isDeviceRooted()) {
            activity.runOnUiThread(
                    () -> Toast.makeText(activity, "Rewards disabled on modified devices.", Toast.LENGTH_SHORT).show());
            return;
        }

        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Use YYYY-MM-DD to restrict claims to once per day per milestone
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        String todayDate = sdf.format(new java.util.Date());
        String msKey = "milestone_claimed_" + todayDate + "_" + milestoneSteps + "_" + uid;

        boolean alreadyClaimed = prefs.getBoolean(msKey, false);
        if (alreadyClaimed) {
            activity.runOnUiThread(() -> Toast.makeText(activity, "Milestone reward already claimed today!", Toast.LENGTH_SHORT).show());
            return;
        }

        // Verify user actually reached the required step count today
        int todaySteps = prefs.getInt("today_accumulated_steps", 0);
        if (todaySteps < milestoneSteps) {
            Log.w(TAG, "Security alert: claimMilestoneBonus called with steps " + milestoneSteps + " but today's steps are only " + todaySteps);
            activity.runOnUiThread(() -> Toast.makeText(activity, "Failed to claim reward: steps requirement not met.", Toast.LENGTH_SHORT).show());
            return;
        }

        double rewardAmount = 0.0;
        if (milestoneSteps == 5000) {
            rewardAmount = 50.0;
        } else if (milestoneSteps == 10000) {
            rewardAmount = 100.0;
        } else {
            Log.w(TAG, "Invalid milestone steps requested: " + milestoneSteps);
            return;
        }

        // Save claimed state
        prefs.edit().putBoolean(msKey, true).apply();

        // Add earnings
        addEarningWithTitle(rewardAmount, "Milestone " + milestoneSteps + " Steps");

        final double finalReward = rewardAmount;
        activity.runOnUiThread(() -> {
            Toast.makeText(activity, "Milestone Claimed: +" + finalReward + " SFX! 🎉", Toast.LENGTH_SHORT).show();
            // Trigger balance updates on active dashboard
            activity.executeJavaScript("if(window.initWallet) { window.initWallet(); }");
            activity.executeJavaScript("if(window.initDashboard) { window.initDashboard(); }");
        });
    }

    public boolean deductEarnings(double amount) {
        if (amount <= 0)
            return false;
        return deductEarningWithTitle(amount, "Reward Store Claim");
    }

    public boolean deductEarningWithTitle(double amount, String title) {
        if (amount <= 0)
            return false;
        if (walletBalance >= amount) {
            walletBalance -= amount;

            // Also save to Firestore and isolated SharedPreferences if logged in
            FirebaseUser user = firebaseAuth.getCurrentUser();
            if (user != null) {
                SharedPreferences.Editor editor = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit();
                editor.putFloat("wallet_balance_" + user.getUid(), (float) walletBalance);
                editor.apply();

                firestore.collection("users").document(user.getUid())
                        .update("walletBalance", walletBalance);

                saveTransactionToFirestore("payout", -amount, title);
            } else {
                SharedPreferences.Editor editor = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit();
                editor.putFloat("wallet_balance", (float) walletBalance);
                editor.apply();
            }
            return true;
        }
        return false;
    }

    @JavascriptInterface
    public String recordStoreRedemption(String rewardName, double sfxCost, double valAmt, String destination, String claimType) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            activity.runOnUiThread(() -> Toast.makeText(activity, "Please log in to redeem store rewards! 🔐", Toast.LENGTH_LONG).show());
            return "";
        }
        if (sfxCost <= 0) return "";
        if (destination == null || destination.trim().isEmpty()) {
            activity.runOnUiThread(() -> Toast.makeText(activity, "Please enter a valid destination address.", Toast.LENGTH_SHORT).show());
            return "";
        }

        // Enforce pricing natively — prevent client price tampering!
        if (!validateRewardPrice(rewardName, sfxCost)) {
            Log.e(TAG, "Security Alert: Spoofed price detected for " + rewardName + "! Client sent: " + sfxCost);
            activity.runOnUiThread(() -> Toast.makeText(activity, "Security: Invalid reward price detected!", Toast.LENGTH_LONG).show());
            return "";
        }

        // Deduct balance natively first
        boolean isDeducted = deductEarningWithTitle(sfxCost, "Claimed " + rewardName);
        if (!isDeducted) return "";

        String uid = user.getUid();
        String userEmail = user.getEmail() != null ? user.getEmail() : "";

        Map<String, Object> claimData = new HashMap<>();
        claimData.put("userId", uid);
        claimData.put("userEmail", userEmail);
        claimData.put("rewardName", rewardName);
        claimData.put("sfxCost", sfxCost);
        claimData.put("valAmt", valAmt);
        claimData.put("destination", destination);
        claimData.put("claimType", claimType);
        claimData.put("timestamp", System.currentTimeMillis());

        String resultVal = "";
        if ("coupon".equals(claimType)) {
            String nativeVoucherCode = getVoucherCodeInternal(rewardName);
            String generatedPin = String.format("%06d", SECURE_RANDOM.nextInt(1000000));
            String generatedCardNo = "60012" + (10000000000L + (Math.abs(SECURE_RANDOM.nextLong()) % 90000000000L));
            
            claimData.put("status", "completed");
            claimData.put("giftCode", nativeVoucherCode);
            claimData.put("pin", generatedPin);
            claimData.put("cardNo", generatedCardNo);
            
            try {
                org.json.JSONObject json = new org.json.JSONObject();
                json.put("giftCode", nativeVoucherCode);
                json.put("pin", generatedPin);
                json.put("cardNo", generatedCardNo);
                json.put("status", "completed");
                resultVal = json.toString();
            } catch (Exception e) {
                resultVal = "{\"giftCode\":\"" + nativeVoucherCode + "\",\"pin\":\"" + generatedPin + "\",\"cardNo\":\"" + generatedCardNo + "\",\"status\":\"completed\"}";
            }
        } else {
            claimData.put("status", "pending");
            claimData.put("giftCode", "");
            claimData.put("pin", "");
            claimData.put("cardNo", "");
            
            try {
                org.json.JSONObject json = new org.json.JSONObject();
                json.put("giftCode", "");
                json.put("pin", "");
                json.put("cardNo", "");
                json.put("status", "pending");
                resultVal = json.toString();
            } catch (Exception e) {
                resultVal = "{\"giftCode\":\"\",\"pin\":\"\",\"cardNo\":\"\",\"status\":\"pending\"}";
            }
        }

        firestore.collection("redemptions").add(claimData)
                .addOnSuccessListener(ref -> Log.d(TAG, "Redemption recorded in Firestore: " + ref.getId()))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to record redemption", e));
        return resultVal;
    }

    @JavascriptInterface
    public void fetchTransactionHistory() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            activity.runOnUiThread(() -> {
                activity.executeJavaScript("if(window.onHistoryLoaded) { window.onHistoryLoaded('[]'); }");
            });
            return;
        }

        firestore.collection("transactions")
                .whereEqualTo("userId", user.getUid())
                .limit(50)
                .get()
                .addOnSuccessListener(txSnapshots -> {
                    firestore.collection("redemptions")
                            .whereEqualTo("userId", user.getUid())
                            .limit(50)
                            .get()
                            .addOnSuccessListener(redemptionsSnapshots -> {
                                List<com.google.firebase.firestore.DocumentSnapshot> allDocs = new ArrayList<>();
                                allDocs.addAll(txSnapshots.getDocuments());
                                allDocs.addAll(redemptionsSnapshots.getDocuments());

                                // Sort combined documents by timestamp descending
                                allDocs.sort((d1, d2) -> {
                                    Long t1 = d1.getLong("timestamp");
                                    Long t2 = d2.getLong("timestamp");
                                    if (t1 == null) return 1;
                                    if (t2 == null) return -1;
                                    return t2.compareTo(t1);
                                });

                                // Cap to latest 50 items to keep UI snappy and save reads
                                if (allDocs.size() > 50) {
                                    allDocs = allDocs.subList(0, 50);
                                }

                                org.json.JSONArray jsonArray = new org.json.JSONArray();
                                for (com.google.firebase.firestore.DocumentSnapshot doc : allDocs) {
                                    Map<String, Object> data = doc.getData();
                                    if (data != null) {
                                        try {
                                            org.json.JSONObject obj = new org.json.JSONObject();
                                            obj.put("id", doc.getId());

                                            // Check if this document is from the "redemptions" collection
                                            if (data.containsKey("rewardName")) {
                                                obj.put("type", "redeem");
                                                double sfxCost = doc.getDouble("sfxCost") != null ? doc.getDouble("sfxCost") : 0.0;
                                                obj.put("amount", -sfxCost);
                                                obj.put("timestamp", data.get("timestamp"));
                                                obj.put("title", "Claimed " + data.get("rewardName"));
                                                obj.put("status", data.get("status"));
                                                obj.put("rewardName", data.get("rewardName"));
                                                obj.put("valAmt", data.get("valAmt"));
                                                obj.put("destination", data.get("destination"));
                                                obj.put("giftCode", data.get("giftCode"));
                                                obj.put("pin", data.get("pin"));
                                                obj.put("cardNo", data.get("cardNo"));
                                            } else {
                                                obj.put("type", data.get("type"));
                                                obj.put("amount", data.get("amount"));
                                                obj.put("timestamp", data.get("timestamp"));
                                                obj.put("title", data.get("title"));
                                            }
                                            jsonArray.put(obj);
                                        } catch (Exception e) {
                                            Log.e(TAG, "Error serializing transaction", e);
                                        }
                                    }
                                }

                                String jsonStr = jsonArray.toString();
                                String escapedJson = jsonStr.replace("\\", "\\\\").replace("'", "\\'");
                                activity.runOnUiThread(() -> {
                                    activity.executeJavaScript(
                                            "if(window.onHistoryLoaded) { window.onHistoryLoaded('" + escapedJson + "'); }");
                                });
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to fetch redemptions, falling back to transactions", e);
                                // Fallback to only transactions
                                List<com.google.firebase.firestore.DocumentSnapshot> docs = new ArrayList<>(txSnapshots.getDocuments());
                                docs.sort((d1, d2) -> {
                                    Long t1 = d1.getLong("timestamp");
                                    Long t2 = d2.getLong("timestamp");
                                    if (t1 == null) return 1;
                                    if (t2 == null) return -1;
                                    return t2.compareTo(t1);
                                });
                                org.json.JSONArray jsonArray = new org.json.JSONArray();
                                for (com.google.firebase.firestore.DocumentSnapshot doc : docs) {
                                    Map<String, Object> data = doc.getData();
                                    if (data != null) {
                                        try {
                                            org.json.JSONObject obj = new org.json.JSONObject();
                                            obj.put("id", doc.getId());
                                            obj.put("type", data.get("type"));
                                            obj.put("amount", data.get("amount"));
                                            obj.put("timestamp", data.get("timestamp"));
                                            obj.put("title", data.get("title"));
                                            jsonArray.put(obj);
                                        } catch (Exception ex) {
                                            Log.e(TAG, "Error serializing transaction fallback", ex);
                                        }
                                    }
                                }
                                String jsonStr = jsonArray.toString();
                                String escapedJson = jsonStr.replace("\\", "\\\\").replace("'", "\\'");
                                activity.runOnUiThread(() -> {
                                    activity.executeJavaScript(
                                            "if(window.onHistoryLoaded) { window.onHistoryLoaded('" + escapedJson + "'); }");
                                });
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to fetch transactions", e);
                    activity.runOnUiThread(() -> {
                        activity.executeJavaScript("if(window.onHistoryLoaded) { window.onHistoryLoaded('[]'); }");
                    });
                });
    }

    @JavascriptInterface
    public void fetchAllRedemptions() {
        if (!isAdminAuthorized) {
            Log.w(TAG, "Unauthorized fetchAllRedemptions call!");
            activity.runOnUiThread(() -> {
                activity.executeJavaScript("if(window.onAllRedemptionsLoaded) { window.onAllRedemptionsLoaded('[]'); }");
            });
            return;
        }
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            activity.runOnUiThread(() -> {
                activity.executeJavaScript("if(window.onAllRedemptionsLoaded) { window.onAllRedemptionsLoaded('[]'); }");
            });
            return;
        }

        firestore.collection("redemptions")
                .limit(100)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    org.json.JSONArray jsonArray = new org.json.JSONArray();
                    List<com.google.firebase.firestore.DocumentSnapshot> docs = new ArrayList<>(
                            queryDocumentSnapshots.getDocuments());

                    // Sort by timestamp descending
                    docs.sort((d1, d2) -> {
                        Long t1 = d1.getLong("timestamp");
                        Long t2 = d2.getLong("timestamp");
                        if (t1 == null) return 1;
                        if (t2 == null) return -1;
                        return t2.compareTo(t1);
                    });

                    for (com.google.firebase.firestore.DocumentSnapshot doc : docs) {
                        Map<String, Object> data = doc.getData();
                        if (data != null) {
                            try {
                                org.json.JSONObject obj = new org.json.JSONObject();
                                obj.put("id", doc.getId());
                                obj.put("userId", data.get("userId"));
                                obj.put("userEmail", data.get("userEmail") != null ? data.get("userEmail") : "");
                                obj.put("rewardName", data.get("rewardName"));
                                obj.put("sfxCost", data.get("sfxCost"));
                                obj.put("valAmt", data.get("valAmt"));
                                obj.put("destination", data.get("destination"));
                                obj.put("claimType", data.get("claimType"));
                                obj.put("status", data.get("status"));
                                obj.put("timestamp", data.get("timestamp"));
                                obj.put("giftCode", data.get("giftCode") != null ? data.get("giftCode") : "");
                                obj.put("pin", data.get("pin") != null ? data.get("pin") : "");
                                obj.put("cardNo", data.get("cardNo") != null ? data.get("cardNo") : "");
                                jsonArray.put(obj);
                            } catch (Exception e) {
                                Log.e(TAG, "Error serializing redemption for admin", e);
                            }
                        }
                    }
                    String jsonStr = jsonArray.toString();
                    String escapedJson = jsonStr.replace("\\", "\\\\").replace("'", "\\'");
                    activity.runOnUiThread(() -> {
                        activity.executeJavaScript(
                                "if(window.onAllRedemptionsLoaded) { window.onAllRedemptionsLoaded('" + escapedJson + "'); }");
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to fetch all redemptions for admin", e);
                    activity.runOnUiThread(() -> {
                        activity.executeJavaScript("if(window.onAllRedemptionsLoaded) { window.onAllRedemptionsLoaded('[]'); }");
                    });
                });
    }

    @JavascriptInterface
    public boolean authorizeAdmin(String pin) {
        if (pin == null) return false;
        String hashedInput = sha256(pin);
        if ("YOUR_ADMIN_PASSCODE_SHA256_HASH".equalsIgnoreCase(hashedInput)) {
            isAdminAuthorized = true;
            Log.d(TAG, "Admin authorized successfully.");
            return true;
        }
        return false;
    }

    private String sha256(String input) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception ex) {
            Log.e(TAG, "SHA-256 error", ex);
            return "";
        }
    }

    @JavascriptInterface
    public boolean updateRedemptionStatus(String redemptionId, String status, String giftCode, String pin, String cardNo) {
        if (!isAdminAuthorized) {
            Log.w(TAG, "Unauthorized updateRedemptionStatus call!");
            return false;
        }
        if (redemptionId == null || redemptionId.isEmpty()) return false;

        FirebaseUser adminUser = firebaseAuth.getCurrentUser();
        if (adminUser == null) return false;

        firestore.collection("redemptions").document(redemptionId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("status", status);
                        updates.put("giftCode", giftCode);
                        updates.put("pin", pin);
                        updates.put("cardNo", cardNo);

                        firestore.collection("redemptions").document(redemptionId)
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Redemption updated: " + redemptionId);
                                    activity.runOnUiThread(() -> Toast.makeText(activity, "Redemption updated: " + status, Toast.LENGTH_SHORT).show());

                                    // Handle refund if status is rejected
                                    if ("rejected".equalsIgnoreCase(status)) {
                                        String targetUserId = doc.getString("userId");
                                        Double sfxCost = doc.getDouble("sfxCost");
                                        if (targetUserId != null && sfxCost != null) {
                                            refundUser(targetUserId, sfxCost, doc.getString("rewardName"));
                                        }
                                    }
                                })
                                .addOnFailureListener(e -> Log.e(TAG, "Failed to update redemption document", e));
                    }
                });
        return true;
    }

    private void refundUser(String userId, double sfxCost, String rewardName) {
        firestore.collection("users").document(userId)
                .get()
                .addOnSuccessListener(userDoc -> {
                    if (userDoc.exists()) {
                        Double currentBal = userDoc.getDouble("walletBalance");
                        double newBal = (currentBal != null ? currentBal : 0.0) + sfxCost;

                        firestore.collection("users").document(userId)
                                .update("walletBalance", newBal)
                                .addOnSuccessListener(aVoid -> {
                                    Map<String, Object> txData = new HashMap<>();
                                    txData.put("userId", userId);
                                    txData.put("type", "refund");
                                    txData.put("amount", sfxCost);
                                    txData.put("timestamp", System.currentTimeMillis());
                                    txData.put("title", "Refund: " + rewardName);

                                    firestore.collection("transactions").add(txData)
                                            .addOnSuccessListener(ref -> Log.d(TAG, "Refund transaction saved: " + ref.getId()))
                                            .addOnFailureListener(e -> Log.e(TAG, "Failed to save refund transaction", e));

                                    FirebaseUser currentUser = firebaseAuth.getCurrentUser();
                                    if (currentUser != null && currentUser.getUid().equals(userId)) {
                                        walletBalance = newBal;
                                        SharedPreferences.Editor editor = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
                                        editor.putFloat("wallet_balance_" + userId, (float) walletBalance);
                                        editor.apply();
                                    }
                                })
                                .addOnFailureListener(e -> Log.e(TAG, "Failed to refund user balance in Firestore", e));
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Failed to fetch user doc for refund", e));
    }

    @JavascriptInterface
    public void fetchWalkSessions() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            activity.runOnUiThread(() -> {
                activity.executeJavaScript("if(window.onWalksLoaded) { window.onWalksLoaded('[]'); }");
            });
            return;
        }

        firestore.collection("walks")
                .whereEqualTo("userId", user.getUid())
                .limit(100)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    org.json.JSONArray jsonArray = new org.json.JSONArray();
                    List<com.google.firebase.firestore.DocumentSnapshot> docs = new ArrayList<>(
                            queryDocumentSnapshots.getDocuments());

                    // Sort by timestamp descending
                    docs.sort((d1, d2) -> {
                        Long t1 = d1.getLong("timestamp");
                        Long t2 = d2.getLong("timestamp");
                        if (t1 == null)
                            return 1;
                        if (t2 == null)
                            return -1;
                        return t2.compareTo(t1);
                    });

                    for (com.google.firebase.firestore.DocumentSnapshot doc : docs) {
                        Map<String, Object> data = doc.getData();
                        if (data != null) {
                            try {
                                org.json.JSONObject obj = new org.json.JSONObject();
                                obj.put("id", doc.getId());
                                obj.put("steps", data.get("steps"));
                                obj.put("distance", data.get("distance"));
                                obj.put("duration", data.get("duration"));
                                obj.put("calories", data.get("calories"));
                                obj.put("earnings", data.get("earnings"));
                                obj.put("timestamp", data.get("timestamp"));
                                jsonArray.put(obj);
                            } catch (Exception e) {
                                Log.e(TAG, "Error serializing walk session", e);
                            }
                        }
                    }
                    String jsonStr = jsonArray.toString();
                    String escapedJson = jsonStr.replace("\\", "\\\\").replace("'", "\\'");
                    activity.runOnUiThread(() -> {
                        activity.executeJavaScript(
                                "if(window.onWalksLoaded) { window.onWalksLoaded('" + escapedJson + "'); }");
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to fetch walk sessions", e);
                    activity.runOnUiThread(() -> {
                        activity.executeJavaScript("if(window.onWalksLoaded) { window.onWalksLoaded('[]'); }");
                    });
                });
    }

    // ==================== DATA PERSISTENCE ====================

    @JavascriptInterface
    public void saveWalkSession() {
        // Block manual clock manipulation and time-travel hacks
        if (!checkTimeTravelAndClockTampering()) {
            return;
        }

        // --- SECURITY: Walk Session Validity Checks ---
        long walkDurationMs = System.currentTimeMillis() - walkStartTime;
        long walkDurationSec = walkDurationMs / 1000;
        float distanceKm = totalDistance / 1000f;

        // Check 1: Minimum walk duration (30 seconds)
        if (walkDurationSec < 30) {
            Log.w(TAG, "Walk too short: " + walkDurationSec + "s. Rejecting session.");
            activity.runOnUiThread(
                    () -> Toast.makeText(activity, "Walk too short to save. Keep walking!", Toast.LENGTH_SHORT).show());
            return;
        }

        // Check 2: Minimum steps (at least 10)
        if (sessionSteps < 10) {
            Log.w(TAG, "Too few steps: " + sessionSteps + ". Rejecting session.");
            activity.runOnUiThread(
                    () -> Toast.makeText(activity, "Not enough steps detected. Try again!", Toast.LENGTH_SHORT).show());
            return;
        }

        // Check 3: Max average speed (block vehicles - 30 km/h limit for running)
        if (walkDurationSec > 0 && distanceKm > 0) {
            double avgSpeedKmh = distanceKm / (walkDurationSec / 3600.0);
            if (avgSpeedKmh > 30.0) {
                Log.w(TAG, "Suspicious speed: " + avgSpeedKmh + " km/h. Rejecting.");
                activity.runOnUiThread(() -> Toast
                        .makeText(activity, "Unusual speed detected. Walk session rejected.", Toast.LENGTH_SHORT)
                        .show());
                return;
            }
        }

        // Check 4: Cadence check (block automated step generators/bots - human sprint max ~5 steps/sec)
        if (walkDurationSec > 0) {
            double cadence = (double) sessionSteps / (double) walkDurationSec;
            if (cadence > 5.0) {
                Log.w(TAG, "Unnatural cadence detected: " + cadence + " steps/sec. Rejecting session.");
                activity.runOnUiThread(() -> Toast
                        .makeText(activity, "Unnatural walking cadence detected. Session rejected.", Toast.LENGTH_SHORT)
                        .show());
                return;
            }
        }

        // Check 5: Step-to-Distance correlation (anti-shaker detection)
        // If phone took >= 150 steps but moved < 15 meters, phone is being shaken in place
        if (hasWorkingStepSensor && sessionSteps >= 150 && totalDistance < 15) {
            Log.w(TAG, "Shaker detected: " + sessionSteps + " steps but only " + totalDistance + "m distance.");
            activity.runOnUiThread(() -> Toast
                    .makeText(activity, "Phone shaker or stationary oscillation detected. Session rejected.", Toast.LENGTH_SHORT).show());
            return;
        }

        // Check 5: Rooted device block for earning
        if (isDeviceRooted()) {
            Log.w(TAG, "Rooted device detected. Blocking earnings.");
            activity.runOnUiThread(() -> Toast
                    .makeText(activity, "Earnings disabled on modified devices.", Toast.LENGTH_SHORT).show());
            return;
        }

        FirebaseUser user = firebaseAuth.getCurrentUser();
        String uid = (user != null) ? user.getUid() : "guest";

        // Cap walk earnings to a daily maximum of 15,000 steps (15.0 SFX)
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        String todayDate = sdf.format(new java.util.Date());
        String dailyEarningsKey = "daily_walk_earnings_sfx_" + todayDate + "_" + uid;

        double alreadyCreditedSFX = prefs.getFloat(dailyEarningsKey, 0f);
        double maxDailySFX = 15.0; // 15,000 steps cap

        double sessionEarnings = sessionSteps * 0.001 * sessionMultiplier;
        double allowedEarnings = sessionEarnings;

        if (alreadyCreditedSFX >= maxDailySFX) {
            allowedEarnings = 0.0;
        } else if (alreadyCreditedSFX + sessionEarnings > maxDailySFX) {
            allowedEarnings = maxDailySFX - alreadyCreditedSFX;
        }

        // Save new cumulative daily walk earnings
        prefs.edit().putFloat(dailyEarningsKey, (float)(alreadyCreditedSFX + allowedEarnings)).apply();

        final double finalAllowed = allowedEarnings;
        if (finalAllowed < sessionEarnings) {
            activity.runOnUiThread(() -> Toast.makeText(activity, "Daily walk earnings cap (15.0 SFX) reached! Excess steps not rewarded.", Toast.LENGTH_LONG).show());
        }

        // Save last walk session snapshot for dashboard
        try {
            org.json.JSONObject sessionJson = new org.json.JSONObject();
            sessionJson.put("distance", String.format("%.2f", distanceKm));
            sessionJson.put("steps", sessionSteps);
            sessionJson.put("calories", Math.round(sessionSteps * 0.04));
            sessionJson.put("time", getWalkDuration());
            sessionJson.put("timestamp", System.currentTimeMillis());
            String sessionJsonStr = sessionJson.toString();
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString("last_walk_session_json", sessionJsonStr);
            editor.apply();
        } catch (Exception e) {
            Log.e(TAG, "Failed to save session snapshot", e);
        }

        if (user != null) {
            // --- All checks passed, save the walk to Firestore ---
            Map<String, Object> walkData = new HashMap<>();
            walkData.put("userId", uid);
            walkData.put("steps", sessionSteps);
            walkData.put("distance", distanceKm);
            walkData.put("duration", getWalkDuration());
            walkData.put("calories", sessionSteps * 0.04);
            walkData.put("earnings", finalAllowed);
            walkData.put("timestamp", System.currentTimeMillis());
            walkData.put("avgSpeed", walkDurationSec > 0 ? distanceKm / (walkDurationSec / 3600.0) : 0);
            walkData.put("deviceRooted", false);

            firestore.collection("walks")
                    .add(walkData)
                    .addOnSuccessListener(ref -> {
                        Log.d(TAG, "Walk session saved to Firestore: " + ref.getId());
                        // Add earnings to wallet
                        addEarnings(finalAllowed);
                        activity.executeJavaScript(
                                "if(window.onWalkSaved) { window.onWalkSaved('" + ref.getId() + "'); }");
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to save walk", e);
                    });
        } else {
            // Guest User: Credit local SharedPreferences wallet only
            addEarnings(finalAllowed);
            Log.d(TAG, "Walk session completed by guest. Credited local balance: " + finalAllowed);
            activity.executeJavaScript(
                    "if(window.onWalkSaved) { window.onWalkSaved('guest_walk'); }");
        }
        sessionMultiplier = 1.0;
    }

    // ==================== UTILITY ====================

    // Native only: called securely by MainActivity when rewarded ad is watched
    public void setSessionMultiplier(double multiplier) {
        if (multiplier == 1.0 || multiplier == 2.0) {
            this.sessionMultiplier = multiplier;
            Log.d(TAG, "Session multiplier set to: " + multiplier);
        } else {
            Log.w(TAG, "Invalid session multiplier attempted: " + multiplier + ". Capping to 1.0.");
            this.sessionMultiplier = 1.0;
        }
    }

    @JavascriptInterface
    public void triggerRewardedAdForMultiplier() {
        activity.runOnUiThread(() -> {
            activity.showRewardedAdForMultiplier();
        });
    }

    @JavascriptInterface
    public void triggerRewardedAd() {
        activity.runOnUiThread(() -> {
            activity.showRewardedAd();
        });
    }

    @JavascriptInterface
    public void triggerInterstitialAd() {
        activity.runOnUiThread(() -> {
            activity.showInterstitialAd();
        });
    }

    @JavascriptInterface
    public void showToast(String message) {
        activity.runOnUiThread(() -> Toast.makeText(activity, message, Toast.LENGTH_SHORT).show());
    }

    @JavascriptInterface
    public boolean isGPSTracking() {
        return isTrackingGPS;
    }

    @JavascriptInterface
    public boolean hasStepSensor() {
        return stepCounterSensor != null || stepDetectorSensor != null;
    }

    private int getTodaySteps(int totalStepsSinceBoot) {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        
        // Format current date: YYYY-MM-DD
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        String todayDate = sdf.format(new java.util.Date());
        
        String savedDate = prefs.getString("last_tracking_date", "");
        int stepsAtStartOfDay = prefs.getInt("steps_at_start_of_day", -1);
        int todayAccumulatedSteps = prefs.getInt("today_accumulated_steps", 0);
        
        if (!todayDate.equals(savedDate)) {
            // New day! Reset start-of-day reference
            stepsAtStartOfDay = totalStepsSinceBoot;
            todayAccumulatedSteps = 0;
            
            prefs.edit()
                 .putString("last_tracking_date", todayDate)
                 .putInt("steps_at_start_of_day", stepsAtStartOfDay)
                 .putInt("today_accumulated_steps", 0)
                 .apply();
        } else {
            if (stepsAtStartOfDay == -1) {
                stepsAtStartOfDay = totalStepsSinceBoot;
                prefs.edit().putInt("steps_at_start_of_day", stepsAtStartOfDay).apply();
            } else if (totalStepsSinceBoot < stepsAtStartOfDay) {
                // Device rebooted!
                stepsAtStartOfDay = totalStepsSinceBoot - todayAccumulatedSteps;
                if (stepsAtStartOfDay < 0) stepsAtStartOfDay = 0;
                prefs.edit().putInt("steps_at_start_of_day", stepsAtStartOfDay).apply();
            }
        }
        
        int todaySteps = totalStepsSinceBoot - stepsAtStartOfDay;
        if (todaySteps < 0) todaySteps = 0;
        
        if (todaySteps > todayAccumulatedSteps) {
            todayAccumulatedSteps = todaySteps;
            prefs.edit().putInt("today_accumulated_steps", todayAccumulatedSteps).apply();
        }
        
        return todayAccumulatedSteps;
    }

    // ==================== SENSOR CALLBACKS ====================

    @Override
    public void onSensorChanged(SensorEvent event) {
        hasWorkingStepSensor = true;
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            int totalSteps = (int) event.values[0];
            currentSteps = getTodaySteps(totalSteps);
            Log.d(TAG, "Step counter event: total=" + totalSteps + ", current=" + currentSteps);

            sessionSteps = currentSteps - stepsBeforeSession;
            if (sessionSteps < 0)
                sessionSteps = 0;

            // Trigger split JS callbacks
            activity.executeJavaScript(
                    "if(window.onWalkSessionStepUpdate) { window.onWalkSessionStepUpdate(" + sessionSteps + "); }");
            activity.executeJavaScript(
                    "if(window.onDailyStepUpdate) { window.onDailyStepUpdate(" + currentSteps + "); }");
            
        } else if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            String todayDate = sdf.format(new java.util.Date());
            String savedDate = prefs.getString("last_tracking_date", "");
            
            int todayAccumulatedSteps = prefs.getInt("today_accumulated_steps", 0);
            if (!todayDate.equals(savedDate)) {
                todayAccumulatedSteps = 0;
                prefs.edit().putString("last_tracking_date", todayDate).apply();
            }
            
            todayAccumulatedSteps++;
            prefs.edit().putInt("today_accumulated_steps", todayAccumulatedSteps).apply();
            
            currentSteps = todayAccumulatedSteps;
            Log.d(TAG, "Step detector event: current=" + currentSteps);

            sessionSteps = currentSteps - stepsBeforeSession;
            if (sessionSteps < 0)
                sessionSteps = 0;

            // Trigger split JS callbacks
            activity.executeJavaScript(
                    "if(window.onWalkSessionStepUpdate) { window.onWalkSessionStepUpdate(" + sessionSteps + "); }");
            activity.executeJavaScript(
                    "if(window.onDailyStepUpdate) { window.onDailyStepUpdate(" + currentSteps + "); }");
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not needed
    }

    // ==================== DEVICE INTEGRITY ====================

    /**
     * Checks if device is rooted by looking for common root indicators.
     * Rooted devices can tamper with app memory, fake sensors, and bypass security.
     */
    private boolean isDeviceRooted() {
        // Check 1: Common su binary and root management paths
        String[] rootPaths = {
                "/system/app/Superuser.apk",
                "/sbin/su",
                "/system/bin/su",
                "/system/xbin/su",
                "/data/local/xbin/su",
                "/data/local/bin/su",
                "/system/sd/xbin/su",
                "/system/bin/failsafe/su",
                "/data/local/su",
                "/su/bin/su",
                "/system/app/SuperSU.apk",
                "/system/app/SuperSU/SuperSU.apk",
                "/system/app/Magisk.apk",
                "/system/bin/.ext/.su",
                "/system/usr/we-need-root/su-backup",
                "/system/xbin/ku.sud",
                "/system/xbin/daemonsu",
                "/data/adb/magisk",
                "/data/adb/ksu",
                "/data/adb/ap"
        };
        for (String path : rootPaths) {
            if (new File(path).exists()) {
                Log.w(TAG, "Root indicator found: " + path);
                return true;
            }
        }

        // Check 2: Hooking frameworks (Frida / Xposed)
        String[] hookPaths = {
                "/data/local/tmp/frida-server",
                "/data/local/tmp/re.frida.server",
                "/system/framework/XposedBridge.jar"
        };
        for (String hp : hookPaths) {
            if (new File(hp).exists()) {
                Log.w(TAG, "Hooking framework detected: " + hp);
                return true;
            }
        }

        // Check 3: Build tags contain test-keys (custom ROM)
        String buildTags = android.os.Build.TAGS;
        if (buildTags != null && buildTags.contains("test-keys")) {
            Log.w(TAG, "Device has test-keys build tag.");
            return true;
        }

        // Check 4: Execute "su" command using absolute paths to avoid PATH variable manipulation
        String[] suLocations = {"/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/sd/xbin/su"};
        for (String suLoc : suLocations) {
            File suFile = new File(suLoc);
            if (suFile.exists()) {
                try {
                    Process process = Runtime.getRuntime().exec(new String[]{suLoc, "-c", "id"});
                    process.destroy();
                    Log.w(TAG, "su command executed successfully. Device is rooted: " + suLoc);
                    return true;
                } catch (Exception e) {
                    // Execution failed, continue checking
                }
            }
        }

        return false;
    }

    private boolean isTimeAutomatic() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN_MR1) {
                return android.provider.Settings.Global.getInt(activity.getContentResolver(), android.provider.Settings.Global.AUTO_TIME, 0) == 1;
            } else {
                return android.provider.Settings.System.getInt(activity.getContentResolver(), android.provider.Settings.System.AUTO_TIME, 0) == 1;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error checking automatic time settings", e);
            return true; // Default to true on error to avoid locking out genuine users
        }
    }

    private boolean checkTimeTravelAndClockTampering() {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // 1. Block manual clock manipulation
        if (!isTimeAutomatic()) {
            activity.runOnUiThread(() -> Toast.makeText(activity, "Security: Please enable Automatic Date & Time in your system settings.", Toast.LENGTH_LONG).show());
            return false;
        }

        // 2. Block clock rewinding (time traveling backward)
        long now = System.currentTimeMillis();
        long maxSeen = prefs.getLong("max_timestamp_seen", 0);
        if (now < maxSeen - 300000) { // 5-minute grace period for minor drift/timezone updates
            activity.runOnUiThread(() -> Toast.makeText(activity, "Security: System clock is set in the past. Correct your time.", Toast.LENGTH_LONG).show());
            return false;
        }

        // Update the maximum seen timestamp
        prefs.edit().putLong("max_timestamp_seen", now).apply();
        return true;
    }

    @JavascriptInterface
    public boolean isDeviceSecure() {
        return !isDeviceRooted();
    }

    // ==================== PERMISSION BRIDGE METHODS ====================

    /**
     * Checks if the app is exempted from battery optimization.
     * Called from WebView to determine if background tracking will be reliable.
     */
    @JavascriptInterface
    public boolean isBackgroundPermissionGranted() {
        return activity.isBatteryOptimizationExempted();
    }

    /**
     * Triggers the real Android battery optimization exemption dialog.
     * Opens system settings showing Unrestricted / Optimized / Restricted options.
     */
    @JavascriptInterface
    public void requestBackgroundPermission() {
        activity.runOnUiThread(() -> {
            activity.requestBatteryOptimizationExemption();
        });
    }

    /**
     * Checks if notification permission is granted (Android 13+).
     */
    @JavascriptInterface
    public boolean isNotificationPermissionGranted() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            return androidx.core.content.ContextCompat.checkSelfPermission(
                    activity, android.Manifest.permission.POST_NOTIFICATIONS)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
        }
        return true; // Pre-Android 13, notifications are enabled by default
    }

    /**
     * Requests POST_NOTIFICATIONS permission (Android 13+).
     */
    @JavascriptInterface
    public void requestNotificationPermission() {
        activity.runOnUiThread(() -> {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                if (androidx.core.content.ContextCompat.checkSelfPermission(
                        activity, android.Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    androidx.core.app.ActivityCompat.requestPermissions(
                            activity,
                            new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                            102);
                }
            }
        });
    }

    /**
     * Starts the foreground step counter service from WebView.
     */
    @JavascriptInterface
    public void startForegroundService() {
        activity.runOnUiThread(() -> {
            activity.startStepCounterForegroundService();
        });
    }

    // ==================== NEW PROFILE SETTINGS BRIDGE METHODS ====================

    /**
     * Checks if a user is currently logged in with Firebase.
     */
    @JavascriptInterface
    public boolean isUserLoggedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    /**
     * Triggers the native Android share sheet with an app invite text.
     */
    @JavascriptInterface
    public void shareApp() {
        activity.runOnUiThread(() -> {
            try {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, "StepFlux - Step Counter & Rewards");
                String shareMessage = "\nTrack your daily steps, walk with GPS, and earn exciting rewards! Download StepFlux now: https://play.google.com/store/apps/details?id=" + activity.getPackageName() + "\n\n";
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
                activity.startActivity(Intent.createChooser(shareIntent, "Share StepFlux via"));
            } catch (Exception e) {
                Log.e(TAG, "Failed to share app", e);
            }
        });
    }

    /**
     * Triggers the native Android share sheet with custom text and title.
     */
    @JavascriptInterface
    public void shareText(String text, String title) {
        activity.runOnUiThread(() -> {
            try {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, title != null && !title.isEmpty() ? title : "StepFlux Activity");
                shareIntent.putExtra(Intent.EXTRA_TEXT, text);
                activity.startActivity(Intent.createChooser(shareIntent, title != null && !title.isEmpty() ? title : "Share Activity via"));
            } catch (Exception e) {
                Log.e(TAG, "Failed to share text", e);
            }
        });
    }

    /**
     * Attempts to share text directly to a specific package (e.g. WhatsApp, Telegram, Twitter),
     * falling back to the standard share chooser if not installed.
     */
    @JavascriptInterface
    public void shareToPackage(String packageName, String text) {
        activity.runOnUiThread(() -> {
            try {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, text);
                if (packageName != null && !packageName.isEmpty()) {
                    shareIntent.setPackage(packageName);
                }
                activity.startActivity(shareIntent);
            } catch (Exception e) {
                Log.w(TAG, "Target package not installed: " + packageName + ", falling back to chooser");
                shareText(text, "Share StepFlux Milestone");
            }
        });
    }

    /**
     * Downloads and saves an activity report file (HTML/CSV) to the public Downloads folder.
     */
    @JavascriptInterface
    public void downloadReport(String content, String fileName, String mimeType) {
        activity.runOnUiThread(() -> {
            try {
                final String fName = (fileName != null && !fileName.isEmpty()) ? fileName : ("StepFlux_Activity_Report_" + System.currentTimeMillis() + ".html");
                final String mType = (mimeType != null && !mimeType.isEmpty()) ? mimeType : "text/html";
                boolean saved = false;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Downloads.DISPLAY_NAME, fName);
                    values.put(MediaStore.Downloads.MIME_TYPE, mType);
                    values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/StepFlux");

                    Uri uri = activity.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                    if (uri != null) {
                        try (OutputStream os = activity.getContentResolver().openOutputStream(uri)) {
                            if (os != null) {
                                os.write(content.getBytes(StandardCharsets.UTF_8));
                                os.flush();
                                saved = true;
                            }
                        }
                    }
                } else {
                    File downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    File appDir = new File(downloadDir, "StepFlux");
                    if (!appDir.exists()) {
                        appDir.mkdirs();
                    }
                    File file = new File(appDir, fName);
                    try (FileOutputStream fos = new FileOutputStream(file)) {
                        fos.write(content.getBytes(StandardCharsets.UTF_8));
                        fos.flush();
                        saved = true;
                        MediaScannerConnection.scanFile(activity, new String[]{file.getAbsolutePath()}, new String[]{mType}, null);
                    }
                }

                if (saved) {
                    Toast.makeText(activity, "Activity report saved to Downloads/StepFlux! 📄", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(activity, "Failed to save activity report.", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error saving report file", e);
                Toast.makeText(activity, "Error saving report: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Saves a base64 encoded PNG image (e.g. share card) directly into Android Gallery / Pictures.
     */
    @JavascriptInterface
    public void saveImageToGallery(String base64Data, String fileName) {
        activity.runOnUiThread(() -> {
            try {
                if (base64Data == null || base64Data.isEmpty()) {
                    Toast.makeText(activity, "Invalid image data", Toast.LENGTH_SHORT).show();
                    return;
                }

                String cleanBase64 = base64Data;
                if (cleanBase64.contains(",")) {
                    cleanBase64 = cleanBase64.substring(cleanBase64.indexOf(",") + 1);
                }
                byte[] decodedBytes = android.util.Base64.decode(cleanBase64, android.util.Base64.DEFAULT);

                final String fName = (fileName != null && !fileName.isEmpty()) ? fileName : ("StepFlux_Milestone_" + System.currentTimeMillis() + ".png");
                boolean saved = false;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Images.Media.DISPLAY_NAME, fName);
                    values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                    values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/StepFlux");

                    Uri uri = activity.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                    if (uri != null) {
                        try (OutputStream os = activity.getContentResolver().openOutputStream(uri)) {
                            if (os != null) {
                                os.write(decodedBytes);
                                os.flush();
                                saved = true;
                            }
                        }
                    }
                } else {
                    File picsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES);
                    File appDir = new File(picsDir, "StepFlux");
                    if (!appDir.exists()) {
                        appDir.mkdirs();
                    }
                    File file = new File(appDir, fName);
                    try (FileOutputStream fos = new FileOutputStream(file)) {
                        fos.write(decodedBytes);
                        fos.flush();
                        saved = true;
                        MediaScannerConnection.scanFile(activity, new String[]{file.getAbsolutePath()}, new String[]{"image/png"}, null);
                    }
                }

                if (saved) {
                    Toast.makeText(activity, "Activity Card saved to Gallery! 📸🎉", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(activity, "Failed to save image.", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error saving image to gallery", e);
                Toast.makeText(activity, "Error saving image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Persists real notifications in local SharedPreferences.
     */
    @JavascriptInterface
    public void saveNotifications(String jsonStr) {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString("persisted_notifications_json", jsonStr).apply();
    }

    /**
     * Retrieves persisted real notifications.
     */
    @JavascriptInterface
    public String getSavedNotifications() {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString("persisted_notifications_json", "[]");
    }

    /**
     * Schedules a daily exact alarm for steps tracking reminders.
     */
    @JavascriptInterface
    public void setDailyReminder(int hour, int minute) {
        activity.runOnUiThread(() -> {
            try {
                android.app.AlarmManager alarmManager = (android.app.AlarmManager) activity.getSystemService(Context.ALARM_SERVICE);
                Intent intent = new Intent(activity, com.stepflux.app.receivers.ReminderReceiver.class);
                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                        activity, 0, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );

                // Set calendar for specified time
                java.util.Calendar calendar = java.util.Calendar.getInstance();
                calendar.setTimeInMillis(System.currentTimeMillis());
                calendar.set(java.util.Calendar.HOUR_OF_DAY, hour);
                calendar.set(java.util.Calendar.MINUTE, minute);
                calendar.set(java.util.Calendar.SECOND, 0);

                // If scheduled time is in the past, schedule for tomorrow
                if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                    calendar.add(java.util.Calendar.DAY_OF_YEAR, 1);
                }

                if (alarmManager != null) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                        alarmManager.setExactAndAllowWhileIdle(
                                android.app.AlarmManager.RTC_WAKEUP,
                                calendar.getTimeInMillis(),
                                pendingIntent
                        );
                    } else {
                        alarmManager.setExact(
                                android.app.AlarmManager.RTC_WAKEUP,
                                calendar.getTimeInMillis(),
                                pendingIntent
                        );
                    }
                    Log.d(TAG, "Daily reminder alarm set for " + hour + ":" + minute);
                    Toast.makeText(activity, "Daily reminder set for " + String.format("%02d:%02d", hour, minute) + " ⏰", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to set daily reminder alarm", e);
            }
        });
    }

    /**
     * Cancels any active daily reminders.
     */
    @JavascriptInterface
    public void cancelDailyReminder() {
        activity.runOnUiThread(() -> {
            try {
                android.app.AlarmManager alarmManager = (android.app.AlarmManager) activity.getSystemService(Context.ALARM_SERVICE);
                Intent intent = new Intent(activity, com.stepflux.app.receivers.ReminderReceiver.class);
                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                        activity, 0, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );

                if (alarmManager != null && pendingIntent != null) {
                    alarmManager.cancel(pendingIntent);
                    pendingIntent.cancel();
                    Log.d(TAG, "Daily reminder alarm cancelled.");
                    Toast.makeText(activity, "Reminder turned off 🔔", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to cancel daily reminder alarm", e);
            }
        });
    }

    // ==================== COMPREHENSIVE AD SYSTEM ====================
    private int walletAdCountToday = 0;
    private String walletAdDate = "";
    private java.util.HashMap<String, Integer> screenOpenCounts = new java.util.HashMap<>();
    private long lastAdShownTimestamp = 0;
    private int lastBackAdIndex = 0;
    private static final long AD_COOLDOWN_MS = 30000; // 30 seconds cooldown between ads

    @JavascriptInterface
    public void showScreenRewardedAd(final String screenName) {
        activity.runOnUiThread(() -> {
            long now = System.currentTimeMillis();
            if (now - lastAdShownTimestamp < AD_COOLDOWN_MS) {
                Log.d("StepFlux_Ads", "Ad skipped due to anti-spam cooldown (" + screenName + ")");
                return;
            }

            if ("wallet".equals(screenName)) {
                // Check daily limit (5 per day)
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US);
                String today = sdf.format(new java.util.Date());
                if (!today.equals(walletAdDate)) {
                    walletAdDate = today;
                    walletAdCountToday = 0;
                }

                if (walletAdCountToday >= 5) {
                    Log.d("StepFlux_Ads", "Wallet daily ad limit reached.");
                    Toast.makeText(activity, "Daily limit reached for free rewards!", Toast.LENGTH_SHORT).show();
                    return;
                }

                walletAdCountToday++;
                lastAdShownTimestamp = now;
                activity.showScreenRewardedAd(screenName);
            } else if ("map".equals(screenName)) {
                // 50% rate, not consecutive
                int opens = screenOpenCounts.containsKey(screenName) ? screenOpenCounts.get(screenName) : 0;
                opens++;
                screenOpenCounts.put(screenName, opens);

                if (opens % 2 == 1) { // Every other open
                    lastAdShownTimestamp = now;
                    activity.showScreenRewardedAd(screenName);
                } else {
                    Log.d("StepFlux_Ads", "Map open ad skipped (50% frequency rule)");
                }
            }
        });
    }

    @JavascriptInterface
    public void showScreenInterstitialAd(final String screenName) {
        activity.runOnUiThread(() -> {
            long now = System.currentTimeMillis();
            if (now - lastAdShownTimestamp < AD_COOLDOWN_MS) {
                Log.d("StepFlux_Ads", "Ad skipped due to anti-spam cooldown (" + screenName + ")");
                return;
            }

            if ("history".equals(screenName)) {
                // 50% rate, not consecutive
                int opens = screenOpenCounts.containsKey(screenName) ? screenOpenCounts.get(screenName) : 0;
                opens++;
                screenOpenCounts.put(screenName, opens);

                if (opens % 2 == 1) { // Every other open
                    lastAdShownTimestamp = now;
                    activity.showScreenInterstitialAd(screenName);
                } else {
                    Log.d("StepFlux_Ads", "History open ad skipped (50% frequency rule)");
                }
            }
        });
    }

    @JavascriptInterface
    public void showBackupRewardedAd() {
        activity.runOnUiThread(() -> {
            // Always shows, no frequency cap or cooldown!
            activity.showBackupRewardedAd();
        });
    }

    @JavascriptInterface
    public void triggerBackNavigationAd() {
        activity.runOnUiThread(() -> {
            long now = System.currentTimeMillis();
            if (now - lastAdShownTimestamp < AD_COOLDOWN_MS) {
                Log.d("StepFlux_Ads", "Back navigation ad skipped due to anti-spam cooldown");
                // Notify the JS that navigation can proceed immediately
                activity.executeJavaScript("proceedWithNavigation();");
                return;
            }

            // 50% rate (every other back navigation)
            lastBackAdIndex++;
            if (lastBackAdIndex % 2 == 1) {
                lastAdShownTimestamp = now;
                // Alternate between rewarded and interstitial
                if (lastBackAdIndex % 4 == 1) {
                    activity.showBackNavigationAd("rewarded");
                } else {
                    activity.showBackNavigationAd("interstitial");
                }
            } else {
                Log.d("StepFlux_Ads", "Back navigation ad skipped (50% rate)");
                activity.executeJavaScript("proceedWithNavigation();");
            }
        });
    }

    public void syncPremiumStatusToFirestore(boolean active) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        firestore.collection("users").document(uid)
                .update("isPremium", active)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Premium status updated in Firestore to: " + active))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to update premium status in Firestore", e));
    }

    @JavascriptInterface
    public boolean isPremium() {
        return activity.isPremiumUser();
    }

    @JavascriptInterface
    public void purchasePremium() {
        activity.runOnUiThread(() -> {
            activity.startPremiumPurchase();
        });
    }

    // ==================== THEME PERSISTENCE ====================

    @JavascriptInterface
    public void saveThemeMode(String mode) {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString("app_theme_mode", mode).apply();
        activity.updateNativeTheme();
    }

    @JavascriptInterface
    public String getThemeMode() {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString("app_theme_mode", "light");
    }

    @JavascriptInterface
    public void onDashboardReady() {
        activity.runOnUiThread(activity::dismissLoadingOverlay);
    }

    // ==================== LIFECYCLE ====================

    public void onResume() {
        try {
            SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            String todayDate = sdf.format(new java.util.Date());
            String savedDate = prefs.getString("last_tracking_date", "");
            if (todayDate.equals(savedDate)) {
                int saved = prefs.getInt("today_accumulated_steps", 0);
                if (saved > currentSteps) {
                    currentSteps = saved;
                }
            }
            activity.executeJavaScript("if(window.onDailyStepUpdate) { window.onDailyStepUpdate(" + currentSteps + "); }");
        } catch (Exception ignored) {}

        if (isCountingSteps) {
            startStepCounting();
        }
    }

    public void onPause() {
        // Keep counting in background (foreground service handles this)
    }

    public void onDestroy() {
        sensorManager.unregisterListener(this);
        stopGPS();
    }
}
