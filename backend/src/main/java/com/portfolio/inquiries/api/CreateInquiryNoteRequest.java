package com.portfolio.inquiries.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Administrative request DTO for adding a private note to an inquiry.
 */
public record CreateInquiryNoteRequest(
		@NotBlank(message = "Note is required")
		@Size(max = 5000, message = "Note must not exceed 5000 characters")
		String note) {

	public CreateInquiryNoteRequest {
		if (note != null) {
			String trimmed = note.trim();
			note = trimmed.isEmpty() ? null : trimmed;
		}
	}
}
