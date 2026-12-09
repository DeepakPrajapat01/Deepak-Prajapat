package com.portfolio.inquiries.api;

import com.portfolio.inquiries.domain.InquiryType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * Public contact inquiry submission DTO.
 * Intentionally excludes administrative fields (status, priority, notes) to prevent mass assignment.
 */
public record CreateInquiryRequest(
		@NotBlank(message = "Name is required")
		@Size(max = 120, message = "Name must not exceed 120 characters")
		String name,

		@NotBlank(message = "Email is required")
		@Email(message = "Email must be valid")
		@Size(max = 255, message = "Email must not exceed 255 characters")
		String email,

		@Size(max = 160, message = "Company must not exceed 160 characters")
		String company,

		@NotNull(message = "Inquiry type is required")
		InquiryType inquiryType,

		@NotBlank(message = "Subject is required")
		@Size(max = 200, message = "Subject must not exceed 200 characters")
		String subject,

		@NotBlank(message = "Message is required")
		@Size(max = 5000, message = "Message must not exceed 5000 characters")
		String message) {

	public CreateInquiryRequest {
		name = trimToNull(name);
		email = trimToNull(email);
		if (email != null) {
			email = email.toLowerCase(Locale.ROOT);
		}
		company = trimToNull(company);
		subject = trimToNull(subject);
		message = trimToNull(message);
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
