package com.portfolio.resume.domain;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/**
 * Persistence repository for {@link ResumeAsset}.
 */
public interface ResumeAssetRepository extends JpaRepository<ResumeAsset, UUID> {

	List<ResumeAsset> findAllByOrderByCreatedAtDesc();

	Optional<ResumeAsset> findByCurrentPublicTrue();

	List<ResumeAsset> findAllByMediaAssetId(UUID mediaAssetId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM ResumeAsset r ORDER BY r.createdAt ASC, r.id ASC")
	List<ResumeAsset> findAllForUpdate();
}
