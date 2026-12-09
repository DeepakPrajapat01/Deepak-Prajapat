package com.portfolio.social.api;

import com.portfolio.shared.api.ApiConstants;
import com.portfolio.social.service.SocialLinkService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publicly accessible endpoint for retrieving visible portfolio social links.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/social-links")
public class PublicSocialLinkController {

	private final SocialLinkService socialLinkService;

	public PublicSocialLinkController(SocialLinkService socialLinkService) {
		this.socialLinkService = socialLinkService;
	}

	@GetMapping
	public ResponseEntity<List<PublicSocialLinkResponse>> getPublicSocialLinks() {
		return ResponseEntity.ok(socialLinkService.getPublicSocialLinks());
	}
}
