package com.portfolio.blog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.shared.exception.BadRequestException;
import org.junit.jupiter.api.Test;

class SlugNormalizerTest {

	@Test
	void generatesNormalizedSlugFromTitleWhenExplicitSlugOmitted() {
		assertThat(SlugNormalizer.resolveSlug(null, "Building Resilient Java 23 APIs!", 200))
				.isEqualTo("building-resilient-java-23-apis");
	}

	@Test
	void normalizesExplicitSlug() {
		assertThat(SlugNormalizer.resolveSlug("  My_Custom--Slug  ", "Ignored Title", 200))
				.isEqualTo("my-custom-slug");
	}

	@Test
	void rejectsEmptyOrNonAlphanumericSlugs() {
		assertThatThrownBy(() -> SlugNormalizer.resolveSlug("!!!", "???", 200))
				.isInstanceOf(BadRequestException.class);
	}
}
