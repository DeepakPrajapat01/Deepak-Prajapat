package com.portfolio.skills.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating or updating a portfolio skill.
 */
public record UpsertSkillRequest(
		@NotBlank(message = "Skill name is required")
		@Size(max = 80, message = "Skill name must not exceed 80 characters")
		String name,

		@NotBlank(message = "Category is required")
		@Size(max = 80, message = "Category must not exceed 80 characters")
		String category,

		@Size(max = 40, message = "Proficiency label must not exceed 40 characters")
		String proficiencyLabel,

		@Min(value = 0, message = "Display order must be zero or greater")
		Integer displayOrder,

		Boolean visible) {

	public UpsertSkillRequest {
		name = trimToNull(name);
		category = trimToNull(category);
		proficiencyLabel = trimToNull(proficiencyLabel);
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
