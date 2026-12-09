package com.portfolio.inquiries.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Administrative response DTO for a private inquiry note.
 */
public record InquiryNoteResponse(
		UUID id,
		UUID inquiryId,
		UUID adminUserId,
		String note,
		Instant createdAt) {
}
