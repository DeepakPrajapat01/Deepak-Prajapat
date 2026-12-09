package com.portfolio.resume.api;

import com.portfolio.resume.service.ResumeService;
import com.portfolio.shared.api.ApiConstants;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publicly accessible endpoint for retrieving the single designated current public resume PDF.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/resume")
public class PublicResumeController {

	private final ResumeService resumeService;

	public PublicResumeController(ResumeService resumeService) {
		this.resumeService = resumeService;
	}

	@GetMapping
	public ResponseEntity<byte[]> getPublicResume() {
		ResumeService.ResumeContent content = resumeService.getPublicResumeContent();
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(content.mimeType()))
				.cacheControl(CacheControl.noCache())
				.header("X-Content-Type-Options", "nosniff")
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"resume.pdf\"")
				.body(content.bytes());
	}
}
