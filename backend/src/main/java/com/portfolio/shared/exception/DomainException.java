package com.portfolio.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Base runtime exception for domain and application errors mapped to RFC 9457 Problem Details.
 */
public abstract class DomainException extends RuntimeException {

	private final HttpStatus status;
	private final String errorCode;

	protected DomainException(HttpStatus status, String errorCode, String safeMessage) {
		super(safeMessage);
		this.status = status;
		this.errorCode = errorCode;
	}

	public HttpStatus getStatus() {
		return status;
	}

	public String getErrorCode() {
		return errorCode;
	}
}
