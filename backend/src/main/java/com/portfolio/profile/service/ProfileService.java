package com.portfolio.profile.service;

import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.media.domain.MediaVisibility;
import com.portfolio.profile.api.AdminProfileResponse;
import com.portfolio.profile.api.PublicProfileResponse;
import com.portfolio.profile.api.UpsertProfileRequest;
import com.portfolio.profile.domain.PortraitMode;
import com.portfolio.profile.domain.Profile;
import com.portfolio.profile.domain.ProfileRepository;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for managing and reading the single-owner portfolio profile.
 */
@Service
public class ProfileService {

	private static final Logger log = LoggerFactory.getLogger(ProfileService.class);

	private final ProfileRepository profileRepository;
	private final MediaAssetRepository mediaAssetRepository;

	public ProfileService(
			ProfileRepository profileRepository,
			MediaAssetRepository mediaAssetRepository) {
		this.profileRepository = profileRepository;
		this.mediaAssetRepository = mediaAssetRepository;
	}

	@Transactional(readOnly = true)
	public AdminProfileResponse getAdminProfile() {
		Profile profile = findSingleProfileOrThrow("Profile has not been created yet");
		return toAdminResponse(profile);
	}

	@Transactional
	public AdminProfileResponse upsertProfile(UpsertProfileRequest request) {
		validatePortraitMediaAsset(request.portraitMediaId());

		Profile profile = profileRepository
				.findFirstByOrderByCreatedAtAsc()
				.map(existing -> {
					PortraitMode resolvedMode = resolvePortraitMode(
							request.portraitMediaId(),
							request.portraitMode(),
							existing.getPortraitMode());
					existing.updateDetails(
							request.fullName(),
							request.headline(),
							request.shortBio(),
							request.longBio(),
							request.locationDisplay(),
							request.availabilityStatus(),
							request.availabilityMessage(),
							request.publicEmail(),
							request.portraitMediaId(),
							resolvedMode);
					return existing;
				})
				.orElseGet(() -> {
					PortraitMode resolvedMode = resolvePortraitMode(
							request.portraitMediaId(),
							request.portraitMode(),
							PortraitMode.STOCK);
					return new Profile(
							UUID.randomUUID(),
							request.fullName(),
							request.headline(),
							request.shortBio(),
							request.longBio(),
							request.locationDisplay(),
							request.availabilityStatus(),
							request.availabilityMessage(),
							request.publicEmail(),
							request.portraitMediaId(),
							resolvedMode);
				});

		Profile saved = profileRepository.saveAndFlush(profile);
		log.info("Saved single-owner profile id={}", saved.getId());
		return toAdminResponse(saved);
	}

	@Transactional(readOnly = true)
	public PublicProfileResponse getPublicProfile() {
		Profile profile = findSingleProfileOrThrow("Profile is not available");
		return toPublicResponse(profile);
	}

	private void validatePortraitMediaAsset(UUID mediaAssetId) {
		if (mediaAssetId == null) {
			return;
		}
		MediaAsset asset = mediaAssetRepository
				.findByIdForUpdate(mediaAssetId)
				.orElseThrow(() -> new BadRequestException("Referenced portrait media asset does not exist"));
		if (asset.getUploadStatus() != MediaUploadStatus.READY) {
			throw new BadRequestException("Referenced portrait media asset is not ready");
		}
		if (asset.getVisibility() != MediaVisibility.PUBLIC) {
			throw new BadRequestException("Profile portrait media asset must be public");
		}
		if (asset.getMimeType() == null || !asset.getMimeType().startsWith("image/")) {
			throw new BadRequestException("Profile portrait media asset must be an image");
		}
	}

	private PortraitMode resolvePortraitMode(
			UUID portraitMediaId,
			PortraitMode requestedMode,
			PortraitMode fallbackMode) {
		if (portraitMediaId != null) {
			return PortraitMode.UPLOADED;
		}
		if (requestedMode != null) {
			return requestedMode == PortraitMode.UPLOADED ? PortraitMode.NONE : requestedMode;
		}
		return fallbackMode == PortraitMode.UPLOADED ? PortraitMode.NONE : fallbackMode;
	}

	private UUID resolvePublicMediaId(UUID mediaAssetId) {
		if (mediaAssetId == null) {
			return null;
		}
		return mediaAssetRepository
				.findById(mediaAssetId)
				.filter(MediaAsset::isPubliclyDeliverable)
				.map(MediaAsset::getId)
				.orElse(null);
	}

	private Profile findSingleProfileOrThrow(String message) {
		return profileRepository
				.findFirstByOrderByCreatedAtAsc()
				.orElseThrow(() -> new ResourceNotFoundException(message));
	}

	private AdminProfileResponse toAdminResponse(Profile profile) {
		return new AdminProfileResponse(
				profile.getId(),
				profile.getFullName(),
				profile.getHeadline(),
				profile.getShortBio(),
				profile.getLongBio(),
				profile.getLocationDisplay(),
				profile.getAvailabilityStatus(),
				profile.getAvailabilityMessage(),
				profile.getPublicEmail(),
				profile.getPortraitMediaId(),
				profile.getPortraitMode(),
				profile.getCreatedAt(),
				profile.getUpdatedAt());
	}

	private PublicProfileResponse toPublicResponse(Profile profile) {
		UUID publicMediaId = null;
		PortraitMode publicMode = profile.getPortraitMode();
		if (publicMode == PortraitMode.UPLOADED) {
			publicMediaId = resolvePublicMediaId(profile.getPortraitMediaId());
			if (publicMediaId == null) {
				publicMode = PortraitMode.NONE;
			}
		}

		return new PublicProfileResponse(
				profile.getFullName(),
				profile.getHeadline(),
				profile.getShortBio(),
				profile.getLongBio(),
				profile.getLocationDisplay(),
				profile.getAvailabilityStatus(),
				profile.getAvailabilityMessage(),
				profile.getPublicEmail(),
				publicMediaId,
				publicMode);
	}
}
