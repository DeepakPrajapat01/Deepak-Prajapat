package com.portfolio.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portfolio.identity.domain.AdminUser;
import com.portfolio.identity.domain.AdminUserRepository;
import com.portfolio.shared.api.ApiConstants;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

	private static final String OWNER_EMAIL = "owner@example.com";
	private static final String OWNER_PASSWORD = "CorrectHorseBatteryStaple123!";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AdminUserRepository adminUserRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	@AfterEach
	void setUpOwner() {
		adminUserRepository.deleteAll();
		adminUserRepository.save(new AdminUser(
				UUID.randomUUID(),
				OWNER_EMAIL,
				passwordEncoder.encode(OWNER_PASSWORD),
				"Portfolio Owner",
				true));
	}

	@Test
	void publicAndHealthEndpointsAreAccessibleWithoutAuth() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/ping"))
				.andExpect(status().isOk())
				.andExpect(content().string("pong"));

		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));

		mockMvc.perform(get("/actuator/health/readiness"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	void unauthenticatedAccessToProtectedEndpointsReturns401() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(401));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/ping"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(401));
	}

	@Test
	void authenticatedUserWithoutAdminRoleReceives403() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/ping")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(403));
	}

	@Test
	void csrfEndpointEmitsXsrfCookieAndLoginRequiresCsrf() throws Exception {
		MvcResult csrfResult = mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/auth/csrf"))
				.andExpect(status().isNoContent())
				.andExpect(header().string("Set-Cookie", containsString("XSRF-TOKEN=")))
				.andReturn();

		Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");
		assertThat(xsrfCookie).isNotNull();
		assertThat(xsrfCookie.isHttpOnly()).isFalse();
		assertThat(xsrfCookie.getAttribute("SameSite")).isEqualTo("Lax");

		// Missing CSRF token on login must be rejected
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + OWNER_EMAIL + "\",\"password\":\"" + OWNER_PASSWORD + "\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void invalidCredentialsReturnGeneric401ForWrongPasswordAndUnknownEmail() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/auth/login")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + OWNER_EMAIL + "\",\"password\":\"WrongPassword123!\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Invalid email or password"));

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/auth/login")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"unknown@example.com\",\"password\":\"WrongPassword123!\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Invalid email or password"));
	}

	@Test
	void fullLoginSessionAdminAccessAndLogoutLifecycle() throws Exception {
		MockHttpSession preLoginSession = new MockHttpSession();
		String preLoginSessionId = preLoginSession.getId();
		Cookie xsrf = fetchCsrfCookie();

		MvcResult loginResult = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/auth/login")
						.session(preLoginSession)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"  OWNER@example.com \",\"password\":\"" + OWNER_PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(OWNER_EMAIL))
				.andExpect(jsonPath("$.displayName").value("Portfolio Owner"))
				.andExpect(jsonPath("$.role").value("ADMIN"))
				.andExpect(content().string(not(containsString("passwordHash"))))
				.andExpect(content().string(not(containsString(OWNER_PASSWORD))))
				.andReturn();

		MockHttpSession authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
		assertThat(authenticatedSession).isNotNull();
		// Session fixation protection: session ID must rotate on login
		assertThat(authenticatedSession.getId()).isNotEqualTo(preLoginSessionId);

		AdminUser updatedOwner = adminUserRepository.findByEmailIgnoreCase(OWNER_EMAIL).orElseThrow();
		assertThat(updatedOwner.getLastLoginAt()).isNotNull();

		// Authenticated /auth/me and /admin/ping succeed
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/auth/me").session(authenticatedSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(OWNER_EMAIL));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/ping").session(authenticatedSession))
				.andExpect(status().isOk())
				.andExpect(content().string("admin-pong"));

		// State-changing admin request requires CSRF even when authenticated
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/ping").session(authenticatedSession))
				.andExpect(status().isForbidden());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/ping")
						.session(authenticatedSession)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk())
				.andExpect(content().string("admin-post-pong"));

		// Logout invalidates session and expires session & CSRF cookies
		MvcResult logoutResult = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/auth/logout")
						.session(authenticatedSession)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isNoContent())
				.andExpect(header().stringValues("Set-Cookie", org.hamcrest.Matchers.hasItem(containsString("PORTFOLIO_SESSION="))))
				.andExpect(header().stringValues("Set-Cookie", org.hamcrest.Matchers.hasItem(containsString("HttpOnly"))))
				.andExpect(header().stringValues("Set-Cookie", org.hamcrest.Matchers.hasItem(containsString("SameSite=Lax"))))
				.andExpect(header().stringValues("Set-Cookie", org.hamcrest.Matchers.hasItem(containsString("Max-Age=0"))))
				.andExpect(header().stringValues("Set-Cookie", org.hamcrest.Matchers.hasItem(containsString("XSRF-TOKEN="))))
				.andReturn();

		Cookie clearedSessionCookie = logoutResult.getResponse().getCookie("PORTFOLIO_SESSION");
		assertThat(clearedSessionCookie).isNotNull();
		assertThat(clearedSessionCookie.getMaxAge()).isZero();
		Cookie clearedCsrfCookie = logoutResult.getResponse().getCookie("XSRF-TOKEN");
		assertThat(clearedCsrfCookie).isNotNull();
		assertThat(clearedCsrfCookie.getMaxAge()).isZero();

		assertThat(authenticatedSession.isInvalid()).isTrue();

		// Reusing invalidated session must fail with 401 on both /auth/me and protected /admin/** routes
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/auth/me").session(authenticatedSession))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/ping").session(authenticatedSession))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void loginRateLimitingBlocksRepeatedFailuresWith429WithoutRevealingAccountExistence() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		for (int i = 0; i < 5; i++) {
			String email = (i % 2 == 0) ? OWNER_EMAIL : "nonexistent@example.com";
			mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/auth/login")
							.cookie(xsrf)
							.header("X-XSRF-TOKEN", xsrf.getValue())
							.with(req -> {
								req.setRemoteAddr("198.51.100.77");
								return req;
							})
							.contentType(MediaType.APPLICATION_JSON)
							.content("{\"email\":\"" + email + "\",\"password\":\"WrongPassword123!\"}"))
					.andExpect(status().isUnauthorized());
		}

		// 6th attempt from same IP must return 429 regardless of email
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/auth/login")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.with(req -> {
							req.setRemoteAddr("198.51.100.77");
							return req;
						})
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + OWNER_EMAIL + "\",\"password\":\"" + OWNER_PASSWORD + "\"}"))
				.andExpect(status().isTooManyRequests())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(header().exists("Retry-After"))
				.andExpect(jsonPath("$.status").value(429))
				.andExpect(jsonPath("$.detail").value("Too many login attempts. Please try again later."));
	}

	@Test
	void csrfTokenAloneDoesNotAuthenticateAndUnknownRoutesAreDenied() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/auth/me")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/ping")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/unknown-route")
						.with(user(OWNER_EMAIL).roles("ADMIN")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/actuator/env")
						.with(user(OWNER_EMAIL).roles("ADMIN")))
				.andExpect(status().isForbidden());
	}

	private Cookie fetchCsrfCookie() throws Exception {
		MvcResult result = mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/auth/csrf"))
				.andExpect(status().isNoContent())
				.andReturn();
		Cookie xsrf = result.getResponse().getCookie("XSRF-TOKEN");
		assertThat(xsrf).isNotNull();
		return xsrf;
	}

	@TestConfiguration
	static class TestSecurityRoutesConfiguration {

		@RestController
		static class TestRoutesController {

			@GetMapping(ApiConstants.API_V1_BASE_PATH + "/public/ping")
			String publicPing() {
				return "pong";
			}

			@GetMapping(ApiConstants.API_V1_BASE_PATH + "/admin/ping")
			String adminPing() {
				return "admin-pong";
			}

			@PostMapping(ApiConstants.API_V1_BASE_PATH + "/admin/ping")
			String adminPostPing() {
				return "admin-post-pong";
			}
		}
	}
}
