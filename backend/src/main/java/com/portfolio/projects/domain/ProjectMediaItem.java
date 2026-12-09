package com.portfolio.projects.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Objects;
import java.util.UUID;

/**
 * Embeddable gallery media reference stored in {@code project_media}.
 */
@Embeddable
public class ProjectMediaItem {

	@Column(name = "media_asset_id", nullable = false)
	private UUID mediaAssetId;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	@Column(name = "caption", length = 500)
	private String caption;

	protected ProjectMediaItem() {
	}

	public ProjectMediaItem(UUID mediaAssetId, int displayOrder, String caption) {
		this.mediaAssetId = mediaAssetId;
		this.displayOrder = displayOrder;
		this.caption = caption;
	}

	public UUID getMediaAssetId() {
		return mediaAssetId;
	}

	public int getDisplayOrder() {
		return displayOrder;
	}

	public String getCaption() {
		return caption;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof ProjectMediaItem that)) {
			return false;
		}
		return Objects.equals(mediaAssetId, that.mediaAssetId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(mediaAssetId);
	}
}
