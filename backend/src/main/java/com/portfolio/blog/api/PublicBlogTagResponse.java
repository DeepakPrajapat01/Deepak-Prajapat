package com.portfolio.blog.api;

/**
 * Public blog tag response DTO excluding internal IDs and audit timestamps.
 */
public record PublicBlogTagResponse(
		String name,
		String slug) {
}
