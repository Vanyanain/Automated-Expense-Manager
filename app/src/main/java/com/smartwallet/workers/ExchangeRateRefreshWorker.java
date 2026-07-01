package com.smartwallet.workers;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorker;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.smartwallet.data.repository.ExchangeRateRepository;

import java.util.concurrent.TimeUnit;

import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;

/**
 * Refreshes exchange rates once a day (only when online). Replaces stale cached
 * rates so multi-currency conversions stay reasonably accurate offline.
 */
@HiltWorker
public class ExchangeRateRefreshWorker extends Worker {

    public static final String UNIQUE_NAME = "exchange_rate_refresh";

    private final ExchangeRateRepository repository;

    @AssistedInject
    public ExchangeRateRefreshWorker(@Assisted @NonNull Context context,
                                     @Assisted @NonNull WorkerParameters params,
                                     ExchangeRateRepository repository) {
        super(context, params);
        this.repository = repository;
    }

    @NonNull
    @Override
    public Result doWork() {
        boolean ok = repository.refresh("USD");
        return ok ? Result.success() : Result.retry();
    }

    /** Schedule the daily refresh (idempotent — keeps the existing schedule). */
    public static void schedule(@NonNull Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                ExchangeRateRefreshWorker.class, 1, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }
}
