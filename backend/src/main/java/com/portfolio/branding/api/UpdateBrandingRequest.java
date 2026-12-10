package com.portfolio.branding.api;

import java.util.UUID;

/**
 * Request DTO to save or update website branding configuration.
 */
public record UpdateBrandingRequest(UUID faviconMediaId) {
}
