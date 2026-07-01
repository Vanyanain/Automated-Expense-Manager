package com.smartwallet.ui.settings;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.remote.Dtos;
import com.smartwallet.data.repository.AuthRepository;
import com.smartwallet.data.repository.BackupRepository;
import com.smartwallet.data.repository.ExchangeRateRepository;
import com.smartwallet.security.SecurePrefs;
import com.smartwallet.util.AppExecutors;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class SettingsViewModel extends ViewModel {

    private final AuthRepository authRepository;
    private final BackupRepository backupRepository;
    private final ExchangeRateRepository rateRepository;
    private final SecurePrefs securePrefs;
    private final com.smartwallet.data.local.FeaturePrefs featurePrefs;
    private final com.smartwallet.data.repository.AccountDeletionManager accountDeletion;
    private final AppExecutors executors;

    private final MutableLiveData<BackupRepository.Status> backupResult = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ratesRefreshed = new MutableLiveData<>();
    private final MutableLiveData<List<Dtos.BackupInfo>> backupList = new MutableLiveData<>();

    @Inject
    public SettingsViewModel(AuthRepository authRepository,
                             BackupRepository backupRepository,
                             ExchangeRateRepository rateRepository,
                             SecurePrefs securePrefs,
                             com.smartwallet.data.local.FeaturePrefs featurePrefs,
                             com.smartwallet.data.repository.AccountDeletionManager accountDeletion,
                             AppExecutors executors) {
        this.authRepository = authRepository;
        this.backupRepository = backupRepository;
        this.rateRepository = rateRepository;
        this.securePrefs = securePrefs;
        this.featurePrefs = featurePrefs;
        this.accountDeletion = accountDeletion;
        this.executors = executors;
    }

    // ----- account deletion (Phase 6) -----

    public void deleteAccount(com.smartwallet.data.repository.AccountDeletionManager.Callback cb) {
        accountDeletion.deleteEverything(cb);
    }

    // ----- smart features (Phase 5) -----

    public boolean isSmsImportEnabled() { return featurePrefs.isSmsImportEnabled(); }
    public void setSmsImportEnabled(boolean v) { featurePrefs.setSmsImportEnabled(v); }
    public boolean isGeofenceEnabled() { return featurePrefs.isGeofenceEnabled(); }
    public void setGeofenceEnabled(boolean v) { featurePrefs.setGeofenceEnabled(v); }
    public boolean isBudgetAlertsEnabled() { return featurePrefs.isBudgetAlertsEnabled(); }
    public void setBudgetAlertsEnabled(boolean v) { featurePrefs.setBudgetAlertsEnabled(v); }


    // ----- account -----

    public String getEmail() {
        return authRepository.getCurrentUser() != null
                ? authRepository.getCurrentUser().getEmail() : null;
    }

    public void signOut() {
        authRepository.signOut();
    }

    // ----- security -----

    public boolean isBiometricEnabled() { return securePrefs.isBiometricEnabled(); }
    public void setBiometricEnabled(boolean enabled) { securePrefs.setBiometricEnabled(enabled); }
    public boolean hasPin() { return securePrefs.hasPin(); }
    public long getAutoLockTimeoutMs() { return securePrefs.getAutoLockTimeoutMs(); }
    public void setAutoLockTimeoutMs(long ms) { securePrefs.setAutoLockTimeoutMs(ms); }

    // ----- backup -----

    public LiveData<BackupRepository.Status> getBackupResult() { return backupResult; }
    public LiveData<List<Dtos.BackupInfo>> getBackupList() { return backupList; }
    public long getLastBackupAt() { return backupRepository.getLastBackupAt(); }

    public void backupNow() {
        executors.disk().execute(() -> backupResult.postValue(backupRepository.backupNow()));
    }

    public void loadBackups() {
        executors.disk().execute(() -> backupList.postValue(backupRepository.listBackups()));
    }

    public void restore(String backupId) {
        executors.disk().execute(() -> backupResult.postValue(backupRepository.restore(backupId)));
    }

    // ----- rates -----

    public LiveData<Boolean> getRatesRefreshed() { return ratesRefreshed; }

    public void refreshRates() {
        executors.disk().execute(() -> ratesRefreshed.postValue(rateRepository.refresh("USD")));
    }
}
