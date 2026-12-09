package com.portfolio.blog.api;

/**
 * Public blog category response DTO excluding internal IDs and audit timestamps.
 */
public record PublicBlogCategoryResponse(
		String name,
		String slug,
		String description) {
}
