package com.portfolio.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.blog.domain.BlogPostRepository;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.storage.ObjectStorageService;
import com.portfolio.projects.domain.ProjectRepository;
import com.portfolio.shared.api.ApiConstants;
import jakarta.servlet.http.Cookie;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class MediaApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private MediaAssetRepository mediaAssetRepository;

	@Autowired
	private ProjectRepository projectRepository;

	@Autowired
	private BlogPostRepository blogPostRepository;

	@MockitoBean
	private ObjectStorageService objectStorageService;

	@BeforeEach
	@AfterEach
	void cleanAll() {
		blogPostRepository.deleteAll();
		projectRepository.deleteAll();
		mediaAssetRepository.deleteAll();
		doNothing().when(objectStorageService).putObject(anyString(), any(), anyString());
		doNothing().when(objectStorageService).deleteObject(anyString());
		when(objectStorageService.buildPublicUrl(anyString())).thenReturn(null);
	}

	@Test
	void adminMediaEndpointsRejectUnauthenticatedAndNonAdminUsers() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID randomId = UUID.randomUUID();
		byte[] png = createPngBytes(10, 10);
		MockMultipartFile file = new MockMultipartFile("file", "test.png", "image/png", png);

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/media"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/media/upload")
						.file(file)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(patch(ApiConstants.API_V1_BASE_PATH + "/admin/media/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"New\"}"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/media/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/media")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void stateChangingAdminRequestsRequireValidCsrfToken() throws Exception {
		UUID randomId = UUID.randomUUID();
		byte[] png = createPngBytes(10, 10);
		MockMultipartFile file = new MockMultipartFile("file", "test.png", "image/png", png);

		mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/media/upload")
						.file(file)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch(ApiConstants.API_V1_BASE_PATH + "/admin/media/" + randomId)
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Updated\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/media/" + randomId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());
	}

	@Test
	void uploadMetadataUpdateVisibilityAndPublicDeliveryLifecycle() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		byte[] png = createPngBytes(16, 12);
		when(objectStorageService.getObject(anyString())).thenReturn(png);

		MockMultipartFile file = new MockMultipartFile("file", "hero.png", "image/png", png);

		// Upload defaults to PRIVATE
		MvcResult uploadRes = mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/media/upload")
						.file(file)
						.param("title", "Hero Image")
						.param("altText", "Hero banner")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.visibility").value("PRIVATE"))
				.andExpect(jsonPath("$.uploadStatus").value("READY"))
				.andExpect(jsonPath("$.width").value(16))
				.andExpect(jsonPath("$.height").value(12))
				.andExpect(jsonPath("$.storageKey").doesNotExist())
				.andReturn();

		JsonNode json = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
		String mediaId = json.get("id").asText();

		// Private asset cannot be delivered publicly
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/media/" + mediaId))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		// Admin can access private content
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/media/" + mediaId + "/content")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_PNG));

		// Make asset PUBLIC via PATCH
		mockMvc.perform(patch(ApiConstants.API_V1_BASE_PATH + "/admin/media/" + mediaId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Public Hero\",\"altText\":\"Hero\",\"visibility\":\"PUBLIC\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.visibility").value("PUBLIC"))
				.andExpect(jsonPath("$.publicUrl").isNotEmpty());

		// Now public endpoint serves the READY + PUBLIC asset
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/media/" + mediaId))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_PNG))
				.andExpect(content().bytes(png));

		// Admin list & filter
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/media")
						.param("visibility", "PUBLIC")
						.param("search", "hero")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)));

		// Delete unreferenced media
		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/media/" + mediaId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/media/" + mediaId))
				.andExpect(status().isNotFound());
	}

	private byte[] createPngBytes(int width, int height) throws IOException {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, "png", out);
		return out.toByteArray();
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
