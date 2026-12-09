package com.portfolio.blog.service;

import com.portfolio.blog.api.AdminBlogCategoryResponse;
import com.portfolio.blog.api.AdminBlogPostResponse;
import com.portfolio.blog.api.AdminBlogTagResponse;
import com.portfolio.blog.api.PublicBlogCategoryResponse;
import com.portfolio.blog.api.PublicBlogPostDetailResponse;
import com.portfolio.blog.api.PublicBlogPostSummaryResponse;
import com.portfolio.blog.api.PublicBlogTagResponse;
import com.portfolio.blog.api.UpsertBlogPostRequest;
import com.portfolio.blog.domain.BlogCategory;
import com.portfolio.blog.domain.BlogCategoryRepository;
import com.portfolio.blog.domain.BlogPost;
import com.portfolio.blog.domain.BlogPostRepository;
import com.portfolio.blog.domain.BlogStatus;
import com.portfolio.blog.domain.BlogTag;
import com.portfolio.blog.domain.BlogTagRepository;
import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.shared.api.PageResponse;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for managing and reading blog posts.
 */
@Service
public class BlogPostService {

	private static final Logger log = LoggerFactory.getLogger(BlogPostService.class);
	private static final int MAX_PAGE_SIZE = 100;
	private static final int MAX_SLUG_LENGTH = 200;
	private static final Sort ADMIN_DEFAULT_SORT = Sort.by(
			Sort.Order.desc("updatedAt"),
			Sort.Order.asc("title"));
	private static final Sort PUBLIC_DEFAULT_SORT = Sort.by(
			Sort.Order.desc("publishedAt"),
			Sort.Order.asc("title"));

	private final BlogPostRepository postRepository;
	private final BlogCategoryRepository categoryRepository;
	private final BlogTagRepository tagRepository;
	private final MediaAssetRepository mediaAssetRepository;
	private final MarkdownProcessor markdownProcessor;
	private final ReadingTimeCalculator readingTimeCalculator;

	public BlogPostService(
			BlogPostRepository postRepository,
			BlogCategoryRepository categoryRepository,
			BlogTagRepository tagRepository,
			MediaAssetRepository mediaAssetRepository,
			MarkdownProcessor markdownProcessor,
			ReadingTimeCalculator readingTimeCalculator) {
		this.postRepository = postRepository;
		this.categoryRepository = categoryRepository;
		this.tagRepository = tagRepository;
		this.mediaAssetRepository = mediaAssetRepository;
		this.markdownProcessor = markdownProcessor;
		this.readingTimeCalculator = readingTimeCalculator;
	}

	@Transactional(readOnly = true)
	public PageResponse<AdminBlogPostResponse> getAdminPosts(
			int page, int size, BlogStatus status, String search) {
		Pageable pageable = buildPageable(page, size, ADMIN_DEFAULT_SORT);
		String searchPattern = (search == null || search.isBlank())
				? null
				: "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
		Page<BlogPost> result = postRepository.searchAdminPosts(status, searchPattern, pageable);
		return PageResponse.from(result.map(this::toAdminResponse));
	}

	@Transactional(readOnly = true)
	public AdminBlogPostResponse getAdminPost(UUID id) {
		return toAdminResponse(findPostOrThrow(id));
	}

	@Transactional
	public AdminBlogPostResponse createPost(UpsertBlogPostRequest request) {
		String slug = SlugNormalizer.resolveSlug(request.slug(), request.title(), MAX_SLUG_LENGTH);
		if (postRepository.existsBySlugIgnoreCase(slug)) {
			throw new ConflictException("A blog post with this slug already exists");
		}
		validateOptionalCanonicalUrl(request.canonicalUrl());
		validateReadyCoverMedia(request.coverMediaId());
		String sanitizedBody = markdownProcessor.sanitizeMarkdown(request.body());
		int readingTimeMinutes = readingTimeCalculator.calculateMinutes(sanitizedBody);
		Set<BlogCategory> categories = resolveCategories(request.categoryIds());
		Set<BlogTag> tags = resolveTags(request.tagIds());

		BlogPost post = new BlogPost(
				UUID.randomUUID(),
				request.title(),
				slug,
				request.excerpt(),
				sanitizedBody,
				request.coverMediaId(),
				readingTimeMinutes,
				request.seoTitle(),
				request.seoDescription(),
				request.canonicalUrl(),
				categories,
				tags);

		BlogPost saved = postRepository.saveAndFlush(post);
		log.info("Created blog post id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminBlogPostResponse updatePost(UUID id, UpsertBlogPostRequest request) {
		BlogPost post = findPostOrThrow(id);

		// Preserve existing slug unless an explicit slug is provided.
		String slug = request.slug() != null
				? SlugNormalizer.resolveSlug(request.slug(), request.title(), MAX_SLUG_LENGTH)
				: post.getSlug();

		if (postRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
			throw new ConflictException("A blog post with this slug already exists");
		}
		validateOptionalCanonicalUrl(request.canonicalUrl());
		validateReadyCoverMedia(request.coverMediaId());
		String sanitizedBody = markdownProcessor.sanitizeMarkdown(request.body());
		int readingTimeMinutes = readingTimeCalculator.calculateMinutes(sanitizedBody);
		Set<BlogCategory> categories = resolveCategories(request.categoryIds());
		Set<BlogTag> tags = resolveTags(request.tagIds());

		post.updateDetails(
				request.title(),
				slug,
				request.excerpt(),
				sanitizedBody,
				request.coverMediaId(),
				readingTimeMinutes,
				request.seoTitle(),
				request.seoDescription(),
				request.canonicalUrl(),
				categories,
				tags);

		BlogPost saved = postRepository.saveAndFlush(post);
		log.info("Updated blog post id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminBlogPostResponse publishPost(UUID id) {
		BlogPost post = findPostOrThrow(id);
		validateReadyForPublish(post);
		post.publish(Instant.now().truncatedTo(ChronoUnit.MICROS));
		BlogPost saved = postRepository.saveAndFlush(post);
		log.info("Published blog post id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminBlogPostResponse unpublishPost(UUID id) {
		BlogPost post = findPostOrThrow(id);
		post.unpublish();
		BlogPost saved = postRepository.saveAndFlush(post);
		log.info("Unpublished blog post id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminBlogPostResponse archivePost(UUID id) {
		BlogPost post = findPostOrThrow(id);
		post.archive();
		BlogPost saved = postRepository.saveAndFlush(post);
		log.info("Archived blog post id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public void deletePost(UUID id) {
		BlogPost post = findPostOrThrow(id);
		postRepository.delete(post);
		postRepository.flush();
		log.info("Deleted blog post id={}", id);
	}

	@Transactional(readOnly = true)
	public PageResponse<PublicBlogPostSummaryResponse> getPublicPosts(
			int page, int size, String categorySlug, String tagSlug) {
		Pageable pageable = buildPageable(page, size, PUBLIC_DEFAULT_SORT);
		String normalizedCategory = normalizeFilterSlug(categorySlug);
		String normalizedTag = normalizeFilterSlug(tagSlug);
		Page<BlogPost> result = postRepository.findPublishedPosts(
				normalizedCategory, normalizedTag, pageable);
		return PageResponse.from(result.map(this::toPublicSummaryResponse));
	}

	@Transactional(readOnly = true)
	public PublicBlogPostDetailResponse getPublicPostBySlug(String slug) {
		if (slug == null || slug.isBlank()) {
			throw new ResourceNotFoundException("Blog post not found");
		}
		BlogPost post = postRepository
				.findBySlugIgnoreCaseAndStatus(slug.trim(), BlogStatus.PUBLISHED)
				.orElseThrow(() -> new ResourceNotFoundException("Blog post not found"));
		return toPublicDetailResponse(post);
	}

	private void validateReadyForPublish(BlogPost post) {
		if (post.getTitle() == null || post.getTitle().isBlank()
				|| post.getSlug() == null || post.getSlug().isBlank()
				|| post.getExcerpt() == null || post.getExcerpt().isBlank()
				|| post.getBody() == null || post.getBody().isBlank()) {
			throw new BadRequestException("Blog post is missing required content for publishing");
		}
	}

	private void validateOptionalCanonicalUrl(String rawUrl) {
		if (rawUrl == null) {
			return;
		}
		try {
			URI uri = new URI(rawUrl);
			String scheme = uri.getScheme();
			if (scheme == null) {
				throw new BadRequestException("Canonical URL must use http or https");
			}
			String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
			if (!"http".equals(normalizedScheme) && !"https".equals(normalizedScheme)) {
				throw new BadRequestException("Canonical URL must use http or https");
			}
			if (uri.getHost() == null || uri.getHost().isBlank()) {
				throw new BadRequestException("Canonical URL must include a valid host");
			}
		} catch (URISyntaxException ex) {
			throw new BadRequestException("Canonical URL is malformed");
		}
	}

	private Set<BlogCategory> resolveCategories(List<UUID> categoryIds) {
		if (categoryIds == null || categoryIds.isEmpty()) {
			return Set.of();
		}
		Set<UUID> uniqueIds = new LinkedHashSet<>(categoryIds);
		List<BlogCategory> found = categoryRepository.findAllById(uniqueIds);
		if (found.size() != uniqueIds.size()) {
			throw new BadRequestException("One or more blog categories do not exist");
		}
		Map<UUID, BlogCategory> byId = new LinkedHashMap<>();
		for (BlogCategory category : found) {
			byId.put(category.getId(), category);
		}
		Set<BlogCategory> ordered = new LinkedHashSet<>();
		for (UUID id : uniqueIds) {
			ordered.add(byId.get(id));
		}
		return ordered;
	}

	private Set<BlogTag> resolveTags(List<UUID> tagIds) {
		if (tagIds == null || tagIds.isEmpty()) {
			return Set.of();
		}
		Set<UUID> uniqueIds = new LinkedHashSet<>(tagIds);
		List<BlogTag> found = tagRepository.findAllById(uniqueIds);
		if (found.size() != uniqueIds.size()) {
			throw new BadRequestException("One or more blog tags do not exist");
		}
		Map<UUID, BlogTag> byId = new LinkedHashMap<>();
		for (BlogTag tag : found) {
			byId.put(tag.getId(), tag);
		}
		Set<BlogTag> ordered = new LinkedHashSet<>();
		for (UUID id : uniqueIds) {
			ordered.add(byId.get(id));
		}
		return ordered;
	}

	private Pageable buildPageable(int page, int size, Sort sort) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
		return PageRequest.of(safePage, safeSize, sort);
	}

	private String normalizeFilterSlug(String slug) {
		if (slug == null || slug.isBlank()) {
			return null;
		}
		return slug.trim().toLowerCase(Locale.ROOT);
	}

	private BlogPost findPostOrThrow(UUID id) {
		return postRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Blog post not found"));
	}

	private AdminBlogPostResponse toAdminResponse(BlogPost post) {
		List<AdminBlogCategoryResponse> categories = post.getCategories().stream()
				.sorted(Comparator.comparing(BlogCategory::getName))
				.map(c -> new AdminBlogCategoryResponse(
						c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getCreatedAt(), c.getUpdatedAt()))
				.toList();
		List<AdminBlogTagResponse> tags = post.getTags().stream()
				.sorted(Comparator.comparing(BlogTag::getName))
				.map(t -> new AdminBlogTagResponse(
						t.getId(), t.getName(), t.getSlug(), t.getCreatedAt(), t.getUpdatedAt()))
				.toList();
		return new AdminBlogPostResponse(
				post.getId(),
				post.getTitle(),
				post.getSlug(),
				post.getExcerpt(),
				post.getBody(),
				post.getCoverMediaId(),
				post.getStatus(),
				post.getPublishedAt(),
				post.getReadingTimeMinutes(),
				post.getSeoTitle(),
				post.getSeoDescription(),
				post.getCanonicalUrl(),
				categories,
				tags,
				post.getCreatedAt(),
				post.getUpdatedAt());
	}

	private PublicBlogPostSummaryResponse toPublicSummaryResponse(BlogPost post) {
		return new PublicBlogPostSummaryResponse(
				post.getTitle(),
				post.getSlug(),
				post.getExcerpt(),
				resolvePublicCoverMediaId(post.getCoverMediaId()),
				post.getPublishedAt(),
				post.getReadingTimeMinutes(),
				toPublicCategories(post),
				toPublicTags(post));
	}

	private PublicBlogPostDetailResponse toPublicDetailResponse(BlogPost post) {
		String renderedHtml = markdownProcessor.renderSafeHtml(post.getBody());
		return new PublicBlogPostDetailResponse(
				post.getTitle(),
				post.getSlug(),
				post.getExcerpt(),
				post.getBody(),
				renderedHtml,
				resolvePublicCoverMediaId(post.getCoverMediaId()),
				post.getPublishedAt(),
				post.getReadingTimeMinutes(),
				post.getSeoTitle(),
				post.getSeoDescription(),
				post.getCanonicalUrl(),
				toPublicCategories(post),
				toPublicTags(post));
	}

	private void validateReadyCoverMedia(UUID coverMediaId) {
		if (coverMediaId == null) {
			return;
		}
		MediaAsset asset = mediaAssetRepository
				.findByIdForUpdate(coverMediaId)
				.orElseThrow(() -> new BadRequestException("Referenced cover media asset does not exist"));
		if (asset.getUploadStatus() != MediaUploadStatus.READY) {
			throw new BadRequestException("Referenced cover media asset is not ready");
		}
	}

	private UUID resolvePublicCoverMediaId(UUID coverMediaId) {
		if (coverMediaId == null) {
			return null;
		}
		return mediaAssetRepository
				.findById(coverMediaId)
				.filter(MediaAsset::isPubliclyDeliverable)
				.map(MediaAsset::getId)
				.orElse(null);
	}

	private List<PublicBlogCategoryResponse> toPublicCategories(BlogPost post) {
		return post.getCategories().stream()
				.sorted(Comparator.comparing(BlogCategory::getName))
				.map(c -> new PublicBlogCategoryResponse(c.getName(), c.getSlug(), c.getDescription()))
				.toList();
	}

	private List<PublicBlogTagResponse> toPublicTags(BlogPost post) {
		return post.getTags().stream()
				.sorted(Comparator.comparing(BlogTag::getName))
				.map(t -> new PublicBlogTagResponse(t.getName(), t.getSlug()))
				.toList();
	}
}
