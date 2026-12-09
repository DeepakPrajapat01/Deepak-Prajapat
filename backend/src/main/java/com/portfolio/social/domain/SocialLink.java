package com.portfolio.social.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Portfolio social link entity aligned with DATA_MODEL.md.
 * Never expose this entity directly through API controllers.
 */
@Entity
@Table(name = "social_links")
public class SocialLink {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "platform", nullable = false, length = 60)
	private String platform;

	@Column(name = "label", nullable = false, length = 120)
	private String label;

	@Column(name = "url", nullable = false, length = 500)
	private String url;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	@Column(name = "visible", nullable = false)
	private boolean visible = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected SocialLink() {
	}

	public SocialLink(
			UUID id,
			String platform,
			String label,
			String url,
			int displayOrder,
			boolean visible) {
		this.id = id;
		updateDetails(platform, label, url, displayOrder, visible);
	}

	public void updateDetails(
			String platform,
			String label,
			String url,
			int displayOrder,
			boolean visible) {
		this.platform = platform;
		this.label = label;
		this.url = url;
		this.displayOrder = displayOrder;
		this.visible = visible;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (this.id == null) {
			this.id = UUID.randomUUID();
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

	public String getPlatform() {
		return platform;
	}

	public String getLabel() {
		return label;
	}

	public String getUrl() {
		return url;
	}

	public int getDisplayOrder() {
		return displayOrder;
	}

	public boolean isVisible() {
		return visible;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
