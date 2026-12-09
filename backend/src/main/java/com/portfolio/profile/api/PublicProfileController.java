package com.portfolio.profile.api;

import com.portfolio.profile.service.ProfileService;
import com.portfolio.shared.api.ApiConstants;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publicly accessible endpoint for retrieving the portfolio owner's profile.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/profile")
public class PublicProfileController {

	private final ProfileService profileService;

	public PublicProfileController(ProfileService profileService) {
		this.profileService = profileService;
	}

	@GetMapping
	public ResponseEntity<PublicProfileResponse> getPublicProfile() {
		return ResponseEntity.ok(profileService.getPublicProfile());
	}
}
