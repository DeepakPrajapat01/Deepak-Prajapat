package com.portfolio.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portfolio.profile.domain.ProfileRepository;
import com.portfolio.shared.api.ApiConstants;
import jakarta.servlet.http.Cookie;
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
class ProfileApiIntegrationTest {

	private static final String VALID_PAYLOAD = """
			{
			  "fullName": "Alex Mercer",
			  "headline": "Senior Software Architect",
			  "shortBio": "Designing reliable Java and TypeScript systems.",
			  "longBio": "Full engineering biography with architecture focus.",
			  "locationDisplay": "Remote",
			  "availabilityStatus": "OPEN_TO_OPPORTUNITIES",
			  "availabilityMessage": "Open for advisory and leadership roles.",
			  "publicEmail": "alex@example.com"
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ProfileRepository profileRepository;

	@BeforeEach
	@AfterEach
	void cleanProfiles() {
		profileRepository.deleteAll();
	}

	@Test
	void adminEndpointsRejectUnauthenticatedAndNonAdminUsers() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/profile"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/profile")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/profile")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminPutRequiresCsrfToken() throws Exception {
		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/profile")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());
	}

	@Test
	void publicProfileReturns404WhenMissing() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/profile"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Profile is not available"));
	}

	@Test
	void adminCanUpsertAndRetrieveProfileAndPublicExposesOnlyApprovedFields() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Create via PUT
		MvcResult createResult = mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/profile")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.fullName").value("Alex Mercer"))
				.andExpect(jsonPath("$.createdAt").isNotEmpty())
				.andExpect(jsonPath("$.updatedAt").isNotEmpty())
				.andReturn();

		// Update via PUT (idempotent single-profile upsert)
		String updatedPayload = """
				{
				  "fullName": "Alex Mercer",
				  "headline": "Principal Software Architect",
				  "shortBio": "Designing reliable Java and TypeScript systems.",
				  "longBio": "Updated biography.",
				  "locationDisplay": "Bengaluru",
				  "availabilityStatus": "AVAILABLE",
				  "availabilityMessage": "Available Q1.",
				  "publicEmail": "alex@example.com"
				}
				""";

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/profile")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(updatedPayload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.headline").value("Principal Software Architect"));

		assertThat(profileRepository.count()).isEqualTo(1L);
		assertThat(createResult.getResponse().getContentAsString()).contains("Alex Mercer");

		// Admin GET
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/profile")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.headline").value("Principal Software Architect"));

		// Public GET (no auth required, no internal id/timestamps exposed)
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/profile"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fullName").value("Alex Mercer"))
				.andExpect(jsonPath("$.headline").value("Principal Software Architect"))
				.andExpect(jsonPath("$.publicEmail").value("alex@example.com"))
				.andExpect(jsonPath("$.id").doesNotExist())
				.andExpect(jsonPath("$.createdAt").doesNotExist())
				.andExpect(jsonPath("$.updatedAt").doesNotExist());
	}

	@Test
	void validationFailureOnAdminPutReturnsProblemDetailWithFieldErrors() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/profile")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"fullName\":\"\",\"headline\":\"\",\"shortBio\":\"\",\"longBio\":\"\",\"availabilityStatus\":\"\",\"publicEmail\":\"bad-email\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("fullName")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("publicEmail")));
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
