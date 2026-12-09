package com.portfolio.education;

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
import com.portfolio.education.domain.EducationRepository;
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
class EducationApiIntegrationTest {

	private static final String VALID_PAYLOAD = """
			{
			  "institution": "National Institute of Technology",
			  "qualification": "B.Tech",
			  "fieldOfStudy": "Computer Science",
			  "startDate": "2017-08-01",
			  "endDate": "2021-05-30",
			  "description": "First class with distinction.",
			  "displayOrder": 1,
			  "visible": true
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private EducationRepository educationRepository;

	@BeforeEach
	@AfterEach
	void cleanEducation() {
		educationRepository.deleteAll();
	}

	@Test
	void adminEndpointsRejectUnauthenticatedAndNonAdminUsers() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/education"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + randomId))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/education")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/education")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void stateChangingAdminRequestsRequireValidCsrfToken() throws Exception {
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/education")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + randomId)
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + randomId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());
	}

	@Test
	void publicEndpointReturnsEmptyListWhenNoPublicEducationExists() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/education"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void adminCrudLifecycleAndPublicVisibilityOrdering() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Create visible record (order 2)
		MvcResult bachelorsResult = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/education")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.institution").value("National Institute of Technology"))
				.andExpect(jsonPath("$.visible").value(true))
				.andExpect(jsonPath("$.createdAt").isNotEmpty())
				.andExpect(jsonPath("$.updatedAt").isNotEmpty())
				.andReturn();

		JsonNode bachelorsJson = objectMapper.readTree(bachelorsResult.getResponse().getContentAsString());
		String bachelorsId = bachelorsJson.get("id").asText();

		// Create visible record (order 0)
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/education")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "institution": "Stanford University",
								  "qualification": "M.S.",
								  "fieldOfStudy": "Distributed Systems",
								  "startDate": "2021-09-01",
								  "endDate": "2023-06-15",
								  "displayOrder": 0,
								  "visible": true
								}
								"""))
				.andExpect(status().isCreated());

		// Create hidden record
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/education")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "institution": "Private Bootcamp",
								  "qualification": "Certificate",
								  "fieldOfStudy": "Systems",
								  "startDate": "2020-01-01",
								  "displayOrder": 0,
								  "visible": false
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.visible").value(false));

		// Admin list includes all 3
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/education")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(3)));

		// Admin get by ID
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + bachelorsId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(bachelorsId));

		// Public GET excludes hidden record, respects order, and omits admin fields
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/education"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].institution").value("Stanford University"))
				.andExpect(jsonPath("$[0].qualification").value("M.S."))
				.andExpect(jsonPath("$[0].fieldOfStudy").value("Distributed Systems"))
				.andExpect(jsonPath("$[0].displayOrder").value(0))
				.andExpect(jsonPath("$[0].id").doesNotExist())
				.andExpect(jsonPath("$[0].visible").doesNotExist())
				.andExpect(jsonPath("$[0].createdAt").doesNotExist())
				.andExpect(jsonPath("$[0].updatedAt").doesNotExist())
				.andExpect(jsonPath("$[1].institution").value("National Institute of Technology"));

		// Admin update
		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + bachelorsId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "institution": "NIT Surathkal",
								  "qualification": "B.Tech",
								  "fieldOfStudy": "Computer Science",
								  "startDate": "2017-08-01",
								  "endDate": "2021-05-30",
								  "displayOrder": 0,
								  "visible": true
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.institution").value("NIT Surathkal"));

		// Admin delete
		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + bachelorsId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + bachelorsId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void validationAndErrorHandlingReturnProblemDetails() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID missingId = UUID.randomUUID();

		// Missing record returns 404
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/education/" + missingId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Education record not found"));

		// Invalid UUID returns 400
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/education/invalid-uuid")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400));

		// Bean validation failure returns 400 with fieldErrors
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/education")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"institution\":\"\",\"qualification\":\"\",\"fieldOfStudy\":\"\",\"displayOrder\":-1}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("institution")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("qualification")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("fieldOfStudy")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("startDate")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("displayOrder")));

		// End date before start date returns 400 ProblemDetail
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/education")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "institution": "State University",
								  "qualification": "M.S.",
								  "fieldOfStudy": "Computer Science",
								  "startDate": "2022-09-01",
								  "endDate": "2021-05-01"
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
