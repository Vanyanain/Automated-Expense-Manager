package com.smartwallet.security;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.security.GeneralSecurityException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

/**
 * Encrypted key/value store for security settings: the (salted, hashed) app PIN,
 * the biometric-enabled flag, and the auto-lock timeout. Backed by
 * EncryptedSharedPreferences so values are encrypted at rest under a
 * Keystore-held master key.
 *
 * The PIN itself is never stored in plaintext — we keep a SHA-256 hash of
 * (salt + pin) and a per-install random salt.
 */
@Singleton
public class SecurePrefs {

    private static final String FILE = "swp_secrets";
    private static final String KEY_PIN_HASH = "pin_hash";
    private static final String KEY_PIN_SALT = "pin_salt";
    private static final String KEY_BIOMETRIC = "biometric_enabled";
    private static final String KEY_TIMEOUT_MS = "autolock_timeout_ms";

    public static final long DEFAULT_TIMEOUT_MS = 5 * 60 * 1000L; // 5 minutes

    private final SharedPreferences prefs;

    @Inject
    public SecurePrefs(@ApplicationContext Context ctx) {
        this.prefs = create(ctx);
    }

    private static SharedPreferences create(Context ctx) {
        try {
            MasterKey masterKey = new MasterKey.Builder(ctx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            return EncryptedSharedPreferences.create(
                    ctx,
                    FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("Unable to open secure prefs", e);
        }
    }

    // ----- PIN -----

    public boolean hasPin() {
        return prefs.contains(KEY_PIN_HASH);
    }

    public void setPin(String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String saltB64 = android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP);
        prefs.edit()
                .putString(KEY_PIN_SALT, saltB64)
                .putString(KEY_PIN_HASH, hash(pin, salt))
                .apply();
    }

    public boolean verifyPin(String pin) {
        String storedHash = prefs.getString(KEY_PIN_HASH, null);
        String saltB64 = prefs.getString(KEY_PIN_SALT, null);
        if (storedHash == null || saltB64 == null) return false;
        byte[] salt = android.util.Base64.decode(saltB64, android.util.Base64.NO_WRAP);
        // Constant-time comparison to avoid leaking via timing.
        return constantTimeEquals(storedHash, hash(pin, salt));
    }

    public void clearPin() {
        prefs.edit().remove(KEY_PIN_HASH).remove(KEY_PIN_SALT).apply();
    }

    private static String hash(String pin, byte[] salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] digest = md.digest(pin.getBytes(StandardCharsets.UTF_8));
            return android.util.Base64.encodeToString(digest, android.util.Base64.NO_WRAP);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        byte[] ab = a.getBytes(StandardCharsets.UTF_8);
        byte[] bb = b.getBytes(StandardCharsets.UTF_8);
        if (ab.length != bb.length) return false;
        int result = 0;
        for (int i = 0; i < ab.length; i++) result |= ab[i] ^ bb[i];
        return result == 0;
    }

    // ----- biometric -----

    public boolean isBiometricEnabled() {
        return prefs.getBoolean(KEY_BIOMETRIC, false);
    }

    public void setBiometricEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply();
    }

    // ----- auto-lock -----

    public long getAutoLockTimeoutMs() {
        return prefs.getLong(KEY_TIMEOUT_MS, DEFAULT_TIMEOUT_MS);
    }

    public void setAutoLockTimeoutMs(long ms) {
        prefs.edit().putLong(KEY_TIMEOUT_MS, ms).apply();
    }

    /** True if any lock (PIN or biometric) is configured. */
    public boolean isLockEnabled() {
        return hasPin() || isBiometricEnabled();
    }
    /** Wipe all stored values (used by full account deletion). */
    public void clearAll() {
        prefs.edit().clear().apply();
    }
}
