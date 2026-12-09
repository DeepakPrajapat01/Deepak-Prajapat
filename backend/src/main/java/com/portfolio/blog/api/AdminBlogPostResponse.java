package com.portfolio.blog.api;

import com.portfolio.blog.domain.BlogStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Administrative blog post response DTO.
 */
public record AdminBlogPostResponse(
		UUID id,
		String title,
		String slug,
		String excerpt,
		String body,
		UUID coverMediaId,
		BlogStatus status,
		Instant publishedAt,
		int readingTimeMinutes,
		String seoTitle,
		String seoDescription,
		String canonicalUrl,
		List<AdminBlogCategoryResponse> categories,
		List<AdminBlogTagResponse> tags,
		Instant createdAt,
		Instant updatedAt) {
}
