package com.portfolio.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.profile.api.AdminProfileResponse;
import com.portfolio.profile.api.PublicProfileResponse;
import com.portfolio.profile.api.UpsertProfileRequest;
import com.portfolio.profile.domain.Profile;
import com.portfolio.profile.domain.ProfileRepository;
import com.portfolio.profile.service.ProfileService;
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

	@BeforeEach
	@AfterEach
	void cleanProfiles() {
		profileRepository.deleteAll();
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
}
