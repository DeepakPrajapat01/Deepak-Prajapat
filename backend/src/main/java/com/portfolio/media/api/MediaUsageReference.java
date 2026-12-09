package com.portfolio.media.api;

import java.util.UUID;

/**
 * Describes a single content reference to a media asset.
 */
public record MediaUsageReference(
		String entityType,
		UUID entityId,
		String title,
		String status) {
}
