package com.smartwallet.api.service;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobItem;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Thin wrapper over Azure Blob Storage. Each user's encrypted backups live
 * under a per-UID virtual folder ({@code <uid>/<backupId>}). The server only
 * ever handles ciphertext — the DB is encrypted on-device by SQLCipher.
 */
@Service
public class BlobStorageService {

    private final BlobContainerClient container;

    public BlobStorageService(
            @Value("${azure.storage.connection-string:}") String connectionString,
            @Value("${azure.storage.container:backups}") String containerName) {
        if (connectionString == null || connectionString.isBlank()) {
            // Allows the app to boot in local/dev without Azure configured.
            this.container = null;
            return;
        }
        BlobServiceClient service = new BlobServiceClientBuilder()
                .connectionString(connectionString)
                .buildClient();
        this.container = service.getBlobContainerClient(containerName);
        if (!container.exists()) {
            container.create();
        }
    }

    private void requireConfigured() {
        if (container == null) {
            throw new IllegalStateException("Azure Blob Storage is not configured");
        }
    }

    public long upload(String uid, String backupId, InputStream data, long length) {
        requireConfigured();
        BlobClient blob = container.getBlobClient(uid + "/" + backupId);
        blob.upload(data, length, true);
        return blob.getProperties().getBlobSize();
    }

    public InputStream download(String uid, String backupId) {
        requireConfigured();
        BlobClient blob = container.getBlobClient(uid + "/" + backupId);
        if (!blob.exists()) return null;
        return blob.openInputStream();
    }

    public List<BackupMeta> list(String uid) {
        requireConfigured();
        List<BackupMeta> out = new ArrayList<>();
        for (BlobItem item : container.listBlobsByHierarchy(uid + "/")) {
            if (Boolean.TRUE.equals(item.isPrefix())) continue;
            String name = item.getName();
            String backupId = name.substring(name.lastIndexOf('/') + 1);
            OffsetDateTime modified = item.getProperties().getLastModified();
            long size = item.getProperties().getContentLength() != null
                    ? item.getProperties().getContentLength() : 0L;
            out.add(new BackupMeta(backupId,
                    modified != null ? modified.toInstant().toEpochMilli() : 0L, size));
        }
        out.sort((a, b) -> Long.compare(b.createdAt, a.createdAt));
        return out;
    }

    /** Delete every backup blob for a user (account deletion). Returns count removed. */
    public int deleteAll(String uid) {
        requireConfigured();
        int removed = 0;
        for (BlobItem item : container.listBlobsByHierarchy(uid + "/")) {
            if (Boolean.TRUE.equals(item.isPrefix())) continue;
            container.getBlobClient(item.getName()).deleteIfExists();
            removed++;
        }
        return removed;
    }

    /** Lightweight metadata record for a stored backup. */
    public record BackupMeta(String backupId, long createdAt, long sizeBytes) {}
}
