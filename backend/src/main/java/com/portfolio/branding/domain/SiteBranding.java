package com.portfolio.branding.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Singleton website branding configuration (e.g., dynamic favicon).
 */
@Entity
@Table(name = "site_branding")
public class SiteBranding {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "favicon_media_id")
	private UUID faviconMediaId;

	@Column(name = "favicon_version", nullable = false)
	private long faviconVersion = 1L;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected SiteBranding() {
	}

	public SiteBranding(UUID id, UUID faviconMediaId) {
		this.id = id;
		this.faviconMediaId = faviconMediaId;
		this.faviconVersion = 1L;
	}

	public void updateFavicon(UUID faviconMediaId) {
		this.faviconMediaId = faviconMediaId;
		this.faviconVersion = this.faviconVersion + 1L;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		if (this.faviconVersion <= 0) {
			this.faviconVersion = 1L;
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

	public UUID getFaviconMediaId() {
		return faviconMediaId;
	}

	public long getFaviconVersion() {
		return faviconVersion;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
