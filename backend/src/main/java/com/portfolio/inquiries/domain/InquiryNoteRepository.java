package com.portfolio.inquiries.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link InquiryNote}.
 */
public interface InquiryNoteRepository extends JpaRepository<InquiryNote, UUID> {

	List<InquiryNote> findAllByInquiryIdOrderByCreatedAtAsc(UUID inquiryId);
}
