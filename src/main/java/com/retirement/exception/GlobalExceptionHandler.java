package com.retirement.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Global exception handler for REST API.
 * Provides consistent error responses across the application.
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Error response structure.
     */
    public record ErrorResponse(
            LocalDateTime timestamp,
            int status,
            String error,
            String message,
            String errorCode,
            Map<String, String> details
    ) {
        public ErrorResponse(int status, String error, String message, String errorCode) {
            this(LocalDateTime.now(), status, error, message, errorCode, null);
        }

        public ErrorResponse(int status, String error, String message, String errorCode, Map<String, String> details) {
            this(LocalDateTime.now(), status, error, message, errorCode, details);
        }
    }

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEmployeeNotFound(EmployeeNotFoundException ex) {
        log.warn("Employee not found: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(404, "Not Found", ex.getMessage(), "EMPLOYEE_NOT_FOUND"));
    }

    @ExceptionHandler(InvalidContributionException.class)
    public ResponseEntity<ErrorResponse> handleInvalidContribution(InvalidContributionException ex) {
        log.warn("Invalid contribution: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(400, "Bad Request", ex.getMessage(), ex.getErrorCode()));
    }

    @ExceptionHandler(ContributionLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleContributionLimitExceeded(ContributionLimitExceededException ex) {
        log.warn("Contribution limit exceeded: {}", ex.getMessage());
        Map<String, String> details = new HashMap<>();
        details.put("attemptedAmount", ex.getAttemptedAmount().toString());
        details.put("currentYtd", ex.getCurrentYtd().toString());
        details.put("annualLimit", ex.getAnnualLimit().toString());
        details.put("remainingAllowance", ex.getRemainingAllowance().toString());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(400, "Bad Request", ex.getMessage(), ex.getErrorCode(), details));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        log.warn("Validation failed: {}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(400, "Validation Failed",
                        "One or more fields have invalid values", "VALIDATION_ERROR", errors));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse(403, "Forbidden",
                        "You do not have permission to access this resource", "ACCESS_DENIED"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error occurred", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(500, "Internal Server Error",
                        "An unexpected error occurred", "INTERNAL_ERROR"));
    }
}
