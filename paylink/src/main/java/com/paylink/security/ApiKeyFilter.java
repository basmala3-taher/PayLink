package com.paylink.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Minimal shared-secret protection for the endpoints that must not be public.
 *
 * <ul>
 *   <li>Staff endpoints (admin, support, reconciliation, biller catalogue changes, account
 *       block/verify, payment history) need the header {@code X-Api-Key}.</li>
 *   <li>The biller callback needs the header {@code X-Callback-Secret}, so nobody can
 *       confirm or fail a payment by posting to it.</li>
 * </ul>
 *
 * A rule is switched off when its secret is blank (unit tests, first local run). Docker
 * Compose sets both secrets. This is not customer authentication: customer-facing
 * endpoints still trust the caller, which a real deployment would put behind a gateway.
 */
@Component
public class ApiKeyFilter extends OncePerRequestFilter {

    static final String STAFF_HEADER = "X-Api-Key";
    static final String CALLBACK_HEADER = "X-Callback-Secret";
    private static final Pattern CALLBACK_PATH = Pattern.compile("^/api/v1/payments/[^/]+/callback$");
    private static final Pattern PAYMENT_HISTORY = Pattern.compile("^/api/v1/payments/[^/]+/history$");
    private static final Pattern ACCOUNT_STAFF = Pattern.compile("^/api/accounts/[^/]+/(block|verify)$");

    private final String staffKey;
    private final String callbackSecret;

    public ApiKeyFilter(@Value("${paylink.security.staff-api-key:}") String staffKey,
                        @Value("${paylink.security.callback-secret:}") String callbackSecret) {
        this.staffKey = staffKey == null ? "" : staffKey;
        this.callbackSecret = callbackSecret == null ? "" : callbackSecret;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String method = request.getMethod();

        if (isCallback(path, method)) {
            if (!callbackSecret.isEmpty() && !matches(callbackSecret, request.getHeader(CALLBACK_HEADER))) {
                reject(response, "Missing or invalid " + CALLBACK_HEADER);
                return;
            }
        } else if (isStaff(path, method)) {
            if (!staffKey.isEmpty() && !matches(staffKey, request.getHeader(STAFF_HEADER))) {
                reject(response, "Missing or invalid " + STAFF_HEADER);
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private boolean isCallback(String path, String method) {
        return "POST".equals(method) && CALLBACK_PATH.matcher(path).matches();
    }

    private boolean isStaff(String path, String method) {
        if (path.startsWith("/api/admin/") || path.startsWith("/api/reconciliation/")) {
            return true;
        }
        if (path.startsWith("/api/billers") && !"GET".equals(method)) {
            return true;
        }
        if (ACCOUNT_STAFF.matcher(path).matches()) {
            return true;
        }
        return "GET".equals(method) && PAYMENT_HISTORY.matcher(path).matches();
    }

    private static boolean matches(String expected, String actual) {
        if (actual == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    private static void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
