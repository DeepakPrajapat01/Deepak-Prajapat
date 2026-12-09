package com.portfolio.projects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.projects.api.AdminProjectResponse;
import com.portfolio.projects.api.PublicProjectResponse;
import com.portfolio.projects.api.UpsertProjectRequest;
import com.portfolio.projects.domain.Project;
import com.portfolio.projects.domain.ProjectRepository;
import com.portfolio.projects.domain.ProjectStatus;
import com.portfolio.projects.service.ProjectService;
import com.portfolio.shared.api.PageResponse;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
class ProjectServiceIntegrationTest {

	@Autowired
	private ProjectService projectService;

	@Autowired
	private ProjectRepository projectRepository;

	@BeforeEach
	@AfterEach
	void cleanProjects() {
		projectRepository.deleteAll();
	}

	@Test
	void createsUpdatesPublishesUnpublishesArchivesAndDeletesProject() {
		UpsertProjectRequest createRequest = new UpsertProjectRequest(
				"Distributed Task Queue",
				"distributed-task-queue",
				"Fault-tolerant job scheduler built with Java 23.",
				"Background jobs needed retry guarantees.",
				"Implemented transactional outbox and worker pool.",
				"Full case study content.",
				null,
				"https://github.com/alexmercer/task-queue",
				"https://queue.example.com",
				true,
				1,
				"Distributed Task Queue | Case Study",
				"Case study for resilient Java job scheduling.",
				List.of("Java 23", "PostgreSQL", "java 23", "Spring Boot"));

		AdminProjectResponse created = projectService.createProject(createRequest);
		assertThat(created.id()).isNotNull();
		assertThat(created.status()).isEqualTo(ProjectStatus.DRAFT);
		assertThat(created.publishedAt()).isNull();
		assertThat(created.technologies()).containsExactly("Java 23", "PostgreSQL", "Spring Boot");

		// Draft is not accessible publicly
		assertThatThrownBy(() -> projectService.getPublicProjectBySlug("distributed-task-queue"))
				.isInstanceOf(ResourceNotFoundException.class);

		// Publish transitions to PUBLISHED and sets publishedAt
		AdminProjectResponse published = projectService.publishProject(created.id());
		assertThat(published.status()).isEqualTo(ProjectStatus.PUBLISHED);
		assertThat(published.publishedAt()).isNotNull();

		PublicProjectResponse publicView = projectService.getPublicProjectBySlug("distributed-task-queue");
		assertThat(publicView.title()).isEqualTo("Distributed Task Queue");
		assertThat(publicView.technologies()).containsExactly("Java 23", "PostgreSQL", "Spring Boot");

		// Updating a published project preserves PUBLISHED status
		UpsertProjectRequest updateRequest = new UpsertProjectRequest(
				"Distributed Task Queue v2",
				"distributed-task-queue",
				"Updated summary.",
				null,
				null,
				"Updated case study content.",
				null,
				"https://github.com/alexmercer/task-queue",
				null,
				false,
				2,
				null,
				null,
				List.of("Java 23", "Docker"));

		AdminProjectResponse updated = projectService.updateProject(created.id(), updateRequest);
		assertThat(updated.title()).isEqualTo("Distributed Task Queue v2");
		assertThat(updated.status()).isEqualTo(ProjectStatus.PUBLISHED);
		assertThat(updated.technologies()).containsExactly("Java 23", "Docker");

		// Unpublish reverts to DRAFT and hides from public
		AdminProjectResponse unpublished = projectService.unpublishProject(created.id());
		assertThat(unpublished.status()).isEqualTo(ProjectStatus.DRAFT);
		assertThatThrownBy(() -> projectService.getPublicProjectBySlug("distributed-task-queue"))
				.isInstanceOf(ResourceNotFoundException.class);

		// Archive sets ARCHIVED and remains hidden from public
		AdminProjectResponse archived = projectService.archiveProject(created.id());
		assertThat(archived.status()).isEqualTo(ProjectStatus.ARCHIVED);
		assertThatThrownBy(() -> projectService.getPublicProjectBySlug("distributed-task-queue"))
				.isInstanceOf(ResourceNotFoundException.class);

		projectService.deleteProject(created.id());
		assertThat(projectRepository.count()).isZero();
	}

	@Test
	void throwsNotFoundForMissingProject() {
		UUID missingId = UUID.randomUUID();
		UpsertProjectRequest sample = sampleRequest("missing-slug");

		assertThatThrownBy(() -> projectService.getAdminProject(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> projectService.updateProject(missingId, sample))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> projectService.publishProject(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> projectService.unpublishProject(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> projectService.archiveProject(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> projectService.deleteProject(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void rejectsDuplicateSlugsInServiceAndDatabase() {
		AdminProjectResponse first = projectService.createProject(sampleRequest("portfolio-api"));
		AdminProjectResponse second = projectService.createProject(sampleRequest("blog-engine"));

		assertThatThrownBy(() -> projectService.createProject(sampleRequest("PORTFOLIO-API")))
				.isInstanceOf(ConflictException.class);

		assertThatThrownBy(() -> projectService.updateProject(second.id(), sampleRequest("portfolio-api")))
				.isInstanceOf(ConflictException.class);

		// Keeping own slug on update succeeds
		AdminProjectResponse selfUpdated = projectService.updateProject(
				first.id(), sampleRequest("portfolio-api"));
		assertThat(selfUpdated.slug()).isEqualTo("portfolio-api");

		// DB unique index uk_projects_slug rejects case-insensitive duplicate
		Project duplicateEntity = new Project(
				UUID.randomUUID(),
				"Duplicate",
				"PORTFOLIO-API",
				"Summary",
				null,
				null,
				"Content",
				null,
				null,
				null,
				false,
				0,
				null,
				null,
				Set.of());
		assertThatThrownBy(() -> projectRepository.saveAndFlush(duplicateEntity))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void rejectsUnsafeUrls() {
		assertThatThrownBy(() -> projectService.createProject(new UpsertProjectRequest(
				"Bad Repo URL",
				"bad-repo-url",
				"Summary",
				null,
				null,
				"Content",
				null,
				"javascript:alert(1)",
				null,
				false,
				0,
				null,
				null,
				List.of())))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> projectService.createProject(new UpsertProjectRequest(
				"Bad Live URL",
				"bad-live-url",
				"Summary",
				null,
				null,
				"Content",
				null,
				null,
				"data:text/html,xss",
				false,
				0,
				null,
				null,
				List.of())))
				.isInstanceOf(BadRequestException.class);
	}

	@Test
	void publicListingFiltersPublishedAndOrdersFeaturedFirstThenDisplayOrder() {
		AdminProjectResponse draft = projectService.createProject(new UpsertProjectRequest(
				"Draft Project", "draft-project", "Summary", null, null, "Content",
				null, null, null, true, 0, null, null, List.of("Java")));

		AdminProjectResponse regularFirst = projectService.createProject(new UpsertProjectRequest(
				"Regular First", "regular-first", "Summary", null, null, "Content",
				null, null, null, false, 0, null, null, List.of("Java")));
		projectService.publishProject(regularFirst.id());

		AdminProjectResponse featuredSecond = projectService.createProject(new UpsertProjectRequest(
				"Featured Second", "featured-second", "Summary", null, null, "Content",
				null, null, null, true, 2, null, null, List.of("Spring Boot")));
		projectService.publishProject(featuredSecond.id());

		AdminProjectResponse featuredFirst = projectService.createProject(new UpsertProjectRequest(
				"Featured First", "featured-first", "Summary", null, null, "Content",
				null, null, null, true, 1, null, null, List.of("PostgreSQL")));
		projectService.publishProject(featuredFirst.id());

		AdminProjectResponse archived = projectService.createProject(new UpsertProjectRequest(
				"Archived Project", "archived-project", "Summary", null, null, "Content",
				null, null, null, true, 0, null, null, List.of()));
		projectService.publishProject(archived.id());
		projectService.archiveProject(archived.id());

		assertThat(draft.status()).isEqualTo(ProjectStatus.DRAFT);

		PageResponse<PublicProjectResponse> publicPage = projectService.getPublicProjects(0, 20, null);
		assertThat(publicPage.totalElements()).isEqualTo(3);
		assertThat(publicPage.content())
				.extracting(PublicProjectResponse::slug)
				.containsExactly("featured-first", "featured-second", "regular-first");

		PageResponse<PublicProjectResponse> featuredOnly = projectService.getPublicProjects(0, 20, true);
		assertThat(featuredOnly.totalElements()).isEqualTo(2);
		assertThat(featuredOnly.content())
				.extracting(PublicProjectResponse::slug)
				.containsExactly("featured-first", "featured-second");

		PageResponse<AdminProjectResponse> adminDrafts = projectService.getAdminProjects(
				0, 20, ProjectStatus.DRAFT, null);
		assertThat(adminDrafts.totalElements()).isEqualTo(1);
		assertThat(adminDrafts.content().getFirst().slug()).isEqualTo("draft-project");
	}

	private UpsertProjectRequest sampleRequest(String slug) {
		return new UpsertProjectRequest(
				"Sample Project",
				slug,
				"Sample project summary.",
				null,
				null,
				"Detailed content.",
				null,
				"https://github.com/alexmercer/sample",
				"https://sample.example.com",
				false,
				0,
				null,
				null,
				List.of("Java 23"));
	}
}
