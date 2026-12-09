package com.portfolio.blog.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Administrative blog category response DTO.
 */
public record AdminBlogCategoryResponse(
		UUID id,
		String name,
		String slug,
		String description,
		Instant createdAt,
		Instant updatedAt) {
}
