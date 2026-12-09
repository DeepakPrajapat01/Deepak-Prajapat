package com.portfolio.media.api;

import com.portfolio.media.service.MediaService;
import com.portfolio.shared.api.ApiConstants;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlled public delivery endpoint for READY and PUBLIC media assets only.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/media")
public class PublicMediaController {

	private final MediaService mediaService;

	public PublicMediaController(MediaService mediaService) {
		this.mediaService = mediaService;
	}

	@GetMapping("/{id}")
	public ResponseEntity<byte[]> getPublicMedia(@PathVariable UUID id) {
		MediaService.MediaContent content = mediaService.getPublicMediaContent(id);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(content.mimeType()))
				.cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
				.header("X-Content-Type-Options", "nosniff")
				.body(content.bytes());
	}
}
