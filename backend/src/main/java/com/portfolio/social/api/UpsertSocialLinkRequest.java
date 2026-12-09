package com.portfolio.social.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating or updating a social link.
 */
public record UpsertSocialLinkRequest(
		@NotBlank(message = "Platform is required")
		@Size(max = 60, message = "Platform must not exceed 60 characters")
		String platform,

		@NotBlank(message = "Label is required")
		@Size(max = 120, message = "Label must not exceed 120 characters")
		String label,

		@NotBlank(message = "URL is required")
		@Size(max = 500, message = "URL must not exceed 500 characters")
		String url,

		@Min(value = 0, message = "Display order must be zero or greater")
		Integer displayOrder,

		Boolean visible) {

	public UpsertSocialLinkRequest {
		platform = trimToNull(platform);
		label = trimToNull(label);
		url = trimToNull(url);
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
