package com.portfolio.media.api;

import com.portfolio.media.domain.MediaPurpose;
import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.media.domain.MediaVisibility;
import com.portfolio.media.service.MediaService;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.shared.api.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Protected administrative endpoints for uploading, inspecting, updating, and deleting media assets.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/media")
public class AdminMediaController {

	private final MediaService mediaService;

	public AdminMediaController(MediaService mediaService) {
		this.mediaService = mediaService;
	}

	@GetMapping
	public ResponseEntity<PageResponse<AdminMediaResponse>> listMedia(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) MediaVisibility visibility,
			@RequestParam(required = false) MediaUploadStatus uploadStatus,
			@RequestParam(required = false) String mimeType,
			@RequestParam(required = false) String search) {
		return ResponseEntity.ok(
				mediaService.getAdminMediaList(page, size, visibility, uploadStatus, mimeType, search));
	}

	@PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<AdminMediaResponse> uploadMedia(
			@RequestParam("file") MultipartFile file,
			@RequestParam(required = false, defaultValue = "IMAGE") MediaPurpose purpose,
			@RequestParam(required = false) MediaVisibility visibility,
			@RequestParam(required = false) String title,
			@RequestParam(required = false) String altText,
			@RequestParam(required = false) String caption) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(mediaService.uploadMedia(file, purpose, visibility, title, altText, caption));
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminMediaResponse> getMedia(@PathVariable UUID id) {
		return ResponseEntity.ok(mediaService.getAdminMedia(id));
	}

	@GetMapping("/{id}/content")
	public ResponseEntity<byte[]> getAdminMediaContent(@PathVariable UUID id) {
		MediaService.MediaContent content = mediaService.getAdminMediaContent(id);
		String safeDisposition = ContentDisposition.inline()
				.filename(content.filename().replace("\"", ""))
				.build()
				.toString();
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(content.mimeType()))
				.cacheControl(CacheControl.noStore())
				.header("X-Content-Type-Options", "nosniff")
				.header(HttpHeaders.CONTENT_DISPOSITION, safeDisposition)
				.body(content.bytes());
	}

	@PatchMapping("/{id}")
	public ResponseEntity<AdminMediaResponse> updateMetadata(
			@PathVariable UUID id,
			@Valid @RequestBody UpdateMediaMetadataRequest request) {
		return ResponseEntity.ok(mediaService.updateMetadata(id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteMedia(@PathVariable UUID id) {
		mediaService.deleteMedia(id);
		return ResponseEntity.noContent().build();
	}
}
