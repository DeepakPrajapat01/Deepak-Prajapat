package com.portfolio.shared.exception;

/**
 * Field-level validation error included in RFC 9457 Problem Details extensions.
 */
public record FieldValidationError(String field, String message) {
}
