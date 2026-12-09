package com.portfolio.inquiries.api;

import com.portfolio.inquiries.domain.InquiryPriority;
import com.portfolio.inquiries.domain.InquiryStatus;
import com.portfolio.inquiries.domain.InquiryType;
import java.time.Instant;
import java.util.UUID;

/**
 * Administrative summary DTO for paginated inquiry listing.
 */
public record AdminInquirySummaryResponse(
		UUID id,
		String name,
		String email,
		String company,
		InquiryType inquiryType,
		String subject,
		InquiryStatus status,
		InquiryPriority priority,
		Instant submittedAt,
		Instant updatedAt) {
}
