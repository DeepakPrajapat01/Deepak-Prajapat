package com.portfolio.profile.api;

import com.portfolio.profile.domain.PortraitMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Administrative profile response DTO including internal ID and audit timestamps.
 */
public record AdminProfileResponse(
		UUID id,
		String fullName,
		String headline,
		String shortBio,
		String longBio,
		String locationDisplay,
		String availabilityStatus,
		String availabilityMessage,
		String publicEmail,
		UUID portraitMediaId,
		PortraitMode portraitMode,
		Instant createdAt,
		Instant updatedAt) {
}
