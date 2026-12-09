package com.portfolio.skills.api;

/**
 * Publicly exposed skill response DTO.
 * Excludes internal IDs, visibility flags, and administrative timestamps.
 */
public record PublicSkillResponse(
		String name,
		String category,
		String proficiencyLabel,
		int displayOrder) {
}
