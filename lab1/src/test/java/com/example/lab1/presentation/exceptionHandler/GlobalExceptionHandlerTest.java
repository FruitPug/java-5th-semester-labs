package com.example.lab1.presentation.exceptionHandler;

import com.example.lab1.domain.exception.ApiKeyAuthenticationException;
import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.exception.OrderNotFoundException;
import com.example.lab1.domain.exception.ProductNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest();
    }

    @Test
    void handleValidationException_ShouldReturnProblemDetailWithFieldErrors() {
        request.setRequestURI("/api/products");
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "name", "must not be blank"));
        bindingResult.addError(new FieldError("request", "price", "must be greater than 0"));
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ProblemDetail> response = exceptionHandler.handleValidationException(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertProblem(response.getBody(), "Validation failed", HttpStatus.BAD_REQUEST,
                "Field 'name' must not be blank. Field 'price' must be greater than 0.",
                "https://cosmo-cats.market/errors/validation", "/api/products");
    }

    @Test
    void handleCategoryProductAndOrderNotFound_ShouldReturnNotFoundProblems() {
        request.setRequestURI("/api/not-found");

        assertProblem(exceptionHandler.handleCategoryNotFound(new CategoryNotFoundException(1L), request).getBody(),
                "Category not found", HttpStatus.NOT_FOUND, "Category with id '1' was not found.",
                "https://cosmo-cats.market/errors/not-found", "/api/not-found");
        assertProblem(exceptionHandler.handleProductNotFound(new ProductNotFoundException(2L), request).getBody(),
                "Product not found", HttpStatus.NOT_FOUND, "Product with id '2' was not found.",
                "https://cosmo-cats.market/errors/not-found", "/api/not-found");
        assertProblem(exceptionHandler.handleOrderNotFound(new OrderNotFoundException("ORD-3"), request).getBody(),
                "Order not found", HttpStatus.NOT_FOUND, "Order with number 'ORD-3' was not found.",
                "https://cosmo-cats.market/errors/not-found", "/api/not-found");
    }

    @Test
    void handleMethodValidationException_ShouldReturnBadRequestProblem() {
        request.setRequestURI("/api/orders");
        HandlerMethodValidationException exception = mock(HandlerMethodValidationException.class);
        when(exception.isForReturnValue()).thenReturn(false);

        ResponseEntity<ProblemDetail> response = exceptionHandler.handleMethodValidationException(exception, request);

        assertProblem(response.getBody(), "Validation failed", HttpStatus.BAD_REQUEST, "Request validation failed.",
                "https://cosmo-cats.market/errors/validation", "/api/orders");
    }

    @Test
    void handleIllegalArgumentException_ShouldReturnBadRequestProblem() {
        request.setRequestURI("/api/products");

        ResponseEntity<ProblemDetail> response = exceptionHandler.handleIllegalArgumentException(
                new IllegalArgumentException("Invalid page"), request);

        assertProblem(response.getBody(), "Validation failed", HttpStatus.BAD_REQUEST, "Invalid page",
                "https://cosmo-cats.market/errors/validation", "/api/products");
    }

    @Test
    void handleUnexpectedException_ShouldReturnInternalServerErrorProblem() {
        request.setRequestURI("/api/unexpected");

        ResponseEntity<ProblemDetail> response = exceptionHandler.handleUnexpectedException(request);

        assertProblem(response.getBody(), "Internal server error", HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error has occurred.", "https://cosmo-cats.market/errors/internal", "/api/unexpected");
    }

    @Test
    void handleInvalidApiKey_ShouldReturnUnauthorizedProblem() {
        request.setRequestURI("/api/products");

        ResponseEntity<ProblemDetail> response =
                exceptionHandler.handleInvalidApiKey(new ApiKeyAuthenticationException("Invalid API key"), request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertProblem(response.getBody(), "Unauthorized", HttpStatus.UNAUTHORIZED, "Invalid API key.",
                "https://cosmo-cats.market/errors/unauthorized", "/api/products");
    }

    @Test
    void handleInvalidBearerToken_ShouldReturnUnauthorizedProblem() {
        request.setRequestURI("/api/products");

        ResponseEntity<ProblemDetail> response =
                exceptionHandler.handleInvalidBearerToken(new OAuth2AuthenticationException("invalid_token"), request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertProblem(response.getBody(), "Unauthorized", HttpStatus.UNAUTHORIZED, "Invalid or expired bearer token.",
                "https://cosmo-cats.market/errors/unauthorized", "/api/products");
    }

    @Test
    void handleAuthenticationRequired_ShouldReturnUnauthorizedProblem() {
        request.setRequestURI("/api/products");

        ResponseEntity<ProblemDetail> response =
                exceptionHandler.handleAuthenticationRequired(new InsufficientAuthenticationException("no credentials"), request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertProblem(response.getBody(), "Unauthorized", HttpStatus.UNAUTHORIZED,
                "Authentication is required: provide a Bearer token or an API key header.",
                "https://cosmo-cats.market/errors/unauthorized", "/api/products");
    }

    @Test
    void handleAccessDenied_ShouldReturnForbiddenProblem() {
        request.setRequestURI("/api/products");

        ResponseEntity<ProblemDetail> response =
                exceptionHandler.handleAccessDenied(new AccessDeniedException("Access Denied"), request);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertProblem(response.getBody(), "Forbidden", HttpStatus.FORBIDDEN,
                "You do not have permission to perform this action.",
                "https://cosmo-cats.market/errors/forbidden", "/api/products");
    }

    private static void assertProblem(
            ProblemDetail body,
            String title,
            HttpStatus status,
            String detail,
            String type,
            String instance
    ) {
        assertNotNull(body);
        assertEquals(title, body.getTitle());
        assertEquals(status.value(), body.getStatus());
        assertEquals(detail, body.getDetail());
        assertEquals(URI.create(type), body.getType());
        assertNotNull(body.getProperties());
        assertEquals(status.value(), body.getProperties().get("status"));
        assertEquals(URI.create(instance), body.getProperties().get("instance"));
    }
}
