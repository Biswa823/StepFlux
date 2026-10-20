package com.stepflux.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.WindowManager;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

/**
 * Splash screen shown on app launch with StepFlux static image branding.
 * Loads the startup interstitial ad in the background during the splash display,
 * shows the ad, and then transitions to MainActivity.
 * Premium users bypass ad loading entirely.
 */
public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "SplashActivity";
    private static final int MIN_SPLASH_TIME_MS = 2000;
    private static final int MAX_SPLASH_TIMEOUT_MS = 5000;

    // Toggle to switch between test ads and real production ads
    private static final boolean USE_TEST_ADS = true;

    private static final String INTERSTITIAL_AD_UNIT_ID = USE_TEST_ADS
            ? "ca-app-pub-3940256099942544/1033173712" // Test Interstitial
            : "ca-app-pub-3940256099942544/1033173712"; // Real Interstitial

    private final Handler handler = new Handler(Looper.getMainLooper());
    private InterstitialAd startupAd;
    private boolean isAdLoaded = false;
    private boolean isAdLoadingFailed = false;
    private boolean isTransitioning = false;
    private boolean isPremium = false;
    private long startTime;

    private final Runnable proceedRunnable = new Runnable() {
        @Override
        public void run() {
            proceedToMainOrShowAd();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Full screen immersive layout
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        );

        setContentView(R.layout.activity_splash);

        startTime = System.currentTimeMillis();

        // Check premium status from cached preferences
        SharedPreferences prefs = getSharedPreferences("StepFluxPrefs", MODE_PRIVATE);
        isPremium = prefs.getBoolean("is_premium_user", false);

        if (isPremium) {
            // Premium users skip ad loading entirely
            Log.d(TAG, "User is premium. Skipping startup ad loading.");
            isAdLoadingFailed = true;
        } else {
            // Initialize AdMob SDK and load the startup interstitial ad
            try {
                MobileAds.initialize(this, initializationStatus -> {
                    Log.d(TAG, "AdMob SDK initialized in SplashActivity.");
                    loadStartupAd();
                });
            } catch (Exception e) {
                Log.e(TAG, "Failed to initialize MobileAds", e);
                isAdLoadingFailed = true;
            }
        }

        // Schedule first ad-readiness check after minimum splash display duration
        handler.postDelayed(proceedRunnable, MIN_SPLASH_TIME_MS);
    }

    private void loadStartupAd() {
        AdRequest adRequest = new AdRequest.Builder().build();
        InterstitialAd.load(this, INTERSTITIAL_AD_UNIT_ID, adRequest, new InterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull InterstitialAd ad) {
                super.onAdLoaded(ad);
                startupAd = ad;
                isAdLoaded = true;
                Log.d(TAG, "Startup interstitial ad loaded successfully.");
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                super.onAdFailedToLoad(loadAdError);
                startupAd = null;
                isAdLoadingFailed = true;
                Log.d(TAG, "Startup interstitial ad failed to load: " + loadAdError.getMessage());
            }
        });
    }

    /**
     * Called periodically after MIN_SPLASH_TIME_MS to check if ad is ready.
     * - If ad is loaded: show it, then navigate to MainActivity on dismiss.
     * - If ad failed or timed out (MAX_SPLASH_TIMEOUT_MS): navigate immediately.
     * - Otherwise: recheck in 250ms.
     */
    private void proceedToMainOrShowAd() {
        if (isTransitioning) return;

        long elapsed = System.currentTimeMillis() - startTime;

        if (isAdLoaded && startupAd != null) {
            // Ad is ready — show it
            isTransitioning = true;
            handler.removeCallbacks(proceedRunnable);
            showStartupAd();
        } else if (isAdLoadingFailed || elapsed >= MAX_SPLASH_TIMEOUT_MS) {
            // Ad failed or timed out — go to dashboard directly
            navigateToMain();
        } else {
            // Ad is still loading — check again in 250ms
            handler.postDelayed(proceedRunnable, 250);
        }
    }

    private void showStartupAd() {
        startupAd.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                super.onAdDismissedFullScreenContent();
                Log.d(TAG, "Startup ad dismissed by user.");
                navigateToMain();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                super.onAdFailedToShowFullScreenContent(adError);
                Log.e(TAG, "Startup ad failed to show: " + adError.getMessage());
                navigateToMain();
            }
        });

        startupAd.show(SplashActivity.this);
    }

    private boolean hasNavigated = false;

    private void navigateToMain() {
        if (hasNavigated) return;
        hasNavigated = true;

        handler.removeCallbacks(proceedRunnable);
        startActivity(new Intent(SplashActivity.this, MainActivity.class));
        finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Prevent memory leaks by removing pending callbacks
        handler.removeCallbacks(proceedRunnable);
    }
}
