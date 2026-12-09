package com.portfolio.media.storage;

/**
 * Provider-agnostic abstraction over S3-compatible object storage.
 */
public interface ObjectStorageService {

	void putObject(String storageKey, byte[] content, String mimeType);

	byte[] getObject(String storageKey);

	void deleteObject(String storageKey);

	boolean exists(String storageKey);

	String buildPublicUrl(String storageKey);
}
