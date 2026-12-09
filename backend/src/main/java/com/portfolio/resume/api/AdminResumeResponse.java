package com.portfolio.resume.api;

import com.portfolio.media.domain.MediaUploadStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Administrative response DTO for a resume version.
 */
public record AdminResumeResponse(
		UUID id,
		UUID mediaAssetId,
		String versionLabel,
		String originalFilename,
		long fileSizeBytes,
		MediaUploadStatus uploadStatus,
		boolean isCurrentPublic,
		Instant createdAt) {
}
