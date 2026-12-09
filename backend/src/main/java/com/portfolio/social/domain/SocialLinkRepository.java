package com.portfolio.social.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link SocialLink}.
 */
public interface SocialLinkRepository extends JpaRepository<SocialLink, UUID> {

	List<SocialLink> findAllByOrderByDisplayOrderAscPlatformAscLabelAsc();

	List<SocialLink> findAllByVisibleTrueOrderByDisplayOrderAscPlatformAscLabelAsc();
}
