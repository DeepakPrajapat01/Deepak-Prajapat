package com.portfolio.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when a requested resource cannot be found or is not accessible.
 */
public class ResourceNotFoundException extends DomainException {

	public ResourceNotFoundException(String safeMessage) {
		super(HttpStatus.NOT_FOUND, "resource-not-found", safeMessage);
	}
}
