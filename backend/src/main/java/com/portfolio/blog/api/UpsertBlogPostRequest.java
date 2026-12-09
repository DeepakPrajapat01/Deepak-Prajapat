package com.portfolio.blog.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * Request DTO for creating or updating a blog post.
 * Publication state and reading time are managed server-side.
 */
public record UpsertBlogPostRequest(
		@NotBlank(message = "Title is required")
		@Size(max = 200, message = "Title must not exceed 200 characters")
		String title,

		@Size(max = 200, message = "Slug must not exceed 200 characters")
		String slug,

		@NotBlank(message = "Excerpt is required")
		@Size(max = 600, message = "Excerpt must not exceed 600 characters")
		String excerpt,

		@NotBlank(message = "Body is required")
		@Size(max = 100000, message = "Body must not exceed 100000 characters")
		String body,

		UUID coverMediaId,

		@Size(max = 160, message = "SEO title must not exceed 160 characters")
		String seoTitle,

		@Size(max = 320, message = "SEO description must not exceed 320 characters")
		String seoDescription,

		@Size(max = 500, message = "Canonical URL must not exceed 500 characters")
		String canonicalUrl,

		List<UUID> categoryIds,

		List<UUID> tagIds) {

	public UpsertBlogPostRequest {
		title = trimToNull(title);
		slug = trimToNull(slug);
		excerpt = trimToNull(excerpt);
		body = trimToNull(body);
		seoTitle = trimToNull(seoTitle);
		seoDescription = trimToNull(seoDescription);
		canonicalUrl = trimToNull(canonicalUrl);
		categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
		tagIds = tagIds == null ? List.of() : List.copyOf(tagIds);
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
