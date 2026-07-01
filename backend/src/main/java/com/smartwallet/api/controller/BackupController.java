package com.smartwallet.api.controller;

import com.smartwallet.api.security.FirebaseAuthFilter;
import com.smartwallet.api.service.BlobStorageService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Encrypted DB backup endpoints. The uploaded file is already SQLCipher-
 * encrypted ciphertext; we store it verbatim under the caller's UID.
 */
@RestController
@RequestMapping("/api/backup")
public class BackupController {

    private final BlobStorageService blob;

    public BackupController(BlobStorageService blob) {
        this.blob = blob;
    }

    private String uid(HttpServletRequest request) {
        return (String) request.getAttribute(FirebaseAuthFilter.ATTR_UID);
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) throws IOException {
        String uid = uid(request);
        String backupId = UUID.randomUUID().toString();
        try (InputStream in = file.getInputStream()) {
            long size = blob.upload(uid, backupId, in, file.getSize());
            return ResponseEntity.ok(Map.of(
                    "backupId", backupId,
                    "sizeBytes", size,
                    "createdAt", System.currentTimeMillis()));
        }
    }

    @GetMapping
    public List<BlobStorageService.BackupMeta> list(HttpServletRequest request) {
        return blob.list(uid(request));
    }

    @GetMapping("/{backupId}")
    public ResponseEntity<InputStreamResource> download(
            @PathVariable String backupId,
            HttpServletRequest request) {
        InputStream data = blob.download(uid(request), backupId);
        if (data == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + backupId + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new InputStreamResource(data));
    }

    /** Delete every backup for the signed-in user (account deletion). */
    @DeleteMapping
    public ResponseEntity<Void> deleteAll(HttpServletRequest request) {
        blob.deleteAll(uid(request));
        return ResponseEntity.noContent().build();
    }
}
