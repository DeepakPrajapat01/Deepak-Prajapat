package com.portfolio.blog.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Administrative blog tag response DTO.
 */
public record AdminBlogTagResponse(
		UUID id,
		String name,
		String slug,
		Instant createdAt,
		Instant updatedAt) {
}
