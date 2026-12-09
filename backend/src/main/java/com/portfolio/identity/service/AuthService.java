package com.portfolio.identity.service;

import com.portfolio.identity.api.AuthUserResponse;
import com.portfolio.identity.api.LoginRequest;
import com.portfolio.identity.domain.AdminUser;
import com.portfolio.identity.domain.AdminUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles owner authentication and session establishment.
 */
@Service
public class AuthService {

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);

	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final AdminUserRepository adminUserRepository;
	private final LoginRateLimiter loginRateLimiter;
	private final ClientIpResolver clientIpResolver;

	public AuthService(
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository,
			AdminUserRepository adminUserRepository,
			LoginRateLimiter loginRateLimiter,
			ClientIpResolver clientIpResolver) {
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.adminUserRepository = adminUserRepository;
		this.loginRateLimiter = loginRateLimiter;
		this.clientIpResolver = clientIpResolver;
	}

	@Transactional
	public AuthUserResponse login(
			LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {
		String clientKey = clientIpResolver.resolve(httpRequest);
		loginRateLimiter.checkAllowed(clientKey);

		String normalizedEmail = AdminUser.normalizeEmail(request.email());
		UsernamePasswordAuthenticationToken token =
				UsernamePasswordAuthenticationToken.unauthenticated(normalizedEmail, request.password());

		Authentication authentication;
		try {
			authentication = authenticationManager.authenticate(token);
		} catch (AuthenticationException ex) {
			loginRateLimiter.recordFailure(clientKey);
			throw ex;
		}

		loginRateLimiter.recordSuccess(clientKey);

		// Rotate session ID on authentication to prevent session fixation.
		httpRequest.getSession(true);
		httpRequest.changeSessionId();

		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, httpRequest, httpResponse);

		AdminUserDetails principal = (AdminUserDetails) authentication.getPrincipal();
		adminUserRepository
				.findById(principal.getId())
				.ifPresent(user -> user.recordLogin(Instant.now()));

		log.info("Owner authenticated successfully for adminId={}", principal.getId());
		return toResponse(principal);
	}

	public AuthUserResponse toResponse(AdminUserDetails principal) {
		return new AuthUserResponse(
				principal.getId(),
				principal.getUsername(),
				principal.getDisplayName(),
				"ADMIN");
	}
}
