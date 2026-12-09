package com.portfolio.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when a request conflicts with existing state (e.g. duplicate slug).
 */
public class ConflictException extends DomainException {

	public ConflictException(String safeMessage) {
		super(HttpStatus.CONFLICT, "conflict", safeMessage);
	}
}
