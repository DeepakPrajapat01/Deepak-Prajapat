package com.portfolio.education.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Request DTO for creating or updating an education record.
 */
public record UpsertEducationRequest(
		@NotBlank(message = "Institution is required")
		@Size(max = 160, message = "Institution must not exceed 160 characters")
		String institution,

		@NotBlank(message = "Qualification is required")
		@Size(max = 160, message = "Qualification must not exceed 160 characters")
		String qualification,

		@NotBlank(message = "Field of study is required")
		@Size(max = 160, message = "Field of study must not exceed 160 characters")
		String fieldOfStudy,

		@NotNull(message = "Start date is required")
		LocalDate startDate,

		LocalDate endDate,

		@Size(max = 5000, message = "Description must not exceed 5000 characters")
		String description,

		@Min(value = 0, message = "Display order must be zero or greater")
		Integer displayOrder,

		Boolean visible) {

	public UpsertEducationRequest {
		institution = trimToNull(institution);
		qualification = trimToNull(qualification);
		fieldOfStudy = trimToNull(fieldOfStudy);
		description = trimToNull(description);
		displayOrder = displayOrder != null ? displayOrder : 0;
		visible = visible != null ? visible : Boolean.TRUE;
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
