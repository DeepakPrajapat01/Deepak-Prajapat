package com.portfolio.identity.bootstrap;

import com.portfolio.identity.domain.AdminUser;
import com.portfolio.identity.domain.AdminUserRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotent initial owner provisioning driven strictly by environment variables.
 * Never creates default credentials or duplicate owner accounts.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);
	private static final int MIN_PASSWORD_LENGTH = 12;

	private final AdminBootstrapProperties properties;
	private final AdminUserRepository adminUserRepository;
	private final PasswordEncoder passwordEncoder;

	public AdminBootstrapRunner(
			AdminBootstrapProperties properties,
			AdminUserRepository adminUserRepository,
			PasswordEncoder passwordEncoder) {
		this.properties = properties;
		this.adminUserRepository = adminUserRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		provisionOwnerIfConfigured();
	}

	public boolean provisionOwnerIfConfigured() {
		if (adminUserRepository.count() > 0) {
			warnIfConfiguredEmailDiffers();
			log.debug("Owner account already provisioned; skipping bootstrap");
			return false;
		}

		String email = properties.email();
		String password = properties.password();
		boolean hasEmail = !isBlank(email);
		boolean hasPassword = !isBlank(password);

		if (!hasEmail && !hasPassword) {
			log.info(
					"No owner account exists and ADMIN_BOOTSTRAP_EMAIL / ADMIN_BOOTSTRAP_PASSWORD are not set; skipping bootstrap");
			return false;
		}

		if (hasEmail != hasPassword) {
			throw new IllegalStateException(
					"Both ADMIN_BOOTSTRAP_EMAIL and ADMIN_BOOTSTRAP_PASSWORD must be configured together");
		}

		String normalizedEmail = AdminUser.normalizeEmail(email);
		if (!normalizedEmail.contains("@") || normalizedEmail.contains(" ")) {
			throw new IllegalStateException("ADMIN_BOOTSTRAP_EMAIL must be a valid email address");
		}

		if (password.length() < MIN_PASSWORD_LENGTH) {
			throw new IllegalStateException(
					"ADMIN_BOOTSTRAP_PASSWORD must be at least " + MIN_PASSWORD_LENGTH + " characters");
		}

		String displayName = isBlank(properties.displayName())
				? "Portfolio Owner"
				: properties.displayName().trim();

		AdminUser owner = new AdminUser(
				UUID.randomUUID(),
				normalizedEmail,
				passwordEncoder.encode(password),
				displayName,
				true);

		adminUserRepository.save(owner);
		log.info("Provisioned initial owner account for email={}", normalizedEmail);
		return true;
	}

	private void warnIfConfiguredEmailDiffers() {
		if (isBlank(properties.email())) {
			return;
		}
		String configuredEmail = AdminUser.normalizeEmail(properties.email());
		if (adminUserRepository.findByEmailIgnoreCase(configuredEmail).isEmpty()) {
			String existingEmails = adminUserRepository.findAll().stream()
					.map(AdminUser::getEmail)
					.reduce((a, b) -> a + ", " + b)
					.orElse("<unknown>");
			log.warn(
					"Owner account already exists (email={}); skipping bootstrap even though ADMIN_BOOTSTRAP_EMAIL ({}) differs. Existing administrators are never silently replaced.",
					existingEmails,
					configuredEmail);
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
