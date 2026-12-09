package com.portfolio.social.api;

import com.portfolio.shared.api.ApiConstants;
import com.portfolio.social.service.SocialLinkService;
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
 * Protected administrative endpoints for managing portfolio social links.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
public class AdminSocialLinkController {

	private final SocialLinkService socialLinkService;

	public AdminSocialLinkController(SocialLinkService socialLinkService) {
		this.socialLinkService = socialLinkService;
	}

	@GetMapping
	public ResponseEntity<List<AdminSocialLinkResponse>> listSocialLinks() {
		return ResponseEntity.ok(socialLinkService.getAdminSocialLinks());
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminSocialLinkResponse> getSocialLink(@PathVariable UUID id) {
		return ResponseEntity.ok(socialLinkService.getAdminSocialLink(id));
	}

	@PostMapping
	public ResponseEntity<AdminSocialLinkResponse> createSocialLink(
			@Valid @RequestBody UpsertSocialLinkRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(socialLinkService.createSocialLink(request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminSocialLinkResponse> updateSocialLink(
			@PathVariable UUID id,
			@Valid @RequestBody UpsertSocialLinkRequest request) {
		return ResponseEntity.ok(socialLinkService.updateSocialLink(id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteSocialLink(@PathVariable UUID id) {
		socialLinkService.deleteSocialLink(id);
		return ResponseEntity.noContent().build();
	}
}
