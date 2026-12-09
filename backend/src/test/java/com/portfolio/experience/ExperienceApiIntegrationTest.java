package com.portfolio.experience;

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
import com.portfolio.experience.domain.ExperienceRepository;
import com.portfolio.shared.api.ApiConstants;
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
class ExperienceApiIntegrationTest {

	private static final String VALID_PAYLOAD = """
			{
			  "organization": "Cloud Systems Inc",
			  "role": "Senior Backend Engineer",
			  "location": "Remote",
			  "startDate": "2022-01-15",
			  "endDate": null,
			  "description": "Designed and operated high-throughput Java services.",
			  "displayOrder": 1,
			  "visible": true
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ExperienceRepository experienceRepository;

	@BeforeEach
	@AfterEach
	void cleanExperience() {
		experienceRepository.deleteAll();
	}

	@Test
	void adminEndpointsRejectUnauthenticatedAndNonAdminUsers() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/experience"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + randomId))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void stateChangingAdminRequestsRequireValidCsrfToken() throws Exception {
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + randomId)
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + randomId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());
	}

	@Test
	void publicEndpointReturnsEmptyListWhenNoPublicExperienceExists() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/experience"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void adminCrudLifecycleAndPublicVisibilityOrdering() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Create visible record (order 1)
		MvcResult primaryResult = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.organization").value("Cloud Systems Inc"))
				.andExpect(jsonPath("$.visible").value(true))
				.andExpect(jsonPath("$.createdAt").isNotEmpty())
				.andExpect(jsonPath("$.updatedAt").isNotEmpty())
				.andReturn();

		JsonNode primaryJson = objectMapper.readTree(primaryResult.getResponse().getContentAsString());
		String primaryId = primaryJson.get("id").asText();

		// Create visible record (order 0)
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "organization": "Platform Labs",
								  "role": "Staff Architect",
								  "location": "Bengaluru",
								  "startDate": "2024-02-01",
								  "description": "Leading platform engineering.",
								  "displayOrder": 0,
								  "visible": true
								}
								"""))
				.andExpect(status().isCreated());

		// Create hidden record
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "organization": "Stealth Startup",
								  "role": "Advisor",
								  "startDate": "2023-06-01",
								  "description": "Confidential advisory.",
								  "displayOrder": 0,
								  "visible": false
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.visible").value(false));

		// Admin list includes all 3
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(3)));

		// Admin get by ID
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + primaryId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(primaryId));

		// Public GET excludes hidden record, respects order, and omits admin fields
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/experience"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].organization").value("Platform Labs"))
				.andExpect(jsonPath("$[0].role").value("Staff Architect"))
				.andExpect(jsonPath("$[0].location").value("Bengaluru"))
				.andExpect(jsonPath("$[0].displayOrder").value(0))
				.andExpect(jsonPath("$[0].id").doesNotExist())
				.andExpect(jsonPath("$[0].visible").doesNotExist())
				.andExpect(jsonPath("$[0].createdAt").doesNotExist())
				.andExpect(jsonPath("$[0].updatedAt").doesNotExist())
				.andExpect(jsonPath("$[1].organization").value("Cloud Systems Inc"));

		// Admin update
		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + primaryId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "organization": "Cloud Systems Inc",
								  "role": "Principal Engineer",
								  "location": "Remote",
								  "startDate": "2022-01-15",
								  "endDate": "2024-01-31",
								  "description": "Updated description.",
								  "displayOrder": 1,
								  "visible": true
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("Principal Engineer"));

		// Admin delete
		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + primaryId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + primaryId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void validationAndErrorHandlingReturnProblemDetails() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID missingId = UUID.randomUUID();

		// Missing record returns 404
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/experience/" + missingId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Experience record not found"));

		// Invalid UUID returns 400
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/experience/not-a-uuid")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400));

		// Bean validation failure returns 400 with fieldErrors
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"organization\":\"\",\"role\":\"\",\"description\":\"\",\"displayOrder\":-1}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("organization")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("role")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("startDate")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("description")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("displayOrder")));

		// End date before start date returns 400 ProblemDetail
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/experience")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "organization": "Cloud Systems Inc",
								  "role": "Backend Engineer",
								  "startDate": "2023-05-01",
								  "endDate": "2022-04-01",
								  "description": "Invalid date range."
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("End date must not be before start date"));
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
