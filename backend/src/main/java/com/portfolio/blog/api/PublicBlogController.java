package com.portfolio.blog.api;

import com.portfolio.blog.service.BlogCategoryService;
import com.portfolio.blog.service.BlogPostService;
import com.portfolio.blog.service.BlogTagService;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.shared.api.PageResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publicly accessible endpoints for retrieving published blog posts, categories, and tags.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public")
public class PublicBlogController {

	private final BlogPostService postService;
	private final BlogCategoryService categoryService;
	private final BlogTagService tagService;

	public PublicBlogController(
			BlogPostService postService,
			BlogCategoryService categoryService,
			BlogTagService tagService) {
		this.postService = postService;
		this.categoryService = categoryService;
		this.tagService = tagService;
	}

	@GetMapping("/blog-posts")
	public ResponseEntity<PageResponse<PublicBlogPostSummaryResponse>> listPublishedPosts(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String category,
			@RequestParam(required = false) String tag) {
		return ResponseEntity.ok(postService.getPublicPosts(page, size, category, tag));
	}

	@GetMapping("/blog-posts/{slug}")
	public ResponseEntity<PublicBlogPostDetailResponse> getPublishedPostBySlug(
			@PathVariable String slug) {
		return ResponseEntity.ok(postService.getPublicPostBySlug(slug));
	}

	@GetMapping("/blog-categories")
	public ResponseEntity<List<PublicBlogCategoryResponse>> listPublicCategories() {
		return ResponseEntity.ok(categoryService.getPublicCategories());
	}

	@GetMapping("/blog-tags")
	public ResponseEntity<List<PublicBlogTagResponse>> listPublicTags() {
		return ResponseEntity.ok(tagService.getPublicTags());
	}
}
