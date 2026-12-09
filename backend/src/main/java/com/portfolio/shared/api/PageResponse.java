package com.portfolio.shared.api;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Standard paginated response payload aligned with API_CONTRACT.md.
 */
public record PageResponse<T>(
		List<T> content,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static <T> PageResponse<T> from(Page<T> springPage) {
		return new PageResponse<>(
				springPage.getContent(),
				springPage.getNumber(),
				springPage.getSize(),
				springPage.getTotalElements(),
				springPage.getTotalPages());
	}
}
