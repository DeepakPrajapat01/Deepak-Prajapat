package com.portfolio.media.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link MediaAsset}.
 */
public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT m FROM MediaAsset m WHERE m.id = :id")
	Optional<MediaAsset> findByIdForUpdate(@Param("id") UUID id);

	@Query("""
			SELECT m FROM MediaAsset m
			WHERE (:visibility IS NULL OR m.visibility = :visibility)
			  AND (:uploadStatus IS NULL OR m.uploadStatus = :uploadStatus)
			  AND (:mimeType IS NULL OR LOWER(m.mimeType) = :mimeType)
			  AND (:searchPattern IS NULL
			       OR LOWER(m.originalFilename) LIKE :searchPattern
			       OR LOWER(COALESCE(m.title, '')) LIKE :searchPattern)
			""")
	Page<MediaAsset> searchMediaAssets(
			@Param("visibility") MediaVisibility visibility,
			@Param("uploadStatus") MediaUploadStatus uploadStatus,
			@Param("mimeType") String mimeType,
			@Param("searchPattern") String searchPattern,
			Pageable pageable);
}
