package com.portfolio.media.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for S3-compatible object storage.
 */
@ConfigurationProperties(prefix = "portfolio.storage.s3")
public record S3StorageProperties(
		String endpoint,
		String region,
		String bucket,
		String accessKey,
		String secretKey,
		boolean pathStyleAccess,
		String publicBaseUrl) {
}
