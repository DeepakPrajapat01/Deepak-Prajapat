package com.portfolio.media.storage;

import com.portfolio.shared.exception.DomainException;
import org.springframework.http.HttpStatus;

/**
 * Exception thrown when an object storage operation fails.
 */
public class StorageException extends DomainException {

	public StorageException(String safeMessage) {
		super(HttpStatus.BAD_GATEWAY, "storage-error", safeMessage);
	}
}
