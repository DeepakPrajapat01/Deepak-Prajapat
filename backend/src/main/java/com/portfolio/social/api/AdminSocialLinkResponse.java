package com.portfolio.social.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Administrative social link response DTO including internal ID, visibility, and audit timestamps.
 */
public record AdminSocialLinkResponse(
		UUID id,
		String platform,
		String label,
		String url,
		int displayOrder,
		boolean visible,
		Instant createdAt,
		Instant updatedAt) {
}
