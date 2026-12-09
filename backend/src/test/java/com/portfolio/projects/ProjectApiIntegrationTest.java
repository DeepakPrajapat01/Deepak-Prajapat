package com.portfolio.projects;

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
import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaVisibility;
import com.portfolio.projects.domain.ProjectRepository;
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
class ProjectApiIntegrationTest {

	private static final String VALID_PAYLOAD = """
			{
			  "title": "Portfolio Platform",
			  "slug": "portfolio-platform",
			  "summary": "Modular monolith portfolio and CMS.",
			  "problemStatement": "Static sites require redeploys.",
			  "solution": "Built Spring Boot + Next.js platform.",
			  "content": "Full architectural case study.",
			  "repositoryUrl": "https://github.com/alexmercer/portfolio",
			  "liveUrl": "https://portfolio.example.com",
			  "featured": true,
			  "displayOrder": 1,
			  "seoTitle": "Portfolio Platform Case Study",
			  "seoDescription": "Full-stack portfolio CMS.",
			  "technologies": ["Java 23", "Spring Boot", "PostgreSQL"]
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ProjectRepository projectRepository;

	@Autowired
	private MediaAssetRepository mediaAssetRepository;

	@BeforeEach
	@AfterEach
	void cleanProjects() {
		projectRepository.deleteAll();
		mediaAssetRepository.deleteAll();
	}

	@Test
	void adminEndpointsRejectUnauthenticatedAndNonAdminUsers() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/projects"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + randomId))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + randomId + "/publish")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void stateChangingAdminRequestsRequireValidCsrfToken() throws Exception {
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + randomId)
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + randomId + "/publish")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + randomId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());
	}

	@Test
	void publicListingReturnsEmptyPageWhenNoPublishedProjectsExist() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/projects"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void adminCrudPublishingLifecycleAndPublicVisibilitySeparation() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Create draft project
		MvcResult createResult = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.status").value("DRAFT"))
				.andExpect(jsonPath("$.publishedAt").isEmpty())
				.andExpect(jsonPath("$.technologies", hasSize(3)))
				.andReturn();

		JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
		String projectId = createdJson.get("id").asText();

		// Draft must NOT appear in public list or detail
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/projects"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/projects/portfolio-platform"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		// Publish explicitly
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + projectId + "/publish")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PUBLISHED"))
				.andExpect(jsonPath("$.publishedAt").isNotEmpty());

		// Published project appears in public list and detail without admin fields
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/projects"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].slug").value("portfolio-platform"))
				.andExpect(jsonPath("$.content[0].id").doesNotExist())
				.andExpect(jsonPath("$.content[0].status").doesNotExist())
				.andExpect(jsonPath("$.content[0].createdAt").doesNotExist())
				.andExpect(jsonPath("$.content[0].updatedAt").doesNotExist());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/projects/portfolio-platform"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Portfolio Platform"))
				.andExpect(jsonPath("$.technologies", hasSize(3)))
				.andExpect(jsonPath("$.id").doesNotExist())
				.andExpect(jsonPath("$.status").doesNotExist())
				.andExpect(jsonPath("$.createdAt").doesNotExist())
				.andExpect(jsonPath("$.updatedAt").doesNotExist());

		// Unpublish hides it from public again
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + projectId + "/unpublish")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DRAFT"));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/projects/portfolio-platform"))
				.andExpect(status().isNotFound());

		// Delete project
		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + projectId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + projectId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void validationDuplicateSlugAndErrorHandlingReturnProblemDetails() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Invalid fields return 400 with fieldErrors
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"\",\"slug\":\"Invalid Slug!\",\"summary\":\"\",\"content\":\"\",\"displayOrder\":-1}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("title")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("slug")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("summary")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("content")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("displayOrder")));

		// Unsafe URL scheme returns 400
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "Unsafe Project",
								  "slug": "unsafe-project",
								  "summary": "Summary",
								  "content": "Content",
								  "repositoryUrl": "javascript:alert(1)"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400));

		// Duplicate slug returns 409 Conflict
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isCreated());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_PAYLOAD))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409));
	}

	@Test
	void publicProjectExcludesPrivateThumbnailAndPrivateGalleryMedia() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		MediaAsset privateMedia = new MediaAsset(
				UUID.randomUUID(),
				"media/private-shot.png",
				"private-shot.png",
				"image/png",
				120L,
				"Private alt",
				"Private",
				null,
				MediaVisibility.PRIVATE);
		privateMedia.markReady(100, 100);
		mediaAssetRepository.saveAndFlush(privateMedia);

		String payload = """
				{
				  "title": "Private Media Project",
				  "slug": "private-media-project",
				  "summary": "Summary",
				  "content": "Content",
				  "thumbnailMediaId": "%s",
				  "media": [{"mediaAssetId": "%s", "displayOrder": 0, "caption": "Private"}]
				}
				""".formatted(privateMedia.getId(), privateMedia.getId());

		MvcResult created = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andReturn();
		String id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/projects/" + id + "/publish")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/projects/private-media-project"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.thumbnailMediaId").isEmpty())
				.andExpect(jsonPath("$.media", hasSize(0)));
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
