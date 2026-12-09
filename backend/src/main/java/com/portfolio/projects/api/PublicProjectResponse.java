package com.portfolio.projects.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Publicly exposed project response DTO.
 * Excludes internal IDs, draft status, and administrative audit timestamps.
 */
public record PublicProjectResponse(
		String title,
		String slug,
		String summary,
		String problemStatement,
		String solution,
		String content,
		UUID thumbnailMediaId,
		String repositoryUrl,
		String liveUrl,
		boolean featured,
		int displayOrder,
		Instant publishedAt,
		String seoTitle,
		String seoDescription,
		List<String> technologies,
		List<PublicProjectMediaResponse> media) {
}
