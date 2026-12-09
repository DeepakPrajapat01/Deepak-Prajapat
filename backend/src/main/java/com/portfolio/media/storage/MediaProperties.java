package com.portfolio.media.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for media upload size limits.
 */
@ConfigurationProperties(prefix = "portfolio.media")
public record MediaProperties(
		long maxImageSizeBytes,
		long maxDocumentSizeBytes) {

	public MediaProperties {
		if (maxImageSizeBytes <= 0) {
			maxImageSizeBytes = 5_242_880L;
		}
		if (maxDocumentSizeBytes <= 0) {
			maxDocumentSizeBytes = 10_485_760L;
		}
	}
}
