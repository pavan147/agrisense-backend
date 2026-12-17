package com.agrisense.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.ErrorResponse;
import java.time.Instant;
import java.util.TreeMap;
import static org.springframework.http.HttpStatus.*;

@Slf4j
@RestControllerAdvice
public class ApiAdvice {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(BAD_REQUEST)
    ApiError validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        var fields = new TreeMap<String, String>();
        ex.getFieldErrors().forEach(error -> fields.putIfAbsent(
                error.getField().equals("passwordValid") ? "password" : error.getField(), error.getDefaultMessage()));
        return new ApiError(Instant.now(), 400, "VALIDATION_FAILED", "Invalid request", request.getRequestURI(), fields);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(BAD_REQUEST)
    ApiError malformed(HttpServletRequest request) {
        return ApiError.of(BAD_REQUEST, "VALIDATION_FAILED", "Invalid request", request.getRequestURI());
    }

    @ExceptionHandler(DuplicateEmailException.class)
    @ResponseStatus(CONFLICT)
    ApiError duplicate(HttpServletRequest request) {
        return ApiError.of(CONFLICT, "DUPLICATE_EMAIL", "Email already registered", request.getRequestURI());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(CONFLICT)
    ApiError constraint(HttpServletRequest request) {
        return ApiError.of(CONFLICT, "DATA_CONFLICT", "Data constraint violation", request.getRequestURI());
    }

    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(UNAUTHORIZED)
    ApiError invalid(HttpServletRequest request) {
        return ApiError.of(UNAUTHORIZED, "AUTHENTICATION_FAILED", "Invalid credentials", request.getRequestURI());
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(FORBIDDEN)
    ApiError denied(HttpServletRequest request) {
        return ApiError.of(FORBIDDEN, "ACCESS_DENIED", "Access denied", request.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception ex, HttpServletRequest request) {
        if (ex instanceof ErrorResponse error) {
            HttpStatus status = HttpStatus.valueOf(error.getStatusCode().value());
            return ResponseEntity.status(status).body(ApiError.of(status, status.name(),
                    status.getReasonPhrase(), request.getRequestURI()));
        }
        log.error("Unhandled request failure of type {}", ex.getClass().getName());
        return ResponseEntity.internalServerError().body(ApiError.of(INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR", "Unexpected server error", request.getRequestURI()));
    }
}
