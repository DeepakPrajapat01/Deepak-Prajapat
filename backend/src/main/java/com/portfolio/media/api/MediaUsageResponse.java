package com.portfolio.media.api;

import java.util.List;

/**
 * Usage summary for a media asset across projects and blog posts.
 */
public record MediaUsageResponse(
		boolean inUse,
		List<MediaUsageReference> references) {
}
