package com.portfolio.blog.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link BlogPost}.
 */
public interface BlogPostRepository extends JpaRepository<BlogPost, UUID> {

	boolean existsBySlugIgnoreCase(String slug);

	boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);

	Optional<BlogPost> findBySlugIgnoreCaseAndStatus(String slug, BlogStatus status);

	List<BlogPost> findAllByCoverMediaId(UUID coverMediaId);

	@Query("""
			SELECT p FROM BlogPost p
			WHERE (:status IS NULL OR p.status = :status)
			  AND (:searchPattern IS NULL
			       OR LOWER(p.title) LIKE :searchPattern
			       OR LOWER(p.excerpt) LIKE :searchPattern
			       OR LOWER(p.slug) LIKE :searchPattern)
			""")
	Page<BlogPost> searchAdminPosts(
			@Param("status") BlogStatus status,
			@Param("searchPattern") String searchPattern,
			Pageable pageable);

	@Query("""
			SELECT DISTINCT p FROM BlogPost p
			LEFT JOIN p.categories c
			LEFT JOIN p.tags t
			WHERE p.status = com.portfolio.blog.domain.BlogStatus.PUBLISHED
			  AND (:categorySlug IS NULL OR LOWER(c.slug) = :categorySlug)
			  AND (:tagSlug IS NULL OR LOWER(t.slug) = :tagSlug)
			""")
	Page<BlogPost> findPublishedPosts(
			@Param("categorySlug") String categorySlug,
			@Param("tagSlug") String tagSlug,
			Pageable pageable);
}
