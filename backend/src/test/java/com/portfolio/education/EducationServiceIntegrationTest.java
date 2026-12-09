package com.portfolio.education;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.education.api.AdminEducationResponse;
import com.portfolio.education.api.PublicEducationResponse;
import com.portfolio.education.api.UpsertEducationRequest;
import com.portfolio.education.domain.Education;
import com.portfolio.education.domain.EducationRepository;
import com.portfolio.education.service.EducationService;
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
class EducationServiceIntegrationTest {

	@Autowired
	private EducationService educationService;

	@Autowired
	private EducationRepository educationRepository;

	@BeforeEach
	@AfterEach
	void cleanEducation() {
		educationRepository.deleteAll();
	}

	@Test
	void createsRetrievesUpdatesAndDeletesEducationRecord() {
		UpsertEducationRequest createRequest = new UpsertEducationRequest(
				"Indian Institute of Technology",
				"Bachelor of Technology",
				"Computer Science",
				LocalDate.of(2016, 8, 1),
				LocalDate.of(2020, 5, 31),
				"Graduated with honors.",
				1,
				true);

		AdminEducationResponse created = educationService.createEducation(createRequest);
		assertThat(created.id()).isNotNull();
		assertThat(created.institution()).isEqualTo("Indian Institute of Technology");
		assertThat(created.qualification()).isEqualTo("Bachelor of Technology");
		assertThat(created.fieldOfStudy()).isEqualTo("Computer Science");
		assertThat(created.startDate()).isEqualTo(LocalDate.of(2016, 8, 1));
		assertThat(created.endDate()).isEqualTo(LocalDate.of(2020, 5, 31));
		assertThat(created.description()).isEqualTo("Graduated with honors.");
		assertThat(created.displayOrder()).isEqualTo(1);
		assertThat(created.visible()).isTrue();
		assertThat(created.createdAt()).isNotNull();
		assertThat(created.updatedAt()).isNotNull();

		AdminEducationResponse fetched = educationService.getAdminEducation(created.id());
		assertThat(fetched.id()).isEqualTo(created.id());

		UpsertEducationRequest updateRequest = new UpsertEducationRequest(
				"IIT Bombay",
				"B.Tech",
				"Computer Science and Engineering",
				LocalDate.of(2016, 8, 1),
				null,
				null,
				2,
				false);

		AdminEducationResponse updated = educationService.updateEducation(created.id(), updateRequest);
		assertThat(updated.id()).isEqualTo(created.id());
		assertThat(updated.institution()).isEqualTo("IIT Bombay");
		assertThat(updated.endDate()).isNull();
		assertThat(updated.description()).isNull();
		assertThat(updated.displayOrder()).isEqualTo(2);
		assertThat(updated.visible()).isFalse();

		educationService.deleteEducation(created.id());
		assertThat(educationRepository.count()).isZero();
	}

	@Test
	void throwsNotFoundForMissingEducationRecord() {
		UUID missingId = UUID.randomUUID();
		UpsertEducationRequest sample = new UpsertEducationRequest(
				"State University",
				"B.S.",
				"Software Engineering",
				LocalDate.of(2018, 9, 1),
				LocalDate.of(2022, 6, 1),
				null,
				0,
				true);

		assertThatThrownBy(() -> educationService.getAdminEducation(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> educationService.updateEducation(missingId, sample))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> educationService.deleteEducation(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void rejectsEndDateBeforeStartDateInServiceAndDatabase() {
		UpsertEducationRequest invalidCreate = new UpsertEducationRequest(
				"State University",
				"M.S.",
				"Computer Science",
				LocalDate.of(2022, 9, 1),
				LocalDate.of(2021, 5, 1),
				null,
				0,
				true);

		assertThatThrownBy(() -> educationService.createEducation(invalidCreate))
				.isInstanceOf(BadRequestException.class);

		AdminEducationResponse valid = educationService.createEducation(new UpsertEducationRequest(
				"State University",
				"M.S.",
				"Computer Science",
				LocalDate.of(2020, 9, 1),
				LocalDate.of(2022, 5, 1),
				null,
				0,
				true));

		assertThatThrownBy(() -> educationService.updateEducation(valid.id(), invalidCreate))
				.isInstanceOf(BadRequestException.class);

		Education invalidEntity = new Education(
				UUID.randomUUID(),
				"State University",
				"Ph.D.",
				"Distributed Systems",
				LocalDate.of(2023, 9, 1),
				LocalDate.of(2022, 1, 1),
				null,
				0,
				true);

		assertThatThrownBy(() -> educationRepository.saveAndFlush(invalidEntity))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void ordersEducationRecordsAndFiltersPublicVisibility() {
		educationService.createEducation(new UpsertEducationRequest(
				"Older University",
				"B.S.",
				"Mathematics",
				LocalDate.of(2014, 9, 1),
				LocalDate.of(2018, 6, 1),
				null,
				1,
				true));
		educationService.createEducation(new UpsertEducationRequest(
				"Newer University",
				"M.S.",
				"Computer Science",
				LocalDate.of(2019, 9, 1),
				LocalDate.of(2021, 6, 1),
				null,
				1,
				true));
		educationService.createEducation(new UpsertEducationRequest(
				"Top Priority",
				"Certificate",
				"Cloud Architecture",
				LocalDate.of(2023, 1, 1),
				LocalDate.of(2023, 6, 1),
				null,
				0,
				false));
		educationService.createEducation(new UpsertEducationRequest(
				"Secondary Program",
				"Diploma",
				"Systems",
				LocalDate.of(2022, 1, 1),
				LocalDate.of(2022, 12, 1),
				null,
				2,
				true));

		List<AdminEducationResponse> adminList = educationService.getAdminEducationList();
		assertThat(adminList)
				.extracting(AdminEducationResponse::institution)
				.containsExactly("Top Priority", "Newer University", "Older University", "Secondary Program");

		List<PublicEducationResponse> publicList = educationService.getPublicEducationList();
		assertThat(publicList)
				.extracting(PublicEducationResponse::institution)
				.containsExactly("Newer University", "Older University", "Secondary Program");
	}
}
