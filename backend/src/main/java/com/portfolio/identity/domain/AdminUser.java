package com.portfolio.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Single-owner administrator account entity.
 * Never expose this entity directly in API responses.
 */
@Entity
@Table(name = "admin_users")
public class AdminUser {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "email", nullable = false, length = 255)
	private String email;

	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@Column(name = "display_name", nullable = false, length = 120)
	private String displayName;

	@Column(name = "enabled", nullable = false)
	private boolean enabled = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "last_login_at")
	private Instant lastLoginAt;

	protected AdminUser() {
	}

	public AdminUser(UUID id, String email, String passwordHash, String displayName, boolean enabled) {
		this.id = id;
		this.email = normalizeEmail(email);
		this.passwordHash = passwordHash;
		this.displayName = displayName.trim();
		this.enabled = enabled;
	}

	public static String normalizeEmail(String rawEmail) {
		return rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		this.email = normalizeEmail(this.email);
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.email = normalizeEmail(this.email);
		this.updatedAt = Instant.now();
	}

	public void recordLogin(Instant loginTime) {
		this.lastLoginAt = loginTime;
	}

	public UUID getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public String getDisplayName() {
		return displayName;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public Instant getLastLoginAt() {
		return lastLoginAt;
	}
}
