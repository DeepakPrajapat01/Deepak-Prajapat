package com.portfolio.shared.logging;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestCorrelationFilterTest {

	private final RequestCorrelationFilter filter = new RequestCorrelationFilter();

	@Test
	void generatesCorrelationIdAndClearsMdcAfterRequest() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/public/profile");
		MockHttpServletResponse response = new MockHttpServletResponse();

		FilterChain chain = (req, res) ->
				assertThat(MDC.get(RequestCorrelationFilter.CORRELATION_ID_MDC_KEY)).isNotBlank();

		filter.doFilter(request, response, chain);

		assertThat(response.getHeader(RequestCorrelationFilter.CORRELATION_ID_HEADER)).isNotBlank();
		assertThat(MDC.get(RequestCorrelationFilter.CORRELATION_ID_MDC_KEY)).isNull();
	}

	@Test
	void preservesValidIncomingCorrelationId() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
		request.addHeader(RequestCorrelationFilter.CORRELATION_ID_HEADER, "req-123_abc");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, (req, res) -> {});

		assertThat(response.getHeader(RequestCorrelationFilter.CORRELATION_ID_HEADER))
				.isEqualTo("req-123_abc");
	}

	@Test
	void replacesUnsafeIncomingCorrelationId() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
		request.addHeader(RequestCorrelationFilter.CORRELATION_ID_HEADER, "bad\r\nheader");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, (req, res) -> {});

		String header = response.getHeader(RequestCorrelationFilter.CORRELATION_ID_HEADER);
		assertThat(header).isNotBlank();
		assertThat(header).doesNotContain("\r", "\n", "bad");
	}
}
