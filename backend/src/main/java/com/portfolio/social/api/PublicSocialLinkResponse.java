package com.portfolio.social.api;

/**
 * Publicly exposed social link response DTO.
 * Excludes internal IDs, visibility flags, and administrative timestamps.
 */
public record PublicSocialLinkResponse(
		String platform,
		String label,
		String url,
		int displayOrder) {
}
