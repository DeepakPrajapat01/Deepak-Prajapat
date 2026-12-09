package com.portfolio.experience;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.experience.api.AdminExperienceResponse;
import com.portfolio.experience.api.PublicExperienceResponse;
import com.portfolio.experience.api.UpsertExperienceRequest;
import com.portfolio.experience.domain.Experience;
import com.portfolio.experience.domain.ExperienceRepository;
import com.portfolio.experience.service.ExperienceService;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
class ExperienceServiceIntegrationTest {

	@Autowired
	private ExperienceService experienceService;

	@Autowired
	private ExperienceRepository experienceRepository;

	@BeforeEach
	@AfterEach
	void cleanExperience() {
		experienceRepository.deleteAll();
	}

	@Test
	void createsRetrievesUpdatesAndDeletesExperienceRecord() {
		UpsertExperienceRequest createRequest = new UpsertExperienceRequest(
				"Acme Cloud Corp",
				"Senior Software Engineer",
				"Bengaluru, India",
				LocalDate.of(2022, 3, 1),
				null,
				"Led backend platform architecture.",
				1,
				true);

		AdminExperienceResponse created = experienceService.createExperience(createRequest);
		assertThat(created.id()).isNotNull();
		assertThat(created.organization()).isEqualTo("Acme Cloud Corp");
		assertThat(created.role()).isEqualTo("Senior Software Engineer");
		assertThat(created.location()).isEqualTo("Bengaluru, India");
		assertThat(created.startDate()).isEqualTo(LocalDate.of(2022, 3, 1));
		assertThat(created.endDate()).isNull();
		assertThat(created.description()).isEqualTo("Led backend platform architecture.");
		assertThat(created.displayOrder()).isEqualTo(1);
		assertThat(created.visible()).isTrue();
		assertThat(created.createdAt()).isNotNull();
		assertThat(created.updatedAt()).isNotNull();

		AdminExperienceResponse fetched = experienceService.getAdminExperience(created.id());
		assertThat(fetched.id()).isEqualTo(created.id());

		UpsertExperienceRequest updateRequest = new UpsertExperienceRequest(
				"Acme Cloud Corp",
				"Staff Software Engineer",
				null,
				LocalDate.of(2022, 3, 1),
				LocalDate.of(2025, 1, 31),
				"Architected distributed Java services.",
				2,
				false);

		AdminExperienceResponse updated = experienceService.updateExperience(created.id(), updateRequest);
		assertThat(updated.id()).isEqualTo(created.id());
		assertThat(updated.role()).isEqualTo("Staff Software Engineer");
		assertThat(updated.location()).isNull();
		assertThat(updated.endDate()).isEqualTo(LocalDate.of(2025, 1, 31));
		assertThat(updated.displayOrder()).isEqualTo(2);
		assertThat(updated.visible()).isFalse();

		experienceService.deleteExperience(created.id());
		assertThat(experienceRepository.count()).isZero();
	}

	@Test
	void throwsNotFoundForMissingExperienceRecord() {
		UUID missingId = UUID.randomUUID();
		UpsertExperienceRequest sample = new UpsertExperienceRequest(
				"Example Inc",
				"Backend Engineer",
				"Remote",
				LocalDate.of(2020, 1, 1),
				LocalDate.of(2021, 12, 31),
				"Built APIs.",
				0,
				true);

		assertThatThrownBy(() -> experienceService.getAdminExperience(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> experienceService.updateExperience(missingId, sample))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> experienceService.deleteExperience(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void rejectsEndDateBeforeStartDateInServiceAndDatabase() {
		UpsertExperienceRequest invalidCreate = new UpsertExperienceRequest(
				"Example Inc",
				"Backend Engineer",
				"Remote",
				LocalDate.of(2023, 5, 1),
				LocalDate.of(2022, 4, 1),
				"Invalid dates.",
				0,
				true);

		assertThatThrownBy(() -> experienceService.createExperience(invalidCreate))
				.isInstanceOf(BadRequestException.class);

		AdminExperienceResponse valid = experienceService.createExperience(new UpsertExperienceRequest(
				"Example Inc",
				"Backend Engineer",
				"Remote",
				LocalDate.of(2021, 5, 1),
				null,
				"Ongoing role.",
				0,
				true));

		assertThatThrownBy(() -> experienceService.updateExperience(valid.id(), invalidCreate))
				.isInstanceOf(BadRequestException.class);

		Experience invalidEntity = new Experience(
				UUID.randomUUID(),
				"Example Inc",
				"Engineer",
				null,
				LocalDate.of(2024, 1, 1),
				LocalDate.of(2023, 12, 31),
				"Invalid DB date range.",
				0,
				true);

		assertThatThrownBy(() -> experienceRepository.saveAndFlush(invalidEntity))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void ordersExperienceRecordsAndFiltersPublicVisibility() {
		experienceService.createExperience(new UpsertExperienceRequest(
				"Earlier Org",
				"Software Engineer",
				null,
				LocalDate.of(2018, 6, 1),
				LocalDate.of(2020, 5, 31),
				"Earlier role.",
				1,
				true));
		experienceService.createExperience(new UpsertExperienceRequest(
				"Recent Org",
				"Senior Engineer",
				"Remote",
				LocalDate.of(2021, 1, 1),
				null,
				"Current role.",
				1,
				true));
		experienceService.createExperience(new UpsertExperienceRequest(
				"Hidden Org",
				"Contractor",
				null,
				LocalDate.of(2024, 1, 1),
				null,
				"Private consulting.",
				0,
				false));
		experienceService.createExperience(new UpsertExperienceRequest(
				"Secondary Org",
				"Intern",
				null,
				LocalDate.of(2017, 5, 1),
				LocalDate.of(2017, 8, 31),
				"Summer internship.",
				2,
				true));

		List<AdminExperienceResponse> adminList = experienceService.getAdminExperienceList();
		assertThat(adminList)
				.extracting(AdminExperienceResponse::organization)
				.containsExactly("Hidden Org", "Recent Org", "Earlier Org", "Secondary Org");

		List<PublicExperienceResponse> publicList = experienceService.getPublicExperienceList();
		assertThat(publicList)
				.extracting(PublicExperienceResponse::organization)
				.containsExactly("Recent Org", "Earlier Org", "Secondary Org");
	}
}
