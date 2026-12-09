package com.portfolio.blog.api;

import com.portfolio.blog.service.BlogTagService;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.shared.api.PageResponse;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected administrative endpoints for managing blog tags.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/blog-tags")
public class AdminBlogTagController {

	private final BlogTagService tagService;

	public AdminBlogTagController(BlogTagService tagService) {
		this.tagService = tagService;
	}

	@GetMapping
	public ResponseEntity<PageResponse<AdminBlogTagResponse>> listTags(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(tagService.getAdminTags(page, size));
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminBlogTagResponse> getTag(@PathVariable UUID id) {
		return ResponseEntity.ok(tagService.getAdminTag(id));
	}

	@PostMapping
	public ResponseEntity<AdminBlogTagResponse> createTag(
			@Valid @RequestBody UpsertBlogTagRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(tagService.createTag(request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminBlogTagResponse> updateTag(
			@PathVariable UUID id,
			@Valid @RequestBody UpsertBlogTagRequest request) {
		return ResponseEntity.ok(tagService.updateTag(id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteTag(@PathVariable UUID id) {
		tagService.deleteTag(id);
		return ResponseEntity.noContent().build();
	}
}
