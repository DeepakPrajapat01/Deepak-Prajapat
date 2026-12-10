package com.portfolio.branding.api;

import com.portfolio.branding.service.BrandingService;
import com.portfolio.shared.api.ApiConstants;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public endpoint exposing active website branding (favicon URL and version).
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/branding")
public class PublicBrandingController {

	private final BrandingService brandingService;

	public PublicBrandingController(BrandingService brandingService) {
		this.brandingService = brandingService;
	}

	@GetMapping
	public ResponseEntity<PublicBrandingResponse> getPublicBranding() {
		return ResponseEntity.ok(brandingService.getPublicBranding());
	}
}
