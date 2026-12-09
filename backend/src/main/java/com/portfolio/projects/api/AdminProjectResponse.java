package com.portfolio.projects.api;

import com.portfolio.projects.domain.ProjectStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Administrative project response DTO including internal ID, status, and audit timestamps.
 */
public record AdminProjectResponse(
		UUID id,
		String title,
		String slug,
		String summary,
		String problemStatement,
		String solution,
		String content,
		UUID thumbnailMediaId,
		String repositoryUrl,
		String liveUrl,
		ProjectStatus status,
		boolean featured,
		int displayOrder,
		Instant publishedAt,
		String seoTitle,
		String seoDescription,
		List<String> technologies,
		List<AdminProjectMediaResponse> media,
		Instant createdAt,
		Instant updatedAt) {
}
