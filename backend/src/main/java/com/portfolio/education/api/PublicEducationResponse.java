package com.portfolio.education.api;

import java.time.LocalDate;

/**
 * Publicly exposed education response DTO.
 * Excludes internal IDs, visibility flags, and administrative timestamps.
 */
public record PublicEducationResponse(
		String institution,
		String qualification,
		String fieldOfStudy,
		LocalDate startDate,
		LocalDate endDate,
		String description,
		int displayOrder) {
}
