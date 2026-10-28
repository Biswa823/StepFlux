# ==================== StepFlux ProGuard Rules ====================
# These rules protect the app from APK decompilation & reverse engineering

# --- Keep WebAppInterface methods exposed to JavaScript ---
# @JavascriptInterface annotated methods must NOT be obfuscated
-keepclassmembers class com.stepflux.app.bridge.WebAppInterface {
    @android.webkit.JavascriptInterface <methods>;
}

# --- Keep Firebase model classes ---
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# --- Keep Razorpay SDK ---
-keep class com.razorpay.** { *; }
-dontwarn com.razorpay.**

# --- Keep OSMDroid ---
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# --- Obfuscate everything else ---
# This renames all internal classes, variables, and methods
# to random characters (a, b, c...) making decompilation unreadable

# --- Remove logging in release builds (bonus security) ---
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

# --- Keep Google Play Billing Library ---
-keep class com.android.billingclient.** { *; }

# --- Prevent crash on missing annotations ---
-dontwarn javax.annotation.**
-dontwarn sun.misc.**

# --- Keep Parcelable implementations ---
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# --- Keep serializable fields ---
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
}

# --- Keep Unity Ads & Google Mediation Adapter ---
-keep class com.unity3d.ads.** { *; }
-keep class com.unity3d.services.** { *; }
-keep class com.google.ads.mediation.unity.** { *; }
-dontwarn com.unity3d.ads.**
-dontwarn com.unity3d.services.**
-dontwarn com.google.ads.mediation.unity.**
