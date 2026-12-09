package com.portfolio.blog.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Public blog post detail DTO including sanitized Markdown and allowlist-sanitized HTML.
 * Excludes internal IDs, draft status, and administrative timestamps.
 */
public record PublicBlogPostDetailResponse(
		String title,
		String slug,
		String excerpt,
		String body,
		String renderedHtml,
		UUID coverMediaId,
		Instant publishedAt,
		int readingTimeMinutes,
		String seoTitle,
		String seoDescription,
		String canonicalUrl,
		List<PublicBlogCategoryResponse> categories,
		List<PublicBlogTagResponse> tags) {
}
