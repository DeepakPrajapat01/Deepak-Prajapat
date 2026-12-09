package com.portfolio.identity.api;

import java.util.UUID;

/**
 * Safe authenticated owner representation. Never includes password hashes or session IDs.
 */
public record AuthUserResponse(
		UUID id,
		String email,
		String displayName,
		String role) {
}
