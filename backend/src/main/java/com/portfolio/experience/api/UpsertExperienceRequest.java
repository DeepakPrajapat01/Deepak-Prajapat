package com.portfolio.experience.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Request DTO for creating or updating an experience record.
 */
public record UpsertExperienceRequest(
		@NotBlank(message = "Organization is required")
		@Size(max = 160, message = "Organization must not exceed 160 characters")
		String organization,

		@NotBlank(message = "Role is required")
		@Size(max = 160, message = "Role must not exceed 160 characters")
		String role,

		@Size(max = 120, message = "Location must not exceed 120 characters")
		String location,

		@NotNull(message = "Start date is required")
		LocalDate startDate,

		LocalDate endDate,

		@NotBlank(message = "Description is required")
		@Size(max = 10000, message = "Description must not exceed 10000 characters")
		String description,

		@Min(value = 0, message = "Display order must be zero or greater")
		Integer displayOrder,

		Boolean visible) {

	public UpsertExperienceRequest {
		organization = trimToNull(organization);
		role = trimToNull(role);
		location = trimToNull(location);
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
