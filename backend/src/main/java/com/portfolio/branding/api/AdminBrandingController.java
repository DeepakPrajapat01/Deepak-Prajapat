package com.portfolio.branding.api;

import com.portfolio.branding.service.BrandingService;
import com.portfolio.media.api.AdminMediaResponse;
import com.portfolio.shared.api.ApiConstants;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Administrative endpoints for managing website branding and dynamic favicon.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/branding")
@PreAuthorize("hasRole('ADMIN')")
public class AdminBrandingController {

	private final BrandingService brandingService;

	public AdminBrandingController(BrandingService brandingService) {
		this.brandingService = brandingService;
	}

	@GetMapping
	public ResponseEntity<AdminBrandingResponse> getBranding() {
		return ResponseEntity.ok(brandingService.getAdminBranding());
	}

	@PostMapping(value = "/favicon/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<AdminMediaResponse> uploadFavicon(
			@RequestParam("file") MultipartFile file) {
		return ResponseEntity.ok(brandingService.uploadFaviconCandidate(file));
	}

	@PutMapping
	public ResponseEntity<AdminBrandingResponse> updateBranding(
			@RequestBody UpdateBrandingRequest request) {
		return ResponseEntity.ok(
				brandingService.updateFavicon(request != null ? request.faviconMediaId() : null));
	}

	@DeleteMapping("/favicon")
	public ResponseEntity<AdminBrandingResponse> removeFavicon() {
		return ResponseEntity.ok(brandingService.removeFavicon());
	}
}
