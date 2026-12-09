package com.portfolio.skills;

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
import com.portfolio.skills.domain.SkillRepository;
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
class SkillApiIntegrationTest {

	private static final String VALID_PAYLOAD = """
			{
			  "name": "Java 23",
			  "category": "Backend",
			  "proficiencyLabel": "Expert",
			  "displayOrder": 1,
			  "visible": true
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private SkillRepository skillRepository;

	@BeforeEach
	@AfterEach
	void cleanSkills() {
		skillRepository.deleteAll();
	}

	@Test
	void adminEndpointsRejectUnauthenticatedAndNonAdminUsers() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/skills"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + randomId))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void stateChangingAdminRequestsRequireValidCsrfToken() throws Exception {
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + randomId)
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + randomId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());
	}

	@Test
	void publicEndpointReturnsEmptyListWhenNoPublicSkillsExist() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/skills"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void adminCrudLifecycleAndPublicVisibilityOrdering() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Create visible skill (order 2)
		MvcResult springResult = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Spring Boot",
								  "category": "Backend",
								  "proficiencyLabel": "Expert",
								  "displayOrder": 2,
								  "visible": true
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.name").value("Spring Boot"))
				.andExpect(jsonPath("$.visible").value(true))
				.andExpect(jsonPath("$.createdAt").isNotEmpty())
				.andExpect(jsonPath("$.updatedAt").isNotEmpty())
				.andReturn();

		JsonNode springJson = objectMapper.readTree(springResult.getResponse().getContentAsString());
		String springId = springJson.get("id").asText();

		// Create visible skill (order 1)
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "PostgreSQL",
								  "category": "Database",
								  "proficiencyLabel": "Advanced",
								  "displayOrder": 1,
								  "visible": true
								}
								"""))
				.andExpect(status().isCreated());

		// Create hidden skill (order 0)
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Legacy Tool",
								  "category": "Other",
								  "displayOrder": 0,
								  "visible": false
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.visible").value(false));

		// Admin list includes all 3 in displayOrder/name order
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(3)))
				.andExpect(jsonPath("$[0].name").value("Legacy Tool"))
				.andExpect(jsonPath("$[1].name").value("PostgreSQL"))
				.andExpect(jsonPath("$[2].name").value("Spring Boot"));

		// Admin get by ID
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + springId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(springId))
				.andExpect(jsonPath("$.name").value("Spring Boot"));

		// Public GET excludes hidden skill, respects order, and omits admin fields
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/skills"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].name").value("PostgreSQL"))
				.andExpect(jsonPath("$[0].category").value("Database"))
				.andExpect(jsonPath("$[0].proficiencyLabel").value("Advanced"))
				.andExpect(jsonPath("$[0].displayOrder").value(1))
				.andExpect(jsonPath("$[0].id").doesNotExist())
				.andExpect(jsonPath("$[0].visible").doesNotExist())
				.andExpect(jsonPath("$[0].createdAt").doesNotExist())
				.andExpect(jsonPath("$[0].updatedAt").doesNotExist())
				.andExpect(jsonPath("$[1].name").value("Spring Boot"));

		// Admin update
		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + springId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Spring Framework",
								  "category": "Backend",
								  "proficiencyLabel": "Expert",
								  "displayOrder": 0,
								  "visible": true
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(springId))
				.andExpect(jsonPath("$.name").value("Spring Framework"))
				.andExpect(jsonPath("$.displayOrder").value(0));

		// Public order reflects update
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/skills"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Spring Framework"))
				.andExpect(jsonPath("$[1].name").value("PostgreSQL"));

		// Admin delete
		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + springId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + springId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void errorHandlingForMissingInvalidAndDuplicateSkills() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID missingId = UUID.randomUUID();

		// Missing skill returns 404
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/skills/" + missingId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Skill not found"));

		// Invalid UUID returns 400
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/skills/not-a-uuid")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400));

		// Validation failure returns 400 with fieldErrors
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\",\"category\":\"  \",\"displayOrder\":-1}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("name")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("category")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("displayOrder")));

		// Duplicate skill name returns 409 Conflict
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isCreated());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/skills")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "java 23",
								  "category": "Backend",
								  "displayOrder": 2
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409));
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
