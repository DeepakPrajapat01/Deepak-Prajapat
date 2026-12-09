package com.portfolio.shared.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PageResponseTest {

	@Test
	void mapsSpringPageFieldsAccurately() {
		Page<String> springPage = new PageImpl<>(
				List.of("alpha", "beta"),
				PageRequest.of(1, 2),
				5);

		PageResponse<String> response = PageResponse.from(springPage);

		assertThat(response.content()).containsExactly("alpha", "beta");
		assertThat(response.page()).isEqualTo(1);
		assertThat(response.size()).isEqualTo(2);
		assertThat(response.totalElements()).isEqualTo(5L);
		assertThat(response.totalPages()).isEqualTo(3);
	}
}
