package com.smartwallet.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.smartwallet.data.local.RatesStore;
import com.smartwallet.data.remote.Dtos;
import com.smartwallet.data.remote.ExchangeRateConverter;
import com.smartwallet.data.remote.SmartWalletApi;

import java.io.IOException;

import javax.inject.Inject;
import javax.inject.Singleton;

import retrofit2.Response;

/**
 * Fetches exchange rates from the backend proxy and caches them locally. The
 * app reads cached rates for multi-currency display; a worker refreshes them
 * daily. Rates are non-sensitive and survive offline.
 */
@Singleton
public class ExchangeRateRepository {

    private static final long DAY_MS = 24 * 60 * 60 * 1000L;

    private final SmartWalletApi api;
    private final RatesStore store;

    @Inject
    public ExchangeRateRepository(SmartWalletApi api, RatesStore store) {
        this.api = api;
        this.store = store;
    }

    /** A converter built from whatever rates are cached locally. */
    public ExchangeRateConverter currentConverter() {
        return new ExchangeRateConverter(store.getBase(), store.getRates());
    }

    public boolean isStale() {
        return store.isStale(DAY_MS);
    }

    /**
     * Pull fresh rates for the given base and cache them. Returns true on
     * success. Call off the main thread.
     */
    @WorkerThread
    public boolean refresh(@NonNull String base) {
        try {
            Response<Dtos.RatesResponse> response = api.getRates(base).execute();
            if (response.isSuccessful() && response.body() != null
                    && response.body().rates != null) {
                store.saveRates(base, response.body().rates);
                return true;
            }
            return false;
        } catch (IOException e) {
            return false;
        }
    }
}
