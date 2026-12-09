package com.portfolio.blog.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Persistence repository for {@link BlogTag}.
 */
public interface BlogTagRepository extends JpaRepository<BlogTag, UUID> {

	boolean existsBySlugIgnoreCase(String slug);

	boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);

	@Query("""
			SELECT DISTINCT t FROM BlogPost p
			JOIN p.tags t
			WHERE p.status = com.portfolio.blog.domain.BlogStatus.PUBLISHED
			ORDER BY t.name ASC
			""")
	List<BlogTag> findAllUsedByPublishedPosts();
}
