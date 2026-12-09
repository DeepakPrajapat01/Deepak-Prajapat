package com.portfolio.blog.api;

import com.portfolio.blog.domain.BlogStatus;
import com.portfolio.blog.service.BlogPostService;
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
 * Protected administrative endpoints for managing blog posts and publishing lifecycle.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts")
public class AdminBlogPostController {

	private final BlogPostService postService;

	public AdminBlogPostController(BlogPostService postService) {
		this.postService = postService;
	}

	@GetMapping
	public ResponseEntity<PageResponse<AdminBlogPostResponse>> listPosts(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) BlogStatus status,
			@RequestParam(required = false) String search) {
		return ResponseEntity.ok(postService.getAdminPosts(page, size, status, search));
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminBlogPostResponse> getPost(@PathVariable UUID id) {
		return ResponseEntity.ok(postService.getAdminPost(id));
	}

	@PostMapping
	public ResponseEntity<AdminBlogPostResponse> createPost(
			@Valid @RequestBody UpsertBlogPostRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(postService.createPost(request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminBlogPostResponse> updatePost(
			@PathVariable UUID id,
			@Valid @RequestBody UpsertBlogPostRequest request) {
		return ResponseEntity.ok(postService.updatePost(id, request));
	}

	@PostMapping("/{id}/publish")
	public ResponseEntity<AdminBlogPostResponse> publishPost(@PathVariable UUID id) {
		return ResponseEntity.ok(postService.publishPost(id));
	}

	@PostMapping("/{id}/unpublish")
	public ResponseEntity<AdminBlogPostResponse> unpublishPost(@PathVariable UUID id) {
		return ResponseEntity.ok(postService.unpublishPost(id));
	}

	@PostMapping("/{id}/archive")
	public ResponseEntity<AdminBlogPostResponse> archivePost(@PathVariable UUID id) {
		return ResponseEntity.ok(postService.archivePost(id));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deletePost(@PathVariable UUID id) {
		postService.deletePost(id);
		return ResponseEntity.noContent().build();
	}
}
