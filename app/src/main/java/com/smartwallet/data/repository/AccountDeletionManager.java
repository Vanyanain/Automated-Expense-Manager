package com.smartwallet.data.repository;

import androidx.annotation.NonNull;

import com.smartwallet.data.local.ExpenseDatabase;
import com.smartwallet.data.local.FeaturePrefs;
import com.smartwallet.data.local.RatesStore;
import com.smartwallet.security.SecurePrefs;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.CrashReporter;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Performs a full, irreversible account deletion: deletes cloud backups, wipes
 * the local encrypted database and all preferences, then deletes the Firebase
 * user. Ordered so that if Firebase deletion fails (e.g. needs recent re-auth),
 * the local data is still gone and the user is told to retry the auth step.
 */
@Singleton
public class AccountDeletionManager {

    public interface Callback {
        void onSuccess();
        void onNeedsReauth();
        void onError(@NonNull String message);
    }

    private final ExpenseDatabase db;
    private final BackupRepository backupRepository;
    private final AuthRepository authRepository;
    private final SecurePrefs securePrefs;
    private final FeaturePrefs featurePrefs;
    private final RatesStore ratesStore;
    private final AppExecutors executors;

    @Inject
    public AccountDeletionManager(ExpenseDatabase db,
                                  BackupRepository backupRepository,
                                  AuthRepository authRepository,
                                  SecurePrefs securePrefs,
                                  FeaturePrefs featurePrefs,
                                  RatesStore ratesStore,
                                  AppExecutors executors) {
        this.db = db;
        this.backupRepository = backupRepository;
        this.authRepository = authRepository;
        this.securePrefs = securePrefs;
        this.featurePrefs = featurePrefs;
        this.ratesStore = ratesStore;
        this.executors = executors;
    }

    /** Run the full deletion. Callback is invoked on the main thread. */
    public void deleteEverything(@NonNull Callback callback) {
        executors.disk().execute(() -> {
            // 1. Cloud backups (best-effort; ignore network failure so local wipe proceeds).
            backupRepository.deleteAllBackups();

            // 2. Local data — Room + all prefs.
            db.clearAllTables();
            securePrefs.clearAll();
            featurePrefs.clearAll();
            ratesStore.clear();
            CrashReporter.clearUser();

            // 3. Firebase user (may require recent login).
            authRepository.deleteAccount(result -> {
                if (result.success) {
                    post(() -> callback.onSuccess());
                } else if (result.error != null && result.error.toLowerCase().contains("recent")) {
                    post(() -> callback.onNeedsReauth());
                } else {
                    post(() -> callback.onError(
                            result.error != null ? result.error : "Account deletion failed"));
                }
            });
        });
    }

    private void post(Runnable r) { executors.main().execute(r); }
}
