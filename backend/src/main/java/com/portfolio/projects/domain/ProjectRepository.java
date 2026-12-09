package com.portfolio.projects.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link Project}.
 */
public interface ProjectRepository extends JpaRepository<Project, UUID> {

	boolean existsBySlugIgnoreCase(String slug);

	boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);

	Page<Project> findByStatus(ProjectStatus status, Pageable pageable);

	Page<Project> findByFeatured(boolean featured, Pageable pageable);

	Page<Project> findByStatusAndFeatured(
			ProjectStatus status, boolean featured, Pageable pageable);

	Optional<Project> findBySlugIgnoreCaseAndStatus(String slug, ProjectStatus status);

	List<Project> findAllByThumbnailMediaId(UUID thumbnailMediaId);

	@Query("""
			SELECT DISTINCT p FROM Project p
			JOIN p.mediaItems m
			WHERE m.mediaAssetId = :mediaAssetId
			""")
	List<Project> findAllReferencingMediaAsset(@Param("mediaAssetId") UUID mediaAssetId);
}
