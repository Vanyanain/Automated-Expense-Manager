package com.smartwallet.api.security;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;

import jakarta.annotation.PostConstruct;

import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Initializes the Firebase Admin SDK once at startup. Credentials are resolved
 * from GOOGLE_APPLICATION_CREDENTIALS (a service-account JSON path) so no secret
 * is baked into the image — on Azure this is wired from Key Vault.
 */
@Component
public class FirebaseConfig {

    @PostConstruct
    public void init() {
        if (!FirebaseApp.getApps().isEmpty()) return;
        try {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.getApplicationDefault())
                    .build();
            FirebaseApp.initializeApp(options);
        } catch (IOException e) {
            System.err.println("WARNING: Firebase Admin SDK could not be initialized (Application Default Credentials not found). Running in local bypass mode.");
        }
    }
}
