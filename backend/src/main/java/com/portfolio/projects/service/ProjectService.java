package com.portfolio.projects.service;

import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.media.storage.ObjectStorageService;
import com.portfolio.projects.api.AdminProjectMediaResponse;
import com.portfolio.projects.api.AdminProjectResponse;
import com.portfolio.projects.api.ProjectMediaItemRequest;
import com.portfolio.projects.api.PublicProjectMediaResponse;
import com.portfolio.projects.api.PublicProjectResponse;
import com.portfolio.projects.api.UpsertProjectRequest;
import com.portfolio.projects.domain.Project;
import com.portfolio.projects.domain.ProjectMediaItem;
import com.portfolio.projects.domain.ProjectRepository;
import com.portfolio.projects.domain.ProjectStatus;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.shared.api.PageResponse;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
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
 * Application service for managing and reading portfolio projects.
 */
@Service
public class ProjectService {

	private static final Logger log = LoggerFactory.getLogger(ProjectService.class);
	private static final int MAX_PAGE_SIZE = 100;
	private static final Sort ADMIN_DEFAULT_SORT = Sort.by(
			Sort.Order.asc("displayOrder"),
			Sort.Order.desc("updatedAt"),
			Sort.Order.asc("title"));
	private static final Sort PUBLIC_DEFAULT_SORT = Sort.by(
			Sort.Order.desc("featured"),
			Sort.Order.asc("displayOrder"),
			Sort.Order.desc("publishedAt"),
			Sort.Order.asc("title"));

	private final ProjectRepository projectRepository;
	private final MediaAssetRepository mediaAssetRepository;
	private final ObjectStorageService objectStorageService;

	public ProjectService(
			ProjectRepository projectRepository,
			MediaAssetRepository mediaAssetRepository,
			ObjectStorageService objectStorageService) {
		this.projectRepository = projectRepository;
		this.mediaAssetRepository = mediaAssetRepository;
		this.objectStorageService = objectStorageService;
	}

	@Transactional(readOnly = true)
	public PageResponse<AdminProjectResponse> getAdminProjects(
			int page, int size, ProjectStatus status, Boolean featured) {
		Pageable pageable = buildPageable(page, size, ADMIN_DEFAULT_SORT);
		Page<Project> result;
		if (status != null && featured != null) {
			result = projectRepository.findByStatusAndFeatured(status, featured, pageable);
		} else if (status != null) {
			result = projectRepository.findByStatus(status, pageable);
		} else if (featured != null) {
			result = projectRepository.findByFeatured(featured, pageable);
		} else {
			result = projectRepository.findAll(pageable);
		}
		return PageResponse.from(result.map(this::toAdminResponse));
	}

	@Transactional(readOnly = true)
	public AdminProjectResponse getAdminProject(UUID id) {
		return toAdminResponse(findProjectOrThrow(id));
	}

	@Transactional
	public AdminProjectResponse createProject(UpsertProjectRequest request) {
		if (projectRepository.existsBySlugIgnoreCase(request.slug())) {
			throw new ConflictException("A project with this slug already exists");
		}
		validateOptionalUrl(request.repositoryUrl(), "Repository URL");
		validateOptionalUrl(request.liveUrl(), "Live URL");
		validateReadyMediaAsset(request.thumbnailMediaId(), "thumbnail");
		Set<ProjectMediaItem> mediaItems = resolveMediaItems(request.media());
		Set<String> deduplicatedTechnologies = deduplicateTechnologies(request.technologies());

		Project project = new Project(
				UUID.randomUUID(),
				request.title(),
				request.slug(),
				request.summary(),
				request.problemStatement(),
				request.solution(),
				request.content(),
				request.thumbnailMediaId(),
				request.repositoryUrl(),
				request.liveUrl(),
				request.featured(),
				request.displayOrder(),
				request.seoTitle(),
				request.seoDescription(),
				deduplicatedTechnologies);
		project.updateMediaItems(mediaItems);

		Project saved = projectRepository.saveAndFlush(project);
		log.info("Created project id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminProjectResponse updateProject(UUID id, UpsertProjectRequest request) {
		Project project = findProjectOrThrow(id);

		if (projectRepository.existsBySlugIgnoreCaseAndIdNot(request.slug(), id)) {
			throw new ConflictException("A project with this slug already exists");
		}
		validateOptionalUrl(request.repositoryUrl(), "Repository URL");
		validateOptionalUrl(request.liveUrl(), "Live URL");
		validateReadyMediaAsset(request.thumbnailMediaId(), "thumbnail");
		Set<ProjectMediaItem> mediaItems = resolveMediaItems(request.media());
		Set<String> deduplicatedTechnologies = deduplicateTechnologies(request.technologies());

		project.updateDetails(
				request.title(),
				request.slug(),
				request.summary(),
				request.problemStatement(),
				request.solution(),
				request.content(),
				request.thumbnailMediaId(),
				request.repositoryUrl(),
				request.liveUrl(),
				request.featured(),
				request.displayOrder(),
				request.seoTitle(),
				request.seoDescription(),
				deduplicatedTechnologies);
		project.updateMediaItems(mediaItems);

		Project saved = projectRepository.saveAndFlush(project);
		log.info("Updated project id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminProjectResponse publishProject(UUID id) {
		Project project = findProjectOrThrow(id);
		project.publish(Instant.now());
		Project saved = projectRepository.saveAndFlush(project);
		log.info("Published project id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminProjectResponse unpublishProject(UUID id) {
		Project project = findProjectOrThrow(id);
		project.unpublish();
		Project saved = projectRepository.saveAndFlush(project);
		log.info("Unpublished project id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminProjectResponse archiveProject(UUID id) {
		Project project = findProjectOrThrow(id);
		project.archive();
		Project saved = projectRepository.saveAndFlush(project);
		log.info("Archived project id={} slug={}", saved.getId(), saved.getSlug());
		return toAdminResponse(saved);
	}

	@Transactional
	public void deleteProject(UUID id) {
		Project project = findProjectOrThrow(id);
		projectRepository.delete(project);
		projectRepository.flush();
		log.info("Deleted project id={}", id);
	}

	@Transactional(readOnly = true)
	public PageResponse<PublicProjectResponse> getPublicProjects(
			int page, int size, Boolean featured) {
		Pageable pageable = buildPageable(page, size, PUBLIC_DEFAULT_SORT);
		Page<Project> result;
		if (featured != null) {
			result = projectRepository.findByStatusAndFeatured(
					ProjectStatus.PUBLISHED, featured, pageable);
		} else {
			result = projectRepository.findByStatus(ProjectStatus.PUBLISHED, pageable);
		}
		return PageResponse.from(result.map(this::toPublicResponse));
	}

	@Transactional(readOnly = true)
	public PublicProjectResponse getPublicProjectBySlug(String slug) {
		if (slug == null || slug.isBlank()) {
			throw new ResourceNotFoundException("Project not found");
		}
		Project project = projectRepository
				.findBySlugIgnoreCaseAndStatus(slug.trim(), ProjectStatus.PUBLISHED)
				.orElseThrow(() -> new ResourceNotFoundException("Project not found"));
		return toPublicResponse(project);
	}

	private Pageable buildPageable(int page, int size, Sort sort) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
		return PageRequest.of(safePage, safeSize, sort);
	}

	private void validateOptionalUrl(String rawUrl, String fieldLabel) {
		if (rawUrl == null) {
			return;
		}
		try {
			URI uri = new URI(rawUrl);
			String scheme = uri.getScheme();
			if (scheme == null) {
				throw new BadRequestException(fieldLabel + " must use http or https");
			}
			String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
			if (!"http".equals(normalizedScheme) && !"https".equals(normalizedScheme)) {
				throw new BadRequestException(fieldLabel + " must use http or https");
			}
			if (uri.getHost() == null || uri.getHost().isBlank()) {
				throw new BadRequestException(fieldLabel + " must include a valid host");
			}
		} catch (URISyntaxException ex) {
			throw new BadRequestException(fieldLabel + " is malformed");
		}
	}

	private Set<String> deduplicateTechnologies(List<String> technologies) {
		Map<String, String> seenLowerToOriginal = new LinkedHashMap<>();
		for (String tech : technologies) {
			if (tech == null || tech.isBlank()) {
				continue;
			}
			String trimmed = tech.trim();
			seenLowerToOriginal.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
		}
		return new LinkedHashSet<>(seenLowerToOriginal.values());
	}

	private void validateReadyMediaAsset(UUID mediaAssetId, String role) {
		if (mediaAssetId == null) {
			return;
		}
		MediaAsset asset = mediaAssetRepository
				.findByIdForUpdate(mediaAssetId)
				.orElseThrow(() -> new BadRequestException("Referenced " + role + " media asset does not exist"));
		if (asset.getUploadStatus() != MediaUploadStatus.READY) {
			throw new BadRequestException("Referenced " + role + " media asset is not ready");
		}
	}

	private Set<ProjectMediaItem> resolveMediaItems(List<ProjectMediaItemRequest> requests) {
		if (requests == null || requests.isEmpty()) {
			return Set.of();
		}
		Map<UUID, ProjectMediaItem> deduplicated = new LinkedHashMap<>();
		for (ProjectMediaItemRequest item : requests) {
			deduplicated.putIfAbsent(
					item.mediaAssetId(),
					new ProjectMediaItem(item.mediaAssetId(), item.displayOrder(), item.caption()));
		}
		// Lock in deterministic UUID order to prevent deadlocks on concurrent multi-asset updates.
		deduplicated.keySet().stream()
				.sorted()
				.forEach(id -> validateReadyMediaAsset(id, "gallery"));
		return new LinkedHashSet<>(deduplicated.values());
	}

	private Project findProjectOrThrow(UUID id) {
		return projectRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Project not found"));
	}

	private AdminProjectResponse toAdminResponse(Project project) {
		List<AdminProjectMediaResponse> media = project.getMediaItems().stream()
				.sorted(Comparator.comparingInt(ProjectMediaItem::getDisplayOrder))
				.map(m -> new AdminProjectMediaResponse(
						m.getMediaAssetId(), m.getDisplayOrder(), m.getCaption()))
				.toList();
		return new AdminProjectResponse(
				project.getId(),
				project.getTitle(),
				project.getSlug(),
				project.getSummary(),
				project.getProblemStatement(),
				project.getSolution(),
				project.getContent(),
				project.getThumbnailMediaId(),
				project.getRepositoryUrl(),
				project.getLiveUrl(),
				project.getStatus(),
				project.isFeatured(),
				project.getDisplayOrder(),
				project.getPublishedAt(),
				project.getSeoTitle(),
				project.getSeoDescription(),
				List.copyOf(project.getTechnologies()),
				media,
				project.getCreatedAt(),
				project.getUpdatedAt());
	}

	private PublicProjectResponse toPublicResponse(Project project) {
		UUID publicThumbnailId = resolvePublicMediaId(project.getThumbnailMediaId());
		List<PublicProjectMediaResponse> publicMedia = resolvePublicProjectMedia(project.getMediaItems());
		return new PublicProjectResponse(
				project.getTitle(),
				project.getSlug(),
				project.getSummary(),
				project.getProblemStatement(),
				project.getSolution(),
				project.getContent(),
				publicThumbnailId,
				project.getRepositoryUrl(),
				project.getLiveUrl(),
				project.isFeatured(),
				project.getDisplayOrder(),
				project.getPublishedAt(),
				project.getSeoTitle(),
				project.getSeoDescription(),
				List.copyOf(project.getTechnologies()),
				publicMedia);
	}

	private UUID resolvePublicMediaId(UUID mediaAssetId) {
		if (mediaAssetId == null) {
			return null;
		}
		return mediaAssetRepository
				.findById(mediaAssetId)
				.filter(MediaAsset::isPubliclyDeliverable)
				.map(MediaAsset::getId)
				.orElse(null);
	}

	private List<PublicProjectMediaResponse> resolvePublicProjectMedia(Set<ProjectMediaItem> items) {
		if (items == null || items.isEmpty()) {
			return List.of();
		}
		return items.stream()
				.sorted(Comparator.comparingInt(ProjectMediaItem::getDisplayOrder))
				.map(item -> mediaAssetRepository.findById(item.getMediaAssetId())
						.filter(MediaAsset::isPubliclyDeliverable)
						.map(asset -> new PublicProjectMediaResponse(
								buildPublicDeliveryUrl(asset),
								asset.getMimeType(),
								asset.getWidth(),
								asset.getHeight(),
								asset.getAltText(),
								asset.getTitle(),
								item.getCaption(),
								item.getDisplayOrder())))
				.flatMap(java.util.Optional::stream)
				.toList();
	}

	private String buildPublicDeliveryUrl(MediaAsset asset) {
		String external = objectStorageService.buildPublicUrl(asset.getStorageKey());
		return external != null
				? external
				: ApiConstants.API_V1_BASE_PATH + "/public/media/" + asset.getId();
	}
}
