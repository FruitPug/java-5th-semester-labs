package com.example.lab1.infrastructure.security;

import com.example.lab1.domain.exception.ApiKeyAuthenticationException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    static final String PRINCIPAL = "api-key-client";

    private final String headerName;
    private final List<byte[]> keyHashes;
    private final AuthenticationEntryPoint entryPoint;

    public ApiKeyAuthenticationFilter(ApiKeyProperties properties, AuthenticationEntryPoint entryPoint) {
        this.headerName = properties.apiKeyHeader();
        this.keyHashes = properties.apiKeyHashes().stream().map(HexFormat.of()::parseHex).toList();
        this.entryPoint = entryPoint;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String apiKey = request.getHeader(headerName);

        if (apiKey == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!isValid(apiKey)) {
            SecurityContextHolder.clearContext();
            entryPoint.commence(request, response, new ApiKeyAuthenticationException("Invalid API key"));
            return;
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                PRINCIPAL, null, List.of(new SimpleGrantedAuthority(SecurityConfig.READ_AUTHORITY))));
        SecurityContextHolder.setContext(context);

        filterChain.doFilter(request, response);
    }

    private boolean isValid(String candidate) {
        byte[] candidateHash = sha256(candidate);
        boolean valid = false;
        for (byte[] keyHash : keyHashes) {
            valid |= MessageDigest.isEqual(keyHash, candidateHash);
        }
        return valid;
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is guaranteed to be available on every JVM", e);
        }
    }
}
