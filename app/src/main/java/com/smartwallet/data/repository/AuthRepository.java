package com.smartwallet.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Thin wrapper around FirebaseAuth. Exposes the current user, sign-in/up flows,
 * password reset, Google credential sign-in, and ID-token retrieval (used by the
 * networking layer to authenticate against the Azure backend).
 */
@Singleton
public class AuthRepository {

    /** Result of an auth attempt — success carries the user, failure a message. */
    public static class Result {
        public final boolean success;
        @Nullable public final FirebaseUser user;
        @Nullable public final String error;
        private Result(boolean s, @Nullable FirebaseUser u, @Nullable String e) {
            success = s; user = u; error = e;
        }
        static Result ok(FirebaseUser u) { return new Result(true, u, null); }
        static Result fail(String e) { return new Result(false, null, e); }
    }

    public interface Callback { void onResult(@NonNull Result result); }

    private final FirebaseAuth auth;

    @Inject
    public AuthRepository(FirebaseAuth auth) {
        this.auth = auth;
    }

    @Nullable
    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    public void signInWithEmail(String email, String password, Callback cb) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> deliver(task, cb));
    }

    public void signUpWithEmail(String email, String password, Callback cb) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> deliver(task, cb));
    }

    public void signInWithGoogleIdToken(String idToken, Callback cb) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        auth.signInWithCredential(credential)
                .addOnCompleteListener(task -> deliver(task, cb));
    }

    public void sendPasswordReset(String email, Callback cb) {
        auth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) cb.onResult(Result.ok(auth.getCurrentUser()));
                    else cb.onResult(Result.fail(messageOf(task)));
                });
    }

    public void signOut() {
        auth.signOut();
    }

    /**
     * Fetch a fresh Firebase ID token for backend calls. Returns a LiveData that
     * emits the token or null. Used by AuthInterceptor (which blocks via Tasks.await).
     */
    public LiveData<String> getIdToken(boolean forceRefresh) {
        MutableLiveData<String> live = new MutableLiveData<>();
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) { live.setValue(null); return live; }
        user.getIdToken(forceRefresh).addOnCompleteListener(task ->
                live.setValue(task.isSuccessful() && task.getResult() != null
                        ? task.getResult().getToken() : null));
        return live;
    }

    private void deliver(Task<com.google.firebase.auth.AuthResult> task, Callback cb) {
        if (task.isSuccessful()) {
            cb.onResult(Result.ok(auth.getCurrentUser()));
        } else {
            cb.onResult(Result.fail(messageOf(task)));
        }
    }

    private String messageOf(Task<?> task) {
        Exception e = task.getException();
        return e != null && e.getMessage() != null ? e.getMessage() : "Authentication failed";
    }
    /** Delete the Firebase user account. Result delivered on the callback. */
    public void deleteAccount(Callback cb) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            cb.onResult(new Result(false, null, "Not signed in"));
            return;
        }
        user.delete().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                cb.onResult(new Result(true, null, null));
            } else {
                String msg = task.getException() != null
                        ? task.getException().getMessage() : "Delete failed";
                cb.onResult(new Result(false, null, msg));
            }
        });
    }
}
