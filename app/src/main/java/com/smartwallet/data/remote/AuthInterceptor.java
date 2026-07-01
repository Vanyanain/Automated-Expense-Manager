package com.smartwallet.data.remote;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;

import java.io.IOException;
import java.util.concurrent.ExecutionException;

import javax.inject.Inject;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Adds {@code Authorization: Bearer <firebase-id-token>} to outgoing requests.
 *
 * OkHttp interceptors run on a background thread, so it's safe to block on the
 * Firebase token Task here with {@link Tasks#await}. If there's no signed-in
 * user (or the token can't be fetched) the request proceeds unauthenticated and
 * the server returns 401 — handled by the caller.
 */
public class AuthInterceptor implements Interceptor {

    private final FirebaseAuth firebaseAuth;

    @Inject
    public AuthInterceptor(FirebaseAuth firebaseAuth) {
        this.firebaseAuth = firebaseAuth;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        String token = currentToken();
        if (token == null) {
            return chain.proceed(original);
        }
        Request authorized = original.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
        return chain.proceed(authorized);
    }

    /**
     * Synchronously fetch the current user's ID token, or null. Package-visible
     * and extracted so it can be unit-tested with a fake FirebaseAuth.
     */
    String currentToken() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) return null;
        try {
            GetTokenResult result = Tasks.await(user.getIdToken(false));
            return result != null ? result.getToken() : null;
        } catch (ExecutionException | InterruptedException e) {
            return null;
        }
    }
}
