package com.portfolio.blog.service;

import com.portfolio.shared.exception.BadRequestException;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Deterministic URL slug generator and normalizer.
 */
public final class SlugNormalizer {

	private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");
	private static final Pattern EDGE_HYPHENS = Pattern.compile("^-+|-+$");
	private static final Pattern VALID_SLUG = Pattern.compile("^[a-z0-9]+(?:-[a-z0-9]+)*$");

	private SlugNormalizer() {
	}

	/**
	 * Normalizes an explicit slug or generates one from a fallback title/name.
	 */
	public static String resolveSlug(String explicitSlug, String fallbackSource, int maxLength) {
		String raw = (explicitSlug != null && !explicitSlug.isBlank()) ? explicitSlug : fallbackSource;
		if (raw == null || raw.isBlank()) {
			throw new BadRequestException("A valid slug or title is required");
		}
		String normalized = normalize(raw);
		if (normalized.length() > maxLength) {
			normalized = EDGE_HYPHENS.matcher(normalized.substring(0, maxLength)).replaceAll("");
		}
		if (!VALID_SLUG.matcher(normalized).matches()) {
			throw new BadRequestException("Slug must contain lowercase alphanumeric characters and hyphens");
		}
		return normalized;
	}

	public static String normalize(String input) {
		String decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFKD);
		String ascii = decomposed.replaceAll("\\p{M}+", "");
		String lower = ascii.toLowerCase(Locale.ROOT);
		String hyphenated = NON_ALPHANUMERIC.matcher(lower).replaceAll("-");
		return EDGE_HYPHENS.matcher(hyphenated).replaceAll("");
	}
}
