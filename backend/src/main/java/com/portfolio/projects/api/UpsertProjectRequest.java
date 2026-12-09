package com.portfolio.projects.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Request DTO for creating or updating a portfolio project.
 * Publication state is controlled exclusively via explicit publish/unpublish/archive operations.
 */
public record UpsertProjectRequest(
		@NotBlank(message = "Project title is required")
		@Size(max = 160, message = "Project title must not exceed 160 characters")
		String title,

		@NotBlank(message = "Project slug is required")
		@Size(max = 160, message = "Project slug must not exceed 160 characters")
		@Pattern(
				regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
				message = "Slug must contain lowercase alphanumeric characters and hyphens only")
		String slug,

		@NotBlank(message = "Summary is required")
		@Size(max = 500, message = "Summary must not exceed 500 characters")
		String summary,

		@Size(max = 10000, message = "Problem statement must not exceed 10000 characters")
		String problemStatement,

		@Size(max = 10000, message = "Solution must not exceed 10000 characters")
		String solution,

		@NotBlank(message = "Content is required")
		@Size(max = 50000, message = "Content must not exceed 50000 characters")
		String content,

		UUID thumbnailMediaId,

		@Size(max = 500, message = "Repository URL must not exceed 500 characters")
		String repositoryUrl,

		@Size(max = 500, message = "Live URL must not exceed 500 characters")
		String liveUrl,

		Boolean featured,

		@Min(value = 0, message = "Display order must be zero or greater")
		Integer displayOrder,

		@Size(max = 160, message = "SEO title must not exceed 160 characters")
		String seoTitle,

		@Size(max = 320, message = "SEO description must not exceed 320 characters")
		String seoDescription,

		List<@NotBlank(message = "Technology name must not be blank") @Size(max = 80, message = "Technology name must not exceed 80 characters") String> technologies,

		List<@Valid ProjectMediaItemRequest> media) {

	public UpsertProjectRequest(
			String title,
			String slug,
			String summary,
			String problemStatement,
			String solution,
			String content,
			UUID thumbnailMediaId,
			String repositoryUrl,
			String liveUrl,
			Boolean featured,
			Integer displayOrder,
			String seoTitle,
			String seoDescription,
			List<String> technologies) {
		this(
				title,
				slug,
				summary,
				problemStatement,
				solution,
				content,
				thumbnailMediaId,
				repositoryUrl,
				liveUrl,
				featured,
				displayOrder,
				seoTitle,
				seoDescription,
				technologies,
				List.of());
	}

	public UpsertProjectRequest {
		title = trimToNull(title);
		slug = slug == null ? null : slug.trim().toLowerCase();
		if (slug != null && slug.isEmpty()) {
			slug = null;
		}
		summary = trimToNull(summary);
		problemStatement = trimToNull(problemStatement);
		solution = trimToNull(solution);
		content = trimToNull(content);
		repositoryUrl = trimToNull(repositoryUrl);
		liveUrl = trimToNull(liveUrl);
		featured = featured != null ? featured : Boolean.FALSE;
		displayOrder = displayOrder != null ? displayOrder : 0;
		seoTitle = trimToNull(seoTitle);
		seoDescription = trimToNull(seoDescription);
		if (technologies == null) {
			technologies = List.of();
		} else {
			List<String> normalized = new ArrayList<>(technologies.size());
			for (String tech : technologies) {
				normalized.add(tech == null ? "" : tech.trim());
			}
			technologies = List.copyOf(normalized);
		}
		media = media == null ? List.of() : List.copyOf(media);
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
