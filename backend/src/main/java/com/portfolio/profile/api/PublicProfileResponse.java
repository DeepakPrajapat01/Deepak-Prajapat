package com.portfolio.profile.api;

/**
 * Publicly exposed profile response DTO.
 * Excludes internal IDs and administrative timestamps.
 */
public record PublicProfileResponse(
		String fullName,
		String headline,
		String shortBio,
		String longBio,
		String locationDisplay,
		String availabilityStatus,
		String availabilityMessage,
		String publicEmail) {
}
