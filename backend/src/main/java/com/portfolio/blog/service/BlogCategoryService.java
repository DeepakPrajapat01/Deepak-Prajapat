package com.portfolio.blog.service;

import com.portfolio.blog.api.AdminBlogCategoryResponse;
import com.portfolio.blog.api.PublicBlogCategoryResponse;
import com.portfolio.blog.api.UpsertBlogCategoryRequest;
import com.portfolio.blog.domain.BlogCategory;
import com.portfolio.blog.domain.BlogCategoryRepository;
import com.portfolio.shared.api.PageResponse;
import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for managing and reading blog categories.
 */
@Service
public class BlogCategoryService {

	private static final Logger log = LoggerFactory.getLogger(BlogCategoryService.class);
	private static final int MAX_PAGE_SIZE = 100;
	private static final int MAX_SLUG_LENGTH = 120;

	private final BlogCategoryRepository categoryRepository;

	public BlogCategoryService(BlogCategoryRepository categoryRepository) {
		this.categoryRepository = categoryRepository;
	}

	@Transactional(readOnly = true)
	public PageResponse<AdminBlogCategoryResponse> getAdminCategories(int page, int size) {
		Pageable pageable = PageRequest.of(
				Math.max(0, page),
				Math.min(Math.max(1, size), MAX_PAGE_SIZE),
				Sort.by(Sort.Order.asc("name")));
		return PageResponse.from(categoryRepository.findAll(pageable).map(this::toAdminResponse));
	}

	@Transactional(readOnly = true)
	public AdminBlogCategoryResponse getAdminCategory(UUID id) {
		return toAdminResponse(findOrThrow(id));
	}

	@Transactional
	public AdminBlogCategoryResponse createCategory(UpsertBlogCategoryRequest request) {
		String slug = SlugNormalizer.resolveSlug(request.slug(), request.name(), MAX_SLUG_LENGTH);
		if (categoryRepository.existsBySlugIgnoreCase(slug)) {
			throw new ConflictException("A blog category with this slug already exists");
		}

		BlogCategory category = new BlogCategory(
				UUID.randomUUID(), request.name(), slug, request.description());
		BlogCategory saved = categoryRepository.saveAndFlush(category);
		log.info("Created blog category id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminBlogCategoryResponse updateCategory(UUID id, UpsertBlogCategoryRequest request) {
		BlogCategory category = findOrThrow(id);
		String slug = request.slug() != null
				? SlugNormalizer.resolveSlug(request.slug(), request.name(), MAX_SLUG_LENGTH)
				: category.getSlug();

		if (categoryRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
			throw new ConflictException("A blog category with this slug already exists");
		}

		category.updateDetails(request.name(), slug, request.description());
		BlogCategory saved = categoryRepository.saveAndFlush(category);
		log.info("Updated blog category id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public void deleteCategory(UUID id) {
		BlogCategory category = findOrThrow(id);
		categoryRepository.delete(category);
		categoryRepository.flush();
		log.info("Deleted blog category id={}", id);
	}

	@Transactional(readOnly = true)
	public List<PublicBlogCategoryResponse> getPublicCategories() {
		return categoryRepository.findAllUsedByPublishedPosts().stream()
				.map(this::toPublicResponse)
				.toList();
	}

	private BlogCategory findOrThrow(UUID id) {
		return categoryRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Blog category not found"));
	}

	private AdminBlogCategoryResponse toAdminResponse(BlogCategory category) {
		return new AdminBlogCategoryResponse(
				category.getId(),
				category.getName(),
				category.getSlug(),
				category.getDescription(),
				category.getCreatedAt(),
				category.getUpdatedAt());
	}

	private PublicBlogCategoryResponse toPublicResponse(BlogCategory category) {
		return new PublicBlogCategoryResponse(
				category.getName(),
				category.getSlug(),
				category.getDescription());
	}
}
