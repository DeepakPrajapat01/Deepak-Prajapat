package com.portfolio.inquiries.api;

import com.portfolio.inquiries.domain.InquiryPriority;
import com.portfolio.inquiries.domain.InquiryStatus;
import com.portfolio.inquiries.domain.InquiryType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Administrative detail DTO including full message and private administrative notes.
 */
public record AdminInquiryDetailResponse(
		UUID id,
		String name,
		String email,
		String company,
		InquiryType inquiryType,
		String subject,
		String message,
		InquiryStatus status,
		InquiryPriority priority,
		List<InquiryNoteResponse> notes,
		Instant submittedAt,
		Instant updatedAt) {
}
