package com.portfolio.experience.api;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Administrative experience response DTO including internal ID, visibility, and audit timestamps.
 */
public record AdminExperienceResponse(
		UUID id,
		String organization,
		String role,
		String location,
		LocalDate startDate,
		LocalDate endDate,
		String description,
		int displayOrder,
		boolean visible,
		Instant createdAt,
		Instant updatedAt) {
}
