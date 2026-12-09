package com.portfolio.skills.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Skill}.
 */
public interface SkillRepository extends JpaRepository<Skill, UUID> {

	List<Skill> findAllByOrderByDisplayOrderAscNameAsc();

	List<Skill> findAllByVisibleTrueOrderByDisplayOrderAscNameAsc();

	boolean existsByNameIgnoreCase(String name);

	boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
