package com.portfolio.branding.api;

import java.util.UUID;

/**
 * Publicly exposed website branding DTO.
 * Excludes internal IDs and administrative timestamps.
 */
public record PublicBrandingResponse(
		UUID faviconMediaId,
		String faviconUrl,
		String faviconMimeType,
		long faviconVersion) {
}
