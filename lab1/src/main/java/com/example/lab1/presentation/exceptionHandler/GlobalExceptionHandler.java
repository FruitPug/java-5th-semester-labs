package com.example.lab1.presentation.exceptionHandler;

import com.example.lab1.domain.exception.ApiKeyAuthenticationException;
import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.exception.OrderNotFoundException;
import com.example.lab1.domain.exception.ProductNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.net.URI;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final URI VALIDATION_ERROR = URI.create("https://cosmo-cats.market/errors/validation");
    private static final URI NOT_FOUND_ERROR = URI.create("https://cosmo-cats.market/errors/not-found");
    private static final URI INTERNAL_ERROR = URI.create("https://cosmo-cats.market/errors/internal");
    private static final URI UNAUTHORIZED_ERROR = URI.create("https://cosmo-cats.market/errors/unauthorized");
    private static final URI FORBIDDEN_ERROR = URI.create("https://cosmo-cats.market/errors/forbidden");

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidationException(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        String detail = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> "Field '%s' %s.".formatted(error.getField(), error.getDefaultMessage()))
                .collect(Collectors.joining(" "));

        return errorResponse(
                HttpStatus.BAD_REQUEST,
                VALIDATION_ERROR,
                "Validation failed",
                detail,
                request
        );
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleProductNotFound(
            ProductNotFoundException exception,
            HttpServletRequest request
    ) {
        return errorResponse(
                HttpStatus.NOT_FOUND,
                NOT_FOUND_ERROR,
                "Product not found",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleCategoryNotFound(
            CategoryNotFoundException exception,
            HttpServletRequest request
    ) {
        return errorResponse(
                HttpStatus.NOT_FOUND,
                NOT_FOUND_ERROR,
                "Category not found",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleOrderNotFound(
            OrderNotFoundException exception,
            HttpServletRequest request
    ) {
        return errorResponse(
                HttpStatus.NOT_FOUND,
                NOT_FOUND_ERROR,
                "Order not found",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ProblemDetail> handleMethodValidationException(
            HandlerMethodValidationException exception,
            HttpServletRequest request
    ) {
        if (exception.isForReturnValue()) {
            return handleUnexpectedException(request);
        }

        return errorResponse(
                HttpStatus.BAD_REQUEST,
                VALIDATION_ERROR,
                "Validation failed",
                "Request validation failed.",
                request
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgumentException(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        return errorResponse(
                HttpStatus.BAD_REQUEST,
                VALIDATION_ERROR,
                "Validation failed",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(ApiKeyAuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleInvalidApiKey(
            ApiKeyAuthenticationException exception,
            HttpServletRequest request
    ) {
        return unauthorized("Invalid API key.", request);
    }

    @ExceptionHandler(OAuth2AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleInvalidBearerToken(
            OAuth2AuthenticationException exception,
            HttpServletRequest request
    ) {
        return unauthorized("Invalid or expired bearer token.", request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthenticationRequired(
            AuthenticationException exception,
            HttpServletRequest request
    ) {
        return unauthorized("Authentication is required: provide a Bearer token or an API key header.", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(
            AccessDeniedException exception,
            HttpServletRequest request
    ) {
        return errorResponse(
                HttpStatus.FORBIDDEN,
                FORBIDDEN_ERROR,
                "Forbidden",
                "You do not have permission to perform this action.",
                request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpectedException(HttpServletRequest request) {
        return errorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                INTERNAL_ERROR,
                "Internal server error",
                "An unexpected error has occurred.",
                request
        );
    }

    private ResponseEntity<ProblemDetail> unauthorized(String detail, HttpServletRequest request) {
        return errorResponse(HttpStatus.UNAUTHORIZED, UNAUTHORIZED_ERROR, "Unauthorized", detail, request);
    }

    private ResponseEntity<ProblemDetail> errorResponse(
            HttpStatus status,
            URI type,
            String title,
            String detail,
            HttpServletRequest request
    ) {
        ProblemDetail response = ProblemDetail.forStatusAndDetail(status, detail);
        response.setType(type);
        response.setTitle(title);
        response.setProperty("status", status.value());
        response.setProperty("instance", URI.create(request.getRequestURI()));
        return ResponseEntity.status(status).body(response);
    }
}
