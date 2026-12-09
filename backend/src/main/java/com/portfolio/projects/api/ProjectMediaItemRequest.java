package com.portfolio.projects.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Request item for associating a media asset with a project gallery.
 */
public record ProjectMediaItemRequest(
		@NotNull(message = "Media asset ID is required")
		UUID mediaAssetId,

		@Min(value = 0, message = "Display order must be zero or greater")
		Integer displayOrder,

		@Size(max = 500, message = "Caption must not exceed 500 characters")
		String caption) {

	public ProjectMediaItemRequest {
		displayOrder = displayOrder != null ? displayOrder : 0;
		if (caption != null) {
			String trimmed = caption.trim();
			caption = trimmed.isEmpty() ? null : trimmed;
		}
	}
}
