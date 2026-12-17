package com.example.lab1.domain.exception;

import org.springframework.security.core.AuthenticationException;

public class ApiKeyAuthenticationException extends AuthenticationException {

    public ApiKeyAuthenticationException(String message) {
        super(message);
    }
}
