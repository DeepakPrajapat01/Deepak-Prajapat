package com.portfolio.testsupport;

import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Starts a single ephemeral PostgreSQL 16 Testcontainers instance for the test JVM
 * and overrides Spring datasource properties so integration tests never connect to
 * the local development database.
 */
public class PostgresTestContainerInitializer
		implements ApplicationContextInitializer<ConfigurableApplicationContext> {

	private static final PostgreSQLContainer<?> POSTGRES =
			new PostgreSQLContainer<>("postgres:16-alpine")
					.withDatabaseName("portfolio_test_db")
					.withUsername("portfolio_test_user")
					.withPassword("portfolio_test_pass");

	static {
		POSTGRES.start();
	}

	@Override
	public void initialize(ConfigurableApplicationContext applicationContext) {
		if (Boolean.parseBoolean(
				applicationContext.getEnvironment().getProperty("portfolio.test.disable-container-initializer", "false"))) {
			return;
		}
		TestPropertyValues.of(
						"spring.datasource.url=" + POSTGRES.getJdbcUrl(),
						"spring.datasource.username=" + POSTGRES.getUsername(),
						"spring.datasource.password=" + POSTGRES.getPassword(),
						"spring.datasource.driver-class-name=org.postgresql.Driver")
				.applyTo(applicationContext.getEnvironment());
	}
}
