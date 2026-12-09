package com.portfolio.blog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Blog post entity aligned with DATA_MODEL.md using sanitized Markdown body storage.
 * Never expose this entity directly through API controllers.
 */
@Entity
@Table(name = "blog_posts")
public class BlogPost {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "title", nullable = false, length = 200)
	private String title;

	@Column(name = "slug", nullable = false, length = 200)
	private String slug;

	@Column(name = "excerpt", nullable = false, length = 600)
	private String excerpt;

	@Column(name = "body", nullable = false, columnDefinition = "TEXT")
	private String body;

	@Column(name = "cover_media_id")
	private UUID coverMediaId;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private BlogStatus status = BlogStatus.DRAFT;

	@Column(name = "published_at")
	private Instant publishedAt;

	@Column(name = "reading_time_minutes", nullable = false)
	private int readingTimeMinutes = 1;

	@Column(name = "seo_title", length = 160)
	private String seoTitle;

	@Column(name = "seo_description", length = 320)
	private String seoDescription;

	@Column(name = "canonical_url", length = 500)
	private String canonicalUrl;

	@ManyToMany(fetch = FetchType.EAGER)
	@JoinTable(
			name = "blog_post_categories",
			joinColumns = @JoinColumn(name = "post_id"),
			inverseJoinColumns = @JoinColumn(name = "category_id"))
	private Set<BlogCategory> categories = new LinkedHashSet<>();

	@ManyToMany(fetch = FetchType.EAGER)
	@JoinTable(
			name = "blog_post_tags",
			joinColumns = @JoinColumn(name = "post_id"),
			inverseJoinColumns = @JoinColumn(name = "tag_id"))
	private Set<BlogTag> tags = new LinkedHashSet<>();

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected BlogPost() {
	}

	public BlogPost(
			UUID id,
			String title,
			String slug,
			String excerpt,
			String body,
			UUID coverMediaId,
			int readingTimeMinutes,
			String seoTitle,
			String seoDescription,
			String canonicalUrl,
			Set<BlogCategory> categories,
			Set<BlogTag> tags) {
		this.id = id;
		this.status = BlogStatus.DRAFT;
		updateDetails(
				title,
				slug,
				excerpt,
				body,
				coverMediaId,
				readingTimeMinutes,
				seoTitle,
				seoDescription,
				canonicalUrl,
				categories,
				tags);
	}

	public void updateDetails(
			String title,
			String slug,
			String excerpt,
			String body,
			UUID coverMediaId,
			int readingTimeMinutes,
			String seoTitle,
			String seoDescription,
			String canonicalUrl,
			Set<BlogCategory> categories,
			Set<BlogTag> tags) {
		this.title = title;
		this.slug = slug;
		this.excerpt = excerpt;
		this.body = body;
		this.coverMediaId = coverMediaId;
		this.readingTimeMinutes = readingTimeMinutes;
		this.seoTitle = seoTitle;
		this.seoDescription = seoDescription;
		this.canonicalUrl = canonicalUrl;
		this.categories.clear();
		if (categories != null) {
			this.categories.addAll(categories);
		}
		this.tags.clear();
		if (tags != null) {
			this.tags.addAll(tags);
		}
	}

	public void publish(Instant now) {
		this.status = BlogStatus.PUBLISHED;
		if (this.publishedAt == null) {
			this.publishedAt = now;
		}
	}

	public void unpublish() {
		this.status = BlogStatus.DRAFT;
	}

	public void archive() {
		this.status = BlogStatus.ARCHIVED;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		if (this.status == null) {
			this.status = BlogStatus.DRAFT;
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

	public String getExcerpt() {
		return excerpt;
	}

	public String getBody() {
		return body;
	}

	public UUID getCoverMediaId() {
		return coverMediaId;
	}

	public BlogStatus getStatus() {
		return status;
	}

	public Instant getPublishedAt() {
		return publishedAt;
	}

	public int getReadingTimeMinutes() {
		return readingTimeMinutes;
	}

	public String getSeoTitle() {
		return seoTitle;
	}

	public String getSeoDescription() {
		return seoDescription;
	}

	public String getCanonicalUrl() {
		return canonicalUrl;
	}

	public Set<BlogCategory> getCategories() {
		return Collections.unmodifiableSet(categories);
	}

	public Set<BlogTag> getTags() {
		return Collections.unmodifiableSet(tags);
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
