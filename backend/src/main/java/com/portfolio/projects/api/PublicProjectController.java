package com.portfolio.projects.api;

import com.portfolio.projects.service.ProjectService;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.shared.api.PageResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publicly accessible endpoints for retrieving published portfolio projects.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/projects")
public class PublicProjectController {

	private final ProjectService projectService;

	public PublicProjectController(ProjectService projectService) {
		this.projectService = projectService;
	}

	@GetMapping
	public ResponseEntity<PageResponse<PublicProjectResponse>> listPublicProjects(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) Boolean featured) {
		return ResponseEntity.ok(projectService.getPublicProjects(page, size, featured));
	}

	@GetMapping("/{slug}")
	public ResponseEntity<PublicProjectResponse> getPublicProjectBySlug(@PathVariable String slug) {
		return ResponseEntity.ok(projectService.getPublicProjectBySlug(slug));
	}
}
