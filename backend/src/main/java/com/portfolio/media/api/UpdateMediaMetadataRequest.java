package com.portfolio.media.api;

import com.portfolio.media.domain.MediaVisibility;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for updating permitted media metadata and visibility.
 */
public record UpdateMediaMetadataRequest(
		@Size(max = 160, message = "Title must not exceed 160 characters")
		String title,

		@Size(max = 255, message = "Alt text must not exceed 255 characters")
		String altText,

		@Size(max = 500, message = "Caption must not exceed 500 characters")
		String caption,

		MediaVisibility visibility) {

	public UpdateMediaMetadataRequest {
		title = trimToNull(title);
		altText = trimToNull(altText);
		caption = trimToNull(caption);
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
