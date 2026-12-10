package com.portfolio.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaVisibility;
import com.portfolio.profile.api.AdminProfileResponse;
import com.portfolio.profile.api.PublicProfileResponse;
import com.portfolio.profile.api.UpsertProfileRequest;
import com.portfolio.profile.domain.PortraitMode;
import com.portfolio.profile.domain.Profile;
import com.portfolio.profile.domain.ProfileRepository;
import com.portfolio.profile.service.ProfileService;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
class ProfileServiceIntegrationTest {

	@Autowired
	private ProfileService profileService;

	@Autowired
	private ProfileRepository profileRepository;

	@Autowired
	private MediaAssetRepository mediaAssetRepository;

	@BeforeEach
	@AfterEach
	void cleanProfiles() {
		profileRepository.deleteAll();
		mediaAssetRepository.deleteAll();
	}

	@Test
	void throwsNotFoundWhenProfileDoesNotExist() {
		assertThatThrownBy(() -> profileService.getAdminProfile())
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> profileService.getPublicProfile())
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void createsAndUpdatesSingleProfileInPlace() {
		UpsertProfileRequest createRequest = new UpsertProfileRequest(
				"Alex Mercer",
				"Senior Backend Engineer",
				"Building resilient distributed systems.",
				"Detailed engineering biography.",
				"Bengaluru, India",
				"OPEN_TO_OPPORTUNITIES",
				"Available for senior backend roles.",
				"alex@example.com");

		AdminProfileResponse created = profileService.upsertProfile(createRequest);
		assertThat(created.id()).isNotNull();
		assertThat(created.fullName()).isEqualTo("Alex Mercer");
		assertThat(created.createdAt()).isNotNull();
		assertThat(created.updatedAt()).isNotNull();
		assertThat(profileRepository.count()).isEqualTo(1L);

		UpsertProfileRequest updateRequest = new UpsertProfileRequest(
				"Alex Mercer",
				"Staff Software Engineer",
				"Architecting Java and Next.js platforms.",
				"Updated detailed engineering biography.",
				null,
				"LIMITED_AVAILABILITY",
				null,
				"alex.mercer@example.com");

		AdminProfileResponse updated = profileService.upsertProfile(updateRequest);
		assertThat(updated.id()).isEqualTo(created.id());
		assertThat(updated.headline()).isEqualTo("Staff Software Engineer");
		assertThat(updated.locationDisplay()).isNull();
		assertThat(profileRepository.count()).isEqualTo(1L);

		PublicProfileResponse publicProfile = profileService.getPublicProfile();
		assertThat(publicProfile.fullName()).isEqualTo("Alex Mercer");
		assertThat(publicProfile.headline()).isEqualTo("Staff Software Engineer");
		assertThat(publicProfile.publicEmail()).isEqualTo("alex.mercer@example.com");
	}

	@Test
	void databaseSingletonConstraintRejectsSecondProfileRow() {
		profileRepository.saveAndFlush(new Profile(
				UUID.randomUUID(),
				"First Owner",
				"Software Engineer",
				"Short bio",
				"Long bio",
				null,
				"AVAILABLE",
				null,
				null));

		Profile duplicate = new Profile(
				UUID.randomUUID(),
				"Second Owner",
				"Software Engineer",
				"Short bio",
				"Long bio",
				null,
				"AVAILABLE",
				null,
				null);

		assertThatThrownBy(() -> profileRepository.saveAndFlush(duplicate))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void supportsStockUploadedAndRemovedPortraitModesWithMediaValidation() {
		AdminProfileResponse initial = profileService.upsertProfile(new UpsertProfileRequest(
				"Alex Mercer",
				"Software Engineer",
				"Short bio",
				"Long bio",
				null,
				"AVAILABLE",
				null,
				null));
		assertThat(initial.portraitMode()).isEqualTo(PortraitMode.STOCK);
		assertThat(initial.portraitMediaId()).isNull();

		UUID missingId = UUID.randomUUID();
		assertThatThrownBy(() -> profileService.upsertProfile(new UpsertProfileRequest(
				"Alex Mercer",
				"Software Engineer",
				"Short bio",
				"Long bio",
				null,
				"AVAILABLE",
				null,
				null,
				missingId,
				PortraitMode.UPLOADED)))
				.isInstanceOf(BadRequestException.class);

		MediaAsset privateImg = new MediaAsset(
				UUID.randomUUID(),
				"media/test-private.jpg",
				"private.jpg",
				"image/jpeg",
				1024L,
				"Private",
				"Private",
				null,
				MediaVisibility.PRIVATE);
		privateImg.markReady(100, 100);
		mediaAssetRepository.saveAndFlush(privateImg);

		assertThatThrownBy(() -> profileService.upsertProfile(new UpsertProfileRequest(
				"Alex Mercer",
				"Software Engineer",
				"Short bio",
				"Long bio",
				null,
				"AVAILABLE",
				null,
				null,
				privateImg.getId(),
				PortraitMode.UPLOADED)))
				.isInstanceOf(BadRequestException.class);

		MediaAsset publicImg = new MediaAsset(
				UUID.randomUUID(),
				"media/test-public.jpg",
				"portrait.jpg",
				"image/jpeg",
				2048L,
				"Portrait",
				"Portrait",
				null,
				MediaVisibility.PUBLIC);
		publicImg.markReady(400, 500);
		mediaAssetRepository.saveAndFlush(publicImg);

		AdminProfileResponse uploaded = profileService.upsertProfile(new UpsertProfileRequest(
				"Alex Mercer",
				"Software Engineer",
				"Short bio",
				"Long bio",
				null,
				"AVAILABLE",
				null,
				null,
				publicImg.getId(),
				PortraitMode.UPLOADED));
		assertThat(uploaded.portraitMode()).isEqualTo(PortraitMode.UPLOADED);
		assertThat(uploaded.portraitMediaId()).isEqualTo(publicImg.getId());

		AdminProfileResponse removed = profileService.upsertProfile(new UpsertProfileRequest(
				"Alex Mercer",
				"Software Engineer",
				"Short bio",
				"Long bio",
				null,
				"AVAILABLE",
				null,
				null,
				null,
				PortraitMode.NONE));
		assertThat(removed.portraitMode()).isEqualTo(PortraitMode.NONE);
		assertThat(removed.portraitMediaId()).isNull();
	}
}
