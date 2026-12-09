package com.portfolio.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown for invalid client requests that fail business/input preconditions.
 */
public class BadRequestException extends DomainException {

	public BadRequestException(String safeMessage) {
		super(HttpStatus.BAD_REQUEST, "bad-request", safeMessage);
	}
}
