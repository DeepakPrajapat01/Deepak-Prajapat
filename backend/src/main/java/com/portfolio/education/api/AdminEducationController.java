package com.portfolio.education.api;

import com.portfolio.education.service.EducationService;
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
 * Protected administrative endpoints for managing portfolio education records.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/education")
public class AdminEducationController {

	private final EducationService educationService;

	public AdminEducationController(EducationService educationService) {
		this.educationService = educationService;
	}

	@GetMapping
	public ResponseEntity<List<AdminEducationResponse>> listEducation() {
		return ResponseEntity.ok(educationService.getAdminEducationList());
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminEducationResponse> getEducation(@PathVariable UUID id) {
		return ResponseEntity.ok(educationService.getAdminEducation(id));
	}

	@PostMapping
	public ResponseEntity<AdminEducationResponse> createEducation(
			@Valid @RequestBody UpsertEducationRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(educationService.createEducation(request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminEducationResponse> updateEducation(
			@PathVariable UUID id,
			@Valid @RequestBody UpsertEducationRequest request) {
		return ResponseEntity.ok(educationService.updateEducation(id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteEducation(@PathVariable UUID id) {
		educationService.deleteEducation(id);
		return ResponseEntity.noContent().build();
	}
}
