package com.stepflux.app;

import android.graphics.Color;
import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import android.widget.FrameLayout;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.PendingPurchasesParams;
import java.util.ArrayList;
import java.util.List;

import com.stepflux.app.bridge.WebAppInterface;

/**
 * Main Activity - Hosts WebView with all StepFlux HTML screens.
 * Bridges native Android features (GPS, Pedometer, Firebase Auth)
 * to the web UI via JavaScript interfaces.
 */
public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private WebAppInterface webAppInterface;
    private static final String TAG = "StepFlux_Main";

    // Toggle to switch between test ads and real production ads (Set to false
    // before building release APK)
    private static final boolean USE_TEST_ADS = true;

    // Google AdMob Integration - Real vs Test Ad Unit IDs
    private RewardedAd rewardedAd;
    private static final String AD_UNIT_ID = USE_TEST_ADS
            ? "ca-app-pub-3940256099942544/5224354917" // Test Rewarded
            : "ca-app-pub-6125285571222577/8447562730"; // Real Rewarded

    private InterstitialAd interstitialAd;
    private static final String INTERSTITIAL_AD_UNIT_ID = USE_TEST_ADS
            ? "ca-app-pub-3940256099942544/1033173712" // Test Interstitial
            : "ca-app-pub-6125285571222577/6629872582"; // Real Interstitial

    private AdView adView;
    private static final String BANNER_AD_UNIT_ID = USE_TEST_ADS
            ? "ca-app-pub-3940256099942544/6300978111" // Test Banner
            : "ca-app-pub-6125285571222577/8681320855"; // Real Banner

    private Handler adHandler = new Handler(Looper.getMainLooper());
    private static final long AD_INTERVAL_MS = 360000; // Trigger ad every 6 minutes (between 5 and 7)

    // Google Play Billing
    private BillingClient billingClient;
    private boolean isPremium = false;
    private boolean isAdLoadedOnStartup = false;
    private static final String PREMIUM_PRODUCT_ID = "premium_99";
    private static final String GOOGLE_PLAY_PUBLIC_KEY = "YOUR_PLAY_CONSOLE_BASE64_PUBLIC_KEY";

    private final PurchasesUpdatedListener purchasesUpdatedListener = new PurchasesUpdatedListener() {
        @Override
        public void onPurchasesUpdated(@NonNull BillingResult billingResult, List<Purchase> purchases) {
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
                for (Purchase purchase : purchases) {
                    handlePurchase(purchase);
                }
            } else if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.USER_CANCELED) {
                Log.d("StepFlux_Billing", "User cancelled premium purchase flow.");
            } else {
                Log.e("StepFlux_Billing", "Purchase error: " + billingResult.getDebugMessage());
            }
        }
    };



    private final Runnable adRunnable = new Runnable() {
        @Override
        public void run() {
            if (isPremium) {
                Log.d("StepFlux_Ads", "User is premium. Skipping periodic interstitial ad.");
                adHandler.postDelayed(this, AD_INTERVAL_MS);
                return;
            }
            Log.d("StepFlux_Ads", "Periodic ad interval triggered. Showing interstitial (no coin reward).");
            showInterstitialAd();
            // Schedule next periodic ad check
            adHandler.postDelayed(this, AD_INTERVAL_MS);
        }
    };

    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final int REQUEST_BATTERY_OPTIMIZATION = 101;
    private boolean hasPendingBatteryCheck = false;

    private String[] getRequiredPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACTIVITY_RECOGNITION,
                    Manifest.permission.POST_NOTIFICATIONS
            };
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACTIVITY_RECOGNITION
            };
        } else {
            return new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            };
        }
    }



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Full screen immersive - hide status bar for premium feel
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);

        setContentView(R.layout.activity_main);

        // Initialize Firebase App Check — blocks fake/unauthorized clients
        FirebaseAppCheck firebaseAppCheck = FirebaseAppCheck.getInstance();
        firebaseAppCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance());
        Log.d("StepFlux", "Firebase App Check initialized with Play Integrity.");

        // Load premium cache first
        SharedPreferences prefs = getSharedPreferences("StepFluxPrefs", MODE_PRIVATE);
        isPremium = prefs.getBoolean("is_premium_user", false);

        // Connect to Google Play Billing to check/verify latest status
        initBillingClient();

        // Adjust adViewContainer top padding to account for the status bar when FLAG_LAYOUT_NO_LIMITS is used
        final View adViewContainer = findViewById(R.id.adViewContainer);
        if (adViewContainer != null) {
            if (isPremium) {
                adViewContainer.setVisibility(View.GONE);
            }
            int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
            int statusBarHeight = 0;
            if (resourceId > 0) {
                statusBarHeight = getResources().getDimensionPixelSize(resourceId);
            }
            if (statusBarHeight > 0) {
                adViewContainer.setPadding(
                        adViewContainer.getPaddingLeft(),
                        statusBarHeight,
                        adViewContainer.getPaddingRight(),
                        0
                );
                Log.d("StepFlux", "Adjusted adViewContainer top padding: " + statusBarHeight + "px");
            }
        }

        // Apply native theme matching Web theme
        updateNativeTheme();

        // Safety fallback to dismiss overlay after 3 seconds in case JS callback fails
        new Handler(Looper.getMainLooper()).postDelayed(this::dismissLoadingOverlay, 3000);

        webView = findViewById(R.id.webView);
        setupWebView();
        requestPermissions();
        initGoogleSignIn();
        initAdMob();

        // Always load the dashboard first. Users can sign-in/backup later from profile page.
        webView.loadUrl("file:///android_asset/stepflux_dashboard/code.html");
    }

    private void initAdMob() {
        if (isAdLoadedOnStartup) return;
        isAdLoadedOnStartup = true;
        try {
            MobileAds.initialize(this, initializationStatus -> {
                Log.d("StepFlux_Ads", "AdMob SDK Initialized in MainActivity.");
                runOnUiThread(() -> {
                    loadInterstitialAd();
                    loadRewardedAd();
                    loadBannerAd();
                });
            });
        } catch (Exception e) {
            Log.e("StepFlux_Ads", "Failed to initialize MobileAds in MainActivity", e);
        }
    }

    public void dismissLoadingOverlay() {
        runOnUiThread(() -> {
            final View overlay = findViewById(R.id.loadingOverlay);
            if (overlay != null && overlay.getVisibility() == View.VISIBLE) {
                overlay.animate()
                        .alpha(0f)
                        .setDuration(400)
                        .withEndAction(() -> {
                            overlay.setVisibility(View.GONE);
                            Log.d("StepFlux", "loadingOverlay dismissed successfully.");
                        })
                        .start();
            }

            // Initialize AdMob and load ads only after the dashboard is fully rendered.
            // This defers heavy network/thread loads and ensures startup is buttery smooth.
            if (!isAdLoadedOnStartup) {
                isAdLoadedOnStartup = true;
                try {
                    MobileAds.initialize(this, initializationStatus -> {
                        Log.d("StepFlux_Ads", "AdMob SDK Initialized in MainActivity.");
                        runOnUiThread(() -> {
                            loadInterstitialAd();
                            loadRewardedAd();
                            loadBannerAd();
                        });
                    });
                } catch (Exception e) {
                    Log.e("StepFlux_Ads", "Failed to initialize MobileAds in MainActivity", e);
                }
            }
        });
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings settings = webView.getSettings();

        // Enable JavaScript
        settings.setJavaScriptEnabled(true);

        // Enable DOM storage for Tailwind and local storage
        settings.setDomStorageEnabled(true);

        // Enable file access for loading local assets
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);

        // Performance & Map Cache optimizations
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setDatabaseEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setRenderPriority(WebSettings.RenderPriority.HIGH);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setUserAgentString(
                "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Mobile Safari/537.36 StepFluxApp/1.0");

        // Enable viewport meta tag support
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);

        // Disable zoom (app-like feel)
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        // Create and add JavaScript interface bridge
        webAppInterface = new WebAppInterface(this);
        webView.addJavascriptInterface(webAppInterface, "StepFlux");

        // Handle navigation within WebView
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();

                // Keep all local file navigation inside WebView
                if (url.startsWith("file:///")) {
                    return false; // let WebView handle it
                }

                // External URLs (CDN scripts, fonts) - allow loading
                return false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // Inject native bridge status after page load
                view.evaluateJavascript(
                        "window.isNativeApp = true; " +
                                "console.log('StepFlux Native Bridge Active'); " +
                // Trigger map re-invalidation after page is fully loaded
                                "setTimeout(function() { if (window.map) { map.invalidateSize(); } }, 500);",
                        null);
            }
        });

        // Enable Chrome debugging only in debug builds
        if (BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        webView.setWebChromeClient(new WebChromeClient());

        // Set background to match app theme
        webView.setBackgroundColor(0xFF0E131D);
    }

    private void requestPermissions() {
        if (!hasAllPermissions()) {
            ActivityCompat.requestPermissions(this, getRequiredPermissions(), PERMISSION_REQUEST_CODE);
        } else {
            // All runtime permissions granted, proceed to battery optimization
            onRuntimePermissionsGranted();
        }
    }

    private boolean hasAllPermissions() {
        for (String permission : getRequiredPermissions()) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    /**
     * Called after all runtime permissions are granted.
     * Chains to battery optimization exemption request.
     */
    private void onRuntimePermissionsGranted() {
        webAppInterface.startStepCounting();
        // Next step: Request battery optimization exemption
        requestBatteryOptimizationExemption();
    }

    /**
     * Requests battery optimization exemption using the REAL Android system dialog.
     * This opens the actual Android settings showing:
     * - "Allow app to always run in background?" with Allow/Deny buttons
     * - Or the Unrestricted / Optimized / Restricted battery options
     */
    public void requestBatteryOptimizationExemption() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                // Show explanation dialog first, then open real Android settings
                new android.app.AlertDialog.Builder(this)
                        .setTitle("Background Tracking")
                        .setMessage("StepFlux needs to run in the background to accurately count your steps and track walks.\n\nPlease select \"Unrestricted\" or tap \"Allow\" on the next screen to enable background activity.")
                        .setPositiveButton("Go to Settings", (dialog, which) -> {
                            try {
                                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                                intent.setData(Uri.parse("package:" + getPackageName()));
                                hasPendingBatteryCheck = true;
                                startActivity(intent);
                            } catch (Exception e) {
                                Log.e("StepFlux", "Failed to open battery optimization settings", e);
                                // Fallback: open general battery settings
                                try {
                                    Intent fallbackIntent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                                    hasPendingBatteryCheck = true;
                                    startActivity(fallbackIntent);
                                } catch (Exception e2) {
                                    Log.e("StepFlux", "Failed to open battery settings fallback", e2);
                                    startStepCounterForegroundService();
                                }
                            }
                        })
                        .setNegativeButton("Skip", (dialog, which) -> {
                            dialog.dismiss();
                            // Start service anyway, but battery optimization may kill it
                            startStepCounterForegroundService();
                        })
                        .setCancelable(false)
                        .show();
            } else {
                // Already exempted, start service
                Log.d("StepFlux", "Battery optimization already exempted.");
                startStepCounterForegroundService();
            }
        } else {
            // Pre-Marshmallow, no battery optimization restrictions
            startStepCounterForegroundService();
        }
    }

    /**
     * Checks if battery optimization is exempted for this app.
     */
    public boolean isBatteryOptimizationExempted() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        }
        return true; // Pre-Marshmallow doesn't have this restriction
    }

    /**
     * Starts the StepCounterService as a foreground service.
     * This creates the persistent notification showing step count.
     */
    public void startStepCounterForegroundService() {
        try {
            Intent serviceIntent = new Intent(this, com.stepflux.app.services.StepCounterService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
            Log.d("StepFlux", "StepCounterService started as foreground service.");
        } catch (Exception e) {
            Log.e("StepFlux", "Failed to start StepCounterService", e);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                onRuntimePermissionsGranted();
            } else {
                // Some permissions denied — still try to proceed with what we have
                Toast.makeText(this,
                        "Some permissions were denied. Step tracking may be limited.",
                        Toast.LENGTH_LONG).show();
                // Still start step counting and service with available permissions
                webAppInterface.startStepCounting();
                startStepCounterForegroundService();
            }
        }
    }

    @Override
    public void onBackPressed() {
        // Handle back button - go back in WebView history
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webAppInterface != null) {
            webAppInterface.onResume();
        }
        // Re-inject bridge status and trigger map re-invalidation after returning from
        // background
        if (webView != null) {
            webView.evaluateJavascript(
                    "window.isNativeApp = true; " +
                            "if (window.onResumeFromNative) { window.onResumeFromNative(); }",
                    null);
        }
        if (adView != null) {
            adView.resume();
        }
        startAdTimer();

        // When returning from battery optimization settings, check if user exempted the app
        if (hasPendingBatteryCheck) {
            hasPendingBatteryCheck = false;
            if (isBatteryOptimizationExempted()) {
                Toast.makeText(this, "Background tracking enabled! ✅", Toast.LENGTH_SHORT).show();
                Log.d("StepFlux", "Battery optimization exempted after returning from settings.");
            } else {
                Toast.makeText(this, "Background tracking may be limited by battery optimization.", Toast.LENGTH_LONG).show();
                Log.d("StepFlux", "User did not exempt battery optimization.");
            }
            // Start foreground service regardless
            startStepCounterForegroundService();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webAppInterface != null) {
            webAppInterface.onPause();
        }
        if (adView != null) {
            adView.pause();
        }
        stopAdTimer();
    }

    @Override
    protected void onDestroy() {
        if (adView != null) {
            adView.destroy();
        }
        if (webView != null) {
            webView.destroy();
        }
        if (webAppInterface != null) {
            webAppInterface.onDestroy();
        }
        super.onDestroy();
    }

    /**
     * Called from WebAppInterface when Firebase Auth completes.
     * Navigates WebView to the dashboard.
     */
    public void navigateToDashboard() {
        runOnUiThread(() -> {
            webView.loadUrl("file:///android_asset/stepflux_dashboard/code.html");
        });
    }

    /**
     * Execute JavaScript in the WebView from native code.
     */
    public void executeJavaScript(String script) {
        runOnUiThread(() -> {
            webView.evaluateJavascript(script, null);
        });
    }

    // ==================== GOOGLE SIGN IN & PHONE AUTH ====================

    private static final int RC_SIGN_IN = 9001;
    private static final int RC_CHOOSE_PHOTO = 9002;
    private GoogleSignInClient googleSignInClient;

    private void initGoogleSignIn() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken("509056511257-rb2hhqej0h17nv4jho954uih53mau7r7.apps.googleusercontent.com")
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);
    }

    public void startGoogleSignIn() {
        Intent signInIntent = googleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    public void signOutFromGoogleAndFirebase() {
        // Sign out from Firebase Auth
        com.google.firebase.auth.FirebaseAuth.getInstance().signOut();

        // Run JavaScript to completely wipe localStorage and sessionStorage in the
        // WebView for data isolation
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript(
                        "localStorage.clear(); sessionStorage.clear(); console.log('Isolated user data cache cleared!');",
                        null);
            }
        });

        // Sign out from Google Client to reset account chooser screen
        if (googleSignInClient != null) {
            googleSignInClient.signOut()
                    .addOnCompleteListener(this, task -> {
                        Toast.makeText(MainActivity.this, "Logged out successfully", Toast.LENGTH_SHORT).show();
                        // Load main dashboard as guest
                        webView.loadUrl("file:///android_asset/stepflux_dashboard/code.html");
                    });
        } else {
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
            webView.loadUrl("file:///android_asset/stepflux_dashboard/code.html");
        }
    }

    /**
     * DPDP Act 2023 & Google Play Compliance:
     * Permanently delete user account, Firestore profile document, SharedPreferences,
     * and isolated WebView storage.
     */
    public void deleteUserAccountAndData() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String uid = currentUser != null ? currentUser.getUid() : null;

        // 1. Delete user profile record in Firestore if authenticated
        if (uid != null) {
            try {
                FirebaseFirestore.getInstance().collection("users").document(uid).delete()
                        .addOnSuccessListener(aVoid -> Log.d(TAG, "DPDP Compliance: User Firestore record erased."))
                        .addOnFailureListener(e -> Log.e(TAG, "Failed to erase user Firestore record", e));
            } catch (Exception e) {
                Log.e(TAG, "Error initiating Firestore user document deletion", e);
            }
        }

        // 2. Wipe native SharedPreferences completely
        SharedPreferences prefs = getSharedPreferences("StepFluxPrefs", MODE_PRIVATE);
        prefs.edit().clear().apply();

        // 3. Wipe isolated WebView client storage
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript(
                        "localStorage.clear(); sessionStorage.clear(); console.log('All local user data erased under DPDP.');",
                        null);
            }
        });

        // 4. Delete Firebase Auth account and revoke Google OAuth tokens
        if (currentUser != null) {
            currentUser.delete().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Log.d(TAG, "FirebaseAuth user account deleted successfully.");
                } else {
                    Log.w(TAG, "FirebaseAuth user delete fallback signout: " + task.getException());
                    FirebaseAuth.getInstance().signOut();
                }

                if (googleSignInClient != null) {
                    googleSignInClient.revokeAccess().addOnCompleteListener(revokeTask -> {
                        googleSignInClient.signOut().addOnCompleteListener(outTask -> {
                            Toast.makeText(MainActivity.this, "Account and personal data permanently deleted.", Toast.LENGTH_LONG).show();
                            webView.loadUrl("file:///android_asset/stepflux_onboarding_login/code.html");
                        });
                    });
                } else {
                    Toast.makeText(MainActivity.this, "Account and personal data permanently deleted.", Toast.LENGTH_LONG).show();
                    webView.loadUrl("file:///android_asset/stepflux_onboarding_login/code.html");
                }
            });
        } else {
            if (googleSignInClient != null) {
                googleSignInClient.signOut();
            }
            Toast.makeText(MainActivity.this, "All cached data erased.", Toast.LENGTH_SHORT).show();
            webView.loadUrl("file:///android_asset/stepflux_onboarding_login/code.html");
        }
    }



    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null) {
                    firebaseAuthWithGoogle(account.getIdToken());
                }
            } catch (ApiException e) {
                android.util.Log.w("MainActivity", "Google sign in failed", e);
                Toast.makeText(this, "Google Sign-In Cancelled / Failed", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == RC_CHOOSE_PHOTO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            handleProfileImageResult(data.getData());
        }
    }

    public void openImageChooser() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, RC_CHOOSE_PHOTO);
    }

    private void handleProfileImageResult(android.net.Uri imageUri) {
        try {
            android.graphics.Bitmap bitmap = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
            if (bitmap != null) {
                int width = bitmap.getWidth();
                int height = bitmap.getHeight();
                float maxRatio = 200.0f / Math.max(width, height);
                if (maxRatio < 1.0f) {
                    int dstWidth = Math.round(width * maxRatio);
                    int dstHeight = Math.round(height * maxRatio);
                    bitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, dstWidth, dstHeight, true);
                }
                
                java.io.ByteArrayOutputStream outputStream = new java.io.ByteArrayOutputStream();
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, outputStream);
                byte[] bytes = outputStream.toByteArray();
                String base64Str = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP);
                
                if (webAppInterface != null) {
                    webAppInterface.saveCustomProfilePicture(base64Str);
                }
                
                executeJavaScript("if (window.loadUserProfile) { window.loadUserProfile(); }");
                Toast.makeText(this, "Profile picture updated! 📸", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e("MainActivity", "Failed to handle profile image result", e);
            Toast.makeText(this, "Failed to load image. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(MainActivity.this, "Google Login Successful! 🎉", Toast.LENGTH_SHORT).show();
                        if (webAppInterface != null) {
                            webAppInterface.syncUserSession();
                        }
                        navigateToDashboard();
                    } else {
                        Toast.makeText(MainActivity.this, "Firebase Authentication Failed.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ==================== Google AdMob Implementation ====================

    public void loadRewardedAd() {
        AdRequest adRequest = new AdRequest.Builder().build();
        RewardedAd.load(this, AD_UNIT_ID, adRequest, new RewardedAdLoadCallback() {
            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                super.onAdFailedToLoad(loadAdError);
                rewardedAd = null;
                Log.d("StepFlux_Ads", "Rewarded ad failed to load: " + loadAdError.getMessage());
            }

            @Override
            public void onAdLoaded(@NonNull RewardedAd ad) {
                super.onAdLoaded(ad);
                rewardedAd = ad;
                Log.d("StepFlux_Ads", "Rewarded ad loaded successfully.");
            }
        });
    }

    public void showRewardedAd() {
        if (rewardedAd != null) {
            runOnUiThread(() -> {
                rewardedAd.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.d("StepFlux_Ads", "Free reward ad dismissed.");
                        rewardedAd = null;
                        loadRewardedAd();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.e("StepFlux_Ads", "Free reward ad failed to show: " + adError.getMessage());
                        rewardedAd = null;
                        loadRewardedAd();
                    }
                });

                rewardedAd.show(MainActivity.this, rewardItem -> {
                    double rewardAmount = 5.0; // 5.0 SFX Coins — ONLY given for user-initiated Free Ad Reward
                    Log.d("StepFlux_Ads", "User clicked Free Ad Reward WATCH button. Rewarding: " + rewardAmount);
                    if (webAppInterface != null) {
                        webAppInterface.addEarningWithTitle(rewardAmount, "Free Ad Reward");
                        Toast.makeText(MainActivity.this, "Free Ad Reward Claimed! +5.0 SFX! 💰", Toast.LENGTH_LONG)
                                .show();

                        // Force refresh the frontend dashboards & wallets
                        webView.evaluateJavascript("if(window.syncProfileData) { window.syncProfileData(); }", null);
                        webView.evaluateJavascript("if(window.loadWalletData) { window.loadWalletData(); }", null);
                    }
                });
            });
        } else {
            Log.d("StepFlux_Ads", "Rewarded ad was not ready yet. Preloading now.");
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Ad is loading, please try again in a few seconds... ⏳", Toast.LENGTH_SHORT).show());
            loadRewardedAd();
        }
    }

    public void showRewardedAdForMultiplier() {
        if (rewardedAd != null) {
            runOnUiThread(() -> {
                rewardedAd.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.d("StepFlux_Ads", "Multiplier rewarded ad dismissed.");
                        rewardedAd = null;
                        loadRewardedAd();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.e("StepFlux_Ads", "Multiplier rewarded ad failed to show: " + adError.getMessage());
                        rewardedAd = null;
                        loadRewardedAd();
                    }
                });

                rewardedAd.show(MainActivity.this, rewardItem -> {
                    Log.d("StepFlux_Ads", "User watched multiplier ad successfully.");
                    if (webAppInterface != null) {
                        webAppInterface.setSessionMultiplier(2.0);
                        Toast.makeText(MainActivity.this, "2X Earnings Activated! 🚀", Toast.LENGTH_LONG).show();
                        webView.evaluateJavascript("if (window.onMultiplierAdCompleted) { window.onMultiplierAdCompleted(2.0); }", null);
                    }
                });
            });
        } else {
            Log.d("StepFlux_Ads", "Rewarded ad not ready for multiplier. Preloading.");
            loadRewardedAd();
            Toast.makeText(MainActivity.this, "Ad not ready yet. Please try again in a few seconds.", Toast.LENGTH_SHORT).show();
        }
    }

    public void showScreenRewardedAd(final String screenName) {
        if (isPremium) {
            Log.d("StepFlux_Ads", "User is premium. Skipping screen rewarded ad for: " + screenName);
            return;
        }
        if (rewardedAd != null) {
            runOnUiThread(() -> {
                rewardedAd.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.d("StepFlux_Ads", "Screen rewarded ad dismissed: " + screenName);
                        rewardedAd = null;
                        loadRewardedAd();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.e("StepFlux_Ads", "Screen rewarded ad failed to show: " + adError.getMessage());
                        rewardedAd = null;
                        loadRewardedAd();
                    }
                });
                
                rewardedAd.show(MainActivity.this, rewardItem -> {
                    // NO coin reward for screen transition ads — revenue only
                    Log.d("StepFlux_Ads", "User watched screen rewarded ad (" + screenName + "). No coin reward (revenue only).");
                });
            });
        } else {
            Log.d("StepFlux_Ads", "Rewarded ad was not ready yet. Preloading now.");
            loadRewardedAd();
        }
    }

    public void showScreenInterstitialAd(final String screenName) {
        if (isPremium) {
            Log.d("StepFlux_Ads", "User is premium. Skipping screen interstitial ad for: " + screenName);
            return;
        }
        if (interstitialAd != null) {
            runOnUiThread(() -> {
                interstitialAd.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.d("StepFlux_Ads", "Screen interstitial ad dismissed: " + screenName);
                        interstitialAd = null;
                        loadInterstitialAd();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.e("StepFlux_Ads", "Screen interstitial ad failed to show: " + adError.getMessage());
                        interstitialAd = null;
                        loadInterstitialAd();
                    }
                });
                
                interstitialAd.show(MainActivity.this);
            });
        } else {
            Log.d("StepFlux_Ads", "Interstitial ad was not ready yet. Preloading now.");
            loadInterstitialAd();
        }
    }

    public void showBackupRewardedAd() {
        if (isPremium) {
            Log.d("StepFlux_Ads", "User is premium. Skipping backup ad.");
            webView.evaluateJavascript("if (window.onBackupAdCompleted) { window.onBackupAdCompleted(); }", null);
            return;
        }
        if (rewardedAd != null) {
            runOnUiThread(() -> {
                rewardedAd.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.d("StepFlux_Ads", "Backup rewarded ad dismissed.");
                        rewardedAd = null;
                        loadRewardedAd();
                        webView.evaluateJavascript("if (window.onBackupAdCompleted) { window.onBackupAdCompleted(); }", null);
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.e("StepFlux_Ads", "Backup rewarded ad failed to show: " + adError.getMessage());
                        rewardedAd = null;
                        loadRewardedAd();
                        webView.evaluateJavascript("if (window.onBackupAdCompleted) { window.onBackupAdCompleted(); }", null);
                    }
                });
                
                rewardedAd.show(MainActivity.this, rewardItem -> {
                    // NO coin reward for backup ads — revenue only
                    Log.d("StepFlux_Ads", "User watched backup rewarded ad. No coin reward (revenue only).");
                });
            });
        } else {
            Log.d("StepFlux_Ads", "Backup rewarded ad was not ready yet. Preloading and proceeding anyway.");
            loadRewardedAd();
            webView.evaluateJavascript("if (window.onBackupAdCompleted) { window.onBackupAdCompleted(); }", null);
        }
    }

    public void showBackNavigationAd(final String type) {
        if (isPremium) {
            Log.d("StepFlux_Ads", "User is premium. Skipping back navigation ad.");
            webView.evaluateJavascript("proceedWithNavigation();", null);
            return;
        }
        if ("rewarded".equals(type) && rewardedAd != null) {
            runOnUiThread(() -> {
                rewardedAd.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.d("StepFlux_Ads", "Back navigation rewarded ad dismissed.");
                        rewardedAd = null;
                        loadRewardedAd();
                        webView.evaluateJavascript("proceedWithNavigation();", null);
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.e("StepFlux_Ads", "Back navigation rewarded ad failed to show: " + adError.getMessage());
                        rewardedAd = null;
                        loadRewardedAd();
                        webView.evaluateJavascript("proceedWithNavigation();", null);
                    }
                });
                
                rewardedAd.show(MainActivity.this, rewardItem -> {
                    // NO coin reward for back navigation ads — revenue only
                    Log.d("StepFlux_Ads", "User watched back navigation rewarded ad. No coin reward (revenue only).");
                });
            });
        } else if ("interstitial".equals(type) && interstitialAd != null) {
            runOnUiThread(() -> {
                interstitialAd.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        Log.d("StepFlux_Ads", "Back navigation interstitial ad dismissed.");
                        interstitialAd = null;
                        loadInterstitialAd();
                        webView.evaluateJavascript("proceedWithNavigation();", null);
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        Log.e("StepFlux_Ads", "Back navigation interstitial ad failed to show: " + adError.getMessage());
                        interstitialAd = null;
                        loadInterstitialAd();
                        webView.evaluateJavascript("proceedWithNavigation();", null);
                    }
                });
                
                interstitialAd.show(MainActivity.this);
            });
        } else {
            Log.d("StepFlux_Ads", "Back navigation ad not ready yet (" + type + "). Preloading and proceeding.");
            if ("rewarded".equals(type)) {
                loadRewardedAd();
            } else {
                loadInterstitialAd();
            }
            webView.evaluateJavascript("proceedWithNavigation();", null);
        }
    }

    private void startAdTimer() {
        stopAdTimer();
        // Pre-load ads so they are ready when timer triggers
        loadRewardedAd();
        if (!isPremium) {
            loadInterstitialAd();
            // Schedule first check after 6 minutes
            adHandler.postDelayed(adRunnable, AD_INTERVAL_MS);
            Log.d("StepFlux_Ads", "Periodic interstitial ad timer started (no coin rewards).");
        } else {
            Log.d("StepFlux_Ads", "User is premium. Skipping interstitial preloading and timer.");
        }
    }

    private void stopAdTimer() {
        adHandler.removeCallbacks(adRunnable);
        Log.d("StepFlux_Ads", "Periodic rewarded ad timer stopped.");
    }

    public void loadInterstitialAd() {
        AdRequest adRequest = new AdRequest.Builder().build();
        InterstitialAd.load(this, INTERSTITIAL_AD_UNIT_ID, adRequest, new InterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull InterstitialAd ad) {
                super.onAdLoaded(ad);
                interstitialAd = ad;
                Log.d("StepFlux_Ads", "Interstitial ad loaded successfully.");
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                super.onAdFailedToLoad(loadAdError);
                interstitialAd = null;
                Log.d("StepFlux_Ads", "Interstitial ad failed to load: " + loadAdError.getMessage());
            }
        });
    }

    public void showInterstitialAd() {
        if (isPremium) return;
        if (interstitialAd != null) {
            runOnUiThread(() -> {
                interstitialAd.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent();
                        interstitialAd = null;
                        loadInterstitialAd();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                        super.onAdFailedToShowFullScreenContent(adError);
                        interstitialAd = null;
                        loadInterstitialAd();
                    }
                });
                interstitialAd.show(MainActivity.this);
            });
        } else {
            Log.d("StepFlux_Ads", "Interstitial ad not ready yet. Preloading now.");
            loadInterstitialAd();
        }
    }

    private void loadBannerAd() {
        if (isPremium) return;
        FrameLayout container = findViewById(R.id.adViewContainer);
        if (container == null)
            return;

        adView = new AdView(this);
        adView.setAdUnitId(BANNER_AD_UNIT_ID);
        adView.setAdSize(AdSize.BANNER);

        // Add AdListener for detailed loading diagnostics
        adView.setAdListener(new com.google.android.gms.ads.AdListener() {
            @Override
            public void onAdLoaded() {
                super.onAdLoaded();
                Log.d("StepFlux_Ads", "Banner ad loaded successfully.");
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError adError) {
                super.onAdFailedToLoad(adError);
                Log.e("StepFlux_Ads", "Banner ad failed to load: " + adError.getMessage() + " (Code: " + adError.getCode() + ")");
            }
        });

        container.removeAllViews();
        container.addView(adView);

        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);
        Log.d("StepFlux_Ads", "Banner Ad loading initiated.");
    }

    // ==================== Google Play Billing & Premium Setup ====================

    private void initBillingClient() {
        PendingPurchasesParams pendingPurchasesParams = PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build();

        billingClient = BillingClient.newBuilder(this)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases(pendingPurchasesParams)
                .build();

        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(@NonNull BillingResult billingResult) {
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    Log.d("StepFlux_Billing", "Billing client setup successful.");
                    restorePurchases();
                } else {
                    Log.e("StepFlux_Billing", "Billing setup failed: " + billingResult.getDebugMessage());
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
                Log.d("StepFlux_Billing", "Billing service disconnected. Reconnecting...");
            }
        });
    }

    public void restorePurchases() {
        if (billingClient == null || !billingClient.isReady()) {
            return;
        }

        billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                (billingResult, list) -> {
                    if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && list != null) {
                        boolean premiumFound = false;
                        for (Purchase purchase : list) {
                            if (!purchase.getProducts().isEmpty() && PREMIUM_PRODUCT_ID.equals(purchase.getProducts().get(0))
                                    && purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
                                premiumFound = true;
                                handlePurchase(purchase);
                            }
                        }
                        if (!premiumFound) {
                            setPremiumActive(false);
                        }
                    }
                }
        );
    }

    private void handlePurchase(Purchase purchase) {
        if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
            // Cryptographic signature verification
            if (!GOOGLE_PLAY_PUBLIC_KEY.equals("YOUR_PLAY_CONSOLE_BASE64_PUBLIC_KEY")) {
                if (!com.stepflux.app.util.Security.verifyPurchase(GOOGLE_PLAY_PUBLIC_KEY, purchase.getOriginalJson(), purchase.getSignature())) {
                    Log.e("StepFlux_Billing", "Purchase Signature Verification FAILED! Possible tampering.");
                    runOnUiThread(() -> Toast.makeText(this, "Security: Invalid purchase signature detected!", Toast.LENGTH_LONG).show());
                    return;
                }
            } else {
                Log.w("StepFlux_Billing", "WARNING: Running without Google Play Billing Signature Verification! Configure your public key.");
            }

            if (!purchase.isAcknowledged()) {
                AcknowledgePurchaseParams acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.getPurchaseToken())
                        .build();
                billingClient.acknowledgePurchase(acknowledgePurchaseParams, billingResult -> {
                    if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                        setPremiumActive(true);
                        Log.d("StepFlux_Billing", "Purchase acknowledged successfully!");
                    } else {
                        Log.e("StepFlux_Billing", "Failed to acknowledge purchase: " + billingResult.getDebugMessage());
                    }
                });
            } else {
                setPremiumActive(true);
            }
        }
    }

    public void setPremiumActive(boolean active) {
        this.isPremium = active;
        SharedPreferences prefs = getSharedPreferences("StepFluxPrefs", MODE_PRIVATE);
        prefs.edit().putBoolean("is_premium_user", active).apply();

        // Update adViewContainer visibility
        runOnUiThread(() -> {
            FrameLayout container = findViewById(R.id.adViewContainer);
            if (container != null) {
                container.setVisibility(active ? View.GONE : View.VISIBLE);
            }
        });

        // Trigger updates on WebAppInterface if needed, and evaluate JavaScript to update UI
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript("if (window.loadUserProfile) { window.loadUserProfile(); }", null);
                webView.evaluateJavascript("if (window.syncProfileData) { window.syncProfileData(); }", null);
            }
        });

        if (webAppInterface != null) {
            webAppInterface.syncPremiumStatusToFirestore(active);
        }

        Log.d("StepFlux_Billing", "Premium status set to: " + active);
    }

    public void startPremiumPurchase() {
        if (billingClient == null || !billingClient.isReady()) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Billing system not ready yet. Please try again.", Toast.LENGTH_SHORT).show());
            return;
        }

        List<QueryProductDetailsParams.Product> productList = new ArrayList<>();
        productList.add(
                QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PREMIUM_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
        );

        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build();

        billingClient.queryProductDetailsAsync(params, (billingResult, productDetailsResult) -> {
            List<ProductDetails> list = productDetailsResult != null ? productDetailsResult.getProductDetailsList() : null;
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && list != null && !list.isEmpty()) {
                ProductDetails productDetails = list.get(0);
                
                List<BillingFlowParams.ProductDetailsParams> productDetailsParamsList = new ArrayList<>();
                productDetailsParamsList.add(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                                .setProductDetails(productDetails)
                                .build()
                );

                BillingFlowParams flowParams = BillingFlowParams.newBuilder()
                        .setProductDetailsParamsList(productDetailsParamsList)
                        .build();

                billingClient.launchBillingFlow(MainActivity.this, flowParams);
            } else {
                Log.e("StepFlux_Billing", "Failed to query product details: " + billingResult.getDebugMessage());
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Product details not found in Google Play Store.", Toast.LENGTH_SHORT).show());
            }
        });
    }

    public boolean isPremiumUser() {
        return isPremium;
    }

    public void updateNativeTheme() {
        runOnUiThread(() -> {
            SharedPreferences prefs = getSharedPreferences("StepFluxPrefs", MODE_PRIVATE);
            String theme = prefs.getString("app_theme_mode", "light");
            boolean isDark = theme.equals("dark");

            View rootLayout = findViewById(R.id.rootLayout);
            View adViewContainer = findViewById(R.id.adViewContainer);

            int color = isDark ? Color.parseColor("#0E131D") : Color.parseColor("#f4f6f9");

            if (rootLayout != null) {
                rootLayout.setBackgroundColor(color);
            }
            if (adViewContainer != null) {
                adViewContainer.setBackgroundColor(color);
            }

            // Adjust status bar icon colors based on theme
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                View decorView = getWindow().getDecorView();
                int flags = decorView.getSystemUiVisibility();
                if (isDark) {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR; // white icons
                } else {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR; // dark icons
                }
                decorView.setSystemUiVisibility(flags);
            }
        });
    }

}
