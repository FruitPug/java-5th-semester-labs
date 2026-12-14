package com.example.lab1.infrastructure.security;

import org.springframework.security.core.AuthenticationException;

public class ApiKeyAuthenticationException extends AuthenticationException {

    public ApiKeyAuthenticationException(String message) {
        super(message);
    }
}
