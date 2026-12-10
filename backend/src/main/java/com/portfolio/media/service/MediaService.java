package com.portfolio.media.service;

import com.portfolio.blog.domain.BlogPost;
import com.portfolio.blog.domain.BlogPostRepository;
import com.portfolio.branding.domain.SiteBranding;
import com.portfolio.branding.domain.SiteBrandingRepository;
import com.portfolio.media.api.AdminMediaResponse;
import com.portfolio.media.api.MediaUsageReference;
import com.portfolio.media.api.MediaUsageResponse;
import com.portfolio.media.api.UpdateMediaMetadataRequest;
import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaPurpose;
import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.media.domain.MediaVisibility;
import com.portfolio.media.storage.ObjectStorageService;
import com.portfolio.profile.domain.Profile;
import com.portfolio.profile.domain.ProfileRepository;
import com.portfolio.projects.domain.Project;
import com.portfolio.projects.domain.ProjectRepository;
import com.portfolio.resume.domain.ResumeAsset;
import com.portfolio.resume.domain.ResumeAssetRepository;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.shared.api.PageResponse;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

/**
 * Application service for managing media uploads, metadata, usage inspection, and safe deletion.
 */
@Service
public class MediaService {

	private static final Logger log = LoggerFactory.getLogger(MediaService.class);
	private static final int MAX_PAGE_SIZE = 100;

	private final MediaAssetRepository mediaAssetRepository;
	private final ObjectStorageService objectStorageService;
	private final MediaFileValidator mediaFileValidator;
	private final ProjectRepository projectRepository;
	private final BlogPostRepository blogPostRepository;
	private final ResumeAssetRepository resumeAssetRepository;
	private final ProfileRepository profileRepository;
	private final SiteBrandingRepository siteBrandingRepository;
	private final TransactionTemplate requiresNewTransactionTemplate;
	private final TransactionTemplate notSupportedTransactionTemplate;

	public MediaService(
			MediaAssetRepository mediaAssetRepository,
			ObjectStorageService objectStorageService,
			MediaFileValidator mediaFileValidator,
			ProjectRepository projectRepository,
			BlogPostRepository blogPostRepository,
			ResumeAssetRepository resumeAssetRepository,
			ProfileRepository profileRepository,
			SiteBrandingRepository siteBrandingRepository,
			PlatformTransactionManager transactionManager) {
		this.mediaAssetRepository = mediaAssetRepository;
		this.objectStorageService = objectStorageService;
		this.mediaFileValidator = mediaFileValidator;
		this.projectRepository = projectRepository;
		this.blogPostRepository = blogPostRepository;
		this.resumeAssetRepository = resumeAssetRepository;
		this.profileRepository = profileRepository;
		this.siteBrandingRepository = siteBrandingRepository;
		this.requiresNewTransactionTemplate = new TransactionTemplate(transactionManager);
		this.requiresNewTransactionTemplate.setPropagationBehavior(
				TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		this.notSupportedTransactionTemplate = new TransactionTemplate(transactionManager);
		this.notSupportedTransactionTemplate.setPropagationBehavior(
				TransactionDefinition.PROPAGATION_NOT_SUPPORTED);
	}

	public AdminMediaResponse uploadMedia(
			MultipartFile file,
			MediaPurpose purpose,
			MediaVisibility visibility,
			String title,
			String altText,
			String caption) {
		MediaPurpose effectivePurpose = purpose != null ? purpose : MediaPurpose.IMAGE;
		MediaVisibility effectiveVisibility = visibility != null ? visibility : MediaVisibility.PRIVATE;
		if (effectivePurpose == MediaPurpose.DOCUMENT && effectiveVisibility == MediaVisibility.PUBLIC) {
			throw new BadRequestException("Document uploads must remain private");
		}

		MediaFileValidator.ValidatedMediaFile validated =
				mediaFileValidator.validate(file, effectivePurpose);

		UUID id = UUID.randomUUID();
		String storageKey = buildStorageKey(id, validated.extension());
		String cleanTitle = trimToNull(title);
		String cleanAltText = trimToNull(altText);
		String cleanCaption = trimToNull(caption);

		// Step 1: Persist PENDING metadata record in its own committed transaction.
		requiresNewTransactionTemplate.executeWithoutResult(status -> {
			MediaAsset pending = new MediaAsset(
					id,
					storageKey,
					validated.safeFilename(),
					validated.mimeType(),
					validated.fileSizeBytes(),
					cleanAltText,
					cleanTitle,
					cleanCaption,
					effectiveVisibility);
			mediaAssetRepository.saveAndFlush(pending);
		});

		// Step 2: Upload binary object outside any active database transaction.
		try {
			notSupportedTransactionTemplate.executeWithoutResult(status ->
					objectStorageService.putObject(storageKey, validated.bytes(), validated.mimeType()));
		} catch (RuntimeException ex) {
			markFailedQuietly(id);
			throw ex;
		}

		// Step 3: Finalize metadata record as READY in its own committed transaction;
		// clean up S3 object if DB finalization fails.
		try {
			MediaAsset readyAsset = requiresNewTransactionTemplate.execute(status -> {
				MediaAsset asset = mediaAssetRepository
						.findById(id)
						.orElseThrow(() -> new ResourceNotFoundException("Media asset not found"));
				asset.markReady(validated.width(), validated.height());
				return mediaAssetRepository.saveAndFlush(asset);
			});
			log.info("Uploaded media asset id={} mimeType={} size={}", id, validated.mimeType(), validated.fileSizeBytes());
			return toAdminResponse(readyAsset, new MediaUsageResponse(false, List.of()));
		} catch (RuntimeException ex) {
			cleanupObjectQuietly(storageKey);
			throw ex;
		}
	}

	@Transactional(readOnly = true)
	public PageResponse<AdminMediaResponse> getAdminMediaList(
			int page,
			int size,
			MediaVisibility visibility,
			MediaUploadStatus uploadStatus,
			String mimeType,
			String search) {
		Pageable pageable = PageRequest.of(
				Math.max(0, page),
				Math.min(Math.max(1, size), MAX_PAGE_SIZE),
				Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("originalFilename")));

		String normalizedMime = (mimeType == null || mimeType.isBlank())
				? null
				: mimeType.trim().toLowerCase(Locale.ROOT);
		String searchPattern = (search == null || search.isBlank())
				? null
				: "%" + search.trim().toLowerCase(Locale.ROOT) + "%";

		Page<MediaAsset> result = mediaAssetRepository.searchMediaAssets(
				visibility, uploadStatus, normalizedMime, searchPattern, pageable);

		return PageResponse.from(result.map(asset -> toAdminResponse(asset, computeUsage(asset.getId()))));
	}

	@Transactional(readOnly = true)
	public AdminMediaResponse getAdminMedia(UUID id) {
		MediaAsset asset = findOrThrow(id);
		return toAdminResponse(asset, computeUsage(id));
	}

	@Transactional
	public AdminMediaResponse updateMetadata(UUID id, UpdateMediaMetadataRequest request) {
		MediaAsset asset = findOrThrow(id);
		if ("application/pdf".equals(asset.getMimeType())
				&& request.visibility() == MediaVisibility.PUBLIC) {
			throw new BadRequestException("Document assets must remain private");
		}
		asset.updateMetadata(
				request.title(),
				request.altText(),
				request.caption(),
				request.visibility());
		MediaAsset saved = mediaAssetRepository.saveAndFlush(asset);
		log.info("Updated media metadata id={} visibility={}", saved.getId(), saved.getVisibility());
		return toAdminResponse(saved, computeUsage(id));
	}

	public void deleteMedia(UUID id) {
		final boolean[] s3Deleted = { false };
		try {
			requiresNewTransactionTemplate.executeWithoutResult(status -> {
				// Acquire row lock to serialize against concurrent project/blog media assignments.
				MediaAsset asset = mediaAssetRepository
						.findByIdForUpdate(id)
						.orElseThrow(() -> new ResourceNotFoundException("Media asset not found"));

				MediaUsageResponse usage = computeUsage(id);
				if (usage.inUse()) {
					throw new ConflictException(
							"Media asset is currently referenced by existing content and cannot be deleted");
				}

				MediaUploadStatus previousStatus = asset.getUploadStatus();
				String storageKey = asset.getStorageKey();

				// Delete and flush DB metadata first so FK constraints reject before S3 is touched.
				mediaAssetRepository.delete(asset);
				mediaAssetRepository.flush();

				if (previousStatus == MediaUploadStatus.READY) {
					objectStorageService.deleteObject(storageKey);
					s3Deleted[0] = true;
				}
			});
			log.info("Deleted media asset id={}", id);
		} catch (RuntimeException ex) {
			if (s3Deleted[0]) {
				// S3 object was removed but DB commit failed: mark FAILED so no READY asset points to missing S3 data.
				log.error("Media asset id={} storage object deleted but DB commit failed; marking FAILED", id, ex);
				markFailedQuietly(id);
			}
			throw ex;
		}
	}

	@Transactional(readOnly = true)
	public MediaContent getPublicMediaContent(UUID id) {
		MediaAsset asset = findOrThrow(id);
		if (!asset.isPubliclyDeliverable()) {
			throw new ResourceNotFoundException("Media asset not found");
		}
		byte[] bytes = objectStorageService.getObject(asset.getStorageKey());
		return new MediaContent(bytes, asset.getMimeType(), asset.getOriginalFilename());
	}

	@Transactional(readOnly = true)
	public MediaContent getAdminMediaContent(UUID id) {
		MediaAsset asset = findOrThrow(id);
		if (asset.getUploadStatus() != MediaUploadStatus.READY) {
			throw new ResourceNotFoundException("Media asset content is not available");
		}
		byte[] bytes = objectStorageService.getObject(asset.getStorageKey());
		return new MediaContent(bytes, asset.getMimeType(), asset.getOriginalFilename());
	}

	private MediaUsageResponse computeUsage(UUID mediaId) {
		List<MediaUsageReference> references = new ArrayList<>();

		for (Project project : projectRepository.findAllByThumbnailMediaId(mediaId)) {
			references.add(new MediaUsageReference(
					"PROJECT_THUMBNAIL",
					project.getId(),
					project.getTitle(),
					project.getStatus().name()));
		}

		for (Project project : projectRepository.findAllReferencingMediaAsset(mediaId)) {
			references.add(new MediaUsageReference(
					"PROJECT_GALLERY",
					project.getId(),
					project.getTitle(),
					project.getStatus().name()));
		}

		for (BlogPost post : blogPostRepository.findAllByCoverMediaId(mediaId)) {
			references.add(new MediaUsageReference(
					"BLOG_COVER",
					post.getId(),
					post.getTitle(),
					post.getStatus().name()));
		}

		for (ResumeAsset resume : resumeAssetRepository.findAllByMediaAssetId(mediaId)) {
			references.add(new MediaUsageReference(
					"RESUME_VERSION",
					resume.getId(),
					resume.getVersionLabel() != null ? resume.getVersionLabel() : "Resume",
					resume.isCurrentPublic() ? "CURRENT_PUBLIC" : "PRIVATE"));
		}

		for (Profile profile : profileRepository.findAllByPortraitMediaId(mediaId)) {
			references.add(new MediaUsageReference(
					"PROFILE_PORTRAIT",
					profile.getId(),
					profile.getFullName(),
					profile.getPortraitMode().name()));
		}

		for (SiteBranding branding : siteBrandingRepository.findAllByFaviconMediaId(mediaId)) {
			references.add(new MediaUsageReference(
					"SITE_FAVICON",
					branding.getId(),
					"Website Favicon",
					"ACTIVE"));
		}

		return new MediaUsageResponse(!references.isEmpty(), List.copyOf(references));
	}

	private void markFailedQuietly(UUID id) {
		try {
			requiresNewTransactionTemplate.executeWithoutResult(status ->
					mediaAssetRepository.findById(id).ifPresent(asset -> {
						asset.markFailed();
						mediaAssetRepository.saveAndFlush(asset);
					}));
		} catch (RuntimeException cleanupEx) {
			log.warn("Unable to mark failed upload id={}", id, cleanupEx);
		}
	}

	private void cleanupObjectQuietly(String storageKey) {
		try {
			objectStorageService.deleteObject(storageKey);
		} catch (RuntimeException cleanupEx) {
			log.error("Failed to clean up orphaned object key={}", storageKey, cleanupEx);
		}
	}

	private String buildStorageKey(UUID id, String extension) {
		ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
		return String.format("media/%04d/%02d/%s.%s", now.getYear(), now.getMonthValue(), id, extension);
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private MediaAsset findOrThrow(UUID id) {
		return mediaAssetRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Media asset not found"));
	}

	private AdminMediaResponse toAdminResponse(MediaAsset asset, MediaUsageResponse usage) {
		String publicUrl = null;
		if (asset.isPubliclyDeliverable()) {
			String externalUrl = objectStorageService.buildPublicUrl(asset.getStorageKey());
			publicUrl = externalUrl != null
					? externalUrl
					: ApiConstants.API_V1_BASE_PATH + "/public/media/" + asset.getId();
		}
		return new AdminMediaResponse(
				asset.getId(),
				asset.getOriginalFilename(),
				asset.getMimeType(),
				asset.getFileSizeBytes(),
				asset.getWidth(),
				asset.getHeight(),
				asset.getAltText(),
				asset.getTitle(),
				asset.getCaption(),
				asset.getVisibility(),
				asset.getUploadStatus(),
				publicUrl,
				usage,
				asset.getCreatedAt(),
				asset.getUpdatedAt());
	}

	public record MediaContent(byte[] bytes, String mimeType, String filename) {
	}
}
