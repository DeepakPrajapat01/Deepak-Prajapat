package com.portfolio.blog.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating or updating a blog category.
 */
public record UpsertBlogCategoryRequest(
		@NotBlank(message = "Category name is required")
		@Size(max = 100, message = "Category name must not exceed 100 characters")
		String name,

		@Size(max = 120, message = "Category slug must not exceed 120 characters")
		String slug,

		@Size(max = 500, message = "Description must not exceed 500 characters")
		String description) {

	public UpsertBlogCategoryRequest {
		name = trimToNull(name);
		slug = trimToNull(slug);
		description = trimToNull(description);
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
