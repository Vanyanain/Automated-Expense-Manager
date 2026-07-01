package com.smartwallet.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Smart Wallet cloud helpers. Stateless services that sit beside the
 * offline-first Android app: encrypted blob backup, an exchange-rate proxy with
 * caching, and server-side PDF report rendering. Every protected endpoint
 * verifies a Firebase ID token (see {@code FirebaseAuthFilter}).
 */
@SpringBootApplication
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
