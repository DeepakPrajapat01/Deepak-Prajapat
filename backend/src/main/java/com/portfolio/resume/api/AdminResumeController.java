package com.portfolio.resume.api;

import com.portfolio.resume.service.ResumeService;
import com.portfolio.shared.api.ApiConstants;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Protected administrative endpoints for managing resume PDF versions and current public selection.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/resume")
public class AdminResumeController {

	private final ResumeService resumeService;

	public AdminResumeController(ResumeService resumeService) {
		this.resumeService = resumeService;
	}

	@GetMapping
	public ResponseEntity<List<AdminResumeResponse>> listVersions() {
		return ResponseEntity.ok(resumeService.listResumeVersions());
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminResumeResponse> getVersion(@PathVariable UUID id) {
		return ResponseEntity.ok(resumeService.getResumeVersion(id));
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<AdminResumeResponse> uploadVersion(
			@RequestParam("file") MultipartFile file,
			@RequestParam(required = false) String versionLabel) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(resumeService.uploadResumeVersion(file, versionLabel));
	}

	@PostMapping("/{id}/select")
	public ResponseEntity<AdminResumeResponse> selectCurrentPublic(@PathVariable UUID id) {
		return ResponseEntity.ok(resumeService.selectCurrentPublicResume(id));
	}
}
