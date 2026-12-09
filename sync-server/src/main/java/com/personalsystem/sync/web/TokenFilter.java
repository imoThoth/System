package com.personalsystem.sync.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Every request except /v1/health must carry "Authorization: Bearer <token>".
 * The comparison takes the same time whether the token is right or wrong, so it can't be guessed by timing.
 */
@Component
class TokenFilter extends OncePerRequestFilter {
    static final String UNAUTHORIZED = """
        {"type":"https://homeserver/problems/unauthorized","title":"Missing or wrong token","status":401,"detail":"Send Authorization: Bearer <token>."}""";

    private final byte[] token;

    TokenFilter(@Value("${sync.token}") String token) {
        if (token.length() < 32) {
            throw new IllegalStateException("sync.token must be at least 32 characters");
        }
        this.token = token.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().equals("/v1/health");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        byte[] given = header != null && header.startsWith("Bearer ")
                ? header.substring("Bearer ".length()).getBytes(StandardCharsets.UTF_8)
                : new byte[0];
        if (MessageDigest.isEqual(given, token)) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/problem+json");
        response.getWriter().write(UNAUTHORIZED);
    }
}
