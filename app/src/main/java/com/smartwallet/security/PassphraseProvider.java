package com.smartwallet.security;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

/**
 * Provides the SQLCipher passphrase used to encrypt the Room database.
 *
 * The passphrase itself is generated on first run and persisted inside
 * {@link EncryptedSharedPreferences}, which is backed by the Android Keystore
 * — so even root access to the prefs file alone is not enough to read it.
 *
 * Returned {@code char[]} should be zeroed by the caller after use.
 */
@Singleton
public class PassphraseProvider {

    private static final String FILE_NAME = "swp_secrets";
    private static final String KEY_DB_PASSPHRASE = "db_passphrase_v1";
    private static final int PASSPHRASE_BYTES = 32;

    private final SharedPreferences prefs;

    @Inject
    public PassphraseProvider(@ApplicationContext Context ctx) {
        this.prefs = buildPrefs(ctx);
    }

    private static SharedPreferences buildPrefs(Context ctx) {
        try {
            MasterKey masterKey = new MasterKey.Builder(ctx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            return EncryptedSharedPreferences.create(
                    ctx,
                    FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | java.io.IOException e) {
            throw new IllegalStateException("Cannot open encrypted prefs", e);
        }
    }

    /**
     * Returns the passphrase, generating and persisting it on first call.
     * The returned char[] is freshly allocated — caller must zero it after use.
     */
    public synchronized char[] acquire() {
        String existing = prefs.getString(KEY_DB_PASSPHRASE, null);
        if (existing == null) {
            existing = generateBase64Passphrase();
            prefs.edit().putString(KEY_DB_PASSPHRASE, existing).apply();
        }
        return existing.toCharArray();
    }

    private static String generateBase64Passphrase() {
        byte[] raw = new byte[PASSPHRASE_BYTES];
        new SecureRandom().nextBytes(raw);
        return android.util.Base64.encodeToString(raw, android.util.Base64.NO_WRAP);
    }
}
