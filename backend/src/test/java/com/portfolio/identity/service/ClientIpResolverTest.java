package com.portfolio.identity.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {

	private final ClientIpResolver resolver = new ClientIpResolver();

	@Test
	void ignoresArbitraryXForwardedForHeader() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setRemoteAddr("198.51.100.5");
		request.addHeader("X-Forwarded-For", "127.0.0.1, 10.0.0.1");

		assertThat(resolver.resolve(request)).isEqualTo("198.51.100.5");
	}
}
