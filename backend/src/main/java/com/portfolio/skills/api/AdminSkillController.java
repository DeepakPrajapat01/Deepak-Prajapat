package com.portfolio.skills.api;

import com.portfolio.shared.api.ApiConstants;
import com.portfolio.skills.service.SkillService;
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
 * Protected administrative endpoints for managing portfolio skills.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
public class AdminSkillController {

	private final SkillService skillService;

	public AdminSkillController(SkillService skillService) {
		this.skillService = skillService;
	}

	@GetMapping
	public ResponseEntity<List<AdminSkillResponse>> listSkills() {
		return ResponseEntity.ok(skillService.getAdminSkills());
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminSkillResponse> getSkill(@PathVariable UUID id) {
		return ResponseEntity.ok(skillService.getAdminSkill(id));
	}

	@PostMapping
	public ResponseEntity<AdminSkillResponse> createSkill(
			@Valid @RequestBody UpsertSkillRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(skillService.createSkill(request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminSkillResponse> updateSkill(
			@PathVariable UUID id,
			@Valid @RequestBody UpsertSkillRequest request) {
		return ResponseEntity.ok(skillService.updateSkill(id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteSkill(@PathVariable UUID id) {
		skillService.deleteSkill(id);
		return ResponseEntity.noContent().build();
	}
}
