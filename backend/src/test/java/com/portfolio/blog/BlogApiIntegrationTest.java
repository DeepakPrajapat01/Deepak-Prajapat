package com.portfolio.blog;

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
import com.portfolio.blog.domain.BlogCategoryRepository;
import com.portfolio.blog.domain.BlogPostRepository;
import com.portfolio.blog.domain.BlogTagRepository;
import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaVisibility;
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
class BlogApiIntegrationTest {

	private static final String VALID_POST_PAYLOAD = """
			{
			  "title": "Zero-Downtime Flyway Migrations",
			  "slug": "zero-downtime-flyway-migrations",
			  "excerpt": "Patterns for safe PostgreSQL schema evolution.",
			  "body": "# Flyway Patterns\\n\\nAlways **test** migrations against PostgreSQL.",
			  "seoTitle": "Zero-Downtime Flyway Migrations",
			  "seoDescription": "PostgreSQL schema evolution patterns."
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private BlogPostRepository postRepository;

	@Autowired
	private BlogCategoryRepository categoryRepository;

	@Autowired
	private BlogTagRepository tagRepository;

	@Autowired
	private MediaAssetRepository mediaAssetRepository;

	@BeforeEach
	@AfterEach
	void cleanBlogTables() {
		postRepository.deleteAll();
		categoryRepository.deleteAll();
		tagRepository.deleteAll();
		mediaAssetRepository.deleteAll();
	}

	@Test
	void adminBlogEndpointsRejectUnauthenticatedAndNonAdminUsers() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/blog-categories"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/blog-tags"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_POST_PAYLOAD))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/blog-categories")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/blog-tags")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden());
	}

	@Test
	void stateChangingAdminRequestsRequireValidCsrfToken() throws Exception {
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_POST_PAYLOAD))
				.andExpect(status().isForbidden());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-categories")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Java\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-tags")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Spring\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts/" + randomId + "/publish")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());
	}

	@Test
	void blogCrudPublishingLifecycleAndPublicVisibilitySeparation() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Create category & tag
		MvcResult catRes = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-categories")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Databases\",\"description\":\"PostgreSQL internals\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		String catId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asText();

		MvcResult tagRes = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-tags")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Flyway\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		String tagId = objectMapper.readTree(tagRes.getResponse().getContentAsString()).get("id").asText();

		// Create draft post
		String postPayload = """
				{
				  "title": "Zero-Downtime Flyway Migrations",
				  "slug": "zero-downtime-flyway-migrations",
				  "excerpt": "Patterns for safe PostgreSQL schema evolution.",
				  "body": "# Flyway Patterns\\n\\nAlways **test** migrations against PostgreSQL.",
				  "categoryIds": ["%s"],
				  "tagIds": ["%s"]
				}
				""".formatted(catId, tagId);

		MvcResult postRes = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(postPayload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("DRAFT"))
				.andExpect(jsonPath("$.readingTimeMinutes").value(1))
				.andReturn();

		JsonNode postJson = objectMapper.readTree(postRes.getResponse().getContentAsString());
		String postId = postJson.get("id").asText();

		// Draft post, its category, and its tag must NOT appear publicly
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-posts"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-posts/zero-downtime-flyway-migrations"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-categories"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-tags"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		// Publish post
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts/" + postId + "/publish")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PUBLISHED"))
				.andExpect(jsonPath("$.publishedAt").isNotEmpty());

		// Public endpoints now expose post, category, and tag without admin fields
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-posts"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].slug").value("zero-downtime-flyway-migrations"))
				.andExpect(jsonPath("$.content[0].id").doesNotExist())
				.andExpect(jsonPath("$.content[0].status").doesNotExist())
				.andExpect(jsonPath("$.content[0].createdAt").doesNotExist());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-posts/zero-downtime-flyway-migrations"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Zero-Downtime Flyway Migrations"))
				.andExpect(jsonPath("$.renderedHtml").isNotEmpty())
				.andExpect(jsonPath("$.categories[0].slug").value("databases"))
				.andExpect(jsonPath("$.categories[0].id").doesNotExist())
				.andExpect(jsonPath("$.tags[0].slug").value("flyway"))
				.andExpect(jsonPath("$.tags[0].id").doesNotExist())
				.andExpect(jsonPath("$.id").doesNotExist())
				.andExpect(jsonPath("$.status").doesNotExist());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-categories"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").doesNotExist());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-tags"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").doesNotExist());

		// Archive removes from public discovery
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts/" + postId + "/archive")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ARCHIVED"));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-posts/zero-downtime-flyway-migrations"))
				.andExpect(status().isNotFound());
	}

	@Test
	void rejectsXssMarkdownAndValidationFailuresWithProblemDetails() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Malicious Markdown link rejected
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "XSS Attempt",
								  "excerpt": "Excerpt",
								  "body": "Click [here](javascript:alert(1))"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		// Embedded script tag rejected
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "Script Attempt",
								  "excerpt": "Excerpt",
								  "body": "Hello <script>alert(1)</script>"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		// Bean validation failure returns 400 with fieldErrors
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"\",\"excerpt\":\"\",\"body\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("title")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("excerpt")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("body")));
	}

	@Test
	void publicBlogPostExcludesPrivateCoverMedia() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		MediaAsset privateMedia = new MediaAsset(
				UUID.randomUUID(),
				"media/private-cover.png",
				"private-cover.png",
				"image/png",
				120L,
				"Private cover alt",
				"Private cover",
				null,
				MediaVisibility.PRIVATE);
		privateMedia.markReady(100, 100);
		mediaAssetRepository.saveAndFlush(privateMedia);

		String payload = """
				{
				  "title": "Private Cover Blog Post",
				  "slug": "private-cover-blog-post",
				  "excerpt": "Excerpt",
				  "body": "Body content",
				  "coverMediaId": "%s"
				}
				""".formatted(privateMedia.getId());

		MvcResult created = mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andReturn();
		String id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/blog-posts/" + id + "/publish")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/blog-posts/private-cover-blog-post"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.coverMediaId").isEmpty());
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
