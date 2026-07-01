package com.smartwallet.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.smartwallet.data.local.ExpenseDatabase;
import com.smartwallet.data.local.RatesStore;
import com.smartwallet.data.remote.Dtos;
import com.smartwallet.data.remote.SmartWalletApi;

import java.io.File;
import java.io.IOException;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Response;

/**
 * Uploads and restores the encrypted Room/SQLCipher database file.
 *
 * The DB on disk is *already* encrypted by SQLCipher, so what we send to Azure
 * Blob Storage is ciphertext — the server never sees plaintext or the
 * passphrase. Restore writes the blob back to the DB path; the app reopens it
 * with the Keystore-held passphrase as usual.
 */
@Singleton
public class BackupRepository {

    public enum Status { SUCCESS, NO_NETWORK, NOT_SIGNED_IN, FAILED }

    private final Context appContext;
    private final SmartWalletApi api;
    private final RatesStore store;

    @Inject
    public BackupRepository(@ApplicationContext Context appContext,
                            SmartWalletApi api,
                            RatesStore store) {
        this.appContext = appContext;
        this.api = api;
        this.store = store;
    }

    private File dbFile() {
        return appContext.getDatabasePath(ExpenseDatabase.DB_NAME);
    }

    public long getLastBackupAt() {
        return store.getLastBackupAt();
    }

    /** Upload the current encrypted DB snapshot. Call off the main thread. */
    @WorkerThread
    public Status backupNow() {
        File db = dbFile();
        if (!db.exists()) return Status.FAILED;

        RequestBody body = RequestBody.create(db, MediaType.parse("application/octet-stream"));
        MultipartBody.Part part = MultipartBody.Part.createFormData("file", "smartwallet.db.enc", body);

        try {
            Response<Dtos.BackupResponse> response = api.uploadBackup(part).execute();
            if (response.isSuccessful() && response.body() != null) {
                store.setLastBackupAt(System.currentTimeMillis());
                return Status.SUCCESS;
            }
            if (response.code() == 401) return Status.NOT_SIGNED_IN;
            return Status.FAILED;
        } catch (IOException e) {
            return Status.NO_NETWORK;
        }
    }

    @WorkerThread
    @Nullable
    public List<Dtos.BackupInfo> listBackups() {
        try {
            Response<List<Dtos.BackupInfo>> response = api.listBackups().execute();
            return response.isSuccessful() ? response.body() : null;
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Download a backup and overwrite the local DB file. The caller MUST ensure
     * the database is closed first (see ExpenseDatabase.close()) and should
     * restart the process / re-open the DB afterwards.
     */
    @WorkerThread
    public Status restore(@NonNull String backupId) {
        try {
            Response<ResponseBody> response = api.downloadBackup(backupId).execute();
            if (!response.isSuccessful() || response.body() == null) {
                return response.code() == 401 ? Status.NOT_SIGNED_IN : Status.FAILED;
            }
            File db = dbFile();
            File parent = db.getParentFile();
            if (parent != null && !parent.exists()) //noinspection ResultOfMethodCallIgnored
                parent.mkdirs();
            try (java.io.InputStream in = response.body().byteStream();
                 java.io.OutputStream out = new java.io.FileOutputStream(db)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            }
            return Status.SUCCESS;
        } catch (IOException e) {
            return Status.NO_NETWORK;
        }
    }
    /**
     * Delete every cloud backup for the signed-in user. Returns true on success
     * (or if there was nothing to delete). Call off the main thread.
     */
    @androidx.annotation.WorkerThread
    public boolean deleteAllBackups() {
        try {
            retrofit2.Response<Void> resp = api.deleteAllBackups().execute();
            return resp.isSuccessful();
        } catch (Exception e) {
            return false;
        }
    }
}
