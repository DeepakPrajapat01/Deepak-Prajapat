package com.portfolio.projects.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Portfolio project entity aligned with DATA_MODEL.md.
 * Never expose this entity directly through API controllers.
 */
@Entity
@Table(name = "projects")
public class Project {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "title", nullable = false, length = 160)
	private String title;

	@Column(name = "slug", nullable = false, length = 160)
	private String slug;

	@Column(name = "summary", nullable = false, length = 500)
	private String summary;

	@Column(name = "problem_statement", columnDefinition = "TEXT")
	private String problemStatement;

	@Column(name = "solution", columnDefinition = "TEXT")
	private String solution;

	@Column(name = "content", nullable = false, columnDefinition = "TEXT")
	private String content;

	@Column(name = "thumbnail_media_id")
	private UUID thumbnailMediaId;

	@Column(name = "repository_url", length = 500)
	private String repositoryUrl;

	@Column(name = "live_url", length = 500)
	private String liveUrl;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private ProjectStatus status = ProjectStatus.DRAFT;

	@Column(name = "featured", nullable = false)
	private boolean featured;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	@Column(name = "published_at")
	private Instant publishedAt;

	@Column(name = "seo_title", length = 160)
	private String seoTitle;

	@Column(name = "seo_description", length = 320)
	private String seoDescription;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "project_technologies", joinColumns = @JoinColumn(name = "project_id"))
	@Column(name = "technology_name", nullable = false, length = 80)
	private Set<String> technologies = new LinkedHashSet<>();

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "project_media", joinColumns = @JoinColumn(name = "project_id"))
	private Set<ProjectMediaItem> mediaItems = new LinkedHashSet<>();

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Project() {
	}

	public Project(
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
			boolean featured,
			int displayOrder,
			String seoTitle,
			String seoDescription,
			Set<String> technologies) {
		this.id = id;
		this.status = ProjectStatus.DRAFT;
		updateDetails(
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
				technologies);
	}

	public void updateDetails(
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
			String seoTitle,
			String seoDescription,
			Set<String> technologies) {
		this.title = title;
		this.slug = slug;
		this.summary = summary;
		this.problemStatement = problemStatement;
		this.solution = solution;
		this.content = content;
		this.thumbnailMediaId = thumbnailMediaId;
		this.repositoryUrl = repositoryUrl;
		this.liveUrl = liveUrl;
		this.featured = featured;
		this.displayOrder = displayOrder;
		this.seoTitle = seoTitle;
		this.seoDescription = seoDescription;
		this.technologies.clear();
		if (technologies != null) {
			this.technologies.addAll(technologies);
		}
	}

	public void updateMediaItems(Set<ProjectMediaItem> mediaItems) {
		this.mediaItems.clear();
		if (mediaItems != null) {
			this.mediaItems.addAll(mediaItems);
		}
	}

	public Set<ProjectMediaItem> getMediaItems() {
		return Collections.unmodifiableSet(mediaItems);
	}

	public void publish(Instant publishedAt) {
		this.status = ProjectStatus.PUBLISHED;
		if (this.publishedAt == null) {
			this.publishedAt = publishedAt;
		}
	}

	public void unpublish() {
		this.status = ProjectStatus.DRAFT;
	}

	public void archive() {
		this.status = ProjectStatus.ARCHIVED;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		if (this.status == null) {
			this.status = ProjectStatus.DRAFT;
		}
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getSlug() {
		return slug;
	}

	public String getSummary() {
		return summary;
	}

	public String getProblemStatement() {
		return problemStatement;
	}

	public String getSolution() {
		return solution;
	}

	public String getContent() {
		return content;
	}

	public UUID getThumbnailMediaId() {
		return thumbnailMediaId;
	}

	public String getRepositoryUrl() {
		return repositoryUrl;
	}

	public String getLiveUrl() {
		return liveUrl;
	}

	public ProjectStatus getStatus() {
		return status;
	}

	public boolean isFeatured() {
		return featured;
	}

	public int getDisplayOrder() {
		return displayOrder;
	}

	public Instant getPublishedAt() {
		return publishedAt;
	}

	public String getSeoTitle() {
		return seoTitle;
	}

	public String getSeoDescription() {
		return seoDescription;
	}

	public Set<String> getTechnologies() {
		return Collections.unmodifiableSet(technologies);
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
