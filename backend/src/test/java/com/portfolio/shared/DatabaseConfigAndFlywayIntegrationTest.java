package com.portfolio.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.PortfolioBackendApplication;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;

class DatabaseConfigAndFlywayIntegrationTest {

	private static SpringApplicationBuilder isolatedProdBuilder() {
		StandardEnvironment env = new StandardEnvironment() {
			@Override
			protected void customizePropertySources(MutablePropertySources propertySources) {
				super.customizePropertySources(propertySources);
				// Prevent host/CI OS environment variables (e.g. GitHub Actions job env)
				// from overriding the isolated prod-profile test cases.
				propertySources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
			}
		};
		return new SpringApplicationBuilder(PortfolioBackendApplication.class)
				.environment(env)
				.web(WebApplicationType.NONE)
				.profiles("prod")
				.properties("portfolio.test.disable-container-initializer=true");
	}

	@Test
	void prodProfileStartsCleanlyWithValidEnvVarsPersistsAcrossRestartsAndRejectsInvalidOrMissingConfig()
			throws Exception {
		try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
				.withDatabaseName("portfolio_db")
				.withUsername("portfolio_user")
				.withPassword("strong_test_db_password_123")) {
			postgres.start();

			String host = postgres.getHost();
			String port = String.valueOf(postgres.getMappedPort(5432));

			// 1. Clean PostgreSQL 16 initialization + Flyway migrations in prod profile (no .env)
			try (ConfigurableApplicationContext firstRun = isolatedProdBuilder()
					.properties(
							"DB_HOST=" + host,
							"DB_PORT=" + port,
							"DB_NAME=portfolio_db",
							"DB_USERNAME=portfolio_user",
							"DB_PASSWORD=strong_test_db_password_123",
							"DB_SSL_MODE=disable",
							"S3_ENDPOINT=http://localhost:9000",
							"S3_ACCESS_KEY=prod_test_key",
							"S3_SECRET_KEY=prod_test_secret",
							"spring.config.location=classpath:/")
					.run()) {
				Flyway flyway = firstRun.getBean(Flyway.class);
				assertThat(flyway.info().applied()).hasSizeGreaterThanOrEqualTo(14);

				JdbcTemplate jdbc = new JdbcTemplate(firstRun.getBean(DataSource.class));
				Integer failedCount = jdbc.queryForObject(
						"SELECT COUNT(*) FROM flyway_schema_history WHERE success = false",
						Integer.class);
				assertThat(failedCount).isZero();

				jdbc.execute(
						"INSERT INTO site_branding (id, favicon_media_id, favicon_version, created_at, updated_at) "
								+ "VALUES ('11111111-1111-1111-1111-111111111111', NULL, 7, NOW(), NOW())");
			}

			// 2. Existing database persistence across application restart
			try (ConfigurableApplicationContext secondRun = isolatedProdBuilder()
					.properties(
							"DB_HOST=" + host,
							"DB_PORT=" + port,
							"DB_NAME=portfolio_db",
							"DB_USERNAME=portfolio_user",
							"DB_PASSWORD=strong_test_db_password_123",
							"DB_SSL_MODE=disable",
							"S3_ENDPOINT=http://localhost:9000",
							"S3_ACCESS_KEY=prod_test_key",
							"S3_SECRET_KEY=prod_test_secret",
							"spring.config.location=classpath:/")
					.run()) {
				Flyway flyway = secondRun.getBean(Flyway.class);
				assertThat(flyway.info().pending()).isEmpty();

				JdbcTemplate jdbc = new JdbcTemplate(secondRun.getBean(DataSource.class));
				Long version = jdbc.queryForObject(
						"SELECT favicon_version FROM site_branding WHERE id = '11111111-1111-1111-1111-111111111111'",
						Long.class);
				assertThat(version).isEqualTo(7L);
			}

			// 3. Invalid database credentials fail startup cleanly
			assertThatThrownBy(() -> isolatedProdBuilder()
					.properties(
							"DB_HOST=" + host,
							"DB_PORT=" + port,
							"DB_NAME=portfolio_db",
							"DB_USERNAME=portfolio_user",
							"DB_PASSWORD=wrong_password_value",
							"DB_SSL_MODE=disable",
							"S3_ENDPOINT=http://localhost:9000",
							"S3_ACCESS_KEY=prod_test_key",
							"S3_SECRET_KEY=prod_test_secret",
							"spring.config.location=classpath:/")
					.run())
					.isInstanceOf(Exception.class);
		}

		// 4. Missing required database environment variables in prod profile fails fast
		assertThatThrownBy(() -> isolatedProdBuilder()
				.properties(
						"S3_ENDPOINT=http://localhost:9000",
						"S3_ACCESS_KEY=prod_test_key",
						"S3_SECRET_KEY=prod_test_secret",
						"spring.config.location=classpath:/")
				.run())
				.isInstanceOf(Exception.class);
	}

	@Test
	void localProfileImportsEnvFilesAndProdProfileDoesNot() throws Exception {
		String localYaml;
		try (InputStream in = new ClassPathResource("application-local.yml").getInputStream()) {
			localYaml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		assertThat(localYaml).contains("optional:file:./.env[.properties]");
		assertThat(localYaml).contains("optional:file:../.env[.properties]");
		assertThat(localYaml).doesNotContain("change_me_local_only");

		String prodYaml;
		try (InputStream in = new ClassPathResource("application-prod.yml").getInputStream()) {
			prodYaml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		assertThat(prodYaml).doesNotContain("spring.config.import");
		assertThat(prodYaml).doesNotContain(".env");
	}
}
