package com.portfolio.projects.api;

import com.portfolio.projects.domain.ProjectStatus;
import com.portfolio.projects.service.ProjectService;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.shared.api.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected administrative endpoints for managing portfolio projects.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
public class AdminProjectController {

	private final ProjectService projectService;

	public AdminProjectController(ProjectService projectService) {
		this.projectService = projectService;
	}

	@GetMapping
	public ResponseEntity<PageResponse<AdminProjectResponse>> listProjects(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) ProjectStatus status,
			@RequestParam(required = false) Boolean featured) {
		return ResponseEntity.ok(projectService.getAdminProjects(page, size, status, featured));
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminProjectResponse> getProject(@PathVariable UUID id) {
		return ResponseEntity.ok(projectService.getAdminProject(id));
	}

	@PostMapping
	public ResponseEntity<AdminProjectResponse> createProject(
			@Valid @RequestBody UpsertProjectRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(projectService.createProject(request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminProjectResponse> updateProject(
			@PathVariable UUID id,
			@Valid @RequestBody UpsertProjectRequest request) {
		return ResponseEntity.ok(projectService.updateProject(id, request));
	}

	@PostMapping("/{id}/publish")
	public ResponseEntity<AdminProjectResponse> publishProject(@PathVariable UUID id) {
		return ResponseEntity.ok(projectService.publishProject(id));
	}

	@PostMapping("/{id}/unpublish")
	public ResponseEntity<AdminProjectResponse> unpublishProject(@PathVariable UUID id) {
		return ResponseEntity.ok(projectService.unpublishProject(id));
	}

	@PostMapping("/{id}/archive")
	public ResponseEntity<AdminProjectResponse> archiveProject(@PathVariable UUID id) {
		return ResponseEntity.ok(projectService.archiveProject(id));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteProject(@PathVariable UUID id) {
		projectService.deleteProject(id);
		return ResponseEntity.noContent().build();
	}
}
