package com.portfolio.experience.api;

import com.portfolio.experience.service.ExperienceService;
import com.portfolio.shared.api.ApiConstants;
import jakarta.validation.Valid;
import java.util.List;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected administrative endpoints for managing portfolio experience records.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
public class AdminExperienceController {

	private final ExperienceService experienceService;

	public AdminExperienceController(ExperienceService experienceService) {
		this.experienceService = experienceService;
	}

	@GetMapping
	public ResponseEntity<List<AdminExperienceResponse>> listExperience() {
		return ResponseEntity.ok(experienceService.getAdminExperienceList());
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminExperienceResponse> getExperience(@PathVariable UUID id) {
		return ResponseEntity.ok(experienceService.getAdminExperience(id));
	}

	@PostMapping
	public ResponseEntity<AdminExperienceResponse> createExperience(
			@Valid @RequestBody UpsertExperienceRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(experienceService.createExperience(request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminExperienceResponse> updateExperience(
			@PathVariable UUID id,
			@Valid @RequestBody UpsertExperienceRequest request) {
		return ResponseEntity.ok(experienceService.updateExperience(id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteExperience(@PathVariable UUID id) {
		experienceService.deleteExperience(id);
		return ResponseEntity.noContent().build();
	}
}
