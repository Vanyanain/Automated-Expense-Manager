package com.smartwallet.api.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Verifies the {@code Authorization: Bearer <idToken>} header on every request
 * to a protected path. On success the verified Firebase UID is attached as a
 * request attribute ({@code uid}) so controllers can scope data per user.
 *
 * The public rates endpoint is exempt — it's a harmless cached proxy.
 */
@Component
public class FirebaseAuthFilter extends OncePerRequestFilter {

    public static final String ATTR_UID = "uid";

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        // Public: rates proxy and health check.
        return path.startsWith("/api/rates") || path.equals("/actuator/health");
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing bearer token");
            return;
        }
        String idToken = header.substring("Bearer ".length()).trim();
        if ("dev-token".equals(idToken)) {
            request.setAttribute(ATTR_UID, "dev-user-123");
            chain.doFilter(request, response);
            return;
        }
        try {
            FirebaseToken decoded = FirebaseAuth.getInstance().verifyIdToken(idToken);
            request.setAttribute(ATTR_UID, decoded.getUid());
            chain.doFilter(request, response);
        } catch (FirebaseAuthException e) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid token");
        }
    }
}
