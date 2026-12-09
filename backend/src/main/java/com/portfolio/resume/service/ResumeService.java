package com.portfolio.resume.service;

import com.portfolio.media.api.AdminMediaResponse;
import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaPurpose;
import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.media.domain.MediaVisibility;
import com.portfolio.media.service.MediaService;
import com.portfolio.media.storage.ObjectStorageService;
import com.portfolio.resume.api.AdminResumeResponse;
import com.portfolio.resume.domain.ResumeAsset;
import com.portfolio.resume.domain.ResumeAssetRepository;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Application service for secure resume PDF upload, version management,
 * atomic current-public selection, and public resume delivery.
 */
@Service
public class ResumeService {

	private static final Logger log = LoggerFactory.getLogger(ResumeService.class);
	private static final int MAX_VERSION_LABEL_LENGTH = 80;

	private final ResumeAssetRepository resumeAssetRepository;
	private final MediaAssetRepository mediaAssetRepository;
	private final MediaService mediaService;
	private final ObjectStorageService objectStorageService;

	public ResumeService(
			ResumeAssetRepository resumeAssetRepository,
			MediaAssetRepository mediaAssetRepository,
			MediaService mediaService,
			ObjectStorageService objectStorageService) {
		this.resumeAssetRepository = resumeAssetRepository;
		this.mediaAssetRepository = mediaAssetRepository;
		this.mediaService = mediaService;
		this.objectStorageService = objectStorageService;
	}

	/**
	 * Uploads a private PDF resume version via {@link MediaService}.
	 * New versions always remain private ({@code isCurrentPublic = false}) until explicitly selected.
	 */
	public AdminResumeResponse uploadResumeVersion(MultipartFile file, String versionLabel) {
		String cleanLabel = normalizeVersionLabel(versionLabel);
		String mediaTitle = cleanLabel != null ? "Resume: " + cleanLabel : "Resume";

		AdminMediaResponse uploadedMedia = mediaService.uploadMedia(
				file,
				MediaPurpose.DOCUMENT,
				MediaVisibility.PRIVATE,
				mediaTitle,
				null,
				null);

		try {
			ResumeAsset resume = new ResumeAsset(
					UUID.randomUUID(),
					uploadedMedia.id(),
					cleanLabel,
					false);
			ResumeAsset saved = resumeAssetRepository.saveAndFlush(resume);
			log.info("Created resume version id={} mediaAssetId={}", saved.getId(), uploadedMedia.id());
			return new AdminResumeResponse(
					saved.getId(),
					saved.getMediaAssetId(),
					saved.getVersionLabel(),
					uploadedMedia.originalFilename(),
					uploadedMedia.fileSizeBytes(),
					uploadedMedia.uploadStatus(),
					saved.isCurrentPublic(),
					saved.getCreatedAt());
		} catch (RuntimeException ex) {
			cleanupOrphanedMediaQuietly(uploadedMedia.id());
			throw ex;
		}
	}

	@Transactional(readOnly = true)
	public List<AdminResumeResponse> listResumeVersions() {
		return resumeAssetRepository.findAllByOrderByCreatedAtDesc().stream()
				.map(this::toAdminResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public AdminResumeResponse getResumeVersion(UUID id) {
		ResumeAsset resume = resumeAssetRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Resume version not found"));
		return toAdminResponse(resume);
	}

	/**
	 * Atomically designates the given resume version as the single current public resume.
	 * Acquires a deterministic pessimistic lock across resume rows and flushes demotion
	 * before promotion so the partial unique index is never violated.
	 */
	@Transactional
	public AdminResumeResponse selectCurrentPublicResume(UUID id) {
		List<ResumeAsset> lockedVersions = resumeAssetRepository.findAllForUpdate();
		ResumeAsset target = lockedVersions.stream()
				.filter(r -> r.getId().equals(id))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException("Resume version not found"));

		MediaAsset media = mediaAssetRepository
				.findById(target.getMediaAssetId())
				.orElseThrow(() -> new BadRequestException("Associated resume media asset does not exist"));
		if (media.getUploadStatus() != MediaUploadStatus.READY) {
			throw new BadRequestException("Associated resume media asset is not ready");
		}

		if (target.isCurrentPublic()) {
			return toAdminResponse(target, media);
		}

		for (ResumeAsset version : lockedVersions) {
			if (version.isCurrentPublic()) {
				version.markPrivate();
				resumeAssetRepository.saveAndFlush(version);
			}
		}

		target.markCurrentPublic();
		ResumeAsset saved = resumeAssetRepository.saveAndFlush(target);
		log.info("Selected current public resume id={}", saved.getId());
		return toAdminResponse(saved, media);
	}

	@Transactional(readOnly = true)
	public ResumeContent getPublicResumeContent() {
		ResumeAsset current = resumeAssetRepository
				.findByCurrentPublicTrue()
				.orElseThrow(() -> new ResourceNotFoundException("No current public resume is available"));

		MediaAsset media = mediaAssetRepository
				.findById(current.getMediaAssetId())
				.filter(m -> m.getUploadStatus() == MediaUploadStatus.READY)
				.orElseThrow(() -> new ResourceNotFoundException("No current public resume is available"));

		byte[] bytes = objectStorageService.getObject(media.getStorageKey());
		return new ResumeContent(bytes, media.getMimeType());
	}

	private String normalizeVersionLabel(String versionLabel) {
		if (versionLabel == null) {
			return null;
		}
		String trimmed = versionLabel.trim();
		if (trimmed.isEmpty()) {
			return null;
		}
		if (trimmed.length() > MAX_VERSION_LABEL_LENGTH) {
			throw new BadRequestException(
					"Version label must not exceed " + MAX_VERSION_LABEL_LENGTH + " characters");
		}
		return trimmed;
	}

	private void cleanupOrphanedMediaQuietly(UUID mediaAssetId) {
		try {
			mediaService.deleteMedia(mediaAssetId);
		} catch (RuntimeException cleanupEx) {
			log.warn("Unable to clean up orphaned resume media asset id={}", mediaAssetId, cleanupEx);
		}
	}

	private AdminResumeResponse toAdminResponse(ResumeAsset resume) {
		MediaAsset media = mediaAssetRepository
				.findById(resume.getMediaAssetId())
				.orElseThrow(() -> new ResourceNotFoundException("Associated media asset not found"));
		return toAdminResponse(resume, media);
	}

	private AdminResumeResponse toAdminResponse(ResumeAsset resume, MediaAsset media) {
		return new AdminResumeResponse(
				resume.getId(),
				resume.getMediaAssetId(),
				resume.getVersionLabel(),
				media.getOriginalFilename(),
				media.getFileSizeBytes(),
				media.getUploadStatus(),
				resume.isCurrentPublic(),
				resume.getCreatedAt());
	}

	public record ResumeContent(byte[] bytes, String mimeType) {
	}
}
