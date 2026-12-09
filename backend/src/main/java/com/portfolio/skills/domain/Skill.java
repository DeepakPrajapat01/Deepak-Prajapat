package com.portfolio.skills.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Portfolio skill entity aligned with DATA_MODEL.md.
 * Never expose this entity directly through API controllers.
 */
@Entity
@Table(name = "skills")
public class Skill {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "name", nullable = false, length = 80)
	private String name;

	@Column(name = "category", nullable = false, length = 80)
	private String category;

	@Column(name = "proficiency_label", length = 40)
	private String proficiencyLabel;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	@Column(name = "visible", nullable = false)
	private boolean visible = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Skill() {
	}

	public Skill(
			UUID id,
			String name,
			String category,
			String proficiencyLabel,
			int displayOrder,
			boolean visible) {
		this.id = id;
		updateDetails(name, category, proficiencyLabel, displayOrder, visible);
	}

	public void updateDetails(
			String name,
			String category,
			String proficiencyLabel,
			int displayOrder,
			boolean visible) {
		this.name = name;
		this.category = category;
		this.proficiencyLabel = proficiencyLabel;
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

	public String getName() {
		return name;
	}

	public String getCategory() {
		return category;
	}

	public String getProficiencyLabel() {
		return proficiencyLabel;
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
