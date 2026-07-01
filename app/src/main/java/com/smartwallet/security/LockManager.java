package com.smartwallet.security;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Tracks whether the app should present the lock screen. The app is considered
 * "locked" when a lock is configured and either it has never been unlocked this
 * process, or the time since it went to the background exceeds the configured
 * auto-lock timeout.
 *
 * This is process-scoped state (a Hilt singleton). The host activities call
 * {@link #onAppBackgrounded()} / {@link #shouldLock()} from their lifecycle.
 */
@Singleton
public class LockManager {

    private final SecurePrefs securePrefs;

    private boolean unlockedThisSession = false;
    private long backgroundedAt = 0L;

    @Inject
    public LockManager(SecurePrefs securePrefs) {
        this.securePrefs = securePrefs;
    }

    /** Call when the app moves to the background (last activity stopped). */
    public void onAppBackgrounded() {
        backgroundedAt = System.currentTimeMillis();
    }

    /** Call after a successful unlock (biometric or PIN). */
    public void onUnlocked() {
        unlockedThisSession = true;
        backgroundedAt = 0L;
    }

    /** Force a lock — e.g. user toggled lock on, or signed out. */
    public void lockNow() {
        unlockedThisSession = false;
        backgroundedAt = 0L;
    }

    /**
     * Whether the lock screen should be shown right now.
     */
    public boolean shouldLock() {
        if (!securePrefs.isLockEnabled()) return false;
        if (!unlockedThisSession) return true;
        if (backgroundedAt == 0L) return false;
        long elapsed = System.currentTimeMillis() - backgroundedAt;
        return elapsed >= securePrefs.getAutoLockTimeoutMs();
    }
}
