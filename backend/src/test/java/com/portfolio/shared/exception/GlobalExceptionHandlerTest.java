package com.portfolio.shared.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portfolio.shared.api.ApiConstants;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestExceptionController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTest.TestExceptionController.class})
class GlobalExceptionHandlerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void validationFailureReturnsProblemDetailWithFieldErrors() throws Exception {
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/test/validate")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\",\"email\":\"not-an-email\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.detail").value("Request validation failed"))
				.andExpect(jsonPath("$.type").value("urn:portfolio:error:validation-failed"))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("name")))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItem("email")));
	}

	@Test
	void malformedJsonReturns400WithoutLeakingInternalDetails() throws Exception {
		mockMvc.perform(post(ApiConstants.API_V1_BASE_PATH + "/test/validate")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{invalid-json"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Malformed or unreadable request body"))
				.andExpect(content().string(not(containsString("Jackson"))));
	}

	@Test
	void resourceNotFoundReturns404ProblemDetail() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/test/not-found"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Not Found"))
				.andExpect(jsonPath("$.detail").value("Project was not found"))
				.andExpect(jsonPath("$.type").value("urn:portfolio:error:resource-not-found"));
	}

	@Test
	void conflictReturns409ProblemDetail() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/test/conflict"))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value("Slug already exists"));
	}

	@Test
	void methodNotAllowedReturns405ProblemDetail() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/test/validate"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.type").value("urn:portfolio:error:method-not-allowed"));
	}

	@Test
	void missingRequestParamReturns400ProblemDetail() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/test/param"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Missing required parameter 'page'"));
	}

	@Test
	void unexpectedExceptionReturns500WithoutLeakingSensitiveDetails() throws Exception {
		mockMvc.perform(get(ApiConstants.API_V1_BASE_PATH + "/test/unexpected"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.detail").value("An unexpected internal error occurred"))
				.andExpect(content().string(not(containsString("secret-db-password"))))
				.andExpect(content().string(not(containsString("SELECT * FROM"))));
	}

	@RestController
	@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/test")
	static class TestExceptionController {

		@PostMapping("/validate")
		String validate(@Valid @RequestBody TestPayload payload) {
			return payload.name();
		}

		@GetMapping("/not-found")
		String notFound() {
			throw new ResourceNotFoundException("Project was not found");
		}

		@GetMapping("/conflict")
		String conflict() {
			throw new ConflictException("Slug already exists");
		}

		@GetMapping("/param")
		int param(@RequestParam int page) {
			return page;
		}

		@GetMapping("/unexpected")
		String unexpected() {
			throw new IllegalStateException("SELECT * FROM users failed with secret-db-password");
		}
	}

	record TestPayload(
			@NotBlank(message = "Name is required") String name,
			@Email(message = "Email must be valid") String email) {
	}
}
