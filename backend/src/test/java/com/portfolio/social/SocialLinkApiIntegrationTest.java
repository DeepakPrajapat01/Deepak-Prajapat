package com.portfolio.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.social.domain.SocialLinkRepository;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class SocialLinkApiIntegrationTest {

	private static final String VALID_PAYLOAD = """
			{
			  "platform": "GitHub",
			  "label": "GitHub Profile",
			  "url": "https://github.com/alexmercer",
			  "displayOrder": 1,
			  "visible": true
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private SocialLinkRepository socialLinkRepository;

	@BeforeEach
	@AfterEach
	void cleanSocialLinks() {
		socialLinkRepository.deleteAll();
	}

	@Test
	void adminEndpointsRejectUnauthenticatedAndNonAdminUsers() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/social-links"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + randomId))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void stateChangingAdminRequestsRequireValidCsrfToken() throws Exception {
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + randomId)
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + randomId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());
	}

	@Test
	void publicEndpointReturnsEmptyListWhenNoPublicSocialLinksExist() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/social-links"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void adminCrudLifecycleAndPublicVisibilityOrdering() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Create visible link (order 1)
		MvcResult githubResult = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.platform").value("GitHub"))
				.andExpect(jsonPath("$.visible").value(true))
				.andExpect(jsonPath("$.createdAt").isNotEmpty())
				.andExpect(jsonPath("$.updatedAt").isNotEmpty())
				.andReturn();

		JsonNode githubJson = objectMapper.readTree(githubResult.getResponse().getContentAsString());
		String githubId = githubJson.get("id").asText();

		// Create visible link (order 0)
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "platform": "LinkedIn",
								  "label": "LinkedIn Profile",
								  "url": "https://www.linkedin.com/in/alexmercer",
								  "displayOrder": 0,
								  "visible": true
								}
								"""))
				.andExpect(status().isCreated());

		// Create hidden link
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "platform": "Mastodon",
								  "label": "Private Mastodon",
								  "url": "https://mastodon.social/@alexmercer",
								  "displayOrder": 0,
								  "visible": false
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.visible").value(false));

		// Admin list includes all 3
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(3)));

		// Admin get by ID
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + githubId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(githubId));

		// Public GET excludes hidden link, respects order, and omits admin fields
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/social-links"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].platform").value("LinkedIn"))
				.andExpect(jsonPath("$[0].label").value("LinkedIn Profile"))
				.andExpect(jsonPath("$[0].url").value("https://www.linkedin.com/in/alexmercer"))
				.andExpect(jsonPath("$[0].displayOrder").value(0))
				.andExpect(jsonPath("$[0].id").doesNotExist())
				.andExpect(jsonPath("$[0].visible").doesNotExist())
				.andExpect(jsonPath("$[0].createdAt").doesNotExist())
				.andExpect(jsonPath("$[0].updatedAt").doesNotExist())
				.andExpect(jsonPath("$[1].platform").value("GitHub"));

		// Admin update
		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + githubId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "platform": "GitHub",
								  "label": "Open Source",
								  "url": "https://github.com/alexmercer",
								  "displayOrder": 1,
								  "visible": true
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.label").value("Open Source"));

		// Admin delete
		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + githubId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + githubId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void validationAndErrorHandlingReturnProblemDetails() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID missingId = UUID.randomUUID();

		// Missing record returns 404
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/" + missingId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Social link not found"));

		// Invalid UUID returns 400
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/social-links/not-a-uuid")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400));

		// Bean validation failure returns 400 with fieldErrors
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"platform\":\"\",\"label\":\"\",\"url\":\"\",\"displayOrder\":-1}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("platform")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("label")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("url")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("displayOrder")));

		// Unsafe URL scheme returns 400 ProblemDetail
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/social-links")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "platform": "Website",
								  "label": "Unsafe",
								  "url": "javascript:alert(1)"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("URL must use http or https"));
	}

	private Cookie fetchCsrfCookie() throws Exception {
		MvcResult result = mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/auth/csrf"))
				.andExpect(status().isNoContent())
				.andReturn();
		Cookie xsrf = result.getResponse().getCookie("XSRF-TOKEN");
		assertThat(xsrf).isNotNull();
		return xsrf;
	}
}
