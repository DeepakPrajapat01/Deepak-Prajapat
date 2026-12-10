package com.portfolio.profile.api;

import com.portfolio.profile.domain.PortraitMode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Request DTO for creating or updating the single-owner portfolio profile.
 */
public record UpsertProfileRequest(
		@NotBlank(message = "Full name is required")
		@Size(max = 120, message = "Full name must not exceed 120 characters")
		String fullName,

		@NotBlank(message = "Headline is required")
		@Size(max = 200, message = "Headline must not exceed 200 characters")
		String headline,

		@NotBlank(message = "Short bio is required")
		@Size(max = 500, message = "Short bio must not exceed 500 characters")
		String shortBio,

		@NotBlank(message = "Long bio is required")
		@Size(max = 20000, message = "Long bio must not exceed 20000 characters")
		String longBio,

		@Size(max = 120, message = "Location display must not exceed 120 characters")
		String locationDisplay,

		@NotBlank(message = "Availability status is required")
		@Size(max = 40, message = "Availability status must not exceed 40 characters")
		String availabilityStatus,

		@Size(max = 255, message = "Availability message must not exceed 255 characters")
		String availabilityMessage,

		@Email(message = "Public email must be valid")
		@Size(max = 255, message = "Public email must not exceed 255 characters")
		String publicEmail,

		UUID portraitMediaId,

		PortraitMode portraitMode) {

	public UpsertProfileRequest(
			String fullName,
			String headline,
			String shortBio,
			String longBio,
			String locationDisplay,
			String availabilityStatus,
			String availabilityMessage,
			String publicEmail) {
		this(
				fullName,
				headline,
				shortBio,
				longBio,
				locationDisplay,
				availabilityStatus,
				availabilityMessage,
				publicEmail,
				null,
				null);
	}

	public UpsertProfileRequest {
		fullName = trimToNull(fullName);
		headline = trimToNull(headline);
		shortBio = trimToNull(shortBio);
		longBio = trimToNull(longBio);
		locationDisplay = trimToNull(locationDisplay);
		availabilityStatus = trimToNull(availabilityStatus);
		availabilityMessage = trimToNull(availabilityMessage);
		publicEmail = trimToNull(publicEmail);
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
