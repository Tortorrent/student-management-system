package com.sms.exception;

/**
 * Thrown when input data violates domain validation rules.
 */
public class ValidationException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
