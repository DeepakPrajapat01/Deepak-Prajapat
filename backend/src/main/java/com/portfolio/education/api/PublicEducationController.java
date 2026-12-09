package com.portfolio.education.api;

import com.portfolio.education.service.EducationService;
import com.portfolio.shared.api.ApiConstants;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publicly accessible endpoint for retrieving visible portfolio education records.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/education")
public class PublicEducationController {

	private final EducationService educationService;

	public PublicEducationController(EducationService educationService) {
		this.educationService = educationService;
	}

	@GetMapping
	public ResponseEntity<List<PublicEducationResponse>> getPublicEducation() {
		return ResponseEntity.ok(educationService.getPublicEducationList());
	}
}
