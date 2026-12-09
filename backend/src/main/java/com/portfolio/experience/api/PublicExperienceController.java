package com.portfolio.experience.api;

import com.portfolio.experience.service.ExperienceService;
import com.portfolio.shared.api.ApiConstants;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publicly accessible endpoint for retrieving visible portfolio experience records.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/experience")
public class PublicExperienceController {

	private final ExperienceService experienceService;

	public PublicExperienceController(ExperienceService experienceService) {
		this.experienceService = experienceService;
	}

	@GetMapping
	public ResponseEntity<List<PublicExperienceResponse>> getPublicExperience() {
		return ResponseEntity.ok(experienceService.getPublicExperienceList());
	}
}
