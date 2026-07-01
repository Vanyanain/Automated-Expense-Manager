package com.smartwallet.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

/**
 * Lightweight local cache for exchange rates and the last-backup timestamp.
 * Rates aren't sensitive, so plain SharedPreferences is fine (the encrypted
 * store is reserved for the PIN/secrets).
 */
@Singleton
public class RatesStore {

    private static final String FILE = "swp_rates";
    private static final String KEY_BASE = "base";
    private static final String KEY_RATES = "rates_json";
    private static final String KEY_UPDATED = "updated_at";
    private static final String KEY_LAST_BACKUP = "last_backup_at";

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    @Inject
    public RatesStore(@ApplicationContext Context ctx) {
        this.prefs = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public void saveRates(String base, Map<String, Double> rates) {
        prefs.edit()
                .putString(KEY_BASE, base)
                .putString(KEY_RATES, gson.toJson(rates))
                .putLong(KEY_UPDATED, System.currentTimeMillis())
                .apply();
    }

    public String getBase() {
        return prefs.getString(KEY_BASE, "USD");
    }

    public Map<String, Double> getRates() {
        String json = prefs.getString(KEY_RATES, null);
        if (json == null) return new HashMap<>();
        Type type = new TypeToken<HashMap<String, Double>>() {}.getType();
        Map<String, Double> map = gson.fromJson(json, type);
        return map != null ? map : new HashMap<>();
    }

    public long getRatesUpdatedAt() {
        return prefs.getLong(KEY_UPDATED, 0L);
    }

    public boolean isStale(long maxAgeMs) {
        long updated = getRatesUpdatedAt();
        return updated == 0L || (System.currentTimeMillis() - updated) > maxAgeMs;
    }

    // ----- backup timestamp -----

    public void setLastBackupAt(long millis) {
        prefs.edit().putLong(KEY_LAST_BACKUP, millis).apply();
    }

    public long getLastBackupAt() {
        return prefs.getLong(KEY_LAST_BACKUP, 0L);
    }
    /** Wipe all stored values (used by full account deletion). */
    public void clear() {
        prefs.edit().clear().apply();
    }
}
