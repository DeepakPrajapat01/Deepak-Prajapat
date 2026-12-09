package com.portfolio.media.api;

import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.media.domain.MediaVisibility;
import java.time.Instant;
import java.util.UUID;

/**
 * Administrative media asset response DTO including metadata, delivery URL, and usage references.
 */
public record AdminMediaResponse(
		UUID id,
		String originalFilename,
		String mimeType,
		long fileSizeBytes,
		Integer width,
		Integer height,
		String altText,
		String title,
		String caption,
		MediaVisibility visibility,
		MediaUploadStatus uploadStatus,
		String publicUrl,
		MediaUsageResponse usage,
		Instant createdAt,
		Instant updatedAt) {
}
