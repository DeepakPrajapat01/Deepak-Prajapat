package com.portfolio.skills.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Administrative skill response DTO including internal ID, visibility, and audit timestamps.
 */
public record AdminSkillResponse(
		UUID id,
		String name,
		String category,
		String proficiencyLabel,
		int displayOrder,
		boolean visible,
		Instant createdAt,
		Instant updatedAt) {
}
