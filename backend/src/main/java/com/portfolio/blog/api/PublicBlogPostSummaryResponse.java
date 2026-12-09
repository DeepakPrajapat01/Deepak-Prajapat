package com.portfolio.blog.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Public blog post summary DTO for listing endpoints.
 * Excludes internal IDs, draft status, body, and administrative timestamps.
 */
public record PublicBlogPostSummaryResponse(
		String title,
		String slug,
		String excerpt,
		UUID coverMediaId,
		Instant publishedAt,
		int readingTimeMinutes,
		List<PublicBlogCategoryResponse> categories,
		List<PublicBlogTagResponse> tags) {
}
