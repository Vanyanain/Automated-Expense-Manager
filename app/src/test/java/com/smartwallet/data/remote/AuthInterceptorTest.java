package com.smartwallet.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;

import org.junit.Test;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Unit tests for {@link AuthInterceptor}. We mock FirebaseAuth and feed a fake
 * OkHttp chain, asserting that the Authorization header is present (or absent)
 * based on the signed-in state.
 */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner.class)
public class AuthInterceptorTest {

    /** A minimal fake chain that captures the request the interceptor forwards. */
    private static class FakeChain implements Interceptor.Chain {
        Request forwarded;
        private final Request request;
        FakeChain(Request request) { this.request = request; }

        @Override public Request request() { return request; }

        @Override public Response proceed(Request request) throws IOException {
            this.forwarded = request;
            return new Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200).message("OK")
                    .body(ResponseBody.create(new byte[0], null))
                    .build();
        }

        // Unused chain methods.
        @Override public okhttp3.Connection connection() { return null; }
        @Override public okhttp3.Call call() { return null; }
        @Override public int connectTimeoutMillis() { return 0; }
        @Override public Interceptor.Chain withConnectTimeout(int t, java.util.concurrent.TimeUnit u) { return this; }
        @Override public int readTimeoutMillis() { return 0; }
        @Override public Interceptor.Chain withReadTimeout(int t, java.util.concurrent.TimeUnit u) { return this; }
        @Override public int writeTimeoutMillis() { return 0; }
        @Override public Interceptor.Chain withWriteTimeout(int t, java.util.concurrent.TimeUnit u) { return this; }
    }

    @Test
    public void noUser_passesThroughWithoutAuthHeader() throws IOException {
        FirebaseAuth auth = mock(FirebaseAuth.class);
        when(auth.getCurrentUser()).thenReturn(null);

        AuthInterceptor interceptor = new AuthInterceptor(auth);
        FakeChain chain = new FakeChain(
                new Request.Builder().url("https://api.example.com/api/backup").build());

        interceptor.intercept(chain);

        assertNull(chain.forwarded.header("Authorization"));
    }

    @Test
    public void signedInUser_injectsBearerToken() throws Exception {
        FirebaseAuth auth = mock(FirebaseAuth.class);
        FirebaseUser user = mock(FirebaseUser.class);
        GetTokenResult tokenResult = mock(GetTokenResult.class);

        when(tokenResult.getToken()).thenReturn("test-id-token");
        when(user.getIdToken(false)).thenReturn(Tasks.forResult(tokenResult));
        when(auth.getCurrentUser()).thenReturn(user);

        AuthInterceptor interceptor = new AuthInterceptor(auth);
        FakeChain chain = new FakeChain(
                new Request.Builder().url("https://api.example.com/api/backup").build());

        java.util.concurrent.Future<?> future = java.util.concurrent.Executors.newSingleThreadExecutor().submit(() -> {
            try {
                interceptor.intercept(chain);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        future.get();

        assertEquals("Bearer test-id-token", chain.forwarded.header("Authorization"));
    }

    @Test
    public void currentToken_returnsNullWhenNoUser() {
        FirebaseAuth auth = mock(FirebaseAuth.class);
        when(auth.getCurrentUser()).thenReturn(null);
        AuthInterceptor interceptor = new AuthInterceptor(auth);
        assertNull(interceptor.currentToken());
    }
}
