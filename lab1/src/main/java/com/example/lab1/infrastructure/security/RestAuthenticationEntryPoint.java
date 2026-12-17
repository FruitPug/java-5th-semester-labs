package com.example.lab1.infrastructure.security;

import com.example.lab1.domain.exception.ApiKeyAuthenticationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.servlet.HandlerExceptionResolver;

public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final HandlerExceptionResolver exceptionResolver;

    public RestAuthenticationEntryPoint(HandlerExceptionResolver exceptionResolver) {
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    public void commence(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull AuthenticationException exception
    ) {
        String challenge;

        if (exception instanceof ApiKeyAuthenticationException) {
            challenge = "ApiKey";
        } else if (exception instanceof OAuth2AuthenticationException) {
            challenge = "Bearer error=\"invalid_token\"";
        } else {
            challenge = "Bearer";
        }

        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, challenge);
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        exceptionResolver.resolveException(request, response, null, exception);
    }
}
