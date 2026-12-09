package com.portfolio.identity.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Owner login request payload.
 */
public record LoginRequest(
		@NotBlank(message = "Email is required")
		@Email(message = "Email must be valid")
		@Size(max = 255, message = "Email must not exceed 255 characters")
		String email,

		@NotBlank(message = "Password is required")
		@Size(min = 1, max = 256, message = "Password length is invalid")
		String password) {

	public LoginRequest {
		email = email == null ? null : email.trim();
	}
}
