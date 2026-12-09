package com.portfolio.profile.service;

import com.portfolio.profile.api.AdminProfileResponse;
import com.portfolio.profile.api.PublicProfileResponse;
import com.portfolio.profile.api.UpsertProfileRequest;
import com.portfolio.profile.domain.Profile;
import com.portfolio.profile.domain.ProfileRepository;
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

	public ProfileService(ProfileRepository profileRepository) {
		this.profileRepository = profileRepository;
	}

	@Transactional(readOnly = true)
	public AdminProfileResponse getAdminProfile() {
		Profile profile = findSingleProfileOrThrow("Profile has not been created yet");
		return toAdminResponse(profile);
	}

	@Transactional
	public AdminProfileResponse upsertProfile(UpsertProfileRequest request) {
		Profile profile = profileRepository
				.findFirstByOrderByCreatedAtAsc()
				.map(existing -> {
					existing.updateDetails(
							request.fullName(),
							request.headline(),
							request.shortBio(),
							request.longBio(),
							request.locationDisplay(),
							request.availabilityStatus(),
							request.availabilityMessage(),
							request.publicEmail());
					return existing;
				})
				.orElseGet(() -> new Profile(
						UUID.randomUUID(),
						request.fullName(),
						request.headline(),
						request.shortBio(),
						request.longBio(),
						request.locationDisplay(),
						request.availabilityStatus(),
						request.availabilityMessage(),
						request.publicEmail()));

		Profile saved = profileRepository.saveAndFlush(profile);
		log.info("Saved single-owner profile id={}", saved.getId());
		return toAdminResponse(saved);
	}

	@Transactional(readOnly = true)
	public PublicProfileResponse getPublicProfile() {
		Profile profile = findSingleProfileOrThrow("Profile is not available");
		return toPublicResponse(profile);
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
				profile.getCreatedAt(),
				profile.getUpdatedAt());
	}

	private PublicProfileResponse toPublicResponse(Profile profile) {
		return new PublicProfileResponse(
				profile.getFullName(),
				profile.getHeadline(),
				profile.getShortBio(),
				profile.getLongBio(),
				profile.getLocationDisplay(),
				profile.getAvailabilityStatus(),
				profile.getAvailabilityMessage(),
				profile.getPublicEmail());
	}
}
