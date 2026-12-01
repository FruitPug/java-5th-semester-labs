package com.example.lab1.presentation.exceptionHandlers;

import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.exception.ProductNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final URI VALIDATION_ERROR = URI.create("https://cosmo-cats.market/errors/validation");
    private static final URI NOT_FOUND_ERROR = URI.create("https://cosmo-cats.market/errors/not-found");
    private static final URI INTERNAL_ERROR = URI.create("https://cosmo-cats.market/errors/internal");

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidationException(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        String detail = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> "Field '%s' %s."
                        .formatted(
                                error.getField(),
                                error.getDefaultMessage()
                        ))
                .collect(Collectors.joining(" "));

        ProblemDetail response = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        response.setType(VALIDATION_ERROR);
        response.setTitle("Validation failed");
        response.setProperty("status", HttpStatus.BAD_REQUEST.value());
        response.setProperty("instance", URI.create(request.getRequestURI()));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleProductNotFound(
            ProductNotFoundException exception,
            HttpServletRequest request
    ) {
        ProblemDetail response = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        response.setType(NOT_FOUND_ERROR);
        response.setTitle("Product not found");
        response.setProperty("status", HttpStatus.NOT_FOUND.value());
        response.setProperty("instance", URI.create(request.getRequestURI()));

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleCategoryNotFound(
            CategoryNotFoundException exception,
            HttpServletRequest request
    ) {
        ProblemDetail response = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        response.setType(NOT_FOUND_ERROR);
        response.setTitle("Category not found");
        response.setProperty("status", HttpStatus.NOT_FOUND.value());
        response.setProperty("instance", URI.create(request.getRequestURI()));

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgumentException(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        ProblemDetail response = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        response.setType(VALIDATION_ERROR);
        response.setTitle("Validation failed");
        response.setProperty("status", HttpStatus.BAD_REQUEST.value());
        response.setProperty("instance", URI.create(request.getRequestURI()));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpectedException(
            HttpServletRequest request
    ) {
        ProblemDetail response = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error has occurred.");
        response.setType(INTERNAL_ERROR);
        response.setTitle("Internal server error");
        response.setProperty("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        response.setProperty("instance", URI.create(request.getRequestURI()));

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
