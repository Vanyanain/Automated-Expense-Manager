package com.smartwallet.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.crashlytics.FirebaseCrashlytics;

/**
 * Thin wrapper over Crashlytics that enforces a privacy rule: NO PII ever
 * attaches to a crash report. We record screen names, the last DAO call, and a
 * coarse auth state — never merchant names, amounts, notes, emails, or
 * locations.
 */
public final class CrashReporter {

    private static final String KEY_SCREEN = "current_screen";
    private static final String KEY_LAST_DAO = "last_dao_call";
    private static final String KEY_AUTH_STATE = "auth_state";
    private static final String KEY_SMS_OPT_IN = "sms_opt_in";

    private CrashReporter() {}

    private static FirebaseCrashlytics fc() {
        return FirebaseCrashlytics.getInstance();
    }

    public static void setScreen(@NonNull String screenName) {
        fc().setCustomKey(KEY_SCREEN, screenName);
    }

    /** Record the name of the last DAO method invoked (method name only, no args). */
    public static void setLastDaoCall(@NonNull String daoMethod) {
        fc().setCustomKey(KEY_LAST_DAO, daoMethod);
    }

    /** Coarse auth state: "signed_out" | "signed_in" | "locked". No user id. */
    public static void setAuthState(@NonNull String state) {
        fc().setCustomKey(KEY_AUTH_STATE, state);
    }

    public static void setSmsOptIn(boolean enabled) {
        fc().setCustomKey(KEY_SMS_OPT_IN, enabled);
    }

    /**
     * Log a non-fatal with a scrubbed message. Callers MUST NOT pass user
     * content; only pass developer-controlled strings.
     */
    public static void logNonFatal(@NonNull String safeMessage, @Nullable Throwable t) {
        fc().log(safeMessage);
        if (t != null) fc().recordException(t);
    }

    /** Clear identifying state on sign-out. */
    public static void clearUser() {
        fc().setUserId("");
        fc().setCustomKey(KEY_AUTH_STATE, "signed_out");
    }
}
