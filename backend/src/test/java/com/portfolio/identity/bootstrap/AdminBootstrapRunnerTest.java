package com.portfolio.identity.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.identity.domain.AdminUser;
import com.portfolio.identity.domain.AdminUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
class AdminBootstrapRunnerTest {

	@Autowired
	private AdminUserRepository adminUserRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	@AfterEach
	void cleanUsers() {
		adminUserRepository.deleteAll();
	}

	@Test
	void provisionsOwnerWithBcryptHashAndIsIdempotent() {
		AdminBootstrapProperties props = new AdminBootstrapProperties(
				"  Admin@Example.com ",
				"StrongBootstrapPass123!",
				"Site Owner");
		AdminBootstrapRunner runner = new AdminBootstrapRunner(props, adminUserRepository, passwordEncoder);

		boolean firstRun = runner.provisionOwnerIfConfigured();
		boolean secondRun = runner.provisionOwnerIfConfigured();

		assertThat(firstRun).isTrue();
		assertThat(secondRun).isFalse();
		assertThat(adminUserRepository.count()).isEqualTo(1L);

		AdminUser saved = adminUserRepository.findByEmailIgnoreCase("admin@example.com").orElseThrow();
		assertThat(saved.getEmail()).isEqualTo("admin@example.com");
		assertThat(saved.getDisplayName()).isEqualTo("Site Owner");
		assertThat(saved.getPasswordHash()).startsWith("$2");
		assertThat(saved.getPasswordHash()).isNotEqualTo("StrongBootstrapPass123!");
		assertThat(passwordEncoder.matches("StrongBootstrapPass123!", saved.getPasswordHash())).isTrue();
	}

	@Test
	void rejectsShortBootstrapPassword() {
		AdminBootstrapProperties props = new AdminBootstrapProperties(
				"admin@example.com",
				"short",
				"Site Owner");
		AdminBootstrapRunner runner = new AdminBootstrapRunner(props, adminUserRepository, passwordEncoder);

		assertThatThrownBy(runner::provisionOwnerIfConfigured)
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("at least 12 characters");
	}

	@Test
	void skipsCleanlyWhenAllBootstrapVariablesAreMissing() {
		AdminBootstrapProperties props = new AdminBootstrapProperties("", "", "");
		AdminBootstrapRunner runner = new AdminBootstrapRunner(props, adminUserRepository, passwordEncoder);

		boolean created = runner.provisionOwnerIfConfigured();

		assertThat(created).isFalse();
		assertThat(adminUserRepository.count()).isZero();
	}

	@Test
	void failsWhenBootstrapVariablesArePartiallyConfigured() {
		AdminBootstrapProperties emailOnly = new AdminBootstrapProperties(
				"admin@example.com", "", "Site Owner");
		AdminBootstrapRunner runner1 = new AdminBootstrapRunner(emailOnly, adminUserRepository, passwordEncoder);

		assertThatThrownBy(runner1::provisionOwnerIfConfigured)
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("must be configured together");

		AdminBootstrapProperties passwordOnly = new AdminBootstrapProperties(
				"", "StrongBootstrapPass123!", "Site Owner");
		AdminBootstrapRunner runner2 = new AdminBootstrapRunner(passwordOnly, adminUserRepository, passwordEncoder);

		assertThatThrownBy(runner2::provisionOwnerIfConfigured)
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("must be configured together");
	}

	@Test
	void rejectsInvalidBootstrapEmail() {
		AdminBootstrapProperties props = new AdminBootstrapProperties(
				"not-an-email",
				"StrongBootstrapPass123!",
				"Site Owner");
		AdminBootstrapRunner runner = new AdminBootstrapRunner(props, adminUserRepository, passwordEncoder);

		assertThatThrownBy(runner::provisionOwnerIfConfigured)
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("valid email");
	}

	@Test
	void doesNotReplaceExistingOwnerWhenConfiguredEmailDiffers() {
		AdminBootstrapProperties initialProps = new AdminBootstrapProperties(
				"existing@example.com",
				"StrongBootstrapPass123!",
				"Existing Owner");
		AdminBootstrapRunner initialRunner =
				new AdminBootstrapRunner(initialProps, adminUserRepository, passwordEncoder);
		assertThat(initialRunner.provisionOwnerIfConfigured()).isTrue();

		AdminBootstrapProperties differentProps = new AdminBootstrapProperties(
				"new-owner@example.com",
				"AnotherStrongPass456!",
				"New Owner");
		AdminBootstrapRunner differentRunner =
				new AdminBootstrapRunner(differentProps, adminUserRepository, passwordEncoder);

		assertThat(differentRunner.provisionOwnerIfConfigured()).isFalse();
		assertThat(adminUserRepository.count()).isEqualTo(1L);
		assertThat(adminUserRepository.findByEmailIgnoreCase("existing@example.com")).isPresent();
		assertThat(adminUserRepository.findByEmailIgnoreCase("new-owner@example.com")).isEmpty();
	}
}
