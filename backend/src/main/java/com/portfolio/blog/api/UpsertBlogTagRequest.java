package com.portfolio.blog.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating or updating a blog tag.
 */
public record UpsertBlogTagRequest(
		@NotBlank(message = "Tag name is required")
		@Size(max = 80, message = "Tag name must not exceed 80 characters")
		String name,

		@Size(max = 100, message = "Tag slug must not exceed 100 characters")
		String slug) {

	public UpsertBlogTagRequest {
		name = trimToNull(name);
		slug = trimToNull(slug);
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
