package com.portfolio.branding.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Administrative website branding response DTO.
 */
public record AdminBrandingResponse(
		UUID id,
		UUID faviconMediaId,
		String faviconUrl,
		String faviconMimeType,
		long faviconVersion,
		Instant createdAt,
		Instant updatedAt) {
}
