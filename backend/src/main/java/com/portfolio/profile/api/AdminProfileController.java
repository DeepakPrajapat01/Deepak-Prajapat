package com.portfolio.profile.api;

import com.portfolio.profile.service.ProfileService;
import com.portfolio.shared.api.ApiConstants;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected administrative endpoints for managing the single-owner profile.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/profile")
public class AdminProfileController {

	private final ProfileService profileService;

	public AdminProfileController(ProfileService profileService) {
		this.profileService = profileService;
	}

	@GetMapping
	public ResponseEntity<AdminProfileResponse> getProfile() {
		return ResponseEntity.ok(profileService.getAdminProfile());
	}

	@PutMapping
	public ResponseEntity<AdminProfileResponse> upsertProfile(
			@Valid @RequestBody UpsertProfileRequest request) {
		return ResponseEntity.ok(profileService.upsertProfile(request));
	}
}
