package com.portfolio.experience.api;

import java.time.LocalDate;

/**
 * Publicly exposed experience response DTO.
 * Excludes internal IDs, visibility flags, and administrative timestamps.
 */
public record PublicExperienceResponse(
		String organization,
		String role,
		String location,
		LocalDate startDate,
		LocalDate endDate,
		String description,
		int displayOrder) {
}
