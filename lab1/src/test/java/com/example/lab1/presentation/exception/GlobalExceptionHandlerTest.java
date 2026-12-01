package com.example.lab1.presentation.exception;

import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.exception.ProductNotFoundException;
import com.example.lab1.presentation.exceptionHandler.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.net.URI;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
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
    void handleValidationException_ShouldReturnBadRequestWithFieldErrors() {
        request.setRequestURI("/api/products");
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "createProductRequest");
        bindingResult.addError(new FieldError("createProductRequest", "name", "must not be blank"));
        bindingResult.addError(new FieldError("createProductRequest", "price", "must be greater than 0"));
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ProblemDetail> response = exceptionHandler.handleValidationException(exception, request);

        assertProblem(response, HttpStatus.BAD_REQUEST, "https://cosmo-cats.market/errors/validation", "Validation failed",
                "Field 'name' must not be blank. Field 'price' must be greater than 0.", "/api/products");
    }

    @Test
    void handleProductNotFound_ShouldReturnNotFoundWithErrorDetails() {
        UUID productId = UUID.randomUUID();
        String path = "/api/products/" + productId;
        request.setRequestURI(path);
        ProductNotFoundException exception = new ProductNotFoundException(productId);

        ResponseEntity<ProblemDetail> response = exceptionHandler.handleProductNotFound(exception, request);

        assertProblem(response, HttpStatus.NOT_FOUND, "https://cosmo-cats.market/errors/not-found", "Product not found",
                exception.getMessage(), path);
    }

    @Test
    void handleCategoryNotFound_ShouldReturnNotFoundWithErrorDetails() {
        UUID categoryId = UUID.randomUUID();
        String path = "/api/categories/" + categoryId;
        request.setRequestURI(path);
        CategoryNotFoundException exception = new CategoryNotFoundException(categoryId);

        ResponseEntity<ProblemDetail> response = exceptionHandler.handleCategoryNotFound(exception, request);

        assertProblem(response, HttpStatus.NOT_FOUND, "https://cosmo-cats.market/errors/not-found", "Category not found",
                exception.getMessage(), path);
    }

    @Test
    void handleIllegalArgumentException_ShouldReturnBadRequestWithErrorDetails() {
        String path = "/api/products";
        request.setRequestURI(path);
        IllegalArgumentException exception = new IllegalArgumentException("Page index must not be less than zero");

        ResponseEntity<ProblemDetail> response = exceptionHandler.handleIllegalArgumentException(exception, request);

        assertProblem(response, HttpStatus.BAD_REQUEST, "https://cosmo-cats.market/errors/validation", "Validation failed",
                exception.getMessage(), path);
    }

    @Test
    void handleUnexpectedException_ShouldReturnInternalServerError() {
        String path = "/api/unexpected";
        request.setRequestURI(path);

        ResponseEntity<ProblemDetail> response = exceptionHandler.handleUnexpectedException(request);

        assertProblem(response, HttpStatus.INTERNAL_SERVER_ERROR, "https://cosmo-cats.market/errors/internal",
                "Internal server error", "An unexpected error has occurred.", path);
    }

    private void assertProblem(
            ResponseEntity<ProblemDetail> response,
            HttpStatus status,
            String type,
            String title,
            String detail,
            String instance
    ) {
        assertNotNull(response);
        assertEquals(status, response.getStatusCode());

        ProblemDetail body = response.getBody();
        assertNotNull(body);
        assertEquals(URI.create(type), body.getType());
        assertEquals(title, body.getTitle());
        assertEquals(status.value(), body.getStatus());
        assertEquals(detail, body.getDetail());
        assertNull(body.getInstance());
        assert body.getProperties() != null;
        assertEquals(status.value(), body.getProperties().get("status"));
        assertEquals(URI.create(instance), body.getProperties().get("instance"));
    }
}
