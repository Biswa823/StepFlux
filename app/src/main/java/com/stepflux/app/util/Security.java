package com.stepflux.app.util;

import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;

import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;

public class Security {
    private static final String TAG = "StepFlux_Security";
    private static final String KEY_ALGORITHM = "RSA";
    private static final String SIGNATURE_ALGORITHM_SHA256 = "SHA256withRSA";
    private static final String SIGNATURE_ALGORITHM_SHA1 = "SHA1withRSA";

    /**
     * Verifies that the data was signed with the given signature, and matches the public key.
     */
    public static boolean verifyPurchase(String base64PublicKey, String signedData, String signature) {
        if (TextUtils.isEmpty(signedData) || TextUtils.isEmpty(base64PublicKey) || TextUtils.isEmpty(signature)) {
            Log.e(TAG, "Purchase verification failed: missing data.");
            return false;
        }

        try {
            PublicKey key = generatePublicKey(base64PublicKey);
            // Try modern SHA256withRSA first, fallback to SHA1withRSA
            if (verify(key, signedData, signature, SIGNATURE_ALGORITHM_SHA256)) {
                return true;
            }
            return verify(key, signedData, signature, SIGNATURE_ALGORITHM_SHA1);
        } catch (Exception e) {
            Log.e(TAG, "Exception during purchase verification", e);
            return false;
        }
    }

    private static PublicKey generatePublicKey(String encodedPublicKey) throws Exception {
        byte[] decodedKey = Base64.decode(encodedPublicKey, Base64.DEFAULT);
        KeyFactory keyFactory = KeyFactory.getInstance(KEY_ALGORITHM);
        return keyFactory.generatePublic(new X509EncodedKeySpec(decodedKey));
    }

    private static boolean verify(PublicKey publicKey, String signedData, String signature, String algorithm) {
        try {
            byte[] signatureBytes = Base64.decode(signature, Base64.DEFAULT);
            Signature sig = Signature.getInstance(algorithm);
            sig.initVerify(publicKey);
            sig.update(signedData.getBytes());
            if (!sig.verify(signatureBytes)) {
                Log.w(TAG, "Signature verification failed with algorithm: " + algorithm);
                return false;
            }
            return true;
        } catch (Exception e) {
            Log.w(TAG, "Signature verification exception with algorithm: " + algorithm, e);
        }
        return false;
    }
}

