package com.portfolio.branding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.branding.domain.SiteBrandingRepository;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.storage.ObjectStorageService;
import com.portfolio.shared.api.ApiConstants;
import jakarta.servlet.http.Cookie;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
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
class BrandingApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private SiteBrandingRepository brandingRepository;

	@Autowired
	private MediaAssetRepository mediaAssetRepository;

	@MockitoBean
	private ObjectStorageService objectStorageService;

	@BeforeEach
	void setUpStorageMock() {
		doNothing().when(objectStorageService).putObject(anyString(), any(byte[].class), anyString());
		when(objectStorageService.buildPublicUrl(anyString())).thenReturn(null);
	}

	@BeforeEach
	@AfterEach
	void cleanUp() {
		brandingRepository.deleteAll();
		mediaAssetRepository.deleteAll();
	}

	@Test
	void publicBrandingReturnsNullFaviconWhenUnconfiguredAndAdminEndpointsAreProtected() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/branding"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.faviconMediaId").doesNotExist())
				.andExpect(jsonPath("$.faviconUrl").doesNotExist())
				.andExpect(jsonPath("$.faviconVersion").value(0));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/branding"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/branding")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden());

		// Missing CSRF must be rejected
		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/branding")
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"faviconMediaId\":null}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void rejectsSvgOversizedAndCorruptedFaviconUploads() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		MockMultipartFile svgFile = new MockMultipartFile(
				"file",
				"evil.svg",
				"image/svg+xml",
				"<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>".getBytes());

		mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/branding/favicon/upload")
						.file(svgFile)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isBadRequest());

		MockMultipartFile corruptedPng = new MockMultipartFile(
				"file",
				"bad.png",
				"image/png",
				new byte[] { 1, 2, 3, 4, 5, 6, 7, 8 });

		mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/branding/favicon/upload")
						.file(corruptedPng)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isBadRequest());

		byte[] oversized = new byte[1_048_577];
		oversized[0] = (byte) 0x89;
		oversized[1] = 0x50;
		oversized[2] = 0x4E;
		oversized[3] = 0x47;
		MockMultipartFile hugePng = new MockMultipartFile("file", "huge.png", "image/png", oversized);

		mockMvc.perform(multipart(ApiConstants.API_V1_BASE_PATH + "/admin/branding/favicon/upload")
						.file(hugePng)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isBadRequest());
	}

	@Test
	void fullFaviconUploadSaveReplaceAndRemoveLifecyclePersists() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// 1. Upload valid PNG favicon
		MockMultipartFile pngFile = new MockMultipartFile(
				"file",
				"favicon.png",
				"image/png",
				createValidPngBytes(32, 32));

		MvcResult uploadPngResult = mockMvc.perform(
						multipart(ApiConstants.API_V1_BASE_PATH + "/admin/branding/favicon/upload")
								.file(pngFile)
								.with(user("owner@example.com").roles("ADMIN"))
								.cookie(xsrf)
								.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mimeType").value("image/png"))
				.andReturn();

		JsonNode pngMedia = objectMapper.readTree(uploadPngResult.getResponse().getContentAsString());
		String pngMediaId = pngMedia.get("id").asText();

		// 2. Save PNG favicon to branding
		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/branding")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"faviconMediaId\":\"" + pngMediaId + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.faviconMediaId").value(pngMediaId))
				.andExpect(jsonPath("$.faviconMimeType").value("image/png"))
				.andExpect(jsonPath("$.faviconVersion").value(1));

		// 3. Public endpoint exposes saved favicon
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/branding"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.faviconMediaId").value(pngMediaId))
				.andExpect(jsonPath("$.faviconMimeType").value("image/png"))
				.andExpect(jsonPath("$.faviconVersion").value(1));

		// 4. Upload valid ICO and replace favicon (version increments to 2)
		MockMultipartFile icoFile = new MockMultipartFile(
				"file",
				"favicon.ico",
				"image/x-icon",
				createValidIcoBytes(16, 16));

		MvcResult uploadIcoResult = mockMvc.perform(
						multipart(ApiConstants.API_V1_BASE_PATH + "/admin/branding/favicon/upload")
								.file(icoFile)
								.with(user("owner@example.com").roles("ADMIN"))
								.cookie(xsrf)
								.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mimeType").value("image/x-icon"))
				.andReturn();

		String icoMediaId = objectMapper.readTree(uploadIcoResult.getResponse().getContentAsString())
				.get("id").asText();

		mockMvc.perform(put(ApiConstants.API_V1_BASE_PATH + "/admin/branding")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"faviconMediaId\":\"" + icoMediaId + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.faviconMediaId").value(icoMediaId))
				.andExpect(jsonPath("$.faviconVersion").value(2));

		// 5. Remove favicon -> restores default fallback (null) and increments version to 3
		mockMvc.perform(delete(ApiConstants.API_V1_BASE_PATH + "/admin/branding/favicon")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.faviconMediaId").doesNotExist())
				.andExpect(jsonPath("$.faviconVersion").value(3));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/public/branding"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.faviconMediaId").doesNotExist())
				.andExpect(jsonPath("$.faviconVersion").value(3));
	}

	private byte[] createValidPngBytes(int width, int height) throws Exception {
		BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(img, "png", out);
		return out.toByteArray();
	}

	private byte[] createValidIcoBytes(int width, int height) {
		byte[] bytes = new byte[22];
		bytes[2] = 0x01; // type = ICO
		bytes[4] = 0x01; // count = 1
		bytes[6] = (byte) width;
		bytes[7] = (byte) height;
		return bytes;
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
