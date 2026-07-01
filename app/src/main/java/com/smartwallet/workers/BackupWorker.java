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

import com.smartwallet.data.repository.BackupRepository;

import java.util.concurrent.TimeUnit;

import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;

/**
 * Weekly encrypted backup to Azure Blob Storage. Only runs when online and not
 * on a metered connection (so the user isn't surprised by data usage).
 * Scheduling is opt-in — toggled from Settings.
 */
@HiltWorker
public class BackupWorker extends Worker {

    public static final String UNIQUE_NAME = "weekly_backup";

    private final BackupRepository repository;

    @AssistedInject
    public BackupWorker(@Assisted @NonNull Context context,
                        @Assisted @NonNull WorkerParameters params,
                        BackupRepository repository) {
        super(context, params);
        this.repository = repository;
    }

    @NonNull
    @Override
    public Result doWork() {
        BackupRepository.Status status = repository.backupNow();
        switch (status) {
            case SUCCESS:
                return Result.success();
            case NO_NETWORK:
                return Result.retry();
            default:
                return Result.failure();
        }
    }

    /** Enable weekly backups. */
    public static void enable(@NonNull Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .build();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                BackupWorker.class, 7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }

    /** Disable weekly backups (user opted out). */
    public static void disable(@NonNull Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME);
    }
}
