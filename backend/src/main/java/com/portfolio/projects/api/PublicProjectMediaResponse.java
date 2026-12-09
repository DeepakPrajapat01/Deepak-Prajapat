package com.portfolio.projects.api;

/**
 * Public project gallery media DTO for READY and PUBLIC assets only.
 */
public record PublicProjectMediaResponse(
		String deliveryUrl,
		String mimeType,
		Integer width,
		Integer height,
		String altText,
		String title,
		String caption,
		int displayOrder) {
}
