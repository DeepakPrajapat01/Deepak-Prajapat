package com.portfolio.blog.api;

import com.portfolio.blog.service.BlogCategoryService;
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
 * Protected administrative endpoints for managing blog categories.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/blog-categories")
public class AdminBlogCategoryController {

	private final BlogCategoryService categoryService;

	public AdminBlogCategoryController(BlogCategoryService categoryService) {
		this.categoryService = categoryService;
	}

	@GetMapping
	public ResponseEntity<PageResponse<AdminBlogCategoryResponse>> listCategories(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(categoryService.getAdminCategories(page, size));
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminBlogCategoryResponse> getCategory(@PathVariable UUID id) {
		return ResponseEntity.ok(categoryService.getAdminCategory(id));
	}

	@PostMapping
	public ResponseEntity<AdminBlogCategoryResponse> createCategory(
			@Valid @RequestBody UpsertBlogCategoryRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(categoryService.createCategory(request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminBlogCategoryResponse> updateCategory(
			@PathVariable UUID id,
			@Valid @RequestBody UpsertBlogCategoryRequest request) {
		return ResponseEntity.ok(categoryService.updateCategory(id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteCategory(@PathVariable UUID id) {
		categoryService.deleteCategory(id);
		return ResponseEntity.noContent().build();
	}
}
