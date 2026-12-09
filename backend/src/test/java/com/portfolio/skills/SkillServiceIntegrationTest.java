package com.portfolio.skills;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import com.portfolio.skills.api.AdminSkillResponse;
import com.portfolio.skills.api.PublicSkillResponse;
import com.portfolio.skills.api.UpsertSkillRequest;
import com.portfolio.skills.domain.Skill;
import com.portfolio.skills.domain.SkillRepository;
import com.portfolio.skills.service.SkillService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
class SkillServiceIntegrationTest {

	@Autowired
	private SkillService skillService;

	@Autowired
	private SkillRepository skillRepository;

	@BeforeEach
	@AfterEach
	void cleanSkills() {
		skillRepository.deleteAll();
	}

	@Test
	void createsRetrievesUpdatesAndDeletesSkill() {
		UpsertSkillRequest createRequest = new UpsertSkillRequest(
				"Java 23",
				"Backend",
				"Expert",
				1,
				true);

		AdminSkillResponse created = skillService.createSkill(createRequest);
		assertThat(created.id()).isNotNull();
		assertThat(created.name()).isEqualTo("Java 23");
		assertThat(created.category()).isEqualTo("Backend");
		assertThat(created.proficiencyLabel()).isEqualTo("Expert");
		assertThat(created.displayOrder()).isEqualTo(1);
		assertThat(created.visible()).isTrue();
		assertThat(created.createdAt()).isNotNull();
		assertThat(created.updatedAt()).isNotNull();

		AdminSkillResponse fetched = skillService.getAdminSkill(created.id());
		assertThat(fetched.id()).isEqualTo(created.id());
		assertThat(fetched.name()).isEqualTo("Java 23");

		UpsertSkillRequest updateRequest = new UpsertSkillRequest(
				"Java",
				"Backend Engineering",
				null,
				2,
				false);

		AdminSkillResponse updated = skillService.updateSkill(created.id(), updateRequest);
		assertThat(updated.id()).isEqualTo(created.id());
		assertThat(updated.name()).isEqualTo("Java");
		assertThat(updated.category()).isEqualTo("Backend Engineering");
		assertThat(updated.proficiencyLabel()).isNull();
		assertThat(updated.displayOrder()).isEqualTo(2);
		assertThat(updated.visible()).isFalse();

		skillService.deleteSkill(created.id());
		assertThat(skillRepository.count()).isZero();
	}

	@Test
	void throwsNotFoundForMissingSkill() {
		UUID missingId = UUID.randomUUID();
		assertThatThrownBy(() -> skillService.getAdminSkill(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> skillService.updateSkill(
						missingId, new UpsertSkillRequest("Docker", "DevOps", null, 0, true)))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> skillService.deleteSkill(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void rejectsDuplicateSkillNamesCaseInsensitively() {
		AdminSkillResponse first = skillService.createSkill(
				new UpsertSkillRequest("PostgreSQL", "Database", "Advanced", 1, true));
		AdminSkillResponse second = skillService.createSkill(
				new UpsertSkillRequest("Spring Boot", "Backend", "Expert", 2, true));

		assertThatThrownBy(() -> skillService.createSkill(
						new UpsertSkillRequest("postgresql", "Database", "Intermediate", 3, true)))
				.isInstanceOf(ConflictException.class);

		assertThatThrownBy(() -> skillService.updateSkill(
						second.id(), new UpsertSkillRequest("POSTGRESQL", "Backend", "Expert", 2, true)))
				.isInstanceOf(ConflictException.class);

		// Updating a skill while keeping its own name is allowed.
		AdminSkillResponse selfUpdated = skillService.updateSkill(
				first.id(), new UpsertSkillRequest("postgresql", "Data", "Expert", 1, true));
		assertThat(selfUpdated.category()).isEqualTo("Data");
	}

	@Test
	void databaseUniqueIndexRejectsDuplicateCaseInsensitiveName() {
		skillRepository.saveAndFlush(
				new Skill(UUID.randomUUID(), "TypeScript", "Frontend", "Expert", 0, true));

		Skill duplicate = new Skill(UUID.randomUUID(), "typescript", "Frontend", "Beginner", 1, true);
		assertThatThrownBy(() -> skillRepository.saveAndFlush(duplicate))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void ordersSkillsByDisplayOrderThenNameAndFiltersPublicVisibility() {
		skillService.createSkill(new UpsertSkillRequest("Spring Boot", "Backend", "Expert", 2, true));
		skillService.createSkill(new UpsertSkillRequest("Docker", "DevOps", "Advanced", 1, true));
		skillService.createSkill(new UpsertSkillRequest("AWS", "Cloud", "Intermediate", 1, true));
		skillService.createSkill(new UpsertSkillRequest("Internal Tool", "Ops", null, 0, false));

		List<AdminSkillResponse> adminSkills = skillService.getAdminSkills();
		assertThat(adminSkills)
				.extracting(AdminSkillResponse::name)
				.containsExactly("Internal Tool", "AWS", "Docker", "Spring Boot");

		List<PublicSkillResponse> publicSkills = skillService.getPublicSkills();
		assertThat(publicSkills)
				.extracting(PublicSkillResponse::name)
				.containsExactly("AWS", "Docker", "Spring Boot");
		assertThat(publicSkills)
				.extracting(PublicSkillResponse::category)
				.containsExactly("Cloud", "DevOps", "Backend");
	}
}
