package com.smartwallet.workers;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorker;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.smartwallet.data.repository.RecurringRepository;

import java.util.concurrent.TimeUnit;

import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;

/**
 * Runs daily and materializes any due {@code RecurringRuleEntity} rows into real
 * expenses, advancing each rule's next due date. Scheduled once at app start.
 */
@HiltWorker
public class RecurringMaterializerWorker extends Worker {

    public static final String UNIQUE_NAME = "recurring_materializer";

    private final RecurringRepository repository;

    @AssistedInject
    public RecurringMaterializerWorker(@Assisted @NonNull Context context,
                                       @Assisted @NonNull WorkerParameters params,
                                       RecurringRepository repository) {
        super(context, params);
        this.repository = repository;
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            repository.materializeDue();
            return Result.success();
        } catch (Exception e) {
            return Result.retry();
        }
    }

    /** Schedule the daily materializer (idempotent). */
    public static void schedule(@NonNull Context context) {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                RecurringMaterializerWorker.class, 1, TimeUnit.DAYS)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }
}
