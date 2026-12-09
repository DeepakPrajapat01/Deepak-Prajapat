package com.portfolio.education.api;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Administrative education response DTO including internal ID, visibility, and audit timestamps.
 */
public record AdminEducationResponse(
		UUID id,
		String institution,
		String qualification,
		String fieldOfStudy,
		LocalDate startDate,
		LocalDate endDate,
		String description,
		int displayOrder,
		boolean visible,
		Instant createdAt,
		Instant updatedAt) {
}
