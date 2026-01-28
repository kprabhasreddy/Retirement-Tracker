package com.retirement.exception;

/**
 * Exception thrown when a contribution is invalid.
 * Examples: exceeds IRS limits, negative amount, invalid date.
 */
public class InvalidContributionException extends RuntimeException {

    private final String errorCode;

    public InvalidContributionException(String message) {
        super(message);
        this.errorCode = "INVALID_CONTRIBUTION";
    }

    public InvalidContributionException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public InvalidContributionException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "INVALID_CONTRIBUTION";
    }

    public String getErrorCode() {
        return errorCode;
    }
}
