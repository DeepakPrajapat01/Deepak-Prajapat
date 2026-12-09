package com.portfolio.experience.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Portfolio experience entity aligned with DATA_MODEL.md.
 * Never expose this entity directly through API controllers.
 */
@Entity
@Table(name = "experience")
public class Experience {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "organization", nullable = false, length = 160)
	private String organization;

	@Column(name = "role", nullable = false, length = 160)
	private String role;

	@Column(name = "location", length = 120)
	private String location;

	@Column(name = "start_date", nullable = false)
	private LocalDate startDate;

	@Column(name = "end_date")
	private LocalDate endDate;

	@Column(name = "description", nullable = false, columnDefinition = "TEXT")
	private String description;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	@Column(name = "visible", nullable = false)
	private boolean visible = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Experience() {
	}

	public Experience(
			UUID id,
			String organization,
			String role,
			String location,
			LocalDate startDate,
			LocalDate endDate,
			String description,
			int displayOrder,
			boolean visible) {
		this.id = id;
		updateDetails(
				organization,
				role,
				location,
				startDate,
				endDate,
				description,
				displayOrder,
				visible);
	}

	public void updateDetails(
			String organization,
			String role,
			String location,
			LocalDate startDate,
			LocalDate endDate,
			String description,
			int displayOrder,
			boolean visible) {
		this.organization = organization;
		this.role = role;
		this.location = location;
		this.startDate = startDate;
		this.endDate = endDate;
		this.description = description;
		this.displayOrder = displayOrder;
		this.visible = visible;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public String getOrganization() {
		return organization;
	}

	public String getRole() {
		return role;
	}

	public String getLocation() {
		return location;
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public LocalDate getEndDate() {
		return endDate;
	}

	public String getDescription() {
		return description;
	}

	public int getDisplayOrder() {
		return displayOrder;
	}

	public boolean isVisible() {
		return visible;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
