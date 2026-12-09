package com.portfolio.inquiries.domain;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link Inquiry}.
 */
public interface InquiryRepository extends JpaRepository<Inquiry, UUID> {

	@Query("""
			SELECT i FROM Inquiry i
			WHERE (:status IS NULL OR i.status = :status)
			  AND (:inquiryType IS NULL OR i.inquiryType = :inquiryType)
			  AND (:priority IS NULL OR i.priority = :priority)
			  AND (:searchPattern IS NULL
			       OR LOWER(i.name) LIKE :searchPattern
			       OR LOWER(i.email) LIKE :searchPattern
			       OR LOWER(COALESCE(i.company, '')) LIKE :searchPattern
			       OR LOWER(i.subject) LIKE :searchPattern)
			""")
	Page<Inquiry> searchInquiries(
			@Param("status") InquiryStatus status,
			@Param("inquiryType") InquiryType inquiryType,
			@Param("priority") InquiryPriority priority,
			@Param("searchPattern") String searchPattern,
			Pageable pageable);
}
