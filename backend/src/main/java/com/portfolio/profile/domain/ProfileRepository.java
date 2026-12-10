package com.portfolio.profile.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for the single-owner {@link Profile}.
 */
public interface ProfileRepository extends JpaRepository<Profile, UUID> {

	Optional<Profile> findFirstByOrderByCreatedAtAsc();

	List<Profile> findAllByPortraitMediaId(UUID portraitMediaId);
}
