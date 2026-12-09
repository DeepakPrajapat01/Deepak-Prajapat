package com.portfolio.blog.service;

import com.portfolio.blog.api.AdminBlogTagResponse;
import com.portfolio.blog.api.PublicBlogTagResponse;
import com.portfolio.blog.api.UpsertBlogTagRequest;
import com.portfolio.blog.domain.BlogTag;
import com.portfolio.blog.domain.BlogTagRepository;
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
 * Application service for managing and reading blog tags.
 */
@Service
public class BlogTagService {

	private static final Logger log = LoggerFactory.getLogger(BlogTagService.class);
	private static final int MAX_PAGE_SIZE = 100;
	private static final int MAX_SLUG_LENGTH = 100;

	private final BlogTagRepository tagRepository;

	public BlogTagService(BlogTagRepository tagRepository) {
		this.tagRepository = tagRepository;
	}

	@Transactional(readOnly = true)
	public PageResponse<AdminBlogTagResponse> getAdminTags(int page, int size) {
		Pageable pageable = PageRequest.of(
				Math.max(0, page),
				Math.min(Math.max(1, size), MAX_PAGE_SIZE),
				Sort.by(Sort.Order.asc("name")));
		return PageResponse.from(tagRepository.findAll(pageable).map(this::toAdminResponse));
	}

	@Transactional(readOnly = true)
	public AdminBlogTagResponse getAdminTag(UUID id) {
		return toAdminResponse(findOrThrow(id));
	}

	@Transactional
	public AdminBlogTagResponse createTag(UpsertBlogTagRequest request) {
		String slug = SlugNormalizer.resolveSlug(request.slug(), request.name(), MAX_SLUG_LENGTH);
		if (tagRepository.existsBySlugIgnoreCase(slug)) {
			throw new ConflictException("A blog tag with this slug already exists");
		}

		BlogTag tag = new BlogTag(UUID.randomUUID(), request.name(), slug);
		BlogTag saved = tagRepository.saveAndFlush(tag);
		log.info("Created blog tag id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminBlogTagResponse updateTag(UUID id, UpsertBlogTagRequest request) {
		BlogTag tag = findOrThrow(id);
		String slug = request.slug() != null
				? SlugNormalizer.resolveSlug(request.slug(), request.name(), MAX_SLUG_LENGTH)
				: tag.getSlug();

		if (tagRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
			throw new ConflictException("A blog tag with this slug already exists");
		}

		tag.updateDetails(request.name(), slug);
		BlogTag saved = tagRepository.saveAndFlush(tag);
		log.info("Updated blog tag id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public void deleteTag(UUID id) {
		BlogTag tag = findOrThrow(id);
		tagRepository.delete(tag);
		tagRepository.flush();
		log.info("Deleted blog tag id={}", id);
	}

	@Transactional(readOnly = true)
	public List<PublicBlogTagResponse> getPublicTags() {
		return tagRepository.findAllUsedByPublishedPosts().stream()
				.map(this::toPublicResponse)
				.toList();
	}

	private BlogTag findOrThrow(UUID id) {
		return tagRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Blog tag not found"));
	}

	private AdminBlogTagResponse toAdminResponse(BlogTag tag) {
		return new AdminBlogTagResponse(
				tag.getId(),
				tag.getName(),
				tag.getSlug(),
				tag.getCreatedAt(),
				tag.getUpdatedAt());
	}

	private PublicBlogTagResponse toPublicResponse(BlogTag tag) {
		return new PublicBlogTagResponse(tag.getName(), tag.getSlug());
	}
}
