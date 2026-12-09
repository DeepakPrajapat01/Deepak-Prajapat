package com.portfolio.inquiries.api;

import java.time.Instant;

/**
 * Safe public acknowledgement DTO after inquiry submission.
 * Excludes internal IDs, status, priority, and administrative notes.
 */
public record PublicInquiryResponse(
		String message,
		Instant submittedAt) {
}
