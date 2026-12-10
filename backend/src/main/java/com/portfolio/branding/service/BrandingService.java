package com.portfolio.branding.service;

import com.portfolio.branding.api.AdminBrandingResponse;
import com.portfolio.branding.api.PublicBrandingResponse;
import com.portfolio.branding.domain.SiteBranding;
import com.portfolio.branding.domain.SiteBrandingRepository;
import com.portfolio.media.api.AdminMediaResponse;
import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaPurpose;
import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.media.domain.MediaVisibility;
import com.portfolio.media.service.MediaService;
import com.portfolio.media.storage.ObjectStorageService;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.shared.exception.BadRequestException;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Application service for managing website branding (dynamic favicon) configuration.
 */
@Service
public class BrandingService {

	private static final Logger log = LoggerFactory.getLogger(BrandingService.class);
	public static final long MAX_FAVICON_SIZE_BYTES = 1_048_576L; // 1 MB
	private static final Set<String> ALLOWED_FAVICON_MIMES = Set.of(
			"image/png",
			"image/x-icon",
			"image/webp");

	private final SiteBrandingRepository brandingRepository;
	private final MediaAssetRepository mediaAssetRepository;
	private final MediaService mediaService;
	private final ObjectStorageService objectStorageService;

	public BrandingService(
			SiteBrandingRepository brandingRepository,
			MediaAssetRepository mediaAssetRepository,
			MediaService mediaService,
			ObjectStorageService objectStorageService) {
		this.brandingRepository = brandingRepository;
		this.mediaAssetRepository = mediaAssetRepository;
		this.mediaService = mediaService;
		this.objectStorageService = objectStorageService;
	}

	@Transactional(readOnly = true)
	public AdminBrandingResponse getAdminBranding() {
		return brandingRepository
				.findFirstByOrderByCreatedAtAsc()
				.map(this::toAdminResponse)
				.orElseGet(() -> new AdminBrandingResponse(null, null, null, null, 0L, null, null));
	}

	@Transactional(readOnly = true)
	public PublicBrandingResponse getPublicBranding() {
		return brandingRepository
				.findFirstByOrderByCreatedAtAsc()
				.map(this::toPublicResponse)
				.orElseGet(() -> new PublicBrandingResponse(null, null, null, 0L));
	}

	public AdminMediaResponse uploadFaviconCandidate(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new BadRequestException("A non-empty favicon file is required");
		}
		if (file.getSize() > MAX_FAVICON_SIZE_BYTES) {
			throw new BadRequestException("Favicon file exceeds maximum allowed size of 1 MB");
		}
		AdminMediaResponse uploaded = mediaService.uploadMedia(
				file,
				MediaPurpose.IMAGE,
				MediaVisibility.PUBLIC,
				"Site Favicon",
				"Website favicon",
				null);
		if (!ALLOWED_FAVICON_MIMES.contains(uploaded.mimeType())) {
			throw new BadRequestException("Favicon must be a PNG, ICO, or WebP image");
		}
		return uploaded;
	}

	@Transactional
	public AdminBrandingResponse updateFavicon(UUID faviconMediaId) {
		if (faviconMediaId != null) {
			validateFaviconAsset(faviconMediaId);
		}

		SiteBranding branding = brandingRepository
				.findFirstByOrderByCreatedAtAsc()
				.map(existing -> {
					existing.updateFavicon(faviconMediaId);
					return existing;
				})
				.orElseGet(() -> new SiteBranding(UUID.randomUUID(), faviconMediaId));

		SiteBranding saved = brandingRepository.saveAndFlush(branding);
		log.info("Updated site branding faviconMediaId={} version={}",
				saved.getFaviconMediaId(), saved.getFaviconVersion());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminBrandingResponse removeFavicon() {
		return updateFavicon(null);
	}

	private void validateFaviconAsset(UUID mediaAssetId) {
		MediaAsset asset = mediaAssetRepository
				.findByIdForUpdate(mediaAssetId)
				.orElseThrow(() -> new BadRequestException("Referenced favicon media asset does not exist"));
		if (asset.getUploadStatus() != MediaUploadStatus.READY) {
			throw new BadRequestException("Referenced favicon media asset is not ready");
		}
		if (asset.getVisibility() != MediaVisibility.PUBLIC) {
			throw new BadRequestException("Favicon media asset must be public");
		}
		if (asset.getMimeType() == null || !ALLOWED_FAVICON_MIMES.contains(asset.getMimeType())) {
			throw new BadRequestException("Favicon must be a PNG, ICO, or WebP image");
		}
		if (asset.getFileSizeBytes() > MAX_FAVICON_SIZE_BYTES) {
			throw new BadRequestException("Favicon file exceeds maximum allowed size of 1 MB");
		}
	}

	private AdminBrandingResponse toAdminResponse(SiteBranding branding) {
		MediaAsset asset = resolvePublicFaviconAsset(branding.getFaviconMediaId());
		return new AdminBrandingResponse(
				branding.getId(),
				asset != null ? asset.getId() : null,
				asset != null ? buildPublicDeliveryUrl(asset) : null,
				asset != null ? asset.getMimeType() : null,
				branding.getFaviconVersion(),
				branding.getCreatedAt(),
				branding.getUpdatedAt());
	}

	private PublicBrandingResponse toPublicResponse(SiteBranding branding) {
		MediaAsset asset = resolvePublicFaviconAsset(branding.getFaviconMediaId());
		if (asset == null) {
			return new PublicBrandingResponse(null, null, null, branding.getFaviconVersion());
		}
		return new PublicBrandingResponse(
				asset.getId(),
				buildPublicDeliveryUrl(asset),
				asset.getMimeType(),
				branding.getFaviconVersion());
	}

	private MediaAsset resolvePublicFaviconAsset(UUID mediaAssetId) {
		if (mediaAssetId == null) {
			return null;
		}
		return mediaAssetRepository
				.findById(mediaAssetId)
				.filter(MediaAsset::isPubliclyDeliverable)
				.filter(a -> ALLOWED_FAVICON_MIMES.contains(a.getMimeType()))
				.orElse(null);
	}

	private String buildPublicDeliveryUrl(MediaAsset asset) {
		String external = objectStorageService.buildPublicUrl(asset.getStorageKey());
		return external != null
				? external
				: ApiConstants.API_V1_BASE_PATH + "/public/media/" + asset.getId();
	}
}
