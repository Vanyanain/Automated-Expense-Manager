package com.smartwallet.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.smartwallet.R;
import com.smartwallet.data.remote.Dtos;
import com.smartwallet.data.repository.BackupRepository;
import com.smartwallet.security.LockManager;
import com.smartwallet.security.SecurePrefs;
import com.smartwallet.ui.auth.AuthActivity;
import com.smartwallet.ui.auth.PinLockActivity;
import com.smartwallet.workers.BackupWorker;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Settings: account (sign out), security (biometric, PIN, auto-lock), and cloud
 * backup (opt-in, manual backup, restore), plus a manual rate refresh.
 */
@AndroidEntryPoint
public class SettingsActivity extends AppCompatActivity {

    @Inject LockManager lockManager;

    private SettingsViewModel vm;

    private TextView accountEmail, lastBackup;
    private MaterialSwitch switchBiometric, switchBackup;
    private ProgressBar backupProgress;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        vm = new ViewModelProvider(this).get(SettingsViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        bindAccount();
        bindSecurity();
        bindBackup();

        findViewById(R.id.button_refresh_rates).setOnClickListener(v -> vm.refreshRates());

        wireSmartFeatureSwitches();

        findViewById(R.id.button_delete_account).setOnClickListener(v -> confirmDeleteAccount());
        vm.getRatesRefreshed().observe(this, ok ->
                toast(getString(ok != null && ok
                        ? R.string.settings_rates_updated : R.string.settings_backup_failed)));
    }

    private void confirmDeleteAccount() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.delete_account_confirm_title)
                .setMessage(R.string.delete_account_confirm_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_account, (d, w) -> runDeleteAccount())
                .show();
    }

    private void runDeleteAccount() {
        vm.deleteAccount(new com.smartwallet.data.repository.AccountDeletionManager.Callback() {
            @Override public void onSuccess() {
                toast(getString(R.string.delete_account_done));
                // Send the user back to the auth gate.
                android.content.Intent i = new android.content.Intent(
                        SettingsActivity.this, com.smartwallet.ui.auth.AuthActivity.class);
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                        | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finish();
            }
            @Override public void onNeedsReauth() {
                toast(getString(R.string.delete_account_reauth));
            }
            @Override public void onError(@NonNull String message) {
                toast(message);
            }
        });
    }

    private void wireSmartFeatureSwitches() {
        MaterialSwitch sms = findViewById(R.id.switch_sms_import);
        MaterialSwitch geofence = findViewById(R.id.switch_geofence);
        MaterialSwitch budgetAlerts = findViewById(R.id.switch_budget_alerts);

        sms.setChecked(vm.isSmsImportEnabled());
        geofence.setChecked(vm.isGeofenceEnabled());
        budgetAlerts.setChecked(vm.isBudgetAlertsEnabled());

        sms.setOnCheckedChangeListener((b, checked) -> {
            vm.setSmsImportEnabled(checked);
            // Enable/disable the manifest receiver to match the opt-in.
            com.smartwallet.util.SmsComponentToggle.setEnabled(this, checked);
            if (checked) toast(getString(R.string.settings_sms_summary));
        });
        geofence.setOnCheckedChangeListener((b, checked) -> vm.setGeofenceEnabled(checked));
        budgetAlerts.setOnCheckedChangeListener((b, checked) -> vm.setBudgetAlertsEnabled(checked));
    }

    private void bindAccount() {
        accountEmail = findViewById(R.id.text_account_email);
        String email = vm.getEmail();
        accountEmail.setText(email != null
                ? getString(R.string.auth_signed_in_as, email) : "—");

        findViewById(R.id.button_sign_out).setOnClickListener(v -> {
            vm.signOut();
            lockManager.lockNow();
            Intent i = new Intent(this, AuthActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });
    }

    private void bindSecurity() {
        switchBiometric = findViewById(R.id.switch_biometric);
        switchBiometric.setChecked(vm.isBiometricEnabled());
        switchBiometric.setOnCheckedChangeListener((b, checked) -> {
            // Biometric unlock needs a PIN fallback configured first.
            if (checked && !vm.hasPin()) {
                toast(getString(R.string.lock_set_pin));
                startActivity(new Intent(this, PinLockActivity.class)
                        .putExtra(PinLockActivity.EXTRA_SET_PIN, true));
                switchBiometric.setChecked(false);
                return;
            }
            vm.setBiometricEnabled(checked);
        });

        findViewById(R.id.button_set_pin).setOnClickListener(v ->
                startActivity(new Intent(this, PinLockActivity.class)
                        .putExtra(PinLockActivity.EXTRA_SET_PIN, true)));

        MaterialButtonToggleGroup toggle = findViewById(R.id.toggle_autolock);
        long current = vm.getAutoLockTimeoutMs();
        toggle.check(idForTimeout(current));
        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            vm.setAutoLockTimeoutMs(timeoutForId(checkedId));
        });
    }

    private void bindBackup() {
        switchBackup = findViewById(R.id.switch_backup);
        lastBackup = findViewById(R.id.text_last_backup);
        backupProgress = findViewById(R.id.backup_progress);

        renderLastBackup();

        switchBackup.setOnCheckedChangeListener((b, checked) -> {
            if (checked) BackupWorker.enable(this);
            else BackupWorker.disable(this);
        });

        findViewById(R.id.button_backup_now).setOnClickListener(v -> {
            backupProgress.setVisibility(View.VISIBLE);
            vm.backupNow();
        });

        findViewById(R.id.button_restore).setOnClickListener(v -> {
            backupProgress.setVisibility(View.VISIBLE);
            vm.loadBackups();
        });

        vm.getBackupResult().observe(this, status -> {
            backupProgress.setVisibility(View.GONE);
            toast(getString(status == BackupRepository.Status.SUCCESS
                    ? R.string.settings_backup_done : R.string.settings_backup_failed));
            renderLastBackup();
        });

        vm.getBackupList().observe(this, this::showRestorePicker);
    }

    private void showRestorePicker(@Nullable List<Dtos.BackupInfo> backups) {
        backupProgress.setVisibility(View.GONE);
        if (backups == null || backups.isEmpty()) {
            toast(getString(R.string.settings_backup_never));
            return;
        }
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        String[] labels = new String[backups.size()];
        for (int i = 0; i < backups.size(); i++) {
            labels[i] = df.format(new Date(backups.get(i).createdAt));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_backup_restore)
                .setItems(labels, (dialog, which) -> {
                    backupProgress.setVisibility(View.VISIBLE);
                    vm.restore(backups.get(which).backupId);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void renderLastBackup() {
        long ts = vm.getLastBackupAt();
        if (ts == 0L) {
            lastBackup.setText(R.string.settings_backup_never);
        } else {
            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
            lastBackup.setText(getString(R.string.settings_backup_last, df.format(new Date(ts))));
        }
    }

    private int idForTimeout(long ms) {
        if (ms <= 0) return R.id.lock_immediate;
        if (ms <= 60_000L) return R.id.lock_1m;
        if (ms <= 5 * 60_000L) return R.id.lock_5m;
        return R.id.lock_15m;
    }

    private long timeoutForId(int id) {
        if (id == R.id.lock_immediate) return 0L;
        if (id == R.id.lock_1m) return 60_000L;
        if (id == R.id.lock_5m) return 5 * 60_000L;
        return 15 * 60_000L;
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show();
    }
}
