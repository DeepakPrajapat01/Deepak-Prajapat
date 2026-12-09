package com.portfolio.resume.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Resume version entity aligned with DATA_MODEL.md.
 * References a private PDF {@code MediaAsset} and enforces at most one current public version.
 */
@Entity
@Table(name = "resume_assets")
public class ResumeAsset {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "media_asset_id", nullable = false, updatable = false)
	private UUID mediaAssetId;

	@Column(name = "version_label", length = 80)
	private String versionLabel;

	@Column(name = "is_current_public", nullable = false)
	private boolean currentPublic;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected ResumeAsset() {
	}

	public ResumeAsset(UUID id, UUID mediaAssetId, String versionLabel, boolean currentPublic) {
		this.id = id;
		this.mediaAssetId = mediaAssetId;
		this.versionLabel = versionLabel;
		this.currentPublic = currentPublic;
	}

	public void markCurrentPublic() {
		this.currentPublic = true;
	}

	public void markPrivate() {
		this.currentPublic = false;
	}

	@PrePersist
	void onCreate() {
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		this.createdAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public UUID getMediaAssetId() {
		return mediaAssetId;
	}

	public String getVersionLabel() {
		return versionLabel;
	}

	public boolean isCurrentPublic() {
		return currentPublic;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
