package com.portfolio.branding.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for the singleton {@link SiteBranding} configuration.
 */
public interface SiteBrandingRepository extends JpaRepository<SiteBranding, UUID> {

	Optional<SiteBranding> findFirstByOrderByCreatedAtAsc();

	List<SiteBranding> findAllByFaviconMediaId(UUID faviconMediaId);
}
