package com.portfolio.inquiries;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.inquiries.domain.InquiryNoteRepository;
import com.portfolio.inquiries.domain.InquiryRepository;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
		"portfolio.security.rate-limit.inquiry.max-attempts=3",
		"portfolio.security.rate-limit.inquiry.window=15m"
})
class InquiryApiIntegrationTest {

	private static final String VALID_INQUIRY_PAYLOAD = """
			{
			  "name": "Recruiter Alice",
			  "email": "alice@example.com",
			  "company": "Tech Corp",
			  "inquiryType": "FULL_TIME",
			  "subject": "Senior Backend Engineer Opportunity",
			  "message": "We would love to discuss a senior Java role on our platform team."
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private InquiryRepository inquiryRepository;

	@Autowired
	private InquiryNoteRepository noteRepository;

	@BeforeEach
	@AfterEach
	void cleanInquiries() {
		noteRepository.deleteAll();
		inquiryRepository.deleteAll();
	}

	@Test
	void adminEndpointsRejectUnauthenticatedAndNonAdminUsers() throws Exception {
		Cookie xsrf = fetchCsrfCookie();
		UUID randomId = UUID.randomUUID();

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries/" + randomId))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(patch(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries/" + randomId)
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"CONTACTED\"}"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries/" + randomId + "/notes")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"note\":\"Private note\"}"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries")
						.with(user("visitor@example.com").roles("USER")))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void publicSubmissionReturnsSafeResponseAndAdminCanTriageAndAddPrivateNotes() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Even if client sends status/priority in JSON, mass assignment is prevented and server sets NEW/NORMAL.
		String payloadWithExtraFields = """
				{
				  "name": "Recruiter Alice",
				  "email": "ALICE@example.com",
				  "company": "Tech Corp",
				  "inquiryType": "FULL_TIME",
				  "subject": "Senior Backend Engineer Opportunity",
				  "message": "We would love to discuss a senior Java role on our platform team.",
				  "status": "CONVERTED",
				  "priority": "HIGH"
				}
				""";

		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/public/inquiries")
						.with(req -> {
							req.setRemoteAddr("198.51.100.50");
							return req;
						})
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payloadWithExtraFields))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.message").isNotEmpty())
				.andExpect(jsonPath("$.submittedAt").isNotEmpty())
				.andExpect(jsonPath("$.id").doesNotExist())
				.andExpect(jsonPath("$.status").doesNotExist())
				.andExpect(jsonPath("$.priority").doesNotExist())
				.andExpect(jsonPath("$.notes").doesNotExist());

		// Admin lists inquiries and sees NEW / NORMAL
		MvcResult listRes = mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries")
						.param("status", "NEW")
						.param("inquiryType", "FULL_TIME")
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].status").value("NEW"))
				.andExpect(jsonPath("$.content[0].priority").value("NORMAL"))
				.andExpect(jsonPath("$.content[0].email").value("alice@example.com"))
				.andReturn();

		JsonNode listJson = objectMapper.readTree(listRes.getResponse().getContentAsString());
		String inquiryId = listJson.get("content").get(0).get("id").asText();

		// Admin updates status and priority (requires CSRF)
		mockMvc.perform(patch(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries/" + inquiryId)
						.with(user("owner@example.com").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"IN_DISCUSSION\",\"priority\":\"HIGH\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries/" + inquiryId)
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"IN_DISCUSSION\",\"priority\":\"HIGH\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_DISCUSSION"))
				.andExpect(jsonPath("$.priority").value("HIGH"));

		// Admin adds private note
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries/" + inquiryId + "/notes")
						.with(user("owner@example.com").roles("ADMIN"))
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"note\":\"Scheduled intro call for Friday.\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.note").value("Scheduled intro call for Friday."));

		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries/" + inquiryId)
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.notes", hasSize(1)))
				.andExpect(jsonPath("$.notes[0].note").value("Scheduled intro call for Friday."));
	}

	@Test
	void validatesPublicSubmissionInputsWithProblemDetails() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		// Invalid email and blank fields
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/public/inquiries")
						.with(req -> {
							req.setRemoteAddr("198.51.100.51");
							return req;
						})
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\",\"email\":\"not-an-email\",\"inquiryType\":\"GENERAL\",\"subject\":\"\",\"message\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("name")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("email")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("subject")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("message")));

		// Invalid inquiryType enum value
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/public/inquiries")
						.with(req -> {
							req.setRemoteAddr("198.51.100.52");
							return req;
						})
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Bob\",\"email\":\"bob@example.com\",\"inquiryType\":\"UNKNOWN_TYPE\",\"subject\":\"Hi\",\"message\":\"Hello\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		// Malformed JSON
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/public/inquiries")
						.with(req -> {
							req.setRemoteAddr("198.51.100.53");
							return req;
						})
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{not-valid-json"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		// Excessively long message (> 5000 chars)
		String oversizedPayload = """
				{
				  "name": "Bob",
				  "email": "bob@example.com",
				  "inquiryType": "GENERAL",
				  "subject": "Long message",
				  "message": "%s"
				}
				""".formatted("a".repeat(5001));
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/public/inquiries")
						.with(req -> {
							req.setRemoteAddr("198.51.100.54");
							return req;
						})
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(oversizedPayload))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("message")));

		// Admin missing inquiry returns 404 ProblemDetail
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries/" + UUID.randomUUID())
						.with(user("owner@example.com").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void rateLimitsPublicInquiriesByRemoteAddrIgnoringSpoofedForwardedHeader() throws Exception {
		Cookie xsrf = fetchCsrfCookie();

		for (int i = 0; i < 3; i++) {
			final int idx = i;
			mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/public/inquiries")
							.with(req -> {
								req.setRemoteAddr("203.0.113.77");
								return req;
							})
							.header("X-Forwarded-For", "10.0.0." + idx)
							.cookie(xsrf)
							.header("X-XSRF-TOKEN", xsrf.getValue())
							.contentType(MediaType.APPLICATION_JSON)
							.content(VALID_INQUIRY_PAYLOAD))
					.andExpect(status().isCreated());
		}

		// 4th attempt from same remoteAddr (even with different X-Forwarded-For) returns 429 + Retry-After
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/public/inquiries")
						.with(req -> {
							req.setRemoteAddr("203.0.113.77");
							return req;
						})
						.header("X-Forwarded-For", "10.0.0.99")
						.cookie(xsrf)
						.header("X-XSRF-TOKEN", xsrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(VALID_INQUIRY_PAYLOAD))
				.andExpect(status().isTooManyRequests())
				.andExpect(header().exists("Retry-After"))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(429));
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
