package com.portfolio.identity.api;

import com.portfolio.identity.service.AdminUserDetails;
import com.portfolio.identity.service.AuthService;
import com.portfolio.shared.api.ApiConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentication endpoints for the single-owner administrator.
 * No public registration endpoint exists.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/auth")
public class AuthController {

	private final AuthService authService;
	private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();
	private final String sessionCookieName;
	private final boolean sessionCookieSecure;

	public AuthController(
			AuthService authService,
			@Value("${server.servlet.session.cookie.name:PORTFOLIO_SESSION}") String sessionCookieName,
			@Value("${server.servlet.session.cookie.secure:false}") boolean sessionCookieSecure) {
		this.authService = authService;
		this.sessionCookieName = sessionCookieName;
		this.sessionCookieSecure = sessionCookieSecure;
	}

	@GetMapping("/csrf")
	public ResponseEntity<Void> csrf(CsrfToken csrfToken) {
		// Accessing the token forces CookieCsrfTokenRepository to emit the XSRF-TOKEN cookie.
		csrfToken.getToken();
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/login")
	public ResponseEntity<AuthUserResponse> login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {
		AuthUserResponse response = authService.login(request, httpRequest, httpResponse);
		return ResponseEntity.ok(response);
	}

	@GetMapping("/me")
	public ResponseEntity<AuthUserResponse> me(@AuthenticationPrincipal AdminUserDetails principal) {
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		return ResponseEntity.ok(authService.toResponse(principal));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse,
			Authentication authentication) {
		logoutHandler.setInvalidateHttpSession(true);
		logoutHandler.setClearAuthentication(true);
		logoutHandler.logout(httpRequest, httpResponse, authentication);

		ResponseCookie expiredCookie = ResponseCookie.from(sessionCookieName, "")
				.httpOnly(true)
				.secure(sessionCookieSecure)
				.sameSite("Lax")
				.path("/")
				.maxAge(0)
				.build();
		httpResponse.addHeader(HttpHeaders.SET_COOKIE, expiredCookie.toString());

		ResponseCookie expiredCsrfCookie = ResponseCookie.from("XSRF-TOKEN", "")
				.httpOnly(false)
				.secure(sessionCookieSecure)
				.sameSite("Lax")
				.path("/")
				.maxAge(0)
				.build();
		httpResponse.addHeader(HttpHeaders.SET_COOKIE, expiredCsrfCookie.toString());

		return ResponseEntity.noContent().build();
	}
}
