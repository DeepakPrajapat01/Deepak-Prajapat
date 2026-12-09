package com.portfolio.blog.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Persistence repository for {@link BlogCategory}.
 */
public interface BlogCategoryRepository extends JpaRepository<BlogCategory, UUID> {

	boolean existsBySlugIgnoreCase(String slug);

	boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);

	@Query("""
			SELECT DISTINCT c FROM BlogPost p
			JOIN p.categories c
			WHERE p.status = com.portfolio.blog.domain.BlogStatus.PUBLISHED
			ORDER BY c.name ASC
			""")
	List<BlogCategory> findAllUsedByPublishedPosts();
}
