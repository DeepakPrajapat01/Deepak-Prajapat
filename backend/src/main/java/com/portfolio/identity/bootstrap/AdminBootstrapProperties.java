package com.portfolio.identity.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Environment-driven properties for one-time initial owner provisioning.
 */
@ConfigurationProperties(prefix = "portfolio.security.bootstrap")
public record AdminBootstrapProperties(
		String email,
		String password,
		String displayName) {
}
