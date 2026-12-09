package com.portfolio.media.api;

/**
 * Publicly exposed media metadata DTO for READY and PUBLIC assets only.
 * Excludes storage keys, bucket details, internal IDs, and administrative timestamps.
 */
public record PublicMediaResponse(
		String mimeType,
		Integer width,
		Integer height,
		String altText,
		String title,
		String caption,
		String deliveryUrl) {
}
