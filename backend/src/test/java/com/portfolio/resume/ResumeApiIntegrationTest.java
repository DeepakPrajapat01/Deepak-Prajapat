package com.portfolio.resume;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.storage.ObjectStorageService;
import com.portfolio.resume.domain.ResumeAssetRepository;
import com.portfolio.shared.api.ApiConstants;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class ResumeApiIntegrationTest {

	private static final byte[] PDF_V1 = "%PDF-1.7\n%v1\n".getBytes(StandardCharsets.US_ASCII);
	private static final byte[] PDF_V2 = "%PDF-1.7\n%v2\n".getBytes(StandardCharsets.US_ASCII);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ResumeAssetRepository resumeAssetRepository;

	@Autowired
	private MediaAssetRepository mediaAssetRepository;

	@MockitoBean
	private ObjectStorageService objectStorageService;

	@BeforeEach
	@AfterEach
	void cleanAll() {
		resumeAssetRepository.deleteAll();
		mediaAssetRepository.deleteAll();
		doNothing().when(objectStorageService).putObject(anyString(), any(), anyString());
		doNothing().when(objectStorageService).deleteObject(anyString());
		when(objectStorageService.buildPublicUrl(anyString())).thenReturn(null);
	}

	@Test
	void adminEndpointsRejectUnauthenticatedAndNonAdminUsersAndRequireCsrf() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID randomId = UUID.randomUUID();
		MockMultipartFile pdf = new MockMultipartFile("file", "cv.pdf", "application/pdf", PDF_V1);

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/resume"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/resume")
						.file(pdf)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/resume/" + randomId + "/select")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/resume")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		// CSRF required for state-changing admin endpoints
		mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/resume")
						.file(pdf)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/resume/" + randomId + "/select")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isForbidden());
	}

	@Test
	void resumeUploadVersioningSelectionAndPublicDelivery() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// No current public resume -> 404
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/resume"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		// Upload v1
		MvcResult v1Res = mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/resume")
						.file(new MockMultipartFile("file", "cv-v1.pdf", "application/pdf", PDF_V1))
						.param("versionLabel", "v1")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.isCurrentPublic").value(false))
				.andExpect(jsonPath("$.versionLabel").value("v1"))
				.andReturn();
		JsonNode v1Json = objectMapper.readTree(v1Res.getResponse().getContentAsString());
		String v1Id = v1Json.get("id").asText();
		String v1MediaId = v1Json.get("mediaAssetId").asText();

		// Unselected version is not exposed via /public/resume or /public/media/{id}
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/resume"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/media/" + v1MediaId))
				.andExpect(status().isNotFound());

		// Upload v2
		MvcResult v2Res = mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/resume")
						.file(new MockMultipartFile("file", "cv-v2.pdf", "application/pdf", PDF_V2))
						.param("versionLabel", "v2")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isCreated())
				.andReturn();
		String v2Id = objectMapper.readTree(v2Res.getResponse().getContentAsString()).get("id").asText();

		// Select v2 as current public
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/resume/" + v2Id + "/select")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isCurrentPublic").value(true));

		// Admin list shows both versions, only v2 is currentPublic
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/resume")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)));

		// Public GET /public/resume streams v2 PDF with safe headers
		when(objectStorageService.getObject(anyString())).thenReturn(PDF_V2);
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/resume"))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"resume.pdf\""))
				.andExpect(content().bytes(PDF_V2));

		// Historical v1 media asset remains private
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/media/" + v1MediaId))
				.andExpect(status().isNotFound());

		// Missing version ID returns 404
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/resume/" + UUID.randomUUID() + "/select")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		// Admin get by ID
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/resume/" + v1Id)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isCurrentPublic").value(false));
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
