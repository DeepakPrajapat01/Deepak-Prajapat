package com.portfolio.skills.api;

import com.portfolio.shared.api.ApiConstants;
import com.portfolio.skills.service.SkillService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publicly accessible endpoint for retrieving visible portfolio skills.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/skills")
public class PublicSkillController {

	private final SkillService skillService;

	public PublicSkillController(SkillService skillService) {
		this.skillService = skillService;
	}

	@GetMapping
	public ResponseEntity<List<PublicSkillResponse>> getPublicSkills() {
		return ResponseEntity.ok(skillService.getPublicSkills());
	}
}
