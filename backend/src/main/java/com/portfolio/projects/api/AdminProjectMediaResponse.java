package com.portfolio.projects.api;

import java.util.UUID;

/**
 * Administrative project gallery media reference DTO.
 */
public record AdminProjectMediaResponse(
		UUID mediaAssetId,
		int displayOrder,
		String caption) {
}
