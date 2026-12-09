package com.portfolio.shared.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.shared.api.ApiConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Central Spring Security configuration using server-managed HTTP sessions,
 * HttpOnly/SameSite cookies, and CSRF protection.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	private static final int BCRYPT_STRENGTH = 12;

	private final ObjectMapper objectMapper;
	private final boolean sessionCookieSecure;
	private final List<String> allowedOrigins;

	public SecurityConfig(
			ObjectMapper objectMapper,
			@Value("${server.servlet.session.cookie.secure:false}") boolean sessionCookieSecure,
			@Value("${portfolio.security.cors.allowed-origins:http://localhost:3000}") List<String> allowedOrigins) {
		this.objectMapper = objectMapper;
		this.sessionCookieSecure = sessionCookieSecure;
		this.allowedOrigins = allowedOrigins;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			SecurityContextRepository securityContextRepository,
			CookieCsrfTokenRepository csrfTokenRepository) throws Exception {
		CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
		// Opt out of deferred CSRF token loading so GET /auth/csrf immediately emits the cookie.
		csrfRequestHandler.setCsrfRequestAttributeName(null);

		http
				.cors(Customizer.withDefaults())
				.securityContext(context -> context.securityContextRepository(securityContextRepository))
				.sessionManagement(session -> session
						.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
						.sessionFixation(fixation -> fixation.changeSessionId()))
				.csrf(csrf -> csrf
						.csrfTokenRepository(csrfTokenRepository)
						.csrfTokenRequestHandler(csrfRequestHandler))
				.formLogin(form -> form.disable())
				.httpBasic(basic -> basic.disable())
				.logout(logout -> logout.disable())
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
						.requestMatchers(ApiConstants.API_V1_BASE_PATH + "/public/**").permitAll()
						.requestMatchers(HttpMethod.GET, ApiConstants.API_V1_BASE_PATH + "/auth/csrf").permitAll()
						.requestMatchers(HttpMethod.POST, ApiConstants.API_V1_BASE_PATH + "/auth/login").permitAll()
						.requestMatchers(ApiConstants.API_V1_BASE_PATH + "/auth/me").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, ApiConstants.API_V1_BASE_PATH + "/auth/logout").authenticated()
						.requestMatchers(ApiConstants.API_V1_BASE_PATH + "/admin/**").hasRole("ADMIN")
						.anyRequest().denyAll())
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint((request, response, authException) ->
								writeProblem(
										request,
										response,
										HttpStatus.UNAUTHORIZED,
										"unauthorized",
										"Authentication is required"))
						.accessDeniedHandler((request, response, accessDeniedException) ->
								writeProblem(
										request,
										response,
										HttpStatus.FORBIDDEN,
										"forbidden",
										"You do not have permission to access this resource")));

		return http.build();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(allowedOrigins);
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN", "X-Correlation-Id"));
		configuration.setAllowCredentials(true);
		configuration.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/v1/**", configuration);
		return source;
	}

	@Bean
	public CookieCsrfTokenRepository csrfTokenRepository() {
		CookieCsrfTokenRepository csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		csrfTokenRepository.setCookiePath("/");
		csrfTokenRepository.setCookieCustomizer(cookie -> cookie
				.sameSite("Lax")
				.secure(sessionCookieSecure));
		return csrfTokenRepository;
	}

	@Bean
	public SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(BCRYPT_STRENGTH);
	}

	@Bean
	public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration)
			throws Exception {
		return configuration.getAuthenticationManager();
	}

	private void writeProblem(
			HttpServletRequest request,
			HttpServletResponse response,
			HttpStatus status,
			String errorCode,
			String detail) throws IOException {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setType(URI.create("urn:portfolio:error:" + errorCode));
		problem.setTitle(status.getReasonPhrase());
		problem.setInstance(URI.create(request.getRequestURI()));
		problem.setProperty("timestamp", Instant.now());

		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		objectMapper.writeValue(response.getOutputStream(), problem);
	}
}
