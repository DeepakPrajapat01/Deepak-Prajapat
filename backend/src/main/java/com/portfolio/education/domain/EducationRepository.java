package com.portfolio.education.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Education}.
 */
public interface EducationRepository extends JpaRepository<Education, UUID> {

	List<Education> findAllByOrderByDisplayOrderAscStartDateDescInstitutionAsc();

	List<Education> findAllByVisibleTrueOrderByDisplayOrderAscStartDateDescInstitutionAsc();
}
