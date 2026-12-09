package com.portfolio.experience.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Experience}.
 */
public interface ExperienceRepository extends JpaRepository<Experience, UUID> {

	List<Experience> findAllByOrderByDisplayOrderAscStartDateDescOrganizationAsc();

	List<Experience> findAllByVisibleTrueOrderByDisplayOrderAscStartDateDescOrganizationAsc();
}
