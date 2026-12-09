package com.portfolio.media.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Media asset metadata entity aligned with DATA_MODEL.md.
 * Binary contents reside in S3-compatible object storage.
 */
@Entity
@Table(name = "media_assets")
public class MediaAsset {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "storage_key", nullable = false, length = 255)
	private String storageKey;

	@Column(name = "original_filename", nullable = false, length = 255)
	private String originalFilename;

	@Column(name = "mime_type", nullable = false, length = 100)
	private String mimeType;

	@Column(name = "file_size_bytes", nullable = false)
	private long fileSizeBytes;

	@Column(name = "width")
	private Integer width;

	@Column(name = "height")
	private Integer height;

	@Column(name = "alt_text", length = 255)
	private String altText;

	@Column(name = "title", length = 160)
	private String title;

	@Column(name = "caption", length = 500)
	private String caption;

	@Enumerated(EnumType.STRING)
	@Column(name = "visibility", nullable = false, length = 20)
	private MediaVisibility visibility = MediaVisibility.PRIVATE;

	@Enumerated(EnumType.STRING)
	@Column(name = "upload_status", nullable = false, length = 20)
	private MediaUploadStatus uploadStatus = MediaUploadStatus.PENDING;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected MediaAsset() {
	}

	public MediaAsset(
			UUID id,
			String storageKey,
			String originalFilename,
			String mimeType,
			long fileSizeBytes,
			String altText,
			String title,
			String caption,
			MediaVisibility visibility) {
		this.id = id;
		this.storageKey = storageKey;
		this.originalFilename = originalFilename;
		this.mimeType = mimeType;
		this.fileSizeBytes = fileSizeBytes;
		this.altText = altText;
		this.title = title;
		this.caption = caption;
		this.visibility = visibility != null ? visibility : MediaVisibility.PRIVATE;
		this.uploadStatus = MediaUploadStatus.PENDING;
	}

	public void markReady(Integer width, Integer height) {
		this.width = width;
		this.height = height;
		this.uploadStatus = MediaUploadStatus.READY;
	}

	public void markFailed() {
		this.uploadStatus = MediaUploadStatus.FAILED;
	}

	public void updateMetadata(
			String title,
			String altText,
			String caption,
			MediaVisibility visibility) {
		this.title = title;
		this.altText = altText;
		this.caption = caption;
		if (visibility != null) {
			this.visibility = visibility;
		}
	}

	public boolean isPubliclyDeliverable() {
		return this.uploadStatus == MediaUploadStatus.READY
				&& this.visibility == MediaVisibility.PUBLIC;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		if (this.visibility == null) {
			this.visibility = MediaVisibility.PRIVATE;
		}
		if (this.uploadStatus == null) {
			this.uploadStatus = MediaUploadStatus.PENDING;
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

	public String getStorageKey() {
		return storageKey;
	}

	public String getOriginalFilename() {
		return originalFilename;
	}

	public String getMimeType() {
		return mimeType;
	}

	public long getFileSizeBytes() {
		return fileSizeBytes;
	}

	public Integer getWidth() {
		return width;
	}

	public Integer getHeight() {
		return height;
	}

	public String getAltText() {
		return altText;
	}

	public String getTitle() {
		return title;
	}

	public String getCaption() {
		return caption;
	}

	public MediaVisibility getVisibility() {
		return visibility;
	}

	public MediaUploadStatus getUploadStatus() {
		return uploadStatus;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
